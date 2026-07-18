package com.example.smsgatewaydiscord;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.util.Log;

public final class BootRestartJobService extends JobService {
    private static final String TAG = "BootRestartJobService";

    @Override
    public boolean onStartJob(JobParameters params) {
        if (!SettingsStore.backgroundEnabled(this)) {
            GatewayLog.add(this, "Watchdog skipped; background service is disabled");
            GatewayRestartScheduler.cancelWatchdog(this);
            jobFinished(params, false);
            return false;
        }

        // Re-arm the periodic watchdog in case an OEM dropped the persisted job.
        GatewayRestartScheduler.scheduleWatchdog(this);

        if (GatewayForegroundService.RUNNING) {
            GatewayLog.add(this, "Watchdog check; service already running");
            jobFinished(params, false);
            return false;
        }

        try {
            GatewayServiceStarter.start(this);
            GatewayLog.add(this, "Watchdog restarted background service");
        } catch (RuntimeException e) {
            Log.w(TAG, "Unable to restart gateway service from job", e);
            GatewayLog.add(this, "Watchdog restart failed: " + e.getClass().getSimpleName());
        }

        jobFinished(params, false);
        return false;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return SettingsStore.backgroundEnabled(this);
    }
}
