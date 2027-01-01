package com.example.phoneinfo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;

public class SmsReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            Bundle extras = intent.getExtras();
            String body = extras != null ? extras.getString("body") : "";
            String sendingAddr = extras != null ? extras.getString("sending_addr") : "";

            if (body == null || body.trim().isEmpty()) return;

            // ✅ DEDUP: Skip if this exact SMS was already sent
            if (DedupHelper.isSmsDuplicate(context, sendingAddr, body)) return;

            String alert = "NEW SMS from: " + sendingAddr + "\nBody: " + body;
            AlertSender.sendInstant(context, alert);

        } catch (Exception ignored) {}
    }
}
