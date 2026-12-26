package io.github.local.aawazephonemap;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.SystemClock;
import android.text.InputType;
import android.view.Display;
import android.view.MotionEvent;
import android.view.SurfaceControl;
import android.view.inputmethod.EditorInfo;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Gives the main focus back to the phone after a touch on KM Auto's car display.
 *
 * <p>Android has one main display, and only that display gets the keyboard. A touch on the car
 * screen makes the car display the main one, which leaves Waze on the phone without focus. This
 * class runs in system_server and moves the phone back to the front when the car screen is idle and
 * shows no keyboard. It only calls existing system services, because KM Auto hooks the same process
 * and a second set of method hooks could collide with it.
 */
final class PhoneFocusKeeper {
    interface Log {
        void write(String message, Throwable error);
    }

    private static final String CAR_DISPLAY_PREFIX = "KmDisplay";
    private static final String WAZE_PKG = "com.waze";
    private static final long BOOT_POLL_MS = 5_000;
    private static final int MAX_BOOT_POLLS = 120;
    private static final long CHECK_INTERVAL_MS = 500;
    private static final long IDLE_BEFORE_RETURN_MS = 1_000;
    /** A keyboard that Android has to start first can take seconds to appear. */
    private static final long IDLE_IN_TEXT_FIELD_MS = 4_000;

    private final Runnable check = guarded(this::check);
    private final ClassLoader systemServer;
    private final BooleanSupplier readSetting;
    private final Log log;
    private Context context;
    private Handler handler;
    private WindowManagerAccess windows;
    private KeyboardAccess keyboard;
    private ActivityManager activities;
    private DisplayManager displays;

    private int bootPolls;
    private boolean enabled;
    private boolean failed;
    private int carDisplay = Display.INVALID_DISPLAY;
    private boolean listening;
    private long carOnTopSince;
    private int returns;

    // Written by the window manager's input thread.
    private volatile long lastTouch;
    private volatile boolean touching;
    private volatile boolean phoneHasFocus;

    /** @param readSetting reads the current value from storage each time it is called */
    PhoneFocusKeeper(ClassLoader systemServer, BooleanSupplier readSetting, Log log) {
        this.systemServer = systemServer;
        this.readSetting = readSetting;
        this.log = log;
    }

    void start() {
        HandlerThread thread = new HandlerThread("AAWazePhoneFocus");
        thread.start();
        handler = new Handler(thread.getLooper());
        handler.post(guarded(this::waitForBoot));
    }

    /** An uncaught exception here would restart Android, so any failure only stops this feature. */
    private Runnable guarded(Task task) {
        return () -> {
            if (failed) {
                return;
            }
            try {
                task.run();
            } catch (Throwable t) {
                // The receiver stays, so that the settings screen can report the failure. Its messages
                // share the handler and must not be removed, because Android waits for the answer.
                failed = true;
                enabled = false;
                carDisplay = Display.INVALID_DISPLAY;
                if (displays != null) {
                    displays.unregisterDisplayListener(displayListener);
                    displays = null;
                }
                log.write("Phone focus stopped after an error", t);
            }
        };
    }

    private void waitForBoot() throws ReflectiveOperationException {
        if (!isBooted()) {
            if (++bootPolls >= MAX_BOOT_POLLS) {
                throw new IllegalStateException("Android did not report a completed boot");
            }
            handler.postDelayed(guarded(this::waitForBoot), BOOT_POLL_MS);
            return;
        }

        Class<?> activityThread = Class.forName("android.app.ActivityThread");
        context = (Context) activityThread.getMethod("getSystemContext")
                .invoke(activityThread.getMethod("currentActivityThread").invoke(null));
        // Any app can send this, but it only makes this class read its own settings again.
        context.registerReceiver(reloadReceiver, new IntentFilter(Settings.ACTION_RELOAD), null,
                handler, Context.RECEIVER_EXPORTED);
        windows = new WindowManagerAccess(systemServer);
        keyboard = new KeyboardAccess(systemServer);
        activities = context.getSystemService(ActivityManager.class);
        displays = context.getSystemService(DisplayManager.class);
        displays.registerDisplayListener(displayListener, handler);
        enabled = readSetting.getAsBoolean();
        log.write("Phone focus ready, " + (enabled ? "on" : "off"), null);
        for (Display display : displays.getDisplays()) {
            attachIfCarDisplay(display);
        }
    }

