package io.github.local.aawazephonemap;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public final class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView view = new TextView(this);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        view.setText(
                "AA Waze Phone Map v" + BuildConfig.VERSION_NAME + "\n\n"
                        + "Enable this module in LSPosed Manager for Android Auto "
                        + "(com.google.android.projection.gearhead) and reboot.\n\n"
                        + "It hooks ProjectionStateProvider.query() for Waze so Waze "
                        + "keeps its map on the phone while connected to Android Auto."
        );

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(pad, pad, pad, pad);
        content.addView(view);
        addPhoneFocusSetting(content, pad);

        // Android 15+ draws edge-to-edge, so without insets the action bar covers the text.
        // The insets go on a wrapper because fitsSystemWindows replaces the view's own padding.
        ScrollView container = new ScrollView(this);
        container.setFitsSystemWindows(true);
        container.addView(content);
        setContentView(container);
    }

    private void addPhoneFocusSetting(LinearLayout content, int gap) {
        SharedPreferences prefs = openSharedSettings();

        Switch toggle = new Switch(this);
        toggle.setText("Keep phone focus (experimental)");
        toggle.setPadding(0, gap, 0, gap / 3);
        toggle.setEnabled(prefs != null);
        if (prefs != null) {
            toggle.setChecked(prefs.getBoolean(PhoneFocusHook.KEY_KEEP_PHONE_FOCUS, false));
            toggle.setOnCheckedChangeListener((button, checked) -> prefs.edit()
                    .putBoolean(PhoneFocusHook.KEY_KEEP_PHONE_FOCUS, checked).apply());
        }
        content.addView(toggle);

        TextView help = new TextView(this);
        help.setText(prefs != null
                ? "Stops KM Auto's car screen from taking focus from the phone. "
                        + "The keyboard does not work in apps on the car screen while this is on. "
                        + "Needs System Framework in this module's LSPosed scope. "
                        + "Reboot after each change."
                : "Enable this module in LSPosed, then reopen this screen to change this.");
        content.addView(help);
    }

    /**
     * LSPosed redirects world-readable preferences to a place the hooked process can read. Without
     * LSPosed, Android rejects the mode, which means that the module is not enabled.
     */
    @SuppressLint("WorldReadableFiles")
    @SuppressWarnings("deprecation")
    private SharedPreferences openSharedSettings() {
        try {
            return getSharedPreferences(PhoneFocusHook.PREFS, Context.MODE_WORLD_READABLE);
        } catch (SecurityException e) {
            return null;
        }
    }
}
