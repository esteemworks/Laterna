package com.liskovsoft.smartyoutubetv2.tv.util;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The player's glass takes a little of the video's color: once per video its thumbnail is read at 16 x 9 pixels, and
 * the glass of the buttons moves slowly toward its dark base mixed with a quarter of the picture's average.
 *
 * Never from the playing video itself. Up to 32.87.5 a frame was copied every few seconds (PixelCopy on the video
 * surface); the TCL's Realtek driver crashes in that copy (RenderThread, rtk_video_decompress_plane in libEGL), four
 * times on 06.12.2026 while moving through the player. The thumbnail is a plain picture from the network, read as a
 * software bitmap: nothing touches the video's buffers, on any TV.
 */
public final class TvHomeVideoTint {
    /** The glass's own tint in the player: #16161C at 74 %. */
    public static final int BASE = 0xBD16161C;
    private static final float SHARE = 0.26f;
    private static final int FADE_MS = 900;
    /** The video whose thumbnail was asked for, and the tint it gave (main thread only). */
    @Nullable
    private static String sFor;
    @Nullable
    private static Integer sTint;
    /** The thumbnail small and blurred, for the frosted pane under the rows (main thread only). */
    @Nullable
    private static Bitmap sFrost;
    /** Whether the player's glass has been drawn anew since the frost came. */
    private static boolean sFrostShown;

    private TvHomeVideoTint() {
    }

    /**
     * Called from the player's tick while the controls show: asks once per video for its thumbnail, and gives the
     * glass of the buttons the tint it gave (cheap when nothing changed).
     */
    static void sample(View root, @Nullable Video video) {
        if (video == null) {
            return;
        }
        String key = !TextUtils.isEmpty(video.videoId) ? video.videoId : video.cardImageUrl;
        if (key == null) {
            return;
        }
        if (!key.equals(sFor)) {
            sFor = key;
            sTint = null;
            sFrost = null;
            sFrostShown = false;
            load(root.getContext().getApplicationContext(), key, video.cardImageUrl);
        }
        Integer tint = sTint;
        if (tint != null) {
            apply(root, tint);
        }
    }

    /**
     * Called while the controls show: once the frost has come, the button groups' glass is drawn anew with it. Only
     * while they show: a hidden view takes no redraw and kept its frostless picture, so the glass was frosted only
     * from the second time the controls came up (Leon 07.12.2026).
     */
    static void frostShown(View root) {
        if (sFrost == null || sFrostShown) {
            return;
        }
        View buttons = root.getRootView().findViewById(R.id.tvhome_player_buttons);
        if (!(buttons instanceof ViewGroup) || !buttons.isShown() || shown(buttons) < 0.5f) {
            return;
        }
        sFrostShown = true;
        for (int i = 0; i < ((ViewGroup) buttons).getChildCount(); i++) {
            ((ViewGroup) buttons).getChildAt(i).invalidate();
        }
    }

    private static void load(Context context, String key, @Nullable String url) {
        if (TextUtils.isEmpty(url) && key.length() == 11) {
            // A video opened from a link has no card and so no picture: YouTube's own thumbnail for its id.
            url = "https://i.ytimg.com/vi/" + key + "/mqdefault.jpg";
        }
        if (TextUtils.isEmpty(url)) {
            return;
        }
        // The frost from YouTube's small thumbnail for the id, quick and always there; the card's picture if that fails.
        frost(context, key, key.length() == 11 ? "https://i.ytimg.com/vi/" + key + "/mqdefault.jpg" : url, url);
        Glide.with(context)
                .asBitmap()
                .load(url)
                .apply(new RequestOptions().override(16, 9).centerCrop().disallowHardwareConfig())
                .into(new CustomTarget<Bitmap>() {
                    @Override
                    public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                        if (key.equals(sFor)) {
                            sTint = mix(average(resource));
                        }
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {
                    }
                });
    }

    /**
     * The video's thumbnail small and blurred, as Home's glass shows its scene, or null until it has come. The pane
     * under the player's rows shows it through its glass: over a video there is nothing to blur, and glass that only
     * dims the moving picture reads as clear, not frosted.
     */
    @Nullable
    static Bitmap frost() {
        return sFrost;
    }

    private static void frost(Context context, String key, String url, @Nullable String otherwise) {
        int across = TvHomeGlass.blurAcross();
        Glide.with(context)
                .asBitmap()
                .load(url)
                // Before the rows' many card pictures: the glass waits for this one (it came seconds late on the TCL).
                .apply(new RequestOptions().override(across, Math.round(across * 9 / 16f)).centerCrop().disallowHardwareConfig()
                        .priority(com.bumptech.glide.Priority.IMMEDIATE))
                .into(new CustomTarget<Bitmap>() {
                    @Override
                    public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                        if (key.equals(sFor)) {
                            // A copy: the blur gives up its picture, and this one is Glide's.
                            sFrost = dim(TvHomeGlass.blur(resource.copy(Bitmap.Config.ARGB_8888, true), TvHomeGlass.blurRadius()));
                        }
                    }

                    @Override
                    public void onLoadFailed(@Nullable Drawable errorDrawable) {
                        if (key.equals(sFor) && otherwise != null && !otherwise.equals(url)) {
                            frost(context, key, otherwise, null);
                        }
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {
                    }
                });
    }

    /** How visible a view is on the screen: its alpha times its parents'. */
    private static float shown(View view) {
        float alpha = 1f;
        for (View v = view; v != null; v = v.getParent() instanceof View ? (View) v.getParent() : null) {
            alpha *= v.getAlpha();
        }
        return alpha;
    }

    /** A share of the frost's light that stays: Home's glass lies on a night scene, a thumbnail is a day picture. */
    private static final float FROST_LIGHT = 0.42f;

    /**
     * The blurred thumbnail dimmed toward Laterna's night, so the glass over it is as dark as Home's over its scene
     * (Leon 07.12.2026: the frosted glass was too light).
     */
    private static Bitmap dim(Bitmap frost) {
        int w = frost.getWidth();
        int h = frost.getHeight();
        int[] px = new int[w * h];
        frost.getPixels(px, 0, w, 0, 0, w, h);
        for (int i = 0; i < px.length; i++) {
            int c = px[i];
            int r = Math.round(((c >> 16) & 0xFF) * FROST_LIGHT + 0x09 * (1 - FROST_LIGHT));
            int g = Math.round(((c >> 8) & 0xFF) * FROST_LIGHT + 0x07 * (1 - FROST_LIGHT));
            int b = Math.round((c & 0xFF) * FROST_LIGHT + 0x10 * (1 - FROST_LIGHT));
            px[i] = 0xFF000000 | r << 16 | g << 8 | b;
        }
        frost.setPixels(px, 0, w, 0, 0, w, h);
        return frost;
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

    private static void apply(View root, int target) {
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
