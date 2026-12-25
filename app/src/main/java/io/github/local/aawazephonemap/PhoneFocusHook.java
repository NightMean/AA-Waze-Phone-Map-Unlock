package io.github.local.aawazephonemap;

import android.hardware.display.DisplayManager;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Optional hook that stops KM Auto's car display from taking focus away from the phone screen.
 *
 * <p>KM Auto creates its display inside system_server with its own focus, but still lets it become
 * the top-focused display, so each touch on the car screen leaves the phone without focus. Android
 * connects the keyboard only to the top-focused display, so this hook also disables typing in apps
 * on the car screen.
 */
final class PhoneFocusHook {
    static final String PREFS = "settings";
    static final String KEY_KEEP_PHONE_FOCUS = "keep_phone_focus";

    private static final String TAG = "[AAWazePhoneMap] ";
    private static final String CAR_DISPLAY_PREFIX = "KmDisplay";
    private static final String DISPLAY_DEVICE =
            "com.android.server.display.VirtualDisplayAdapter$VirtualDisplayDevice";

    private PhoneFocusHook() {
    }

    static void installIfEnabled(XC_LoadPackage.LoadPackageParam lpparam) {
        XSharedPreferences prefs = new XSharedPreferences(BuildConfig.APPLICATION_ID, PREFS);
        if (!prefs.getBoolean(KEY_KEEP_PHONE_FOCUS, false)) {
            return;
        }

        try {
            Class<?> device = Class.forName(DISPLAY_DEVICE, false, lpparam.classLoader);
            FocusFlag focusFlag = new FocusFlag(device);
            // Android derives the display's flags here, so the request must change before it runs.
            Method getInfo = device.getDeclaredMethod("getDisplayDeviceInfoLocked");
            XposedBridge.hookMethod(getInfo, new XC_MethodHook() {
                private boolean failed;

                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (failed) {
                        return;
                    }
                    try {
                        if (focusFlag.applyTo(param.thisObject)) {
                            XposedBridge.log(TAG + "Car display can no longer take phone focus");
                        }
                    } catch (Throwable t) {
                        // This runs under the display lock on every query, so report only once.
                        failed = true;
                        XposedBridge.log(TAG + "Failed to update the car display flags");
                        XposedBridge.log(t);
                    }
                }
            });
            XposedBridge.log(TAG + "Phone focus hook armed");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "Phone focus hook not active on this Android version");
            XposedBridge.log(t);
        }
    }

    /** Edits the flags that KM Auto requested for its display. None of these names are public API. */
    static final class FocusFlag {
        private final Field name;
        private final Field flags;
        private final int ownFocus;
        private final int stealTopFocusDisabled;

        FocusFlag(Class<?> device) throws ReflectiveOperationException {
            name = accessible(device, "mName");
            flags = accessible(device, "mFlags");
            // system_server strips its own copies of these constants on some builds.
            ownFocus = accessible(DisplayManager.class, "VIRTUAL_DISPLAY_FLAG_OWN_FOCUS").getInt(null);
            stealTopFocusDisabled = accessible(DisplayManager.class,
                    "VIRTUAL_DISPLAY_FLAG_STEAL_TOP_FOCUS_DISABLED").getInt(null);
        }

        /** Returns true when the flag was added, false when this display needs no change. */
        boolean applyTo(Object device) throws IllegalAccessException {
            String displayName = (String) name.get(device);
            int current = flags.getInt(device);
            if (displayName == null || !displayName.startsWith(CAR_DISPLAY_PREFIX)
                    || (current & ownFocus) == 0 || (current & stealTopFocusDisabled) != 0) {
                return false;
            }
            flags.setInt(device, current | stealTopFocusDisabled);
            return true;
        }

        private static Field accessible(Class<?> owner, String field) throws NoSuchFieldException {
            Field result = owner.getDeclaredField(field);
            result.setAccessible(true);
            return result;
        }
    }
}
