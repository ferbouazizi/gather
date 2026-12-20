package com.gather.app.sync;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

/** Android starts this service when a network is available, even if the app is closed. */
public class SyncJob extends JobService {
    private static final int RETRY = 1, REGULAR = 2;

    private static JobInfo.Builder job(Context c, int id) {
        return new JobInfo.Builder(id, new ComponentName(c, SyncJob.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);
    }

    public static void retryWhenOnline(Context c) {
        c.getSystemService(JobScheduler.class).schedule(job(c, RETRY).setMinimumLatency(30_000).build());
    }

    /** About every 30 minutes: new tasks and announcements arrive as notifications. */
    public static void scheduleRegular(Context c) {
        JobScheduler scheduler = c.getSystemService(JobScheduler.class);
        if (scheduler.getPendingJob(REGULAR) == null) {
            scheduler.schedule(job(c, REGULAR).setPeriodic(30 * 60_000L).build());
        }
    }

    public static void cancel(Context c) {
        c.getSystemService(JobScheduler.class).cancelAll();
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        new Thread(() -> {
            SyncManager.get(this).runNow();
            jobFinished(params, false);
        }).start();
        return true; // still working, in the thread
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true; // Android interrupted us: please start again later
    }
}
