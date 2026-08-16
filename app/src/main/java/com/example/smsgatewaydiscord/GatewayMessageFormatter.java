package com.example.smsgatewaydiscord;

import android.content.Context;
import android.text.format.DateFormat;

final class GatewayMessageFormatter {
    private GatewayMessageFormatter() {
    }

    static String formatSms(Context context, SmsMessageData sms) {
        String when = DateFormat.format("yyyy-MM-dd HH:mm:ss z", sms.timestampMillis).toString();
        StringBuilder content = new StringBuilder();
        content.append("New SMS received\n");
        content.append("From: ").append(sms.sender).append('\n');
        content.append("Time: ").append(when);
        if (SettingsStore.includeMessageBody(context)) {
            content.append("\n\n").append(sms.body);
        }
        return content.toString();
    }

    static String formatHeartbeat(Context context, long timestampMillis) {
        String when = DateFormat.format("yyyy-MM-dd HH:mm:ss z", timestampMillis).toString();
        int minutes = SettingsStore.heartbeatIntervalMinutes(context);
        return "SMS Gateway heartbeat\n"
                + "Time: " + when + "\n"
                + "The gateway is alive. Expect the next heartbeat in about "
                + minutes + " minutes; silence means the gateway was stopped.";
    }

    static String truncate(String value, int limit) {
        if (value.length() <= limit) {
            return value;
        }
        return value.substring(0, limit - 15) + "\n...[truncated]";
    }
}
