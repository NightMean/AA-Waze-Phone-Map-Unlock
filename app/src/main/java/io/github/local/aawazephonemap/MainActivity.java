package io.github.local.aawazephonemap;

import android.app.Activity;
import android.os.Bundle;
import android.widget.ScrollView;
import android.widget.TextView;

public final class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView view = new TextView(this);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        view.setPadding(pad, pad, pad, pad);
        view.setText(
                "AA Waze Phone Map v" + BuildConfig.VERSION_NAME + "\n\n"
                        + "Enable this module in LSPosed Manager for Android Auto "
                        + "(com.google.android.projection.gearhead) and reboot.\n\n"
                        + "It hooks only ProjectionStateProvider.query() for Waze so Waze "
                        + "keeps its map on the phone while connected to Android Auto."
        );

        // Android 15+ draws edge-to-edge, so without insets the action bar covers the text.
        // The insets go on a wrapper because fitsSystemWindows replaces the view's own padding.
        ScrollView container = new ScrollView(this);
        container.setFitsSystemWindows(true);
        container.addView(view);
        setContentView(container);
    }
}
