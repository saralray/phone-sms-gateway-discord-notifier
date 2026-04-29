package com.example.smsgatewaydiscord;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.os.Build;

final class GatewayRestartScheduler {
    private static final int JOB_ID = 42042;

    private GatewayRestartScheduler() {
    }

    static void schedule(Context context) {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        if (scheduler == null) {
            GatewayLog.add(context, "Restart job scheduler unavailable");
            return;
        }

        ComponentName componentName = new ComponentName(context, BootRestartJobService.class);
        JobInfo.Builder builder = new JobInfo.Builder(JOB_ID, componentName)
                .setMinimumLatency(30_000L)
                .setOverrideDeadline(120_000L)
                .setPersisted(true);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder.setRequiresBatteryNotLow(false);
            builder.setRequiresStorageNotLow(false);
        }

        int result = scheduler.schedule(builder.build());
        GatewayLog.add(context, result == JobScheduler.RESULT_SUCCESS
                ? "Restart job scheduled"
                : "Restart job schedule failed");
    }

    static void cancel(Context context) {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        if (scheduler != null) {
            scheduler.cancel(JOB_ID);
        }
    }
}
