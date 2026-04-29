package com.example.smsgatewaydiscord;

import android.content.Context;

final class GatewaySender {
    private GatewaySender() {
    }

    static boolean postSms(Context context, SmsMessageData sms) {
        boolean attempted = false;
        boolean success = false;

        if (!SettingsStore.getWebhookUrl(context).isEmpty()) {
            attempted = true;
            boolean discordSuccess = DiscordWebhookClient.postSms(context, sms);
            GatewayLog.add(context, discordSuccess
                    ? "Discord send ok from " + sms.sender
                    : "Discord send failed from " + sms.sender);
            success = discordSuccess || success;
        }

        if (LineBotClient.hasConfig(context)) {
            attempted = true;
            boolean lineSuccess = LineBotClient.postSms(context, sms);
            GatewayLog.add(context, lineSuccess
                    ? "LINE send ok from " + sms.sender
                    : "LINE send failed from " + sms.sender);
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
