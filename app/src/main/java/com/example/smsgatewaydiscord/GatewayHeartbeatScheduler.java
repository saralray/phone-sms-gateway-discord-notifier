package com.example.smsgatewaydiscord;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.util.Log;

final class GatewayHeartbeatScheduler {
    private static final String TAG = "GatewayHeartbeat";
    private static final int JOB_ID = 42043;

    private GatewayHeartbeatScheduler() {
    }

    static void schedule(Context context) {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        if (scheduler == null) {
            GatewayLog.add(context, "Heartbeat scheduler unavailable");
            return;
        }

        if (!SettingsStore.heartbeatEnabled(context)) {
            scheduler.cancel(JOB_ID);
            return;
        }

        long intervalMillis = SettingsStore.heartbeatIntervalMinutes(context) * 60_000L;
        ComponentName componentName = new ComponentName(context, HeartbeatJobService.class);
        JobInfo jobInfo = new JobInfo.Builder(JOB_ID, componentName)
                .setPeriodic(intervalMillis)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .build();

        // Never let a scheduling refusal escape: this runs from a broadcast receiver, where an
        // uncaught exception takes down the whole boot restart path.
        try {
            int result = scheduler.schedule(jobInfo);
            GatewayLog.add(context, result == JobScheduler.RESULT_SUCCESS
                    ? "Heartbeat scheduled every "
                            + SettingsStore.heartbeatIntervalMinutes(context) + " minutes"
                    : "Heartbeat schedule failed");
        } catch (RuntimeException e) {
            Log.w(TAG, "Unable to schedule heartbeat job", e);
            GatewayLog.add(context, "Heartbeat schedule failed: " + e.getClass().getSimpleName());
        }
    }

    static void cancel(Context context) {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        if (scheduler != null) {
            scheduler.cancel(JOB_ID);
        }
    }
}
