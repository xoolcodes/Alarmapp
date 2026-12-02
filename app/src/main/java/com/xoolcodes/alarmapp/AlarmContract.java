package com.xoolcodes.alarmapp;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;

final class AlarmContract {
    static final String PREFS = "tap_to_wake";
    static final String KEY_TAG_ID = "tag_id";
    static final String KEY_ENABLED = "alarm_enabled";
    static final String KEY_HOUR = "alarm_hour";
    static final String KEY_MINUTE = "alarm_minute";
    static final String KEY_AT = "alarm_at";
    static final int REQUEST_ALARM = 40;

    private AlarmContract() {}

    static PendingIntent alarmPendingIntent(Context context) {
        Intent intent = new Intent(context, AlarmReceiver.class);
        return PendingIntent.getBroadcast(
                context, REQUEST_ALARM, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static boolean canScheduleExactAlarms(AlarmManager manager) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || manager.canScheduleExactAlarms();
    }

    static void schedule(Context context, long atMillis) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager == null) {
            throw new IllegalStateException("Alarm service is unavailable.");
        }
        manager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, atMillis, alarmPendingIntent(context));
    }

    static void cancel(Context context) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager != null) {
            manager.cancel(alarmPendingIntent(context));
        }
    }

    static String settingsUri(Context context) {
        return Uri.parse("package:" + context.getPackageName()).toString();
    }
}
