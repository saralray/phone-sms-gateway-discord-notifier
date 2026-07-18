package com.example.smsgatewaydiscord;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

public final class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "BootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_USER_UNLOCKED.equals(action)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            return;
        }

        if (!SettingsStore.backgroundEnabled(context)) {
            GatewayLog.add(context, "Boot received; background service is disabled");
            return;
        }

        if (!hasNotificationPermission(context)) {
            // A foreground service still runs without POST_NOTIFICATIONS (the notification
            // is just suppressed on Android 13+), so restart anyway instead of skipping.
            GatewayLog.add(context, action + "; notification permission missing, starting anyway");
        }

        GatewayRestartScheduler.schedule(context);
        GatewayRestartScheduler.scheduleWatchdog(context);
        try {
            GatewayServiceStarter.start(context);
            GatewayLog.add(context, action + "; background service restart requested");
        } catch (RuntimeException e) {
            Log.w(TAG, "Unable to restart gateway service after boot", e);
            GatewayLog.add(context, action + "; restart failed: " + e.getClass().getSimpleName());
        }
    }

    private static boolean hasNotificationPermission(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }
}
