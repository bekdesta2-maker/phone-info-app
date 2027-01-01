package com.example.phoneinfo;

import android.content.Context;
import android.content.SharedPreferences;
import android.location.Location;

public class DedupHelper {

    private static final String PREF_NAME = "iq_dedup_prefs";
    private static final long APP_OPEN_COOLDOWN_MS = 60_000;  // 1 minute
    private static final long BANK_COOLDOWN_MS = 30_000;      // 30 seconds
    private static final long ALERT_COOLDOWN_MS = 10_000;     // 10 seconds
    private static final int MAX_SMS_HASHES = 500;
    private static final double LOCATION_THRESHOLD_M = 50.0;  // 50 meters

    private static SharedPreferences getPrefs(Context ctx) {
        return ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    // ─── Generic: only send if value changed ───
    public static boolean isValueChanged(Context ctx, String key, String value) {
        SharedPreferences prefs = getPrefs(ctx);
        String last = prefs.getString(key, "");
        if (last.equals(value)) return false;
        prefs.edit().putString(key, value).apply();
        return true;
    }

    // ─── Screen capture: skip if same content ───
    public static boolean isCaptureChanged(Context ctx, String hash) {
        SharedPreferences prefs = getPrefs(ctx);
        String last = prefs.getString("last_capture_hash", "");
        if (last.equals(hash)) return false;
        prefs.edit().putString("last_capture_hash", hash).apply();
        return true;
    }

    // ─── Clipboard: only send if content changed ───
    public static boolean isClipboardChanged(Context ctx, String text) {
        return isValueChanged(ctx, "last_clipboard", text);
    }

    // ─── SMS: skip duplicates ───
    public static boolean isSmsDuplicate(Context ctx, String address, String body) {
        String hash = String.valueOf((address + body).hashCode());
        SharedPreferences prefs = getPrefs(ctx);
        String existing = prefs.getString("sms_" + hash, "");
        if (!existing.isEmpty()) return true; // duplicate

        // Store this hash (with cleanup if too many)
        SharedPreferences.Editor editor = prefs.edit();
        // Count existing sms hashes
        int count = 0;
        for (String key : prefs.getAll().keySet()) {
            if (key.startsWith("sms_")) count++;
        }
        if (count >= MAX_SMS_HASHES) {
            // Remove oldest half
            int removed = 0;
            for (String key : prefs.getAll().keySet()) {
                if (key.startsWith("sms_") && removed < MAX_SMS_HASHES / 2) {
                    editor.remove(key);
                    removed++;
                }
            }
        }
        editor.putString("sms_" + hash, "1");
        editor.apply();
        return false;
    }

    // ─── App open: cooldown per package ───
    public static boolean shouldSendAppOpenEvent(Context ctx, String packageName) {
        SharedPreferences prefs = getPrefs(ctx);
        long lastTime = prefs.getLong("app_open_" + packageName, 0);
        long now = System.currentTimeMillis();
        if (now - lastTime < APP_OPEN_COOLDOWN_MS) return false;
        prefs.edit().putLong("app_open_" + packageName, now).apply();
        return true;
    }

    // ─── Bank app detection: cooldown ───
    public static boolean shouldSendBankEvent(Context ctx, String packageName) {
        SharedPreferences prefs = getPrefs(ctx);
        long lastTime = prefs.getLong("bank_" + packageName, 0);
        long now = System.currentTimeMillis();
        if (now - lastTime < BANK_COOLDOWN_MS) return false;
        prefs.edit().putLong("bank_" + packageName, now).apply();
        return true;
    }

    // ─── Alert sender: cooldown ───
    public static boolean shouldSendAlert(Context ctx, String message) {
        SharedPreferences prefs = getPrefs(ctx);
        long lastTime = prefs.getLong("alert_" + message.hashCode(), 0);
        long now = System.currentTimeMillis();
        if (now - lastTime < ALERT_COOLDOWN_MS) return false;
        prefs.edit().putLong("alert_" + message.hashCode(), now).apply();
        return true;
    }

    // ─── Location: only send if moved > 50m ───
    public static boolean hasLocationChanged(Context ctx, double lat, double lon) {
        SharedPreferences prefs = getPrefs(ctx);
        float lastLat = prefs.getFloat("last_lat", 0);
        float lastLon = prefs.getFloat("last_lon", 0);

        if (lastLat == 0 && lastLon == 0) {
            // First time — always send
            prefs.edit().putFloat("last_lat", (float) lat).putFloat("last_lon", (float) lon).apply();
            return true;
        }

        float[] results = new float[1];
        Location.distanceBetween(lastLat, lastLon, lat, lon, results);
        if (results[0] < LOCATION_THRESHOLD_M) return false; // too close

        prefs.edit().putFloat("last_lat", (float) lat).putFloat("last_lon", (float) lon).apply();
        return true;
    }

    // ─── Device info: only send if changed ───
    public static boolean isDeviceInfoChanged(Context ctx, String snapshot) {
        return isValueChanged(ctx, "last_device_snapshot", snapshot);
    }

    // ─── Generic cooldown (customizable) ───
    public static boolean shouldSendEvent(Context ctx, String key, long cooldownMs) {
        SharedPreferences prefs = getPrefs(ctx);
        long lastTime = prefs.getLong("event_" + key, 0);
        long now = System.currentTimeMillis();
        if (now - lastTime < cooldownMs) return false;
        prefs.edit().putLong("event_" + key, now).apply();
        return true;
    }

    // ─── Clear all dedup data (for clear_logs command) ───
    public static void clearAll(Context ctx) {
        getPrefs(ctx).edit().clear().apply();
    }
}
