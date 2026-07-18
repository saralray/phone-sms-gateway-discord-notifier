package com.example.smsgatewaydiscord;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.os.Build;

final class GatewayRestartScheduler {
    private static final int JOB_ID = 42042;
    private static final int WATCHDOG_JOB_ID = 42043;
    private static final long WATCHDOG_INTERVAL_MILLIS = 15L * 60L * 1000L;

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

    /**
     * Schedules a persistent, periodic watchdog that re-ensures the gateway service is
     * running. This is what recovers the service after a silent process kill (low memory
     * or an OEM battery manager) that never delivers onDestroy/onTaskRemoved. Scheduling
     * the same job id again simply replaces the pending job, so this is safe to call
     * repeatedly.
     */
    static void scheduleWatchdog(Context context) {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        if (scheduler == null) {
            GatewayLog.add(context, "Watchdog scheduler unavailable");
            return;
        }

        ComponentName componentName = new ComponentName(context, BootRestartJobService.class);
        long interval = WATCHDOG_INTERVAL_MILLIS;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            interval = Math.max(interval, JobInfo.getMinPeriodMillis());
        }

        JobInfo.Builder builder = new JobInfo.Builder(WATCHDOG_JOB_ID, componentName)
                .setPeriodic(interval)
                .setPersisted(true);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder.setRequiresBatteryNotLow(false);
            builder.setRequiresStorageNotLow(false);
        }

        int result = scheduler.schedule(builder.build());
        GatewayLog.add(context, result == JobScheduler.RESULT_SUCCESS
                ? "Watchdog scheduled"
                : "Watchdog schedule failed");
    }

    static void cancel(Context context) {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        if (scheduler != null) {
            scheduler.cancel(JOB_ID);
        }
    }

    static void cancelWatchdog(Context context) {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        if (scheduler != null) {
            scheduler.cancel(WATCHDOG_JOB_ID);
        }
    }

    static void cancelAll(Context context) {
        cancel(context);
        cancelWatchdog(context);
    }
}
