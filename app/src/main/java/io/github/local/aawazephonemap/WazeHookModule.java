package io.github.local.aawazephonemap;

import android.content.ContentProvider;
import android.database.MatrixCursor;

import java.util.Set;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Minimal LSPosed hook that tells Waze Android Auto is not connected when Waze queries
 * Android Auto's ProjectionStateProvider, keeping Waze's map active on the phone.
 */
public final class WazeHookModule implements IXposedHookLoadPackage {
    private static final String TAG = "[AAWazePhoneMap] ";
    private static final String GEARHEAD_PKG = "com.google.android.projection.gearhead";
    private static final String SYSTEM_SERVER_PKG = "android";
    private static final String WAZE_PKG = "com.waze";
    private static final String CAR_CONNECTION_STATE = "CarConnectionState";
    private static final int NOT_CONNECTED = 0;
    private static final String PROJECTION_STATE_PROVIDER =
            "com.google.android.apps.auto.components.projectionstate.ProjectionStateProvider";

    private static void startPhoneFocusIfEnabled(ClassLoader systemServer) {
        XSharedPreferences prefs =
                new XSharedPreferences(BuildConfig.APPLICATION_ID, Settings.FILE);
        if (!prefs.getBoolean(Settings.KEEP_PHONE_FOCUS, false)) {
            return;
        }
        new PhoneFocusKeeper(systemServer, (message, error) -> {
            XposedBridge.log(TAG + message);
            if (error != null) {
                XposedBridge.log(error);
            }
        }).start();
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (SYSTEM_SERVER_PKG.equals(lpparam.packageName)) {
            startPhoneFocusIfEnabled(lpparam.classLoader);
            return;
        }
        if (!GEARHEAD_PKG.equals(lpparam.packageName)) {
            return;
        }

        Class<?> providerClass = XposedHelpers.findClassIfExists(
                PROJECTION_STATE_PROVIDER, lpparam.classLoader);
        if (providerClass == null) {
            XposedBridge.log(TAG + "Not active in " + lpparam.processName + ": "
                    + PROJECTION_STATE_PROVIDER + " not found in this Android Auto version");
            return;
        }

        try {
            Set<XC_MethodHook.Unhook> hooks = XposedBridge.hookAllMethods(
                    providerClass, "query", new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (!(param.thisObject instanceof ContentProvider provider)) {
                                return;
                            }
                            if (!WAZE_PKG.equals(provider.getCallingPackage())) {
                                return;
                            }

                            String[] projection = null;
                            if (param.args != null && param.args.length > 1
                                    && param.args[1] instanceof String[] arr) {
                                projection = arr;
                            }
                            String[] columns = (projection != null && projection.length > 0)
                                    ? projection
                                    : new String[]{CAR_CONNECTION_STATE};

                            Object[] row = new Object[columns.length];
                            for (int i = 0; i < columns.length; i++) {
                                if (CAR_CONNECTION_STATE.equals(columns[i])) {
                                    row[i] = NOT_CONNECTED;
                                }
                            }

                            MatrixCursor cursor = new MatrixCursor(columns, 1);
                            cursor.addRow(row);
                            param.setResult(cursor);
                        }
                    });
            if (hooks.isEmpty()) {
                XposedBridge.log(TAG + "Not active in " + lpparam.processName
                        + ": ProjectionStateProvider declares no query() method");
                return;
            }
            XposedBridge.log(TAG + "Armed " + hooks.size()
                    + " query overload(s) in " + lpparam.processName);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "Failed to hook ProjectionStateProvider in "
                    + lpparam.processName);
            XposedBridge.log(t);
        }
    }
}