    /** The sys.boot_completed property is no substitute: it survives a restart of system_server. */
    private boolean isBooted() throws ReflectiveOperationException {
        Class<?> type = Class.forName("android.app.ActivityManagerInternal");
        Object service = localService(systemServer, type);
        return service != null && (boolean) method(type, "isBooted").invoke(service);
    }

    private final BroadcastReceiver reloadReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            guarded(PhoneFocusKeeper.this::reloadSetting).run();
            if (isOrderedBroadcast()) {
                setResultCode(failed ? Settings.RESULT_FAILED : Settings.RESULT_RUNNING);
            }
        }
    };

    private void reloadSetting() {
        boolean before = enabled;
        enabled = readSetting.getAsBoolean();
        if (enabled == before) {
            return;
        }
        log.write("Phone focus turned " + (enabled ? "on" : "off"), null);
        carOnTopSince = 0;
        if (enabled && carDisplay != Display.INVALID_DISPLAY) {
            scheduleCheck();
        }
    }

    private final DisplayManager.DisplayListener displayListener =
            new DisplayManager.DisplayListener() {
                @Override
                public void onDisplayAdded(int displayId) {
                    guarded(() -> attachIfCarDisplay(displays.getDisplay(displayId))).run();
                }

                @Override
                public void onDisplayRemoved(int displayId) {
                    if (displayId == carDisplay) {
                        carDisplay = Display.INVALID_DISPLAY;
                        log.write("Car display disconnected, focus returned " + returns
                                + " time(s)", null);
                    }
                }

                @Override
                public void onDisplayChanged(int displayId) {
                }
            };

    private void attachIfCarDisplay(Display display) throws ReflectiveOperationException {
        if (display == null || display.getDisplayId() == carDisplay
                || !display.getName().startsWith(CAR_DISPLAY_PREFIX)) {
            return;
        }
        carDisplay = display.getDisplayId();
        listening = false;
        carOnTopSince = 0;
        touching = false;
        phoneHasFocus = false;
        returns = 0;
        log.write("Car display " + carDisplay + " connected", null);
        scheduleCheck();
    }

    private void scheduleCheck() {
        handler.removeCallbacks(check);
        handler.postDelayed(check, CHECK_INTERVAL_MS);
    }

    private void check() throws ReflectiveOperationException {
        if (!enabled || carDisplay == Display.INVALID_DISPLAY) {
            return;
        }
        scheduleCheck();
        if (!listening) {
            // The window manager can learn about a new display later than this class does.
            listening = windows.listenForTouches(carDisplay, this::onCarTouch);
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (windows.topFocusedDisplay() != carDisplay) {
            carOnTopSince = 0;
            return;
        }
        if (carOnTopSince == 0) {
            carOnTopSince = now;
        }
        long idle = now - Math.max(carOnTopSince, lastTouch);
        if (touching || idle < IDLE_BEFORE_RETURN_MS
                || idle < IDLE_IN_TEXT_FIELD_MS && keyboard.isTextFieldActive()
                || windows.isKeyboardInUse(carDisplay)
                // Android can show the keyboard for a car app on the phone instead.
                || windows.isKeyboardInUse(Display.DEFAULT_DISPLAY)
                || !isWazeOnPhone()) {
            return;
        }
        phoneHasFocus = true;
        if (touching) {
            // A new touch came during the checks above, and may not have seen the flag.
            phoneHasFocus = false;
            return;
        }
        windows.moveToTop(Display.DEFAULT_DISPLAY);
        if (returns++ == 0) {
            log.write("Returned focus to the phone", null);
        }
    }

    /**
     * The keyboard connection went to Waze together with the focus, but the car app is not told,
     * so its next request for the keyboard would fail. That is also true after the user turned the
     * setting off in the meantime.
     */
    private void reconnectCarApp() throws ReflectiveOperationException {
        if (carDisplay == Display.INVALID_DISPLAY) {
            return;
        }
        windows.moveToTop(carDisplay);
        windows.refreshWindowFocus(carDisplay);
    }

    private void onCarTouch(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                touching = true;
                if (phoneHasFocus) {
                    phoneHasFocus = false;
                    // Must finish before the finger lifts, because that opens the keyboard.
                    handler.postAtFrontOfQueue(guarded(this::reconnectCarApp));
                }
            }
            case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> touching = false;
            default -> {
                // Other events, such as moves and scrolls, only count as activity.
            }
        }
        lastTouch = SystemClock.uptimeMillis();
    }

    @SuppressWarnings("deprecation")
    private boolean isWazeOnPhone() throws ReflectiveOperationException {
        List<ActivityManager.RunningTaskInfo> tasks = activities.getRunningTasks(20);
        for (ActivityManager.RunningTaskInfo task : tasks) {
            if (task.topActivity != null && WAZE_PKG.equals(task.topActivity.getPackageName())
                    && task.getClass().getField("displayId").getInt(task) == Display.DEFAULT_DISPLAY
                    && task.getClass().getField("isVisible").getBoolean(task)) {
                return true;
            }
        }
        return false;
    }

    private interface Task {
        void run() throws ReflectiveOperationException;
    }

    private interface TouchListener {
        void onTouch(MotionEvent event);
    }

    /** The parts of Android's window manager that have no public API. */
    private static final class WindowManagerAccess {
        private final Object globalLock;
        private final Object root;
        private final Object internal;
        private final Method getDisplayContent;
        private final Method getInsetsState;
        private final Method getKeyboardSource;
        private final Method isKeyboardRequested;
        private final Method isKeyboardShowing;
        private final Field currentFocus;
        private final Field inputToken;
        private final Method removeInputFocus;
        private final Method setInputFocus;
        private final Method topFocusedDisplay;
        private final Method moveToTop;
        private final Class<?> pointerListener;
        private final Method registerPointerListener;

        WindowManagerAccess(ClassLoader loader) throws ReflectiveOperationException {
            Object service = Class.forName("android.os.ServiceManager")
                    .getMethod("getService", String.class).invoke(null, Context.WINDOW_SERVICE);
            globalLock = field(service.getClass(), "mGlobalLock").get(service);
            root = field(service.getClass(), "mRoot").get(service);

            getDisplayContent = method(root.getClass(), "getDisplayContent", int.class);
            Class<?> displayContent = getDisplayContent.getReturnType();
            getInsetsState = method(displayContent, "getInsetsStateController");
            getKeyboardSource = method(getInsetsState.getReturnType(), "getImeSourceProvider");
            isKeyboardRequested = method(getKeyboardSource.getReturnType(), "isClientVisible");
            isKeyboardShowing = method(getKeyboardSource.getReturnType(), "isImeShowing");
            pointerListener = Class.forName(
                    "android.view.WindowManagerPolicyConstants$PointerEventListener");
            registerPointerListener =
                    method(displayContent, "registerPointerEventListener", pointerListener);

            currentFocus = field(displayContent, "mCurrentFocus");
            inputToken = field(currentFocus.getType(), "mInputChannelToken");
            removeInputFocus = method(SurfaceControl.Transaction.class,
                    "removeCurrentInputFocus", int.class);
            setInputFocus = method(SurfaceControl.Transaction.class,
                    "setFocusedWindow", IBinder.class, String.class, int.class);

            Class<?> internalClass =
                    Class.forName("com.android.server.wm.WindowManagerInternal", false, loader);
            internal = localService(loader, internalClass);
            topFocusedDisplay = method(internalClass, "getTopFocusedDisplayId");
            moveToTop = method(internalClass, "moveDisplayToTopIfAllowed", int.class);
        }

        int topFocusedDisplay() throws ReflectiveOperationException {
            return (int) topFocusedDisplay.invoke(internal);
        }

        void moveToTop(int displayId) throws ReflectiveOperationException {
            moveToTop.invoke(internal, displayId);
        }

        /**
         * Includes a keyboard that an app asked for but that is not on screen yet. The height of the
         * keyboard is no substitute, because a full-screen or floating keyboard can report none.
         */
        boolean isKeyboardInUse(int displayId) throws ReflectiveOperationException {
            synchronized (globalLock) {
                Object display = getDisplayContent.invoke(root, displayId);
                if (display == null) {
                    return false;
                }
                Object keyboard = getKeyboardSource.invoke(getInsetsState.invoke(display));
                return (boolean) isKeyboardRequested.invoke(keyboard)
                        || (boolean) isKeyboardShowing.invoke(keyboard);
            }
        }

        /** Takes focus from the focused window and gives it back, so its app starts input again. */
        void refreshWindowFocus(int displayId) throws ReflectiveOperationException {
            synchronized (globalLock) {
                Object display = getDisplayContent.invoke(root, displayId);
                Object window = display == null ? null : currentFocus.get(display);
                Object token = window == null ? null : inputToken.get(window);
                if (token == null) {
                    return;
                }
                try (SurfaceControl.Transaction clear = new SurfaceControl.Transaction();
                        SurfaceControl.Transaction restore = new SurfaceControl.Transaction()) {
                    removeInputFocus.invoke(clear, displayId);
                    clear.apply();
                    setInputFocus.invoke(restore, token, window.toString(), displayId);
                    restore.apply();
                }
            }
        }

        /** Returns false if the display is not ready. Android drops the listener with the display. */
        boolean listenForTouches(int displayId, TouchListener listener)
                throws ReflectiveOperationException {
            InvocationHandler handler = (proxy, method, args) -> switch (method.getName()) {
                case "onPointerEvent" -> {
                    listener.onTouch((MotionEvent) args[0]);
                    yield null;
                }
                case "equals" -> proxy == args[0];
                case "hashCode" -> System.identityHashCode(proxy);
                default -> "AAWazePhoneFocus";
            };
            synchronized (globalLock) {
                Object display = getDisplayContent.invoke(root, displayId);
                if (display == null) {
                    return false;
                }
                registerPointerListener.invoke(display, Proxy.newProxyInstance(
                        PhoneFocusKeeper.class.getClassLoader(), new Class<?>[]{pointerListener},
                        handler));
                return true;
            }
        }
    }

    /** The app that is connected to the keyboard, which has no public API either. */
    private static final class KeyboardAccess {
        private final Object service;
        private final Method getUserData;
        private final Field editorInfo;
        private final Method getCurrentUser;

        KeyboardAccess(ClassLoader loader) throws ReflectiveOperationException {
            Class<?> serviceClass = Class.forName(
                    "com.android.server.inputmethod.InputMethodManagerService", false, loader);
            Class<?> internalClass = Class.forName(
                    "com.android.server.inputmethod.InputMethodManagerInternal", false, loader);
            Object internal = localService(loader, internalClass);
            service = field(internal.getClass(), "this$0").get(internal);
            getUserData = method(serviceClass, "getUserData", int.class);
            editorInfo = field(getUserData.getReturnType(), "mCurEditorInfo");
            getCurrentUser = method(ActivityManager.class, "getCurrentUser");
        }

        boolean isTextFieldActive() throws ReflectiveOperationException {
            Object user = getUserData.invoke(service, getCurrentUser.invoke(null));
            EditorInfo editor = (EditorInfo) editorInfo.get(user);
            return editor != null && editor.inputType != InputType.TYPE_NULL;
        }
    }

    private static Object localService(ClassLoader loader, Class<?> type)
            throws ReflectiveOperationException {
        return Class.forName("com.android.server.LocalServices", false, loader)
                .getMethod("getService", Class.class).invoke(null, type);
    }

    private static Field field(Class<?> owner, String name) throws NoSuchFieldException {
        Field result = owner.getDeclaredField(name);
        result.setAccessible(true);
        return result;
    }

    /** Searches the parents too, because some of these methods are inherited. */
    private static Method method(Class<?> owner, String name, Class<?>... parameters)
            throws NoSuchMethodException {
        for (Class<?> c = owner; c != null; c = c.getSuperclass()) {
            try {
                Method result = c.getDeclaredMethod(name, parameters);
                result.setAccessible(true);
                return result;
            } catch (NoSuchMethodException ignored) {
                // Continue with the parent class.
            }
        }
        throw new NoSuchMethodException(owner.getName() + "." + name);
    }
}
