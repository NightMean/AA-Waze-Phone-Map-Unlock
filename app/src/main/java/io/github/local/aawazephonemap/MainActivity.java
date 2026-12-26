package io.github.local.aawazephonemap;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.URLSpan;
import android.view.View;
import android.widget.Switch;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private static final String WAZE_PKG = "com.waze";
    private static final String SYSTEM_SERVER_PKG = "android";
    private static final String ACTION_CAR_CONNECTION_UPDATED =
            "androidx.car.app.connection.action.CAR_CONNECTION_UPDATED";

    private SharedPreferences prefs;
    private View phoneFocus;
    private TextView notice;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs = openSharedSettings();
        notice = findViewById(R.id.notice);
        phoneFocus = findViewById(R.id.phone_focus);

        TextView version = findViewById(R.id.version);
        version.setText(getString(R.string.version, BuildConfig.VERSION_NAME));
        TextView sourceLink = findViewById(R.id.source_link);
        // LinkMovementMethod accepts taps only on the word, which is too small a target.
        Spanned link = (Spanned) sourceLink.getText();
        URLSpan url = link.getSpans(0, link.length(), URLSpan.class)[0];
        sourceLink.setOnClickListener(url::onClick);

        setUpRow(findViewById(R.id.module), R.string.module_title, R.string.module_summary,
                Settings.MODULE_ON, prefs != null && Settings.isModuleOn(prefs));
        setUpRow(phoneFocus, R.string.phone_focus_title, R.string.phone_focus_summary,
                Settings.KEEP_PHONE_FOCUS,
                prefs != null && prefs.getBoolean(Settings.KEEP_PHONE_FOCUS, false));
        TextView phoneFocusTitle = phoneFocus.findViewById(R.id.title);
        phoneFocusTitle.append(" ");
        phoneFocusTitle.append(BadgeSpan.badge(this, R.string.experimental));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void setUpRow(View row, int title, int summary, String key, boolean checked) {
        TextView titleView = row.findViewById(R.id.title);
        titleView.setText(title);
        Switch toggle = row.findViewById(R.id.toggle);
        toggle.setContentDescription(getString(title));
        // Both rows share one layout, so restored view state would mix up the two switches.
        toggle.setSaveEnabled(false);
        toggle.setChecked(checked);
        toggle.setEnabled(prefs != null);
        toggle.setOnCheckedChangeListener((button, on) -> save(key, on));
        row.setOnClickListener(view -> toggleIfEnabled(toggle));

        TextView summaryView = row.findViewById(R.id.summary);
        summaryView.setText(getText(summary));
        summaryView.setMovementMethod(LinkMovementMethod.getInstance());
        summaryView.setOnClickListener(view -> {
            // A tap on the link selects it, and must not also flip the switch.
            if (summaryView.getSelectionStart() == -1) {
                toggleIfEnabled(toggle);
            }
        });
    }

    private static void toggleIfEnabled(Switch toggle) {
        if (toggle.isEnabled()) {
            toggle.toggle();
        }
    }

    // The hooked processes read the file as soon as they are told, so it must be written by then.
    @SuppressLint("ApplySharedPref")
    private void save(String key, boolean on) {
        prefs.edit().putBoolean(key, on).commit();
        if (Settings.MODULE_ON.equals(key)) {
            // Waze asks Android Auto for the connection again, and gets the new answer.
            sendBroadcast(new Intent(ACTION_CAR_CONNECTION_UPDATED).setPackage(WAZE_PKG));
        }
        refresh();
    }

    private void refresh() {
        if (prefs == null) {
            showNotice(R.string.notice_module_off);
            return;
        }
        phoneFocus.findViewById(R.id.toggle).setEnabled(Settings.isModuleOn(prefs));
        Intent reload = new Intent(Settings.ACTION_RELOAD).setPackage(SYSTEM_SERVER_PKG)
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
        sendOrderedBroadcast(reload, null, new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                boolean missing = getResultCode() != Settings.RESULT_RUNNING;
                showNotice(missing && Settings.isPhoneFocusOn(prefs)
                        ? R.string.notice_needs_system_framework : 0);
            }
        }, null, 0, null, null);
    }

    private void showNotice(int text) {
        if (text != 0) {
            notice.setText(text);
        }
        notice.setVisibility(text != 0 ? View.VISIBLE : View.GONE);
    }

    /**
     * LSPosed redirects world-readable preferences to a place the hooked process can read. Without
     * LSPosed, Android rejects the mode, which means that the module is not enabled.
     */
    @SuppressLint("WorldReadableFiles")
    @SuppressWarnings("deprecation")
    private SharedPreferences openSharedSettings() {
        try {
            return getSharedPreferences(Settings.FILE, Context.MODE_WORLD_READABLE);
        } catch (SecurityException e) {
            return null;
        }
    }
}
