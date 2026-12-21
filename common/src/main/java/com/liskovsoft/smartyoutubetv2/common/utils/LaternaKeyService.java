package com.liskovsoft.smartyoutubetv2.common.utils;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.util.SparseBooleanArray;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import com.liskovsoft.smartyoutubetv2.common.R;

import java.util.Arrays;

/**
 * Takes the YouTube button of the remote and opens Laterna with it ({@link LaternaYouTubeKey} says why and how).
 * <p>
 * It takes nothing else. Every key of the TV passes through {@link #onKeyEvent} while the filter is on, and that is the
 * cost: the system waits for the answer before the key goes on (AOSP 14, KeyEventDispatcher, up to 500 ms). So the answer
 * comes at once, from a few comparisons, and the filter is on only while it is needed: the button switched on with a
 * key to take, learning, or the second half of a measurement. Off, the service is bound but no key passes it.
 * <p>
 * It runs in a process of its own (":keys"), so that Laterna's work, a video starting, never stands between a key and
 * its answer; the app's start leaves that process alone (MainApplication). It reads no window content and asks for no
 * events.
 * <p>
 * It watches its own delay: a key's time is set where it came in (KeyEvent.getEventTime), so the difference to now is
 * how late the key reached this service. When {@link #LATE_LIMIT} of the last {@link #WINDOW} keys came later than
 * {@link #LATE_MS}, it switches its filter off and says why in the settings, until the user switches the button on again.
 * On the Grundig the late release of OK made the home screen take a click for a long press (Andito, 17.11.2026).
 * <p>
 * Switched on in the TV's accessibility settings, or once over adb (append, do not replace what is there):
 * settings put secure enabled_accessibility_services &lt;what was there&gt;:io.github.esteemworks.laterna/com.liskovsoft.smartyoutubetv2.common.utils.LaternaKeyService
 * settings put secure accessibility_enabled 1
 */
public class LaternaKeyService extends AccessibilityService {
    private static final String TAG = "LaternaKeys";
    private static final String PROCESS = ":keys";

    /** A key that reaches the service later than this counts as late. Well below the time that makes a press long. */
    static final long LATE_MS = 250;
    static final int LATE_LIMIT = 3;
    static final int WINDOW = 50;

    private final Handler mMain = new Handler(Looper.getMainLooper());

    /** The button as set: on, the key and the remote; read again on every change. */
    private boolean mOn;
    private int mCode;
    private int mVendor;
    private int mProduct;
    private int mGeneration;

    /** Input devices by id: true when it is the remote of the button. Asked once per device. */
    private final SparseBooleanArray mFromRemote = new SparseBooleanArray();

    /** Learning: until when, on the uptime clock; 0 when not learning. */
    private long mLearnUntil;
    /** The key whose release is still to be taken: the button was taken on its press. */
    private int mSwallowUp;
    /** A measurement asks for the filter on (true) or off (false); null when none runs. */
    private Boolean mMeasureFilter;
    private boolean mFiltering;

    /** How late the last keys reached the service, in ms; a ring of {@link #WINDOW}. */
    private final long[] mLate = new long[WINDOW];
    private int mLateCount;

    /** True when this process is the service's own: the app's start does nothing more in it. */
    public static boolean ownProcess(Application app) {
        if (Build.VERSION.SDK_INT >= 28) {
            return Application.getProcessName().endsWith(PROCESS);
        }
        // Before Android 9 the process's name stands in /proc, ended by a zero.
        try (java.io.BufferedReader in = new java.io.BufferedReader(new java.io.FileReader("/proc/self/cmdline"))) {
            String name = in.readLine();
            return name != null && name.trim().endsWith(PROCESS);
        } catch (java.io.IOException e) {
            return false;
        }
    }

