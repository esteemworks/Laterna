package com.liskovsoft.smartyoutubetv2.common.utils;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import androidx.annotation.Nullable;

import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.AboutSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Laterna in the family (EsteemWorks.Kit, STANDARD.md, section 10, "The family on the TV"): the family's app manager
 * opens Laterna's About page with [ACTION_APP], the About page opens the manager on Laterna's page or, where it is
 * missing, installs it from its newest release. A download is checked twice before it is installed: its SHA-256
 * against the release's esteemworks-app.json, and its signing certificate against the one the release names.
 *
 * With the manager installed, Laterna installs no update itself: it opens the manager, which stays the installer of
 * record and keeps the silent updates of Android 12 and later. Only in Laterna; other builds never get here.
 *
 * The family itself starts at Android 9 (API 28). On anything older (the build stlaternalegacy, Fire OS 6) there is no
 * manager ([supported]): Laterna follows its own manifest and installs its updates itself.
 */
public final class LaternaFamily {
    public static final String ID = "laterna";
    public static final String MANAGER = "io.github.esteemworks.apps";

    /**
     * Where Laterna keeps its backups, on Google Drive and in Documents: under its own name, not SmartTube's. The
     * backup inside (backup.zip, shared_prefs and files) stays as SmartTube writes it.
     */
    public static final String BACKUP_FOLDER = "LaternaBackup";
    private static final String MANAGER_REPO = "esteemworks/app-manager";

    /** How the family's apps and the manager find each other: an app answers it with its About page. */
    public static final String ACTION_APP = "io.github.esteemworks.action.APP";

    /** Sent to the manager with [ACTION_APP]: the catalog id of the app whose page it shall show. */
    public static final String EXTRA_APP = "io.github.esteemworks.extra.APP";

    /** SHA-256 of the manager's signing certificate (CN=EsteemWorks Apps, made 05.12.2026). */
    @Nullable
    private static final String MANAGER_CERT = "e935c07eec4d13b6882dc5a45ece89a79dbd16cdb233fc4d832ee8f079312690";

    private static volatile boolean sLoading;

    private LaternaFamily() {
    }

    public static boolean isOn(@Nullable Context context) {
        return context != null && context.getResources().getBoolean(R.bool.laterna);
    }

    /** Whether the family's manager can serve this TV: its catalog names Laterna's build for Android 9 and up. */
    public static boolean supported() {
        return Build.VERSION.SDK_INT >= 28;
    }

