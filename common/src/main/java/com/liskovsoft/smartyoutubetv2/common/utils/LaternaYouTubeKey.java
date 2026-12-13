package com.liskovsoft.smartyoutubetv2.common.utils;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.accessibility.AccessibilityManager;
import android.view.InputDevice;
import android.view.KeyEvent;
import androidx.annotation.Nullable;
import com.liskovsoft.smartyoutubetv2.common.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * The YouTube button of the remote opens Laterna (Leon, 13.12.2026). Where YouTube is switched off, or the TV's own home
 * screen that owned the button is, the button does nothing: Android hands it to the component its configuration names
 * (a "global key"), and that cannot be changed without root.
 * <p>
 * An accessibility service with a key filter sees keys before that happens (AOSP 14: InputDispatcher::notifyKey passes
 * every key to the input filter after interceptKeyBeforeQueueing, which only marks a global key; the global key is sent
 * on in interceptKeyBeforeDispatching, which a key taken by the filter never reaches). So Laterna brings a small one of
 * its own, {@link LaternaKeyService}: off until the user switches it on, in a process of its own, and it takes one key,
 * the learned one, from one remote. Every other key it gives back at once.
 * <p>
 * The button is told by the remote, not the TV: the key code plus the remote's vendor and product. A few remotes are
 * known ({@link #KNOWN}); any other is learned once ("press the YouTube button now").
 * <p>
 * A key filter makes every key of the TV take a detour through the system and the service, and on a slower TV that
 * detour was felt (Andito, a Grundig, 17.11.2026). So the delay is measured here ({@link #measure}), and the service
 * switches its filter off by itself when keys reach it late ({@link LaternaKeyService}).
 * <p>
 * Two files of settings, one writer each: this class writes {@link #PREFS} in the app, the service writes
 * {@link #SERVICE_PREFS} in its process. Both are read with MODE_MULTI_PROCESS, which reads the file again when it
 * changed. Only in Laterna (API 28 and up); the service is declared in Laterna's manifest only.
 */
@SuppressLint("NewApi")
public final class LaternaYouTubeKey {
    private static final String TAG = "LaternaKeys";

    /** The service's class; its component is this app's package and this class. */
    public static final String SERVICE = "com.liskovsoft.smartyoutubetv2.common.utils.LaternaKeyService";

    static final String PREFS = "laterna_youtube_key";
    static final String SERVICE_PREFS = "laterna_youtube_key_service";

    static final String ON = "on";
    /** Counted up each time the user switches the button on: the service's switching off holds for one such time. */
    static final String GENERATION = "generation";
    static final String CODE = "code";
    static final String VENDOR = "vendor";
    static final String PRODUCT = "product";
    static final String NAME = "name";
    static final String KNOWN_REMOTE = "known";
    static final String MEASURED = "measured";
    static final String TRIPPED = "tripped";
    static final String TRIPPED_AT = "tripped_at";
    static final String TRIPPED_WHY = "tripped_why";

    /** App to service: read the settings again. */
    static final String ACTION_CHANGED = "io.github.esteemworks.laterna.KEY_CHANGED";
    /** App to service: take the next key that is no arrow, OK, back, home or volume as the YouTube button. */
    static final String ACTION_LEARN = "io.github.esteemworks.laterna.KEY_LEARN";
    /** Service to app: the key it took, with [EXTRA_CODE], [EXTRA_VENDOR], [EXTRA_PRODUCT] and [EXTRA_NAME]. */
    static final String ACTION_LEARNED = "io.github.esteemworks.laterna.KEY_LEARNED";
    /** App to service: [EXTRA_FILTER] true or false filters keys or not for a measurement; without it, as set. */
    static final String ACTION_FILTER = "io.github.esteemworks.laterna.KEY_FILTER";
    /** Service to app, after [ACTION_FILTER]: how late keys reached the service, [EXTRA_REPORT]. */
    static final String ACTION_REPORT = "io.github.esteemworks.laterna.KEY_REPORT";

    static final String EXTRA_CODE = "code";
    static final String EXTRA_VENDOR = "vendor";
    static final String EXTRA_PRODUCT = "product";
    static final String EXTRA_NAME = "name";
    static final String EXTRA_FILTER = "filter";
    static final String EXTRA_REPORT = "report";

    /** A remote whose YouTube button is known: its vendor and product as the TV sees them, and the key code. */
    static final class Remote {
        final int vendor;
        final int product;
        final int code;
        final String name;

        Remote(int vendor, int product, int code, String name) {
            this.vendor = vendor;
            this.product = product;
            this.code = code;
            this.name = name;
        }
    }

    /**
     * Remotes whose YouTube button is known. RemoteG10 of the Dynalink Google TV stick (DL-Google TV36): HID 0x000c0077,
     * KEYCODE_BUTTON_3 in Vendor_0957_Product_0005.kl (read on the stick, 13.12.2026).
     */
    static final Remote[] KNOWN = {
            new Remote(0x0957, 0x0005, KeyEvent.KEYCODE_BUTTON_3, "RemoteG10"),
    };

    /** Keys learning skips: with them the user moves and leaves, and none of them is a YouTube button. */
    static final int[] NOT_LEARNED = {
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_BACK,
            KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_MUTE, KeyEvent.KEYCODE_POWER, KeyEvent.KEYCODE_TV_POWER, KeyEvent.KEYCODE_SLEEP,
            KeyEvent.KEYCODE_WAKEUP,
    };

    private LaternaYouTubeKey() {
    }

    @SuppressWarnings("deprecation")
    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_MULTI_PROCESS);
    }

    @SuppressWarnings("deprecation")
    static SharedPreferences servicePrefs(Context context) {
        return context.getSharedPreferences(SERVICE_PREFS, Context.MODE_MULTI_PROCESS);
    }

    /** Switched on by the user. The service may still have switched its filter off since: see {@link #tripped}. */
    public static boolean isOn(Context context) {
        return prefs(context).getBoolean(ON, false);
    }

    /** True when the service switched the button off by itself since the user last switched it on. */
    public static boolean tripped(Context context) {
        int generation = prefs(context).getInt(GENERATION, 0);
        return isOn(context) && servicePrefs(context).getInt(TRIPPED, -1) == generation;
    }

    /** Why and when the service switched the button off, for the settings; null when it did not. */
    @Nullable
    public static String trippedWords(Context context) {
        if (!tripped(context)) {
            return null;
        }
        SharedPreferences service = servicePrefs(context);
        String at = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT)
                .format(new java.util.Date(service.getLong(TRIPPED_AT, 0L)));
        return context.getString(R.string.laterna_key_tripped, at, service.getString(TRIPPED_WHY, ""));
    }

    /**
     * Switches the button on or off. On, the key of a known remote that is connected is taken when none is learned yet,
     * and a switching off by the service is forgotten.
     */
    public static void setOn(Context context, boolean on) {
        SharedPreferences prefs = prefs(context);
        SharedPreferences.Editor edit = prefs.edit().putBoolean(ON, on);
        if (on) {
            edit.putInt(GENERATION, prefs.getInt(GENERATION, 0) + 1);
            if (prefs.getInt(CODE, 0) == 0) {
                Remote remote = connectedKnownRemote();
                if (remote != null) {
                    edit.putInt(CODE, remote.code).putInt(VENDOR, remote.vendor).putInt(PRODUCT, remote.product)
                            .putString(NAME, remote.name).putBoolean(KNOWN_REMOTE, true);
                    Log.i(TAG, "known remote connected: " + remote.name);
                }
            }
        }
        edit.commit();
        tellService(context);
    }

    /** A known remote among the connected input devices, or null. */
    @Nullable
    private static Remote connectedKnownRemote() {
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice device = InputDevice.getDevice(id);
            if (device == null) {
                continue;
            }
            for (Remote remote : KNOWN) {
                if (device.getVendorId() == remote.vendor && device.getProductId() == remote.product) {
                    return remote;
                }
            }
        }
        return null;
    }

    /** The button as the settings name it: "BUTTON_3, known remote RemoteG10", "BUTTON_3 on <remote>", or null. */
    @Nullable
    public static String buttonWords(Context context) {
        SharedPreferences prefs = prefs(context);
        int code = prefs.getInt(CODE, 0);
        if (code == 0) {
            return null;
        }
        String key = keyName(code);
        String remote = prefs.getString(NAME, "");
        return context.getString(prefs.getBoolean(KNOWN_REMOTE, false) ? R.string.laterna_key_button_known
                : R.string.laterna_key_button_learned, key, remote);
    }

    static String keyName(int code) {
        return KeyEvent.keyCodeToString(code).replace("KEYCODE_", "");
    }

    private static void tellService(Context context) {
        context.sendBroadcast(new Intent(ACTION_CHANGED).setPackage(context.getPackageName()));
    }

    // ---- The service in the TV's accessibility settings ----

    private static ComponentName component(Context context) {
        return new ComponentName(context.getPackageName(), SERVICE);
    }

    /** True when the service is switched on in the TV's accessibility settings. */
    public static boolean serviceOn(Context context) {
        if (Settings.Secure.getInt(context.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 0) != 1) {
            return false;
        }
        return enabledServices(context).contains(component(context));
    }

    /**
     * True when the system has the service bound, i.e. it runs and sees keys. The accessibility manager lists only
     * bound services here, whatever the settings say.
     */
    public static boolean serviceRunning(Context context) {
        AccessibilityManager manager = (AccessibilityManager) context.getSystemService(Context.ACCESSIBILITY_SERVICE);
        if (manager == null) {
            return false;
        }
        String mine = component(context).flattenToString();
        for (AccessibilityServiceInfo info : manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            if (info != null && mine.equals(info.getId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Switched on in the settings, yet not running: the TV keeps it from starting. Some makers stop apps from starting
     * their own services (TCL's app boot guard, Xiaomi's autostart, and others); which one does not matter here.
     */
    public static boolean serviceBlocked(Context context) {
        return serviceOn(context) && !serviceRunning(context);
    }

    private static final long WAKE_MS = 1_000;
    private static final long HEAL_CHECK_MS = 4_500;

    /**
     * Brings the service up where the TV did not start it, with WRITE_SECURE_SETTINGS: off and on again in the settings
     * while Laterna runs, so the system binds it now. Called when Laterna starts and when its page opens; does nothing
     * while the YouTube button is off or the service runs.
     */
    public static void heal(Context context) {
        Context app = context.getApplicationContext();
        if (!isOn(app) || tripped(app) || !maySwitchService(app) || serviceRunning(app)) {
            return;
        }
        Log.i(TAG, serviceOn(app) ? "service on but not running: switching it off and on" : "service off: switching it on");
        heal(app, 1);
    }

    private static final int HEAL_TRIES = 3;

    private static void heal(Context app, int attempt) {
        Handler main = new Handler(Looper.getMainLooper());
        // The service's process first, started by Laterna itself: a binding that has to start it counts as an autostart.
        try {
            app.startService(new Intent(app, LaternaKeyWake.class));
        } catch (Exception e) { // not allowed from the background on this Android; the binding may still go through
            Log.w(TAG, "could not wake the service's process", e);
        }
        // Always off and on again: the system binds on the change, and a service it once failed to start stays unbound
        // until the setting changes.
        main.postDelayed(() -> switchService(app, false), WAKE_MS);
        main.postDelayed(() -> switchService(app, true), WAKE_MS + 600);
        main.postDelayed(() -> {
            boolean runs = serviceRunning(app);
            Log.i(TAG, "healing, try " + attempt + ": the service " + (runs ? "runs" : "still does not run"));
            if (!runs && attempt < HEAL_TRIES && isOn(app)) {
                heal(app, attempt + 1);
            }
        }, HEAL_CHECK_MS);
    }

    private static List<ComponentName> enabledServices(Context context) {
        List<ComponentName> services = new ArrayList<>();
        String list = Settings.Secure.getString(context.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (list == null) {
            return services;
        }
        for (String one : list.split(":")) {
            ComponentName name = ComponentName.unflattenFromString(one);
            if (name != null) {
                services.add(name);
            }
        }
        return services;
    }

    /**
     * True when Laterna may switch its service itself: WRITE_SECURE_SETTINGS, given once over adb
     * (pm grant io.github.esteemworks.laterna android.permission.WRITE_SECURE_SETTINGS).
     */
    public static boolean maySwitchService(Context context) {
        return context.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == PackageManager.PERMISSION_GRANTED;
    }

    /** Switches the service on or off in the TV's settings; the services of other apps stay as they are. */
    public static boolean switchService(Context context, boolean on) {
        if (!maySwitchService(context)) {
            return false;
        }
        List<ComponentName> services = enabledServices(context);
        services.remove(component(context));
        if (on) {
            services.add(component(context));
        }
        StringBuilder list = new StringBuilder();
        for (ComponentName name : services) {
            if (list.length() > 0) {
                list.append(':');
            }
            list.append(name.flattenToString());
        }
        try {
            Settings.Secure.putString(context.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, list.toString());
            if (on) {
                Settings.Secure.putInt(context.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 1);
            }
            Log.i(TAG, "accessibility service switched " + (on ? "on" : "off") + " by Laterna");
            return true;
        } catch (SecurityException e) {
            Log.w(TAG, "could not switch the accessibility service", e);
            return false;
        }
    }

    /** Opens the TV's accessibility settings, where the user switches the service on. */
    public static boolean openServiceSettings(Context context) {
        try {
            context.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (Exception e) {
            Log.w(TAG, "no accessibility settings on this TV", e);
            return false;
        }
    }

    // ---- Learning ----

    /** What learning tells. Called on the main thread. */
    public interface Learned {
        /** @param words what was learned, as the settings show it; null when no key came in time */
        void onLearned(@Nullable String words);
    }

    private static final long LEARN_MS = 15_000;

    /**
     * The service takes the next key that is no arrow, OK, back, home or volume as the YouTube button. It has to do it:
     * a global key never reaches Laterna's windows. The service must be on.
     */
    public static void learn(Context context, Learned learned) {
        Context app = context.getApplicationContext();
        Handler main = new Handler(Looper.getMainLooper());
        BroadcastReceiver[] receiver = new BroadcastReceiver[1];
        Runnable timeout = () -> {
            unregister(app, receiver[0]);
            learned.onLearned(null);
        };
        receiver[0] = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent intent) {
                main.removeCallbacks(timeout);
                unregister(app, this);
                int code = intent.getIntExtra(EXTRA_CODE, 0);
                String name = intent.getStringExtra(EXTRA_NAME);
                prefs(app).edit().putInt(CODE, code).putInt(VENDOR, intent.getIntExtra(EXTRA_VENDOR, 0))
                        .putInt(PRODUCT, intent.getIntExtra(EXTRA_PRODUCT, 0)).putString(NAME, name != null ? name : "")
                        .putBoolean(KNOWN_REMOTE, false).commit();
                tellService(app);
                learned.onLearned(buttonWords(app));
            }
        };
        register(app, receiver[0], ACTION_LEARNED);
        main.postDelayed(timeout, LEARN_MS);
        app.sendBroadcast(new Intent(ACTION_LEARN).setPackage(app.getPackageName()));
    }

    static void register(Context context, BroadcastReceiver receiver, String action) {
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, new IntentFilter(action), Context.RECEIVER_NOT_EXPORTED);
        } else {
            context.registerReceiver(receiver, new IntentFilter(action));
        }
    }

    static void unregister(Context context, @Nullable BroadcastReceiver receiver) {
        try {
            if (receiver != null) {
                context.unregisterReceiver(receiver);
            }
        } catch (IllegalArgumentException e) {
            // Already gone.
        }
    }

    // ---- Measuring the delay of keys ----

    /** What a measurement tells, on the main thread: a step to show, or the result. */
    public interface Measured {
        void onStep(String words);

        void onDone(String words);
    }

    /** Key events per half of a measurement: 20 presses, down and up. */
    private static final int EVENTS = 40;
    /** Events left out at the start of each half, while the system switches the filter. */
    private static final int SETTLE = 4;
    private static final long GIVE_UP_MS = 60_000;

    /** Thresholds for "too slow on this TV". Starting points, to be set against the Grundig and the TCL. */
    static final long MORE_AT_95_MS = 50;
    static final long MOST_MS = 250;

    @Nullable
    private static Measure sMeasure;

    private static final class Measure {
        final Context app;
        final Measured measured;
        final Handler main = new Handler(Looper.getMainLooper());
        final long[] without = new long[EVENTS];
        final long[] with = new long[EVENTS];
        int half;
        int seen;
        @Nullable
        String serviceWords;
        @Nullable
        BroadcastReceiver report;
        final Runnable giveUp = this::giveUp;

        Measure(Context app, Measured measured) {
            this.app = app;
            this.measured = measured;
        }

        void key(KeyEvent event) {
            long late = SystemClock.uptimeMillis() - event.getEventTime();
            if (seen++ < SETTLE) {
                return;
            }
            long[] into = half == 0 ? without : with;
            int at = seen - SETTLE - 1;
            if (at < EVENTS) {
                into[at] = late;
            }
            main.removeCallbacks(giveUp);
            main.postDelayed(giveUp, GIVE_UP_MS);
            if (at + 1 < EVENTS) {
                return;
            }
            if (half == 0) {
                half = 1;
                seen = 0;
                filter(app, true);
                measured.onStep(app.getString(R.string.laterna_key_measure_second));
            } else {
                finish();
            }
        }

        void finish() {
            sMeasure = null;
            main.removeCallbacks(giveUp);
            filter(app, null);
            long[] a = stats(without);
            long[] b = stats(with);
            boolean slow = b[1] - a[1] > MORE_AT_95_MS || b[2] > MOST_MS;
            String words = app.getString(R.string.laterna_key_measure_result, triple(a), triple(b),
                    app.getString(slow ? R.string.laterna_key_measure_slow : R.string.laterna_key_measure_fine));
            Log.i(TAG, "measured: without " + Arrays.toString(without) + ", with " + Arrays.toString(with)
                    + ", service saw " + serviceWords + ": " + (slow ? "too slow" : "fine"));
            prefs(app).edit().putString(MEASURED, words).apply();
            // The service's own view arrives a moment later; it goes to the log only.
            main.postDelayed(() -> unregister(app, report), 2_000);
            measured.onDone(words);
        }

        void giveUp() {
            sMeasure = null;
            filter(app, null);
            unregister(app, report);
            measured.onDone(app.getString(R.string.laterna_key_measure_failed));
        }
    }

    /**
     * Measures how late keys reach Laterna, without the filter and with it: 20 presses each. The time is the key's own
     * (KeyEvent.getEventTime, set where the key came in) against the time it reaches the window; a key the filter gives
     * back keeps its time (InputDispatcher::injectInputEvent). The service must be on.
     */
    public static void measure(Context context, Measured measured) {
        Context app = context.getApplicationContext();
        Measure measure = new Measure(app, measured);
        measure.report = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent intent) {
                measure.serviceWords = intent.getStringExtra(EXTRA_REPORT);
                Log.i(TAG, "the service saw keys late by " + measure.serviceWords);
            }
        };
        register(app, measure.report, ACTION_REPORT);
        sMeasure = measure;
        filter(app, false);
        measure.main.postDelayed(measure.giveUp, GIVE_UP_MS);
        measured.onStep(app.getString(R.string.laterna_key_measure_start));
    }

    /** Last measurement's result, or null. */
    @Nullable
    public static String measuredWords(Context context) {
        return prefs(context).getString(MEASURED, null);
    }

    private static void filter(Context app, @Nullable Boolean on) {
        Intent intent = new Intent(ACTION_FILTER).setPackage(app.getPackageName());
        if (on != null) {
            intent.putExtra(EXTRA_FILTER, on.booleanValue());
        }
        app.sendBroadcast(intent);
    }

    /** Every key of Laterna's windows passes here (MotherActivity); it is looked at only while a measurement runs. */
    public static void onKey(KeyEvent event) {
        Measure measure = sMeasure;
        if (measure != null) {
            measure.key(event);
        }
    }

    /** Median, 95th percentile and most of the values, in ms. */
    static long[] stats(long[] values) {
        long[] sorted = values.clone();
        Arrays.sort(sorted);
        int n = sorted.length;
        if (n == 0) {
            return new long[]{0, 0, 0};
        }
        return new long[]{sorted[n / 2], sorted[Math.min(n - 1, (int) Math.ceil(n * 0.95) - 1)], sorted[n - 1]};
    }

    private static String triple(long[] stats) {
        return String.format(Locale.ROOT, "%d / %d / %d", stats[0], stats[1], stats[2]);
    }
}
