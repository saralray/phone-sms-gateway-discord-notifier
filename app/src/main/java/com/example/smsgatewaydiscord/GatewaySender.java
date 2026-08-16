package com.example.smsgatewaydiscord;

import android.content.Context;

final class GatewaySender {
    private GatewaySender() {
    }

    static boolean postSms(Context context, SmsMessageData sms) {
        return dispatch(
                context,
                GatewayMessageFormatter.formatSms(context, sms),
                "from " + sms.sender
        );
    }

    static boolean sendHeartbeat(Context context) {
        return dispatch(
                context,
                GatewayMessageFormatter.formatHeartbeat(context, System.currentTimeMillis()),
                "heartbeat"
        );
    }

    private static boolean dispatch(Context context, String text, String label) {
        boolean attempted = false;
        boolean success = false;

        if (!SettingsStore.getWebhookUrl(context).isEmpty()) {
            attempted = true;
            boolean discordSuccess = DiscordWebhookClient.postText(context, text);
            GatewayLog.add(context, discordSuccess
                    ? "Discord send ok " + label
                    : "Discord send failed " + label);
            success = discordSuccess || success;
        }

        if (LineBotClient.hasConfig(context)) {
            attempted = true;
            boolean lineSuccess = LineBotClient.postText(context, text);
            GatewayLog.add(context, lineSuccess
                    ? "LINE send ok " + label
                    : "LINE send failed " + label);
            success = lineSuccess || success;
        }

        if (!attempted) {
            GatewayLog.add(context, "No destination configured");
        }

        return attempted && success;
    }

    static boolean sendTest(Context context) {
        SmsMessageData testMessage = new SmsMessageData(
                "SMS Gateway",
                "Test message from Android SMS Gateway.",
                System.currentTimeMillis()
        );
        return postSms(context, testMessage);
    }
}
