package com.liskovsoft.smartyoutubetv2.tv.util;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.leanback.app.BackgroundManager;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.SimpleTarget;
import com.bumptech.glide.request.transition.Transition;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * A short in the player, while Laterna's look is on: the upright video stands on its own picture, soft and dark,
 * instead of on black, as the ambient light of the big apps. Other videos keep the black.
 */
public final class TvHomeAmbient {
    /** Small on purpose: scaled up to the screen, the picture turns soft without a blur pass. */
    private static final int SOFT_W = 24;
    private static final int SOFT_H = 14;
    private static final int OUT_W = 480;
    private static final int OUT_H = 270;
    @Nullable
    private static String sId;
    @Nullable
    private static Bitmap sBitmap;

    private TvHomeAmbient() {
    }

    /** PlaybackFragment.setVideo: a short gets its light, any other video gives it back. */
    public static void video(@Nullable Activity activity, @Nullable BackgroundManager background, @Nullable Video video) {
        if (activity == null || background == null || !TvHomeLook.isOn(activity)) {
            return;
        }
        if (video == null || !video.isShorts || video.cardImageUrl == null) {
            if (sId != null) {
                sId = null;
                sBitmap = null;
                background.setDrawable(null);
            }
            return;
        }
        if (video.cardImageUrl.equals(sId)) {
            apply(activity, background);
            return;
        }
        String id = video.cardImageUrl;
        sId = id;
        sBitmap = null;
        Glide.with(activity.getApplicationContext())
                .asBitmap()
                .load(id)
                .into(new SimpleTarget<Bitmap>(SOFT_W * 8, SOFT_H * 8) {
                    @Override
                    public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                        if (!id.equals(sId) || activity.isFinishing()) {
                            return;
                        }
                        sBitmap = soften(resource);
                        apply(activity, background);
                    }
                });
    }

    /** After the player cleared or recolored its background (UriBackgroundManager): the light again, if a short plays. */
    public static void apply(@Nullable Activity activity, @Nullable BackgroundManager background) {
        if (activity == null || background == null || sBitmap == null || activity.findViewById(R.id.video_surface) == null
                || !TvHomeLook.isOn(activity)) {
            return;
        }
        try {
            background.setBitmap(sBitmap);
        } catch (RuntimeException e) {
            // Not attached (the player is closing): the light simply stays off.
        }
    }

    /** The picture's middle, scaled down to a few points and up again, darkened, a little darker at the edges. */
    private static Bitmap soften(Bitmap picture) {
        int w = picture.getWidth();
        int h = picture.getHeight();
        // The middle at 16:9, whatever the picture's own shape.
        int cropH = Math.min(h, w * 9 / 16);
        int cropW = Math.min(w, cropH * 16 / 9);
        Rect from = new Rect((w - cropW) / 2, (h - cropH) / 2, (w + cropW) / 2, (h + cropH) / 2);
        Paint filter = new Paint(Paint.FILTER_BITMAP_FLAG);
        Bitmap tiny = Bitmap.createBitmap(SOFT_W, SOFT_H, Bitmap.Config.ARGB_8888);
        new Canvas(tiny).drawBitmap(picture, from, new Rect(0, 0, SOFT_W, SOFT_H), filter);
        Bitmap out = Bitmap.createBitmap(OUT_W, OUT_H, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        canvas.drawBitmap(tiny, null, new Rect(0, 0, OUT_W, OUT_H), filter);
        canvas.drawColor(0x8C000000);
        Paint edge = new Paint();
        edge.setShader(new RadialGradient(OUT_W / 2f, OUT_H / 2f, OUT_W * 0.62f,
                new int[] {0x00000000, 0x00000000, 0x99000000}, new float[] {0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, OUT_W, OUT_H, edge);
        tiny.recycle();
        return out;
    }
}
