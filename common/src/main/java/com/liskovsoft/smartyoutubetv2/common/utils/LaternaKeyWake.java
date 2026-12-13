package com.liskovsoft.smartyoutubetv2.common.utils;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import androidx.annotation.Nullable;

/**
 * Does nothing but live in the YouTube button's process (":keys"): Laterna starts it before it switches its
 * accessibility service on again, so that process is already up when the system binds the service. Some makers (TCL's
 * app boot guard) forbid the system to start an app's process for a binding, but not the app to start its own.
 */
public class LaternaKeyWake extends Service {
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        stopSelf(startId);
        return START_NOT_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
