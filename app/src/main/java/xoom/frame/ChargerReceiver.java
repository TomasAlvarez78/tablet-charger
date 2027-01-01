package xoom.frame;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Records the battery when the charger is connected or cut, also with the app closed. It is not StartReceiver, as that
 * one would turn the screen on.
 */
public class ChargerReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // Android updates the battery data before it sends this notice, so it already tells about the change.
        new BatteryLog(context).record();
    }
}
