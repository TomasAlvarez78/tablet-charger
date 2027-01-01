package xoom.frame;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import java.util.Calendar;
import xoom.frame.power.ScreenPower;
import xoom.frame.ui.PhotoScreen;
import xoom.frame.ui.SettingsStore;

/** Runs the carousel while the app is in sight. It shows the name of the app until the first search ends. */
public class MainActivity extends Activity {
    private static final long BAR_DELAY_MS = 2_000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable dimBar = this::dimBar;
    /** Hears the start of every minute, so the screen is let go on time even if no photo changes. */
    private final BroadcastReceiver everyMinute = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateScreenPower();
        }
    };
    private SettingsStore store;
    private PhotoScreen screen;
    private CarouselRunner carousel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);

        store = new SettingsStore(this);
        screen = new PhotoScreen(this);
        // The title is the app label, from the manifest.
        screen.showText(getTitle());
        setContentView(screen);
        carousel = new CarouselRunner(screen, store.load().folder);
    }

    @Override
    protected void onStart() {
        super.onStart();
        updateScreenPower();
        FrameSchedule.scheduleNextStart(this, StartReceiver.class, store.load(), Calendar.getInstance());
        registerReceiver(everyMinute, new IntentFilter(Intent.ACTION_TIME_TICK));
        if (hasWindowFocus()) {
            // It came back without losing the focus, so nothing else repeats the request that onStop cancelled.
            dimBarLater();
        }
        carousel.start();
    }

    @Override
    protected void onStop() {
        unregisterReceiver(everyMinute);
        handler.removeCallbacks(dimBar);
        carousel.stop();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        screen.clear();
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            dimBarLater();
        } else {
            handler.removeCallbacks(dimBar);
        }
    }

    /** Android clears the request shortly after unlocking, when the app already has the focus, so it has to wait. */
    private void dimBarLater() {
        handler.removeCallbacks(dimBar);
        handler.postDelayed(dimBar, BAR_DELAY_MS);
    }

    private void dimBar() {
        // Android 4.0 may not hide it on tablets: LOW_PROFILE dims it in that case.
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LOW_PROFILE);
    }

    /** Only between onStart and onStop: asking for it with the screen off could turn it on later. */
    private void updateScreenPower() {
        // A new Calendar every time, as it keeps the time zone it was created with.
        ScreenPower.keepOn(getWindow(), FrameSchedule.isPhotoTime(store.load(), Calendar.getInstance()));
    }
}
