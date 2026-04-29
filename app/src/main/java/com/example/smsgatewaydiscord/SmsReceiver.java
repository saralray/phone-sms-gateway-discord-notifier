package com.example.smsgatewaydiscord;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.util.Log;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class SmsReceiver extends BroadcastReceiver {
    private static final String TAG = "SmsReceiver";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())) {
            return;
        }

        SmsMessageData sms = extractSms(intent);
        if (sms == null) {
            Log.w(TAG, "SMS broadcast did not contain messages");
            GatewayLog.add(context, "Received SMS broadcast without message content");
            return;
        }

        GatewayLog.add(context, "Received SMS from " + sms.sender);
        if (SettingsStore.backgroundEnabled(context)) {
            handOffToService(context, sms);
            return;
        }

        PendingResult pendingResult = goAsync();
        Context appContext = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            try {
                GatewaySender.postSms(appContext, sms);
            } finally {
                pendingResult.finish();
            }
        });
    }

    private void handOffToService(Context context, SmsMessageData sms) {
        Context appContext = context.getApplicationContext();
        Intent serviceIntent = new Intent(appContext, GatewayForegroundService.class)
                .setAction(GatewayForegroundService.ACTION_SEND_SMS)
                .putExtra(GatewayForegroundService.EXTRA_SMS_SENDER, sms.sender)
                .putExtra(GatewayForegroundService.EXTRA_SMS_BODY, sms.body)
                .putExtra(GatewayForegroundService.EXTRA_SMS_TIMESTAMP, sms.timestampMillis);

        try {
            GatewayServiceStarter.start(appContext, serviceIntent);
            GatewayRestartScheduler.schedule(appContext);
            GatewayLog.add(appContext, "SMS handed off to background service");
        } catch (RuntimeException e) {
            Log.w(TAG, "Unable to hand SMS to foreground service; sending from receiver", e);
            GatewayLog.add(appContext, "Service handoff failed: " + e.getClass().getSimpleName());
            PendingResult pendingResult = goAsync();
            EXECUTOR.execute(() -> {
                try {
                    GatewaySender.postSms(appContext, sms);
                } finally {
                    pendingResult.finish();
                }
            });
        }
    }

    private static SmsMessageData extractSms(Intent intent) {
        SmsMessage[] messages = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (messages == null || messages.length == 0) {
            return null;
        }

        StringBuilder body = new StringBuilder();
        String sender = null;
        long timestamp = System.currentTimeMillis();
        for (SmsMessage message : messages) {
            if (sender == null) {
                sender = message.getDisplayOriginatingAddress();
                timestamp = message.getTimestampMillis();
            }
            body.append(message.getMessageBody());
        }

        return new SmsMessageData(sender, body.toString(), timestamp);
    }
}
