package com.example.phoneinfo;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Set;

/**
 * Centralized duplicate-prevention helper.
 * - Tracks last sent values per key (device info, location, IMEI, IP, etc.)
 * - Tracks sent SMS by hash to avoid resending the same SMS
 * - Tracks clipboard content hash
 * - Rate-limits app-open events (min interval between identical opens)
 */
public class DedupHelper {

    private static final String PREF_NAME = "iq_dedup_prefs";
    private static final String SENT_SMS_HASHES = "sent_sms_hashes";
    private static final long APP_OPEN_COOLDOWN_MS = 60_000; // 1 minute

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    // ─── Generic: check if value changed for a given key ───
    public static boolean isValueChanged(Context ctx, String key, String newValue) {
        if (newValue == null || newValue.isEmpty()) return false;
        String last = prefs(ctx).getString(key, "");
        if (newValue.equals(last)) return false;          // same → skip
        prefs(ctx).edit().putString(key, newValue).apply();
        return true;                                       // different → send
    }

    // ─── Location: only send if moved more than ~50 meters ───
    public static boolean hasLocationChanged(Context ctx, double lat, double lon) {
        String last = prefs(ctx).getString("last_location", "");
        if (last.isEmpty()) {
            prefs(ctx).edit().putString("last_location", lat + "," + lon).apply();
            return true;
        }
        try {
            String[] parts = last.split(",");
            double lastLat = Double.parseDouble(parts[0]);
            double lastLon = Double.parseDouble(parts[1]);
            double dist = distanceMeters(lastLat, lastLon, lat, lon);
            if (dist < 50) return false; // within 50m → skip
            prefs(ctx).edit().putString("last_location", lat + "," + lon).apply();
            return true;
        } catch (Exception e) {
            prefs(ctx).edit().putString("last_location", lat + "," + lon).apply();
            return true;
        }
    }

    private static double distanceMeters(double lat1, double lon1, double lat2, double lon2) {
        float[] result = new float[1];
        android.location.Location.distanceBetween(lat1, lon1, lat2, lon2, result);
        return result[0];
    }

    // ─── SMS: check if this SMS was already sent ───
    public static boolean isSmsDuplicate(Context ctx, String address, String body) {
        String hash = Integer.toHexString((address + "|" + body).hashCode());
        Set<String> sentHashes = prefs(ctx).getStringSet(SENT_SMS_HASHES, new HashSet<>());
        if (sentHashes.contains(hash)) return true; // already sent → skip
        Set<String> newHashes = new HashSet<>(sentHashes);
        newHashes.add(hash);
        // Keep max 500 hashes to avoid unlimited growth
        if (newHashes.size() > 500) {
            newHashes.remove(newHashes.iterator().next());
        }
        prefs(ctx).edit().putStringSet(SENT_SMS_HASHES, newHashes).apply();
        return false;
    }

    // ─── Clipboard: check if content changed ───
    public static boolean isClipboardChanged(Context ctx, String content) {
        return isValueChanged(ctx, "last_clipboard", content);
    }

    // ─── App open: rate-limit repeated opens of same package ───
    public static boolean shouldSendAppOpenEvent(Context ctx, String packageName) {
        String key = "app_open_" + packageName;
        long lastSent = prefs(ctx).getLong(key, 0);
        long now = System.currentTimeMillis();
        if (now - lastSent < APP_OPEN_COOLDOWN_MS) return false; // too soon → skip
        prefs(ctx).edit().putLong(key, now).apply();
        return true;
    }

    // ─── Generic event with cooldown (for any repeated event type) ───
    public static boolean shouldSendEvent(Context ctx, String eventType, long cooldownMs) {
        String key = "event_" + eventType;
        long last = prefs(ctx).getLong(key, 0);
        long now = System.currentTimeMillis();
        if (now - last < cooldownMs) return false;
        prefs(ctx).edit().putLong(key, now).apply();
        return true;
    }

    // ─── Screen capture: skip if screenshot looks identical ───
    public static boolean isCaptureChanged(Context ctx, String captureHash) {
        return isValueChanged(ctx, "last_capture_hash", captureHash);
    }

    // ─── Reset all dedup state (used by "clear_logs" command) ───
    public static void clearAll(Context ctx) {
        prefs(ctx).edit().clear().apply();
    }
}
