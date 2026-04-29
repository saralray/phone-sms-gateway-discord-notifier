package com.example.smsgatewaydiscord;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.format.DateFormat;

final class GatewayLog {
    private static final String PREFS = "sms_gateway_log";
    private static final String KEY_LINES = "lines";
    private static final int MAX_LINES = 80;

    private GatewayLog() {
    }

    static void add(Context context, String message) {
        SharedPreferences prefs = prefs(context);
        String existing = prefs.getString(KEY_LINES, "");
        String entry = DateFormat.format("MM-dd HH:mm:ss", System.currentTimeMillis())
                + "  " + message;
        String combined = existing.isEmpty() ? entry : entry + "\n" + existing;
        prefs.edit().putString(KEY_LINES, limitLines(combined)).apply();
    }

    static String read(Context context) {
        String lines = prefs(context).getString(KEY_LINES, "");
        return lines.isEmpty() ? "No log entries yet." : lines;
    }

    static void clear(Context context) {
        prefs(context).edit().remove(KEY_LINES).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String limitLines(String value) {
        String[] lines = value.split("\n", -1);
        if (lines.length <= MAX_LINES) {
            return value;
        }

        StringBuilder limited = new StringBuilder();
        for (int i = 0; i < MAX_LINES; i++) {
            if (i > 0) {
                limited.append('\n');
            }
            limited.append(lines[i]);
        }
        return limited.toString();
    }
}
