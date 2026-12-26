package io.github.local.aawazephonemap;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings.Global;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.Switch;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private static final String CHANGED_IN_BOOT = "phone_focus_changed_in_boot";
    private static final String VALUE_AT_BOOT = "phone_focus_value_at_boot";

    private SharedPreferences prefs;
    private TextView notice;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs = openSharedSettings();
        notice = findViewById(R.id.notice);

        TextView version = findViewById(R.id.version);
        version.setText(getString(R.string.version, BuildConfig.VERSION_NAME));

        Switch phoneFocus = findViewById(R.id.phone_focus);
        phoneFocus.setText(phoneFocusLabel());
        phoneFocus.setEnabled(prefs != null);
        phoneFocus.setChecked(isPhoneFocusOn());
        phoneFocus.setOnCheckedChangeListener((button, checked) -> setPhoneFocus(checked));
        showNotice();
    }

    /** One label for both lines, so the whole row is one touch target and one spoken item. */
    private CharSequence phoneFocusLabel() {
        SpannableStringBuilder label =
                new SpannableStringBuilder(getString(R.string.phone_focus_title)).append('\n');
        int start = label.length();
        label.append(getString(R.string.phone_focus_summary));
        label.setSpan(new AbsoluteSizeSpan(
                        getResources().getDimensionPixelSize(R.dimen.switch_summary)),
                start, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        label.setSpan(new ForegroundColorSpan(getColor(R.color.text_secondary)),
                start, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return label;
    }

    private boolean isPhoneFocusOn() {
        return prefs != null && prefs.getBoolean(Settings.KEEP_PHONE_FOCUS, false);
    }

    private void setPhoneFocus(boolean on) {
        boolean before = isPhoneFocusOn();
        if (on == before) {
            return;
        }
        SharedPreferences.Editor editor = prefs.edit().putBoolean(Settings.KEEP_PHONE_FOCUS, on);
        if (prefs.getInt(CHANGED_IN_BOOT, -1) != bootCount()) {
            editor.putInt(CHANGED_IN_BOOT, bootCount()).putBoolean(VALUE_AT_BOOT, before);
        }
        editor.apply();
        showNotice();
    }

    private void showNotice() {
        boolean on = isPhoneFocusOn();
        if (prefs == null) {
            notice.setText(R.string.notice_module_off);
        } else {
            notice.setText(on ? R.string.notice_turned_on : R.string.notice_turned_off);
        }
        boolean needsRestart = prefs != null
                && prefs.getInt(CHANGED_IN_BOOT, -1) == bootCount()
                && prefs.getBoolean(VALUE_AT_BOOT, false) != on;
        notice.setVisibility(prefs == null || needsRestart ? View.VISIBLE : View.GONE);
    }

    /** The system process reads the setting only when it starts. */
    private int bootCount() {
        return Global.getInt(getContentResolver(), Global.BOOT_COUNT, 0);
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
