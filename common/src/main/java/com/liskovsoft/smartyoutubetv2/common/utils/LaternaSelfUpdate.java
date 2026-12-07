package com.liskovsoft.smartyoutubetv2.common.utils;

import android.app.Activity;
import android.app.Application;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;
import java.util.Set;

/**
 * Laterna updates itself in the background where the family's manager is missing (EsteemWorks.Kit, "Updates install
 * on their own"). Every six hours, with a network: when its newest release is newer, it loads the
 * APK, checks its SHA-256 against the release's esteemworks-app.json and its certificate against Laterna's own, and
 * hands it to Android without a question (Android 12 and later). Never while it is in use: only while none of its
 * screens is shown and nothing plays, or while the screen is off. Where Android insists on asking, nothing pops
 * up: the update keeps waiting at the bell. With the manager installed, the manager does it. Settings, Laterna, Update
 * automatically turns it off.
 */
@android.annotation.TargetApi(28)
public final class LaternaSelfUpdate {
    private static final int JOB = 0x1A7E;
    private static final long EVERY = 6 * 60 * 60 * 1000L;
    private static final String REPO = "esteemworks/Laterna";
    private static final String FILE = "laterna-update.apk";
    private static volatile int sStarted;

    private LaternaSelfUpdate() {
    }

    /** Plans the check once and counts Laterna's shown screens. Only in Laterna. */
    public static void plan(Application app) {
        if (!LaternaFamily.isOn(app)) {
            return;
        }
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override
            public void onActivityStarted(@NonNull Activity activity) {
                sStarted++;
            }

            @Override
            public void onActivityStopped(@NonNull Activity activity) {
                sStarted = Math.max(0, sStarted - 1);
            }

            @Override
            public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle state) {
            }

            @Override
            public void onActivityResumed(@NonNull Activity activity) {
            }

            @Override
            public void onActivityPaused(@NonNull Activity activity) {
            }

            @Override
            public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle state) {
            }

            @Override
            public void onActivityDestroyed(@NonNull Activity activity) {
            }
        });
        JobScheduler scheduler = app.getSystemService(JobScheduler.class);
        JobInfo planned = scheduler != null ? scheduler.getPendingJob(JOB) : null;
        // Planned again only when the plan changed (an earlier build checked every four hours on a free network only).
        if (scheduler == null || (planned != null && planned.getIntervalMillis() == EVERY
                && planned.getNetworkType() == JobInfo.NETWORK_TYPE_ANY)) {
            return;
        }
        try {
            scheduler.schedule(new JobInfo.Builder(JOB, new ComponentName(app, Job.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(EVERY)
                    .setPersisted(true)
                    .build());
        } catch (RuntimeException e) {
            // A TV that refuses the plan keeps the bell and the update by hand.
        }
    }

    /** True while Laterna is in use: a screen of it is shown, or sound plays (playing on in the background too), and the screen is on. */
    static boolean inUse(Context context) {
        android.os.PowerManager power = context.getSystemService(android.os.PowerManager.class);
        if (power != null && !power.isInteractive()) {
            return false;
        }
        AudioManager audio = context.getSystemService(AudioManager.class);
        return sStarted > 0 || (audio != null && audio.isMusicActive());
    }

    /** Looks for the newest release and hands it to Android when it may install it now. Off the main thread. */
    @androidx.annotation.RequiresApi(31)
    static void run(Context context) {
        if (!LaternaFamily.isOn(context) || LaternaFamily.managerInstalled(context)
                || inUse(context) || !com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData.instance(context).autoUpdate()) {
            return;
        }
        File target = new File(context.getCacheDir(), FILE);
        try {
            JSONObject json = new JSONObject(new String(LaternaFamily.fetch("https://github.com/" + REPO
                    + "/releases/latest/download/esteemworks-app.json", null), "UTF-8"));
            if (json.optBoolean("prerelease")) {
                return;
            }
            JSONObject android = null;
            JSONArray builds = json.getJSONArray("builds");
            for (int i = 0; i < builds.length(); i++) {
                JSONObject build = builds.getJSONObject(i);
                if ("android".equals(build.optString("os"))) {
                    android = build.getJSONObject("android");
                    break;
                }
            }
            PackageInfo own = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            if (android == null || !context.getPackageName().equals(android.optString("package"))
                    || android.optLong("versionCode") <= own.getLongVersionCode()) {
                return;
            }
            JSONObject file = LaternaFamily.pick(android.getJSONArray("files"));
            String cert = android.getString("certificateSha256").toLowerCase(Locale.ROOT);
            target.delete();
            LaternaFamily.fetch("https://github.com/" + REPO + "/releases/download/v" + json.getString("version") + "/"
                    + file.getString("asset"), target);
            Set<String> signed = LaternaFamily.certs(context, target);
            Set<String> mine = LaternaFamily.certs(context, new File(own.applicationInfo.sourceDir));
            // The release's file, signed with the release's certificate, and that certificate is Laterna's own.
            if (!LaternaFamily.sha256(target).equals(file.getString("sha256").toLowerCase(Locale.ROOT))
                    || !signed.contains(cert) || !mine.contains(cert) || inUse(context)) {
                target.delete();
                return;
            }
            PackageInstaller installer = context.getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            params.setAppPackageName(context.getPackageName());
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
            int id = installer.createSession(params);
            try (PackageInstaller.Session session = installer.openSession(id)) {
                try (InputStream in = new FileInputStream(target); OutputStream out = session.openWrite("app.apk", 0, target.length())) {
                    byte[] buffer = new byte[64 * 1024];
                    int n;
                    while ((n = in.read(buffer)) >= 0) {
                        out.write(buffer, 0, n);
                    }
                    session.fsync(out);
                }
                session.commit(PendingIntent.getBroadcast(context, id, new Intent(context, Quiet.class),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE).getIntentSender());
            }
        } catch (Exception e) {
            target.delete();
        }
    }

    /** The background check, planned by {@link #plan}. */
    public static final class Job extends JobService {
        @Override
        public boolean onStartJob(JobParameters params) {
            new Thread(() -> {
                if (Build.VERSION.SDK_INT >= 31) {
                    run(getApplicationContext());
                }
                jobFinished(params, false);
            }, "LaternaSelfUpdate").start();
            return true;
        }

        @Override
        public boolean onStopJob(JobParameters params) {
            return false;
        }
    }

    /**
     * Plans the check again after a restart of the TV and after an update of Laterna: the broadcast starts the app,
     * whose start plans it ({@link #plan}). Nothing more to do here.
     */
    public static final class Wake extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
        }
    }

    /**
     * Android's answer to a background update. Where it wants to ask, nothing is shown over what someone watches: the
     * update keeps waiting at the bell, and the file goes. After a success Laterna is replaced and this never runs.
     */
    public static final class Quiet extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            new File(context.getCacheDir(), FILE).delete();
        }
    }
}