    private final BroadcastReceiver mChanged = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            read();
            refresh();
        }
    };

    private final BroadcastReceiver mLearn = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Log.i(TAG, "learning: waiting for a key");
            mLearnUntil = SystemClock.uptimeMillis() + 15_000;
            mMain.removeCallbacks(mEndLearning);
            mMain.postDelayed(mEndLearning, 15_000);
            refresh();
        }
    };

    private final Runnable mEndLearning = () -> {
        mLearnUntil = 0;
        refresh();
    };

    private final BroadcastReceiver mFilter = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            mMeasureFilter = intent.hasExtra(LaternaYouTubeKey.EXTRA_FILTER)
                    ? intent.getBooleanExtra(LaternaYouTubeKey.EXTRA_FILTER, false) : null;
            Log.i(TAG, "measurement: filter " + (mMeasureFilter == null ? "as set" : mMeasureFilter ? "on" : "off"));
            report();
            Arrays.fill(mLate, 0);
            mLateCount = 0;
            refresh();
        }
    };

    private final Runnable mOpen = this::openLaterna;

    @Override
    protected void onServiceConnected() {
        LaternaYouTubeKey.register(this, mChanged, LaternaYouTubeKey.ACTION_CHANGED);
        LaternaYouTubeKey.register(this, mLearn, LaternaYouTubeKey.ACTION_LEARN);
        LaternaYouTubeKey.register(this, mFilter, LaternaYouTubeKey.ACTION_FILTER);
        read();
        refresh();
        Log.i(TAG, "service connected: on " + mOn + ", key " + LaternaYouTubeKey.keyName(mCode)
                + String.format(" from %04x:%04x", mVendor, mProduct) + ", filtering " + mFiltering);
    }

    @Override
    public void onDestroy() {
        mMain.removeCallbacksAndMessages(null);
        LaternaYouTubeKey.unregister(this, mChanged);
        LaternaYouTubeKey.unregister(this, mLearn);
        LaternaYouTubeKey.unregister(this, mFilter);
        super.onDestroy();
    }

    private void read() {
        SharedPreferences prefs = LaternaYouTubeKey.prefs(this);
        mGeneration = prefs.getInt(LaternaYouTubeKey.GENERATION, 0);
        boolean tripped = LaternaYouTubeKey.servicePrefs(this).getInt(LaternaYouTubeKey.TRIPPED, -1) == mGeneration;
        mOn = prefs.getBoolean(LaternaYouTubeKey.ON, false) && !tripped;
        mCode = prefs.getInt(LaternaYouTubeKey.CODE, 0);
        mVendor = prefs.getInt(LaternaYouTubeKey.VENDOR, 0);
        mProduct = prefs.getInt(LaternaYouTubeKey.PRODUCT, 0);
        mFromRemote.clear();
    }

    /** Filters keys only while something needs it; off, no key passes this service. */
    private void refresh() {
        boolean want = mMeasureFilter != null ? mMeasureFilter : mLearnUntil != 0 || (mOn && mCode != 0);
        if (want == mFiltering) {
            return;
        }
        AccessibilityServiceInfo info = getServiceInfo();
        if (info == null) {
            return;
        }
        if (want) {
            info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
        } else {
            info.flags &= ~AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
        }
        setServiceInfo(info);
        mFiltering = want;
        Log.i(TAG, "key filter " + (want ? "on" : "off"));
    }

    /** The answer for every key of the TV while the filter is on: true takes the key, false gives it back at once. */
    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        late(SystemClock.uptimeMillis() - event.getEventTime());
        int code = event.getKeyCode();
        if (mSwallowUp != 0 && code == mSwallowUp && event.getAction() == KeyEvent.ACTION_UP) {
            mSwallowUp = 0;
            return true;
        }
        if (mLearnUntil != 0) {
            return learn(event);
        }
        if (!mOn || code != mCode || !fromRemote(event)) {
            return false;
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            // After the answer: the key goes back to the system first, the app opens a moment later.
            mMain.post(mOpen);
        }
        return true;
    }

    private boolean fromRemote(KeyEvent event) {
        if (mVendor == 0 && mProduct == 0) {
            return true;
        }
        int id = event.getDeviceId();
        int at = mFromRemote.indexOfKey(id);
        if (at >= 0) {
            return mFromRemote.valueAt(at);
        }
        InputDevice device = event.getDevice();
        boolean match = device != null && device.getVendorId() == mVendor && device.getProductId() == mProduct;
        mFromRemote.put(id, match);
        return match;
    }

    private boolean learn(KeyEvent event) {
        if (SystemClock.uptimeMillis() > mLearnUntil) {
            mLearnUntil = 0;
            mMain.post(this::refresh);
            return false;
        }
        int code = event.getKeyCode();
        for (int skip : LaternaYouTubeKey.NOT_LEARNED) {
            if (code == skip) {
                return false;
            }
        }
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            return false;
        }
        mLearnUntil = 0;
        mSwallowUp = code;
        InputDevice device = event.getDevice();
        Intent learned = new Intent(LaternaYouTubeKey.ACTION_LEARNED).setPackage(getPackageName())
                .putExtra(LaternaYouTubeKey.EXTRA_CODE, code)
                .putExtra(LaternaYouTubeKey.EXTRA_VENDOR, device != null ? device.getVendorId() : 0)
                .putExtra(LaternaYouTubeKey.EXTRA_PRODUCT, device != null ? device.getProductId() : 0)
                .putExtra(LaternaYouTubeKey.EXTRA_NAME, device != null ? device.getName() : "");
        Log.i(TAG, "learned " + LaternaYouTubeKey.keyName(code) + " from " + (device != null
                ? device.getName() + String.format(" %04x:%04x", device.getVendorId(), device.getProductId()) : "no device"));
        mMain.post(() -> {
            sendBroadcast(learned);
            mMain.removeCallbacks(mEndLearning);
            refresh();
        });
        return true;
    }

    /** Notes how late a key came; too many late ones switch the filter off. Called for every key: kept to a few steps. */
    private void late(long ms) {
        mLate[mLateCount++ % WINDOW] = ms;
        if (ms <= LATE_MS || mMeasureFilter != null) {
            return;
        }
        int late = 0;
        long most = 0;
        int n = Math.min(mLateCount, WINDOW);
        for (int i = 0; i < n; i++) {
            if (mLate[i] > LATE_MS) {
                late++;
            }
            most = Math.max(most, mLate[i]);
        }
        if (late >= LATE_LIMIT && mOn) {
            String why = getString(R.string.laterna_key_tripped_late, late, n, (int) LATE_MS, (int) most);
            Log.w(TAG, "switching the YouTube button off: " + why + ", " + Arrays.toString(mLate));
            LaternaYouTubeKey.servicePrefs(this).edit().putInt(LaternaYouTubeKey.TRIPPED, mGeneration)
                    .putLong(LaternaYouTubeKey.TRIPPED_AT, System.currentTimeMillis())
                    .putString(LaternaYouTubeKey.TRIPPED_WHY, why).commit();
            mOn = false;
            mMain.post(this::refresh);
        }
    }

    /** Tells the app how late keys reached this service since the last report. */
    private void report() {
        int n = Math.min(mLateCount, WINDOW);
        long[] stats = LaternaYouTubeKey.stats(Arrays.copyOf(mLate, n));
        String words = n + " keys, " + stats[0] + " / " + stats[1] + " / " + stats[2] + " ms";
        sendBroadcast(new Intent(LaternaYouTubeKey.ACTION_REPORT).setPackage(getPackageName())
                .putExtra(LaternaYouTubeKey.EXTRA_REPORT, words));
    }

    private void openLaterna() {
        Intent open = getPackageManager().getLeanbackLaunchIntentForPackage(getPackageName());
        if (open == null) {
            open = getPackageManager().getLaunchIntentForPackage(getPackageName());
        }
        if (open == null) {
            return;
        }
        try {
            startActivity(open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
            Log.i(TAG, "YouTube button: opening Laterna");
        } catch (Exception e) {
            Log.w(TAG, "could not open Laterna", e);
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Asks for none.
    }

    @Override
    public void onInterrupt() {
    }
}
