package xoom.frame.power;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;
import android.view.Window;
import android.view.WindowManager;

/** Turns the screen on, now or with an alarm, and controls whether it stays on. */
public class ScreenPower {
    private static final long TURN_ON_MS = 10_000;

    private ScreenPower() {
    }

    /** Keeps the screen on while the window is in sight, or lets the tablet turn it off after its own timeout. */
    public static void keepOn(Window window, boolean on) {
        int flag = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
        window.setFlags(on ? flag : 0, flag);
    }

    /** Turns the screen on and holds it for 10 seconds, until a window keeps it on. */
    // Android 4.0.4 has no other way to turn it on when the window was already in front.
    @SuppressWarnings("deprecation")
    public static void turnOn(Context context) {
        PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        // ON_AFTER_RELEASE: if no window keeps it on, it turns off after the tablet's own timeout.
        int flags = PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP
                | PowerManager.ON_AFTER_RELEASE;
        // Only the timeout releases it, as a second release would fail.
        power.newWakeLock(flags, "xoom:start").acquire(TURN_ON_MS);
    }

    /** Wakes the tablet at that time and calls the receiver. A new alarm for the same receiver replaces the old one. */
    public static void setAlarm(Context context, Class<? extends BroadcastReceiver> receiver, long timeMs) {
        alarmsOf(context).set(AlarmManager.RTC_WAKEUP, timeMs, callTo(context, receiver));
    }

    /** Takes away the alarm of the receiver, if there is one. */
    public static void cancelAlarm(Context context, Class<? extends BroadcastReceiver> receiver) {
        alarmsOf(context).cancel(callTo(context, receiver));
    }

    private static AlarmManager alarmsOf(Context context) {
        return (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
    }

    /** Always equal for the same receiver, which is how Android finds the alarm to replace or cancel. */
    private static PendingIntent callTo(Context context, Class<? extends BroadcastReceiver> receiver) {
        return PendingIntent.getBroadcast(context, 0, new Intent(context, receiver), 0);
    }
}
