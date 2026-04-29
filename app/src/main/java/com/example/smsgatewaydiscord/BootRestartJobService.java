package com.example.smsgatewaydiscord;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.util.Log;

public final class BootRestartJobService extends JobService {
    private static final String TAG = "BootRestartJobService";

    @Override
    public boolean onStartJob(JobParameters params) {
        if (!SettingsStore.backgroundEnabled(this)) {
            GatewayLog.add(this, "Restart job skipped; background service is disabled");
            jobFinished(params, false);
            return false;
        }

        try {
            GatewayServiceStarter.start(this);
            GatewayLog.add(this, "Restart job requested background service start");
        } catch (RuntimeException e) {
            Log.w(TAG, "Unable to restart gateway service from job", e);
            GatewayLog.add(this, "Restart job failed: " + e.getClass().getSimpleName());
        }

        jobFinished(params, false);
        return false;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return SettingsStore.backgroundEnabled(this);
    }
}
