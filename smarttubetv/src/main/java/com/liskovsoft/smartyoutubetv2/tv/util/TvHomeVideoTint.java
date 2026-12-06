package com.liskovsoft.smartyoutubetv2.tv.util;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.PixelCopy;
import android.view.SurfaceView;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.Nullable;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The player's glass takes a little of the picture's color: every few seconds, while the controls show and rest, the
 * video is read at 16 x 9 pixels, and the glass of the buttons moves slowly toward its dark base mixed with a quarter
 * of the frame's average. No live blur of the video, which the weaker TVs could not carry. Measured on a Chromecast:
 * a copy and a fade every second doubled the frame time while moving through the buttons, so the glass holds still
 * while focus moves and only follows a clear change of color. Protected videos refuse the copy; their glass keeps
 * its base.
 */
public final class TvHomeVideoTint {
    /** The glass's own tint in the player: #16161C at 74 %. */
    public static final int BASE = 0xBD16161C;
    private static final float SHARE = 0.26f;
    private static final int FADE_MS = 900;
    /** At most one copy in this time. */
    private static final long EVERY_MS = 3000;
    /** No copy while focus moved within this time: the buttons' own motion comes first. */
    private static final long REST_MS = 2500;
    private static long sLastCopy;
    private static long sLastMove;
    @Nullable
    private static Bitmap sSmall;
    private static boolean sBusy;

    private TvHomeVideoTint() {
    }

    /** Reads the frame and starts the glass on its way to the new tint; called from the player's tick. */
    static void sample(View root) {
        if (sBusy || Build.VERSION.SDK_INT < 26) {
            return;
        }
        if (root.getTag(R.id.tvhome_video_tint) == null) {
            root.setTag(R.id.tvhome_video_tint, Boolean.TRUE);
            root.getViewTreeObserver().addOnGlobalFocusChangeListener((was, now) -> sLastMove = android.os.SystemClock.uptimeMillis());
        }
        long now = android.os.SystemClock.uptimeMillis();
        if (now - sLastCopy < EVERY_MS || now - sLastMove < REST_MS) {
            return;
        }
        sLastCopy = now;
        View surface = root.getRootView().findViewById(R.id.video_surface);
        if (surface == null || surface.getWidth() == 0) {
            return;
        }
        if (sSmall == null) {
            sSmall = Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888);
        }
        if (surface instanceof TextureView) {
            Bitmap frame = ((TextureView) surface).getBitmap(sSmall);
            if (frame != null) {
                apply(root, average(frame));
            }
        } else if (surface instanceof SurfaceView && ((SurfaceView) surface).getHolder().getSurface().isValid()) {
            sBusy = true;
            try {
                PixelCopy.request((SurfaceView) surface, sSmall, result -> {
                    sBusy = false;
                    if (result == PixelCopy.SUCCESS && sSmall != null) {
                        apply(root, average(sSmall));
                    }
                }, new Handler(Looper.getMainLooper()));
            } catch (IllegalArgumentException e) {
                sBusy = false;
            }
        }
    }

    private static int average(Bitmap frame) {
        long r = 0, g = 0, b = 0;
        int n = 0;
        for (int y = 0; y < frame.getHeight(); y++) {
            for (int x = 0; x < frame.getWidth(); x++) {
                int c = frame.getPixel(x, y);
                r += Color.red(c);
                g += Color.green(c);
                b += Color.blue(c);
                n++;
            }
        }
        return n == 0 ? Color.BLACK : Color.rgb((int) (r / n), (int) (g / n), (int) (b / n));
    }

    /**
     * The base mixed with a share of the frame's color, at the base's alpha. A bright frame gives its hue, not its
     * light: the color is first dimmed to a luminance of at most 90, so white symbols keep their contrast on the glass.
     */
    static int mix(int frame) {
        float light = 0.299f * Color.red(frame) + 0.587f * Color.green(frame) + 0.114f * Color.blue(frame);
        if (light > 90) {
            float dim = 90 / light;
            frame = Color.rgb(Math.round(Color.red(frame) * dim), Math.round(Color.green(frame) * dim),
                    Math.round(Color.blue(frame) * dim));
        }
        int r = Math.round(Color.red(BASE) * (1 - SHARE) + Color.red(frame) * SHARE);
        int g = Math.round(Color.green(BASE) * (1 - SHARE) + Color.green(frame) * SHARE);
        int b = Math.round(Color.blue(BASE) * (1 - SHARE) + Color.blue(frame) * SHARE);
        return Color.argb(Color.alpha(BASE), r, g, b);
    }

    private static void apply(View root, int frame) {
        int target = mix(frame);
        View buttons = root.getRootView().findViewById(R.id.tvhome_player_buttons);
        if (!(buttons instanceof ViewGroup)) {
            return;
        }
        ViewGroup row = (ViewGroup) buttons;
        for (int i = 0; i < row.getChildCount(); i++) {
            View dock = row.getChildAt(i);
            TvHomeGlass.Glass glass = glass(dock.getBackground());
            if (glass == null) {
                continue;
            }
            Object was = dock.getTag(R.id.tvhome_video_tint);
            int from = was instanceof Integer ? (Integer) was : BASE;
            if (close(from, target)) {
                continue;
            }
            dock.setTag(R.id.tvhome_video_tint, target);
            ValueAnimator fade = ValueAnimator.ofObject(new ArgbEvaluator(), from, target);
            fade.setDuration(TvHomeGlass.ms(dock.getContext(), FADE_MS));
            fade.addUpdateListener(a -> glass.setTint((Integer) a.getAnimatedValue()));
            fade.start();
        }
    }

    /** Small steps are not worth a fade: the glass changes only when the picture's color really moved. */
    private static boolean close(int a, int b) {
        return Math.abs(Color.red(a) - Color.red(b)) + Math.abs(Color.green(a) - Color.green(b))
                + Math.abs(Color.blue(a) - Color.blue(b)) < 12;
    }

    @Nullable
    private static TvHomeGlass.Glass glass(@Nullable Drawable background) {
        if (background instanceof TvHomeGlass.Glass) {
            return (TvHomeGlass.Glass) background;
        }
        if (background instanceof InsetDrawable && ((InsetDrawable) background).getDrawable() instanceof TvHomeGlass.Glass) {
            return (TvHomeGlass.Glass) ((InsetDrawable) background).getDrawable();
        }
        return null;
    }
}
