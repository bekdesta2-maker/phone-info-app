package com.example.phoneinfo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            // ✅ Alarm እንደገና አስቀምጥ
            ScheduleHelper.startPeriodicAlarm(context);
            // ✅ ወዲያው service አስነሳ
            ScheduleHelper.tryStartSender(context);
        } catch (Exception e) { /* ignore */ }
    }
}
