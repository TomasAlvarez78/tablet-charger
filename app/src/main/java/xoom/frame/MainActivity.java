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
import android.view.ViewGroup;
import android.view.WindowManager;
import java.util.Calendar;
import xoom.frame.core.FrameSettings;
import xoom.frame.core.PhotoHours;
import xoom.frame.power.ScreenPower;
import xoom.frame.ui.PhotoScreen;
import xoom.frame.ui.SettingsScreen;
import xoom.frame.ui.SettingsStore;

/**
 * Shows the photos while the app is in sight, or the settings over them. It shows the name of the app until the first search
 * ends.
 */
public class MainActivity extends Activity {
    private static final long BAR_DELAY_MS = 2_000;
    private static final long UNUSED_TIME_MS = 60_000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable updateBar = this::updateBar;
    private final Runnable closeSettings = this::closeSettings;
    /** Hears the start of every minute, to record the battery and let the screen go on time even if no photo changes. */
    private final BroadcastReceiver everyMinute = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateScreenPower();
            battery.minuteStarted();
        }
    };
    private SettingsStore store;
    private BatteryLog battery;
    private PhotoScreen screen;
    /** Runs only while the app is in sight and the settings are closed. */
    private CarouselRunner carousel;
    /** Null while they are closed. */
    private SettingsScreen settings;
    /** The one for the settings that are open. */
    private FolderSearch folderSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);

        store = new SettingsStore(this);
        battery = new BatteryLog(this);
        screen = new PhotoScreen(this, this::openSettings);
        // The title is the app label, from the manifest.
        screen.showText(getTitle());
        setContentView(screen);
        carousel = new CarouselRunner(screen, store.load().folder);
    }

    @Override
    protected void onStart() {
        super.onStart();
        followSchedule();
        battery.appShown();
        registerReceiver(everyMinute, new IntentFilter(Intent.ACTION_TIME_TICK));
        if (hasWindowFocus()) {
            // It came back without losing the focus, so nothing else repeats the request that onStop cancelled.
            updateBarLater();
        }
        if (store.load().enabled) {
            carousel.start();
        } else {
            openSettings();
        }
    }

    @Override
    protected void onStop() {
        unregisterReceiver(everyMinute);
        battery.appHidden();
        handler.removeCallbacks(updateBar);
        carousel.stop();
        removeSettings();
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
            updateBarLater();
        } else {
            handler.removeCallbacks(updateBar);
        }
    }

    /** Android clears the request shortly after unlocking, when the app already has the focus, so it has to wait. */
    private void updateBarLater() {
        handler.removeCallbacks(updateBar);
        handler.postDelayed(updateBar, BAR_DELAY_MS);
    }

    /** Dims the bar over the photos. With the settings open it is lit, so that the back button can be seen. */
    private void updateBar() {
        // Not HIDE_NAVIGATION: tablets don't hide the bar, and Android would keep the first touch for itself.
        int visibility = settings == null ? View.SYSTEM_UI_FLAG_LOW_PROFILE : View.SYSTEM_UI_FLAG_VISIBLE;
        getWindow().getDecorView().setSystemUiVisibility(visibility);
    }

    /** Called by Android on every touch or key. */
    @Override
    public void onUserInteraction() {
        super.onUserInteraction();
        closeSettingsLater();
    }

    /** Goes from the settings to the photos, or out of the app if there are none to go to. */
    @Override
    public void onBackPressed() {
        if (settings != null && store.load().enabled) {
            closeSettings();
        } else {
            super.onBackPressed();
        }
    }

    private void openSettings() {
        // Two quick touches on the gear may arrive before the settings cover it.
        if (settings != null) {
            return;
        }
        carousel.stop();
        FrameSettings saved = store.load();
        settings = new SettingsScreen(this, saved, battery.records(), this::applyChosen);
        addContentView(settings, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        folderSearch = new FolderSearch(settings, saved.folder);
        folderSearch.execute();
        updateBar();
        closeSettingsLater();
    }

    /** Goes back to the photos. */
    private void closeSettings() {
        removeSettings();
        updateBarLater();
        carousel.start();
    }

    private void removeSettings() {
        handler.removeCallbacks(closeSettings);
        if (settings != null) {
            // The photos wait for it to end.
            folderSearch.abandon();
            folderSearch = null;
            ((ViewGroup) settings.getParent()).removeView(settings);
            settings = null;
        }
    }

    /** Starts the minute without use again. While the frame is disabled there are no photos to go back to. */
    private void closeSettingsLater() {
        handler.removeCallbacks(closeSettings);
        if (settings != null && store.load().enabled) {
            handler.postDelayed(closeSettings, UNUSED_TIME_MS);
        }
    }

    /** Saves and applies what is on the settings screen, except the hours if they aren't valid. */
    private void applyChosen() {
        // A touch that was under way may end after the settings were closed.
        if (settings == null) {
            return;
        }
        int start = settings.chosenStart();
        int end = settings.chosenEnd();
        FrameSettings before = store.load();
        FrameSettings chosen = before
                .withEnabled(settings.chosenEnabled())
                .withHours(start, end)
                .withFolder(settings.chosenFolder());
        store.save(chosen);
        if (chosen.enabled && !before.enabled) {
            battery.record();
        }
        if (!chosen.folder.equals(before.folder)) {
            // Right now, so that no photo of the other folder is seen again, however the settings are closed.
            screen.clear();
            // The other one is stopped, as the settings are open. This one starts when they are closed.
            carousel = new CarouselRunner(screen, chosen.folder);
        }
        settings.showWarning(
                PhotoHours.areValid(start, end) ? null : FrameSchedule.hoursOf(chosen).stillApplyText());
        followSchedule();
        // Again, as the switch decides whether they close.
        closeSettingsLater();
    }

    private void followSchedule() {
        updateScreenPower();
        FrameSchedule.scheduleNextStart(this, StartReceiver.class, store.load(), Calendar.getInstance());
    }

    /** Only between onStart and onStop: asking for it with the screen off could turn it on later. */
    private void updateScreenPower() {
        // A new Calendar every time, as it keeps the time zone it was created with.
        ScreenPower.keepOn(getWindow(), FrameSchedule.isPhotoTime(store.load(), Calendar.getInstance()));
    }
}
