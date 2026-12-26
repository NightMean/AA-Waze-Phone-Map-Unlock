package io.github.local.aawazephonemap;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Animatable;
import android.net.Uri;
import android.os.Bundle;
import android.text.method.LinkMovementMethod;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public final class MainActivity extends Activity {
    private static final String WAZE_PKG = "com.waze";
    private static final String SYSTEM_SERVER_PKG = "android";
    private static final String ACTION_CAR_CONNECTION_UPDATED =
            "androidx.car.app.connection.action.CAR_CONNECTION_UPDATED";

    private static final String REPOSITORY_URL =
            "https://github.com/NightMean/AA-Waze-Phone-Map-Unlock";
    private static final String LICENSE_URL = REPOSITORY_URL + "/blob/main/LICENSE";
    private static final String PRIVACY_URL =
            REPOSITORY_URL + "/blob/main/docs/PRIVACY_POLICY.md";
    private static final String ISSUES_URL = REPOSITORY_URL + "/issues";

    private static final View.AccessibilityDelegate ANNOUNCE_AS_BUTTON =
            new View.AccessibilityDelegate() {
                @Override
                public void onInitializeAccessibilityNodeInfo(
                        View view, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(view, info);
                    info.setClassName(Button.class.getName());
                }
            };

    /** The switch next to the text already offers the same action with its name and state. */
    private static final View.AccessibilityDelegate ANNOUNCE_AS_TEXT =
            new View.AccessibilityDelegate() {
                @Override
                public void onInitializeAccessibilityNodeInfo(
                        View view, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(view, info);
                    info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK);
                    info.setClickable(false);
                }
            };

    private SharedPreferences prefs;
    private View phoneFocus;
    private TextView notice;
    private AlertDialog donateDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs = openSharedSettings();
        notice = findViewById(R.id.notice);
        phoneFocus = findViewById(R.id.phone_focus);

        TextView version = findViewById(R.id.version);
        version.setText(getString(R.string.version,
                BuildConfig.VERSION_NAME, BuildConfig.GIT_HASH));
        setUpLinks();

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

    @Override
    protected void onDestroy() {
        if (donateDialog != null) {
            donateDialog.dismiss();
        }
        super.onDestroy();
    }

    private void setUpLinks() {
        for (int id : new int[]{R.id.source, R.id.report, R.id.donate, R.id.license, R.id.privacy}) {
            findViewById(id).setAccessibilityDelegate(ANNOUNCE_AS_BUTTON);
        }
        findViewById(R.id.source).setOnClickListener(view -> openLink(REPOSITORY_URL));
        findViewById(R.id.report).setOnClickListener(view -> openLink(ISSUES_URL));
        findViewById(R.id.license).setOnClickListener(view -> openLink(LICENSE_URL));
        findViewById(R.id.privacy).setOnClickListener(view -> openLink(PRIVACY_URL));

        TextView donate = findViewById(R.id.donate);
        donate.setOnClickListener(view -> showDonateDialog());
        ((Animatable) donate.getCompoundDrawablesRelative()[0]).start();
    }

    private void showDonateDialog() {
        View content = getLayoutInflater().inflate(R.layout.donate_dialog, null);
        donateDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.donate_title)
                .setView(content)
                .setNegativeButton(R.string.close, null)
                .create();
        setUpDonateOption(content.findViewById(R.id.donate_github),
                "https://github.com/sponsors/NightMean");
        setUpDonateOption(content.findViewById(R.id.donate_coffee),
                "https://buymeacoffee.com/nightmean");
        setUpDonateOption(content.findViewById(R.id.donate_kofi),
                "https://ko-fi.com/nightmean");
        donateDialog.show();
    }

    private void setUpDonateOption(View option, String url) {
        option.setAccessibilityDelegate(ANNOUNCE_AS_BUTTON);
        option.setOnClickListener(view -> {
            donateDialog.dismiss();
            openLink(url);
        });
    }

    private void openLink(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.no_browser, Toast.LENGTH_LONG).show();
        }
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
        summaryView.setAccessibilityDelegate(ANNOUNCE_AS_TEXT);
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
        if (!prefs.edit().putBoolean(key, on).commit()) {
            Toast.makeText(this, R.string.not_saved, Toast.LENGTH_LONG).show();
            return;
        }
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
                int result = getResultCode();
                if (!Settings.isPhoneFocusOn(prefs) || result == Settings.RESULT_RUNNING) {
                    showNotice(0);
                } else {
                    showNotice(result == Settings.RESULT_FAILED
                            ? R.string.notice_phone_focus_failed
                            : R.string.notice_needs_system_framework);
                }
            }
        }, null, 0, null, null);
    }

    private void showNotice(int text) {
        if (text != 0) {
            notice.setText(text);
        }
        boolean appears = text != 0 && notice.getVisibility() != View.VISIBLE;
        notice.setVisibility(text != 0 ? View.VISIBLE : View.GONE);
        if (appears) {
            // The switch that causes it can be far below it in landscape or with large text.
            ScrollView screen = findViewById(R.id.screen);
            screen.post(() -> screen.smoothScrollTo(0, 0));
        }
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
