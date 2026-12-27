package de.schafwetter;

import android.app.job.*;
import android.content.*;

public class RefreshJob extends JobService {
    static void schedule(Context c) {
        JobScheduler s = c.getSystemService(JobScheduler.class);
        // every 30 minutes, every 60 with battery saver set to "always"
        if (s.getPendingJob(1) == null) s.schedule(new JobInfo.Builder(1, new ComponentName(c, RefreshJob.class)).setPeriodic((Store.eco(c) == 2 ? 60 : 30) * 60_000L).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).build());
    }
    static void reschedule(Context c) { c.getSystemService(JobScheduler.class).cancel(1); schedule(c); }
    static void now(Context c) {
        c.getSystemService(JobScheduler.class).schedule(new JobInfo.Builder(2, new ComponentName(c, RefreshJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setOverrideDeadline(3000).build());
    }
    @Override public boolean onStartJob(JobParameters p) {
        new Thread(() -> { try { Loc.background(this); } catch (RuntimeException e) { /* keep the old place */ } boolean ok = Store.refresh(this); SheepWidget.updateAll(this, false); Updater.auto(this); jobFinished(p, !ok && p.getJobId() == 2); }).start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters p) { return true; }
}
