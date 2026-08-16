package com.example.smsgatewaydiscord;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.content.Context;
import android.util.Log;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class HeartbeatJobService extends JobService {
    private static final String TAG = "HeartbeatJobService";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    public boolean onStartJob(JobParameters params) {
        if (!SettingsStore.heartbeatEnabled(this)) {
            GatewayHeartbeatScheduler.cancel(this);
            return false;
        }

        // A heartbeat only runs while the process is alive, so it doubles as a cheap
        // opportunity to restart the gateway after an ordinary background kill.
        if (SettingsStore.backgroundEnabled(this)) {
            try {
                GatewayServiceStarter.start(this);
            } catch (RuntimeException e) {
                Log.w(TAG, "Unable to restart gateway service from heartbeat", e);
            }
        }

        Context appContext = getApplicationContext();
        executor.execute(() -> {
            GatewaySender.sendHeartbeat(appContext);
            jobFinished(params, false);
        });
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return SettingsStore.heartbeatEnabled(this);
    }

    @Override
    public void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
