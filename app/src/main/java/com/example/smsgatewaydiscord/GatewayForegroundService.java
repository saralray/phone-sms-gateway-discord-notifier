package com.example.smsgatewaydiscord;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class GatewayForegroundService extends Service {
    static final String ACTION_SEND_SMS = "com.example.smsgatewaydiscord.action.SEND_SMS";
    static final String EXTRA_SMS_SENDER = "sms_sender";
    static final String EXTRA_SMS_BODY = "sms_body";
    static final String EXTRA_SMS_TIMESTAMP = "sms_timestamp";

    private static final String CHANNEL_ID = "sms_gateway_background";
    private static final int NOTIFICATION_ID = 42;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        startInForeground();
        GatewayLog.add(this, "Foreground service created");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        SettingsStore.setBackgroundEnabled(this, true);
        if (intent != null && ACTION_SEND_SMS.equals(intent.getAction())) {
            SmsMessageData sms = new SmsMessageData(
                    intent.getStringExtra(EXTRA_SMS_SENDER),
                    intent.getStringExtra(EXTRA_SMS_BODY),
                    intent.getLongExtra(EXTRA_SMS_TIMESTAMP, System.currentTimeMillis())
            );
            executor.execute(() -> GatewaySender.postSms(getApplicationContext(), sms));
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        GatewayLog.add(this, "Foreground service destroyed");
        executor.shutdownNow();
        if (SettingsStore.backgroundEnabled(this)) {
            GatewayRestartScheduler.schedule(this);
        }
        super.onDestroy();
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        GatewayLog.add(this, "App task removed; restart job scheduled");
        if (SettingsStore.backgroundEnabled(this)) {
            GatewayRestartScheduler.schedule(this);
        }
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void startInForeground() {
        PendingIntent contentIntent = PendingIntent.getActivity(
                this,
                0,
                new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
            builder.setPriority(Notification.PRIORITY_LOW);
        }

        Notification notification = builder
            .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle("SMS Gateway")
            .setContentText("Running in background and waiting for SMS")
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .build();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING
            );
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "SMS Gateway Background",
                NotificationManager.IMPORTANCE_LOW
        );
        channel.setDescription("Keeps the SMS Discord Gateway active in the background.");

        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.createNotificationChannel(channel);
        }
    }
}
