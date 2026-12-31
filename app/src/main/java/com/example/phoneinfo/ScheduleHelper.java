package com.example.phoneinfo;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class ScheduleHelper {

    public static void startPeriodicAlarm(Context ctx) {
        try {
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            Intent i = new Intent(ctx, AlarmReceiver.class);
            PendingIntent pi = PendingIntent.getBroadcast(ctx, 7, i,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

            long now = System.currentTimeMillis();
            long every = 15 * 60 * 1000L; // 15 ደቂቃ

            if (Build.VERSION.SDK_INT >= 23)
                am.setInexactRepeating(AlarmManager.RTC_WAKEUP, now + 60_000, every, pi);
            else
                am.setRepeating(AlarmManager.RTC_WAKEUP, now + 60_000, every, pi);
        } catch (Exception ignored) {}
    }

    public static void tryStartSender(Context ctx) {
        try {
            Intent i = new Intent(ctx, SenderService.class);
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i);
            else ctx.startService(i);
        } catch (Exception ignored) {}
    }
}
