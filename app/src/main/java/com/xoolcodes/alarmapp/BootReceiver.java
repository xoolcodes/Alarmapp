package com.xoolcodes.alarmapp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.app.AlarmManager;

import java.util.Calendar;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }
        SharedPreferences preferences =
                context.getSharedPreferences(AlarmContract.PREFS, Context.MODE_PRIVATE);
        if (!preferences.getBoolean(AlarmContract.KEY_ENABLED, false)) {
            return;
        }

        Calendar next = Calendar.getInstance();
        next.set(Calendar.HOUR_OF_DAY, preferences.getInt(AlarmContract.KEY_HOUR, 7));
        next.set(Calendar.MINUTE, preferences.getInt(AlarmContract.KEY_MINUTE, 0));
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (next.getTimeInMillis() <= System.currentTimeMillis()) {
            next.add(Calendar.DAY_OF_YEAR, 1);
        }
        preferences.edit().putLong(AlarmContract.KEY_AT, next.getTimeInMillis()).apply();
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager != null && AlarmContract.canScheduleExactAlarms(manager)) {
            AlarmContract.schedule(context, next.getTimeInMillis());
        }
    }
}
