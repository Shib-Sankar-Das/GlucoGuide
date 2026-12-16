package com.faltenreich.diaguard.feature.alarm;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

import com.faltenreich.diaguard.DiaguardApplication;
import com.faltenreich.diaguard.R;
import com.faltenreich.diaguard.feature.preference.data.PreferenceStore;
import com.faltenreich.diaguard.shared.data.database.dao.EntryDao;
import com.faltenreich.diaguard.shared.data.database.entity.BloodSugar;
import com.faltenreich.diaguard.shared.data.database.entity.Entry;
import com.faltenreich.diaguard.shared.security.DiaryAccess;

import org.joda.time.DateTime;
import org.joda.time.Hours;
import org.joda.time.Interval;
import org.joda.time.Minutes;

/**
 * Created by Faltenreich on 26.06.2016.
 */
public class AlarmUtils {

    private static final String TAG = AlarmUtils.class.getSimpleName();
    private static final int ALARM_ID = 34248273;

    private static Context getContext() {
        return DiaguardApplication.getContext();
    }

    private static AlarmManager getAlarmManager() {
        return (AlarmManager) getContext().getSystemService(Context.ALARM_SERVICE);
    }

    private static PendingIntent getPendingIntent() {
        Intent intent = new Intent(getContext(), AlarmBroadcastReceiver.class);
        int flags = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
            ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            : PendingIntent.FLAG_UPDATE_CURRENT;
        return PendingIntent.getBroadcast(getContext(), ALARM_ID, intent, flags);
    }

    public static void setAlarm(long intervalInMillis) {
        long alarmStartInMillis = System.currentTimeMillis() + intervalInMillis;
        PreferenceStore.getInstance().setAlarmStartInMillis(alarmStartInMillis);
        if (canBeExact(getContext())) {
            getAlarmManager().setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alarmStartInMillis, getPendingIntent());
        } else {
            getAlarmManager().setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alarmStartInMillis, getPendingIntent());
        }
    }

    /** Since Android 12, the user decides whether an app may remind at an exact time. */
    public static boolean canBeExact(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || getAlarmManager().canScheduleExactAlarms();
    }

    public static void openExactAlarmSettings(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                context.startActivity(new Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.fromParts("package", context.getPackageName(), null)
                ));
            } catch (ActivityNotFoundException exception) {
                Log.e(TAG, "No settings for exact alarms", exception);
            }
        }
    }

    public static long getAlarmInMillis() {
        return PreferenceStore.getInstance().getAlarmStartInMillis();
    }

    public static void stopAlarm() {
        PreferenceStore.getInstance().setAlarmStartInMillis(-1);
        getAlarmManager().cancel(getPendingIntent());
    }

    public static boolean isAlarmSet() {
        return new DateTime(PreferenceStore.getInstance().getAlarmStartInMillis()).isAfterNow();
    }

    /** The system drops alarms when the device restarts, or when the app gets updated or stopped. */
    public static void restoreAlarm(Context context) {
        long alarmStartInMillis = getAlarmInMillis();
        long now = System.currentTimeMillis();
        if (alarmStartInMillis > now) {
            setAlarm(alarmStartInMillis - now);
        } else if (alarmStartInMillis > 0) {
            // Missed in the meantime
            executeAlarm(context);
        }
    }

    static void executeAlarm(Context context) {
        if (getAlarmInMillis() <= 0) {
            // Already executed while restoring it
            return;
        }
        PreferenceStore.getInstance().setAlarmStartInMillis(-1);
        NotificationUtils.showNotification(context, R.string.alarm, getMessageForMeasurement());
    }

    private static String getMessageForMeasurement() {
        Context context = DiaguardApplication.getContext();
        // Does not tell anything about the diary to somebody else who has signed in on this device
        Entry lastMeasurement = DiaryAccess.isOwner(context)
            ? EntryDao.getInstance().getLatestWithMeasurement(BloodSugar.class)
            : null;
        String message = context.getString(R.string.alarm_desc_first);
        if (lastMeasurement != null) {
            // Calculate how long the last measurement has been ago
            Interval interval = new Interval(lastMeasurement.getDate(), DateTime.now());
            if (Minutes.minutesIn(interval).getMinutes() < 120) {
                message = String.format(
                        context.getString(R.string.alarm_desc),
                        Integer.toString(Minutes.minutesIn(interval).getMinutes()) + " " +
                                context.getString(R.string.minutes));
            } else {
                message = String.format(
                        context.getString(R.string.alarm_desc),
                        Integer.toString(Hours.hoursIn(interval).getHours()) + " " +
                                context.getString(R.string.hours));
            }
        }
        return message;
    }
}
