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
import android.util.Log;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class GatewayForegroundService extends Service {
    static final String ACTION_SEND_SMS = "com.example.smsgatewaydiscord.action.SEND_SMS";
    static final String EXTRA_SMS_SENDER = "sms_sender";
    static final String EXTRA_SMS_BODY = "sms_body";
    static final String EXTRA_SMS_TIMESTAMP = "sms_timestamp";

    /** True while the service is in the foreground; read by the watchdog to detect a silent death. */
    static volatile boolean RUNNING = false;

    private static final String TAG = "GatewayFgService";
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
        GatewayRestartScheduler.scheduleWatchdog(this);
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
        RUNNING = false;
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

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING
                );
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }
            RUNNING = true;
        } catch (RuntimeException e) {
            // Android 12+ can reject a background foreground-service start
            // (ForegroundServiceStartNotAllowedException) or enforce type rules on 14+.
            // Don't crash the process: mark not running, stop, and retry later via the job.
            RUNNING = false;
            Log.w(TAG, "Unable to enter foreground", e);
            GatewayLog.add(this, "Foreground start blocked: " + e.getClass().getSimpleName());
            if (SettingsStore.backgroundEnabled(this)) {
                GatewayRestartScheduler.schedule(this);
            }
            stopSelf();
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
