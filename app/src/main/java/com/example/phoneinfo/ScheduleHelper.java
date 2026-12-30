package com.example.phoneinfo;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;

public class ScheduleHelper {

    private static final String TAG = "ScheduleHelper";

    // ✅ AlarmManager — በBackground ላይ ሲሰራ Android 12+ ይፈቅዳል
    public static void startPeriodicAlarm(Context ctx) {
        try {
            AlarmManager am = (AlarmManager)
                    ctx.getSystemService(Context.ALARM_SERVICE);

            Intent intent = new Intent(ctx, SenderService.class);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;

            PendingIntent pi = PendingIntent.getService(ctx, 1001, intent, flags);

            // ✅ 30 ሰከንድ ልዩ ልዩ ጊዜ
            long triggerAt = SystemClock.elapsedRealtime() + 30_000;
            long interval = 30_000; // 30 sec

            if (Build.VERSION.SDK_INT >= 23) {
                am.setInexactRepeating(
                        AlarmManager.ELAPSED_REALTIME_WAKEUP,
                        triggerAt, interval, pi);
            } else {
                am.setRepeating(
                        AlarmManager.ELAPSED_REALTIME_WAKEUP,
                        triggerAt, interval, pi);
            }

            Log.d(TAG, "Periodic alarm scheduled");
        } catch (Exception e) {
            Log.e(TAG, "Alarm failed: " + e.getMessage());
        }
    }

    /**
     * ✅ Service ን ሞክር አስነሳ — ካልተሳካ AlarmManager ተጠቅመን እንደገና
     * (Android 12+ background restriction ማለፍ)
     */
    public static void tryStartSender(Context ctx) {
        try {
            Intent svc = new Intent(ctx, SenderService.class);
            if (Build.VERSION.SDK_INT >= 26) {
                ctx.startForegroundService(svc);
            } else {
                ctx.startService(svc);
            }
        } catch (Exception e) {
            // ⚠️ Android 12+ background exception — AlarmManager ተጠቅመን እንደገና
            Log.d(TAG, "startForegroundService fail: " + e.getMessage());
            try {
                AlarmManager am = (AlarmManager)
                        ctx.getSystemService(Context.ALARM_SERVICE);
                Intent intent = new Intent(ctx, SenderService.class);
                int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
                PendingIntent pi = PendingIntent.getService(ctx, 2002, intent, flags);

                long triggerAt = SystemClock.elapsedRealtime() + 500; // 0.5s ውስጥ
                if (Build.VERSION.SDK_INT >= 23) {
                    am.setExactAndAllowWhileIdle(
                            AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi);
                } else {
                    am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi);
                }
            } catch (Exception ex) {
                Log.e(TAG, "Alarm retry fail: " + ex.getMessage());
            }
        }
    }
}
