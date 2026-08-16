package com.example.smsgatewaydiscord;

import android.content.Context;
import android.content.SharedPreferences;

final class SettingsStore {
    private static final String PREFS = "sms_gateway_settings";
    private static final String KEY_WEBHOOK_URL = "webhook_url";
    private static final String KEY_LINE_CHANNEL_ACCESS_TOKEN = "line_channel_access_token";
    private static final String KEY_LINE_RECIPIENT_ID = "line_recipient_id";
    private static final String KEY_INCLUDE_BODY = "include_body";
    private static final String KEY_BACKGROUND_ENABLED = "background_enabled";
    private static final String KEY_HEARTBEAT_ENABLED = "heartbeat_enabled";
    private static final String KEY_HEARTBEAT_INTERVAL_MINUTES = "heartbeat_interval_minutes";

    /** JobScheduler refuses periodic intervals below 15 minutes. */
    static final int MIN_HEARTBEAT_INTERVAL_MINUTES = 15;
    static final int DEFAULT_HEARTBEAT_INTERVAL_MINUTES = 360;

    private SettingsStore() {
    }

    static String getWebhookUrl(Context context) {
        return prefs(context).getString(KEY_WEBHOOK_URL, "");
    }

    static void setWebhookUrl(Context context, String value) {
        prefs(context).edit().putString(KEY_WEBHOOK_URL, value.trim()).apply();
    }

    static String getLineChannelAccessToken(Context context) {
        return prefs(context).getString(KEY_LINE_CHANNEL_ACCESS_TOKEN, "");
    }

    static void setLineChannelAccessToken(Context context, String value) {
        prefs(context).edit().putString(KEY_LINE_CHANNEL_ACCESS_TOKEN, value.trim()).apply();
    }

    static String getLineRecipientId(Context context) {
        return prefs(context).getString(KEY_LINE_RECIPIENT_ID, "");
    }

    static void setLineRecipientId(Context context, String value) {
        prefs(context).edit().putString(KEY_LINE_RECIPIENT_ID, value.trim()).apply();
    }

    static boolean includeMessageBody(Context context) {
        return prefs(context).getBoolean(KEY_INCLUDE_BODY, true);
    }

    static void setIncludeMessageBody(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_INCLUDE_BODY, value).apply();
    }

    static boolean backgroundEnabled(Context context) {
        return prefs(context).getBoolean(KEY_BACKGROUND_ENABLED, false);
    }

    static void setBackgroundEnabled(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_BACKGROUND_ENABLED, value).apply();
    }

    static boolean heartbeatEnabled(Context context) {
        return prefs(context).getBoolean(KEY_HEARTBEAT_ENABLED, false);
    }

    static void setHeartbeatEnabled(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_HEARTBEAT_ENABLED, value).apply();
    }

    static int heartbeatIntervalMinutes(Context context) {
        int stored = prefs(context)
                .getInt(KEY_HEARTBEAT_INTERVAL_MINUTES, DEFAULT_HEARTBEAT_INTERVAL_MINUTES);
        return Math.max(MIN_HEARTBEAT_INTERVAL_MINUTES, stored);
    }

    static void setHeartbeatIntervalMinutes(Context context, int value) {
        prefs(context).edit()
                .putInt(KEY_HEARTBEAT_INTERVAL_MINUTES,
                        Math.max(MIN_HEARTBEAT_INTERVAL_MINUTES, value))
                .apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
