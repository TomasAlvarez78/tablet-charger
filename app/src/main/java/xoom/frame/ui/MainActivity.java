package xoom.frame.ui;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.TextView;

/** The start screen: the name of the app, centered on black. */
public class MainActivity extends Activity {
    private static final int TEXT_SIZE_SP = 48;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView name = new TextView(this);
        // The title is the app label, from the manifest.
        name.setText(getTitle());
        name.setTextSize(TEXT_SIZE_SP);
        name.setGravity(Gravity.CENTER);
        setContentView(name);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            // Android may bring the bar back while the app is away, so ask again every time.
            // Android 4.0 may not hide it on tablets: LOW_PROFILE dims it in that case.
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LOW_PROFILE);
        }
    }
}
