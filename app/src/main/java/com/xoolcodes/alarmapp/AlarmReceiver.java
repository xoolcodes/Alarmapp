package com.xoolcodes.alarmapp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        SharedPreferences preferences =
                context.getSharedPreferences(AlarmContract.PREFS, Context.MODE_PRIVATE);
        preferences.edit().putBoolean(AlarmContract.KEY_ENABLED, false).apply();

        Intent serviceIntent = new Intent(context, AlarmService.class);
        context.startForegroundService(serviceIntent);
    }
}
