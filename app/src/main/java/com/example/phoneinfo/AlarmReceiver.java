package com.example.phoneinfo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        ScheduleHelper.tryStartSender(ctx);
        new Thread(() -> Net.postFile("alarm", "alarm.txt",
                "Alarm fired at " + Net.now())).start();
    }
}
