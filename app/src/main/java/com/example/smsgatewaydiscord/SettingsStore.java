package com.example.smsgatewaydiscord;

import android.content.Context;
import android.content.SharedPreferences;

final class SettingsStore {
    private static final String PREFS = "sms_gateway_settings";
    private static final String KEY_WEBHOOK_URL = "webhook_url";
    private static final String KEY_INCLUDE_BODY = "include_body";
    private static final String KEY_BACKGROUND_ENABLED = "background_enabled";

    private SettingsStore() {
    }

    static String getWebhookUrl(Context context) {
        return prefs(context).getString(KEY_WEBHOOK_URL, "");
    }

    static void setWebhookUrl(Context context, String value) {
        prefs(context).edit().putString(KEY_WEBHOOK_URL, value.trim()).apply();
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

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
