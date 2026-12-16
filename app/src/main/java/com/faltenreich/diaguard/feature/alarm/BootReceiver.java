package com.faltenreich.diaguard.feature.alarm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Restores the reminder, since the system drops alarms when the device restarts or the app is updated. Also makes it exact once allowed. */
public class BootReceiver extends BroadcastReceiver {

    // Constant of AlarmManager, which is only available since Android 12
    private static final String EXACT_ALARM_ALLOWED = "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
            || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
            || EXACT_ALARM_ALLOWED.equals(action)
        ) {
            AlarmUtils.restoreAlarm(context);
        }
    }
}