    public static boolean managerInstalled(Context context) {
        if (!supported()) {
            return false;
        }
        try {
            context.getPackageManager().getPackageInfo(MANAGER, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /** Opens the manager on Laterna's page. False when it is not there or does not answer. */
    public static boolean openManager(Context context) {
        try {
            context.startActivity(new Intent(ACTION_APP).setPackage(MANAGER).putExtra(EXTRA_APP, ID)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** The start of the app: the family's intent opens the About page over Laterna's home. */
    public static boolean openAbout(Context context, @Nullable Intent intent) {
        if (intent == null || !ACTION_APP.equals(intent.getAction()) || !isOn(context)) {
            return false;
        }
        ViewManager.instance(context).startDefaultView();
        AboutSettingsPresenter.instance(context).show();
        return true;
    }

    // Updates

    /** The update's action: with the manager it opens the manager, which installs it; otherwise Laterna does. */
    public static void update(Context context, Runnable selfInstall) {
        if (isOn(context) && managerInstalled(context) && openManager(context)) {
            return;
        }
        selfInstall.run();
    }

    @Nullable
    private static volatile String sWaiting;
    @Nullable
    private static Runnable sWaitingShown;

    /**
     * A found update waits at the bell in the bar (a point on it, and the bell offers it first), not as a section of
     * its own at the top of the rail, where SmartTube puts it. False outside Laterna, where SmartTube's way stays.
     */
    public static boolean waitAtBell(Context context, String version) {
        if (!isOn(context)) {
            return false;
        }
        sWaiting = version;
        Runnable shown = sWaitingShown;
        if (shown != null) {
            new android.os.Handler(android.os.Looper.getMainLooper()).post(shown);
        }
        return true;
    }

    /** The version that waits at the bell, or null. */
    @Nullable
    public static String waiting() {
        return sWaiting;
    }

    /** The bell's offer: the update's dialog with its changes and the action that installs it. */
    public static void offerWaiting(Context context) {
        com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AppUpdatePresenter.instance(context).start(true);
    }

    /** What shows the waiting update (the bell's point); run again whenever one is found. */
    public static void onWaiting(@Nullable Runnable shown) {
        sWaitingShown = shown;
    }

    /** The name of the quiet way to tell of an update: in Laterna the bell, not SmartTube's sidebar. */
    public static String noticeLabel(Context context, String own) {
        return isOn(context) ? context.getString(R.string.laterna_update_bell) : own;
    }

    /** The label of the update's action, after [update]. */
    public static String updateLabel(Context context, String own) {
        return isOn(context) && managerInstalled(context) ? context.getString(R.string.laterna_update_open) : own;
    }

    /**
     * What a failed look for updates says. Laterna's releases answer with a page instead of the manifest while the
     * repository is private or GitHub is away: that is said in words, not as the parser's error.
     */
    public static String updateError(Context context, String own) {
        return isOn(context) ? context.getString(R.string.laterna_update_unreachable) : own;
    }

    // Getting the manager

    /** The row's action without the manager: installs it from its newest release, off the main thread. */
    public static void getManager(Context context) {
        if (Build.VERSION.SDK_INT < 28) {
            return;
        }
        Context app = context.getApplicationContext();
        if (!app.getPackageManager().canRequestPackageInstalls()) {
            say(app, app.getString(R.string.laterna_family_allow));
            try {
                app.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + app.getPackageName()))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception e) {
                // Some TVs leave this page out; then it is under Apps, Special app access.
            }
            return;
        }
        if (sLoading) {
            return;
        }
        sLoading = true;
        say(app, app.getString(R.string.laterna_family_loading));
        new Thread(() -> {
            String problem;
            try {
                problem = install(app);
            } catch (Exception e) {
                problem = app.getString(R.string.laterna_family_failed);
            } finally {
                sLoading = false;
            }
            if (problem != null) {
                say(app, problem);
            }
        }, "LaternaFamily").start();
    }

    /** Null when Android took the APK, else what went wrong, in words. */
    @Nullable
    @androidx.annotation.RequiresApi(28)
    private static String install(Context context) throws IOException, JSONException {
        JSONObject json = new JSONObject(new String(fetch("https://github.com/" + MANAGER_REPO
                + "/releases/latest/download/esteemworks-app.json", null), "UTF-8"));
        JSONObject android = null;
        JSONArray builds = json.getJSONArray("builds");
        for (int i = 0; i < builds.length(); i++) {
            JSONObject build = builds.getJSONObject(i);
            if ("android".equals(build.optString("os"))) {
                android = build.getJSONObject("android");
                break;
            }
        }
        if (android == null) {
            return context.getString(R.string.laterna_family_failed);
        }
        JSONObject file = pick(android.getJSONArray("files"));
        String cert = android.getString("certificateSha256").toLowerCase(Locale.ROOT);
        String apk = "https://github.com/" + MANAGER_REPO + "/releases/download/v" + json.getString("version") + "/"
                + file.getString("asset");
        File target = new File(context.getCacheDir(), "esteemworks.apk");
        target.delete();
        fetch(apk, target);
        if (!sha256(target).equals(file.getString("sha256").toLowerCase(Locale.ROOT))) {
            target.delete();
            return context.getString(R.string.laterna_family_mismatch);
        }
        Set<String> signed = certs(context, target);
        String expected = MANAGER_CERT != null ? MANAGER_CERT : cert;
        if (!signed.contains(cert) || !signed.contains(expected)) {
            target.delete();
            return context.getString(R.string.laterna_family_mismatch);
        }
        PackageInstaller installer = context.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(MANAGER);
        int id = installer.createSession(params);
        try (PackageInstaller.Session session = installer.openSession(id)) {
            try (InputStream in = new FileInputStream(target); OutputStream out = session.openWrite("app.apk", 0, target.length())) {
                copy(in, out);
                session.fsync(out);
            }
            Intent result = new Intent(context, InstallResult.class);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            session.commit(PendingIntent.getBroadcast(context, id, result, flags).getIntentSender());
        }
        return null;
    }

    /** The file for this TV's processor, else one for every processor, else the first. */
    static JSONObject pick(JSONArray files) throws JSONException {
        for (String abi : Build.SUPPORTED_ABIS) {
            for (int i = 0; i < files.length(); i++) {
                if (abi.equals(files.getJSONObject(i).optString("abi"))) {
                    return files.getJSONObject(i);
                }
            }
        }
        for (int i = 0; i < files.length(); i++) {
            if ("universal".equals(files.getJSONObject(i).optString("abi", "universal"))) {
                return files.getJSONObject(i);
            }
        }
        return files.getJSONObject(0);
    }

    static byte[] fetch(String address, @Nullable File into) throws IOException {
        URL url = new URL(address);
        // GitHub answers a release download with a redirect to its storage, on another host.
        for (int hop = 0; hop < 5; hop++) {
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(15_000);
            connection.setReadTimeout(30_000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("User-Agent", "Laterna");
            try {
                int code = connection.getResponseCode();
                if (code >= 300 && code < 400) {
                    url = new URL(url, connection.getHeaderField("Location"));
                    continue;
                }
                if (code != 200) {
                    throw new IOException("HTTP " + code);
                }
                try (InputStream in = connection.getInputStream()) {
                    if (into != null) {
                        try (OutputStream out = new FileOutputStream(into)) {
                            copy(in, out);
                        }
                        return new byte[0];
                    }
                    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                    copy(in, bytes);
                    return bytes.toByteArray();
                }
            } finally {
                connection.disconnect();
            }
        }
        throw new IOException("Too many redirects");
    }

    private static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        int n;
        while ((n = in.read(buffer)) >= 0) {
            out.write(buffer, 0, n);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder text = new StringBuilder();
        for (byte b : bytes) {
            text.append(String.format(Locale.ROOT, "%02x", b));
        }
        return text.toString();
    }

    static String sha256(File file) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[64 * 1024];
            int n;
            while ((n = in.read(buffer)) >= 0) {
                digest.update(buffer, 0, n);
            }
            return hex(digest.digest());
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    /** SHA-256 of the certificates an APK file is signed with. */
    @androidx.annotation.RequiresApi(28)
    static Set<String> certs(Context context, File apk) {
        Set<String> result = new HashSet<>();
        PackageInfo info = context.getPackageManager().getPackageArchiveInfo(apk.getPath(), PackageManager.GET_SIGNING_CERTIFICATES);
        SigningInfo signing = info != null ? info.signingInfo : null;
        if (signing == null) {
            return result;
        }
        Signature[] signers = signing.hasMultipleSigners() ? signing.getApkContentsSigners() : signing.getSigningCertificateHistory();
        try {
            for (Signature signer : signers) {
                result.add(hex(MessageDigest.getInstance("SHA-256").digest(signer.toByteArray())));
            }
        } catch (java.security.NoSuchAlgorithmException e) {
            // Every Android has SHA-256.
        }
        return result;
    }

    private static void say(Context context, String text) {
        new Handler(Looper.getMainLooper()).post(() -> MessageHelpers.showLongMessage(context, text));
    }

    /** Android's answer to the installation. When it wants the user to confirm, its screen is shown. */
    public static final class InstallResult extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
            if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
                if (confirm != null) {
                    context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                }
            } else if (status != PackageInstaller.STATUS_SUCCESS) {
                String message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
                MessageHelpers.showLongMessage(context, context.getString(R.string.laterna_family_refused,
                        message != null ? message : "the TV said no"));
            }
        }
    }
}
