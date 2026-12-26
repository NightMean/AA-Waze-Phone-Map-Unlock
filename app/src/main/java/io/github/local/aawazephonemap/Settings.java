package io.github.local.aawazephonemap;

import android.content.SharedPreferences;

/** Preferences shared between the settings screen and the hooked processes. */
final class Settings {
    static final String FILE = "settings";
    static final String MODULE_ON = "module_on";
    static final String KEEP_PHONE_FOCUS = "keep_phone_focus";

    /**
     * Asks the part in system_server to read the settings again. It answers with
     * {@link #RESULT_RUNNING} or {@link #RESULT_FAILED}; no answer means that LSPosed did not load it.
     */
    static final String ACTION_RELOAD = BuildConfig.APPLICATION_ID + ".RELOAD_SETTINGS";
    static final int RESULT_RUNNING = 1;
    static final int RESULT_FAILED = 2;

    static boolean isModuleOn(SharedPreferences prefs) {
        return prefs.getBoolean(MODULE_ON, true);
    }

    static boolean isPhoneFocusOn(SharedPreferences prefs) {
        return isModuleOn(prefs) && prefs.getBoolean(KEEP_PHONE_FOCUS, false);
    }

    private Settings() {
    }
}
