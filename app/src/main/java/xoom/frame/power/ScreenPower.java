package xoom.frame.power;

import android.view.Window;
import android.view.WindowManager;

/** Controls whether the screen stays on. */
public class ScreenPower {
    private ScreenPower() {
    }

    /** Keeps the screen on while the window is in sight, or lets the tablet turn it off after its own timeout. */
    public static void keepOn(Window window, boolean on) {
        int flag = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
        window.setFlags(on ? flag : 0, flag);
    }
}
