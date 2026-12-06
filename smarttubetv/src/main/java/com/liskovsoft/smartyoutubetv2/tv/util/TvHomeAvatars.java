package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.LruCache;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The channels' pictures (design: Round 4, R3 and R4). A video card does not carry its channel's picture, so Laterna keeps
 * the ones it meets: a channel's own card, the channel of a video in the player. Kept by the channel's id and, for cards
 * without one, by its name; at most {@link #KEEP} of them, the oldest go first. The pictures themselves are loaded once
 * and held small and round in memory.
 */
public final class TvHomeAvatars {
    private static final String PREFS = "tvhome_avatars";
    private static final int KEEP = 400;
    private static final LruCache<String, Bitmap> sPictures = new LruCache<>(96);
    private static final Map<String, List<Runnable>> sLoading = new HashMap<>();
    private static final Handler sMain = new Handler(Looper.getMainLooper());

    private TvHomeAvatars() {
    }

    /** Remembers the picture of a channel, by its id and by its name. */
    public static void remember(@Nullable Context context, @Nullable String channelId, @Nullable String name, @Nullable String url) {
        if (context == null || TextUtils.isEmpty(url) || (TextUtils.isEmpty(channelId) && TextUtils.isEmpty(name))) {
            return;
        }
        SharedPreferences prefs = prefs(context);
        SharedPreferences.Editor edit = null;
        for (String key : new String[] {id(channelId), byName(name)}) {
            if (key != null && !url.equals(prefs.getString(key, null))) {
                edit = edit != null ? edit : prefs.edit();
                edit.putString(key, url);
            }
        }
        if (edit != null) {
            if (prefs.getAll().size() > KEEP * 2) {
                edit.clear().putString(id(channelId) != null ? id(channelId) : byName(name), url);
            }
            edit.apply();
        }
    }

    /** The picture's address for a channel, by its id first, else by its name; null when Laterna has not met it. */
    @Nullable
    public static String url(@Nullable Context context, @Nullable String channelId, @Nullable String name) {
        if (context == null) {
            return null;
        }
        SharedPreferences prefs = prefs(context);
        String key = id(channelId);
        String url = key != null ? prefs.getString(key, null) : null;
        if (url == null && (key = byName(name)) != null) {
            url = prefs.getString(key, null);
        }
        return url;
    }

    /**
     * The round picture at the given size when it is in memory; else null, and it is loaded and {@code ready} runs on
     * the main thread once it is there.
     */
    @Nullable
    public static Bitmap picture(@NonNull Context context, @Nullable String url, int size, @Nullable Runnable ready) {
        if (TextUtils.isEmpty(url) || size <= 0) {
            return null;
        }
        String key = size + "|" + url;
        Bitmap kept = sPictures.get(key);
        if (kept != null) {
            return kept;
        }
        List<Runnable> waiting = sLoading.get(key);
        if (waiting != null) {
            if (ready != null) {
                waiting.add(ready);
            }
            return null;
        }
        waiting = new ArrayList<>();
        if (ready != null) {
            waiting.add(ready);
        }
        sLoading.put(key, waiting);
        Glide.with(context.getApplicationContext()).asBitmap().load(url).into(new CustomTarget<Bitmap>(size, size) {
            @Override
            public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                sPictures.put(key, round(resource, size));
                done(key);
            }

            @Override
            public void onLoadFailed(@Nullable Drawable errorDrawable) {
                done(key);
            }

            @Override
            public void onLoadCleared(@Nullable Drawable placeholder) {
            }
        });
        return null;
    }

    private static void done(String key) {
        List<Runnable> waiting = sLoading.remove(key);
        if (waiting != null) {
            for (Runnable then : waiting) {
                sMain.post(then);
            }
        }
    }

    /** The picture cut round, centred and cropped to fill. */
    static Bitmap round(Bitmap source, int size) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        BitmapShader shader = new BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        float scale = Math.max(size / (float) source.getWidth(), size / (float) source.getHeight());
        android.graphics.Matrix matrix = new android.graphics.Matrix();
        matrix.setScale(scale, scale);
        matrix.postTranslate((size - source.getWidth() * scale) / 2f, (size - source.getHeight() * scale) / 2f);
        shader.setLocalMatrix(matrix);
        paint.setShader(shader);
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint);
        return out;
    }

    @Nullable
    static String id(@Nullable String channelId) {
        return TextUtils.isEmpty(channelId) ? null : "id:" + channelId;
    }

    @Nullable
    static String byName(@Nullable String name) {
        return name == null || name.trim().isEmpty() ? null : "name:" + name.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
