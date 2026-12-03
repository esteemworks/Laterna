package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Choreographer;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Laterna's one background, Lantern Festoon from the design (Laterna Background, Festoon): a hill town at dusk, its
 * rows of houses stepping down the slope, a bell tower and a domed church at the top, cypresses, and festoons of paper
 * lanterns hung across the view in three depths. Every tone comes from the chosen accent, pulled towards the hour as
 * TV Home does (Look.kt); by night the same town under stars.
 * <p>
 * The still parts are drawn once into two pictures (the sky, then hills and town with their shadows and the grain of
 * the paper); what moves is drawn each frame over them: the stars twinkle, the clouds drift, three swifts circle the
 * tower beating their wings at the shoulder, and the near lanterns swing on their cords while their light breathes.
 * Units are the design's: 1920 by 1080.
 */
public final class TvHomeScene extends Drawable {
    private static final int DESIGN_W = 1920;
    private static final int DESIGN_H = 1080;
    /** The frame time while moving: about 30 a second, as the launcher's pictures. */
    private static final long FRAME_MS = 30;

    private static Built sBuilt;
    private static final long sEpoch = SystemClock.uptimeMillis();

    private final boolean mAnimated;
    private final Paint mBitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mWing = new Path();
    private final RectF mDst = new RectF();
    private int mAlpha = 255;
    private boolean mPosted;

    /** The scene for a window. Animated, it moves while it is shown and motion is on in Laterna's settings. */
    public TvHomeScene(boolean animated) {
        mAnimated = animated;
    }

    /** Builds the pictures for this screen, the accent and the hour, once; again only when one of them changed. */
    public static synchronized void prepare(Context context) {
        DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        int w = Math.max(metrics.widthPixels, metrics.heightPixels);
        int h = Math.min(metrics.widthPixels, metrics.heightPixels);
        String key = key(w, h);
        if (sBuilt == null || !sBuilt.key.equals(key)) {
            Built old = sBuilt;
            sBuilt = build(key, w, h, TvHomeGlass.night(), LaternaData.accent());
            if (old != null) {
                old.recycle();
            }
        }
    }

    /** Which pictures stand: when this changes, the blurred copy behind the glass is made anew too. */
    public static String key() {
        return sBuilt != null ? sBuilt.key : "";
    }

    private static String key(int w, int h) {
        return w + "x" + h + ":" + LaternaData.accent() + ":" + (TvHomeGlass.night() ? "night" : "evening");
    }

    /** The scene still, at the given width, for the blurred copy behind the glass. */
    public static Bitmap still(Context context, int width) {
        prepare(context);
        int height = Math.max(9, Math.round(width * sBuilt.height / (float) sBuilt.width));
        Bitmap out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        TvHomeScene scene = new TvHomeScene(false);
        scene.setBounds(0, 0, width, height);
        scene.draw(canvas);
        return out;
    }

    // ----- drawing each frame -----

    @Override
    public void draw(@NonNull Canvas canvas) {
        Built b = sBuilt;
        Rect bounds = getBounds();
        if (b == null || bounds.isEmpty()) {
            canvas.drawColor(b != null ? b.baseColor : 0xFF17122B);
            return;
        }
        boolean moving = running();
        float t = moving ? (SystemClock.uptimeMillis() - sEpoch) / 1000f : 0f;
        int save = mAlpha < 255 ? canvas.saveLayerAlpha(bounds.left, bounds.top, bounds.right, bounds.bottom, mAlpha)
                : canvas.save();
        canvas.translate(bounds.left, bounds.top);
        canvas.scale(bounds.width() / (float) b.width, bounds.height() / (float) b.height);
        // The pictures fill the whole screen in its own pixels; the moving parts are drawn in design units.
        mDst.set(0, 0, b.width, b.height);
        canvas.drawBitmap(b.base, null, mDst, mBitmapPaint);
        canvas.translate(b.ox, b.oy);
        canvas.scale(b.s, b.s);
        if (b.night) {
            stars(canvas, b, t);
        }
        clouds(canvas, b, t);
        mDst.set(-b.ox / b.s, -b.oy / b.s, (b.width - b.ox) / b.s, (b.height - b.oy) / b.s);
        canvas.drawBitmap(b.town, null, mDst, mBitmapPaint);
        swifts(canvas, b, t);
        lanterns(canvas, b, t);
        canvas.restoreToCount(save);
        if (moving && !mPosted) {
            mPosted = true;
            Choreographer.getInstance().postFrameCallbackDelayed(mFrame, FRAME_MS);
        }
    }

    private final Choreographer.FrameCallback mFrame = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            mPosted = false;
            if (running()) {
                invalidateSelf();
            }
        }
    };

    private boolean running() {
        return mAnimated && LaternaData.motion() && isVisible() && getCallback() != null;
    }

    @Override
    public boolean setVisible(boolean visible, boolean restart) {
        boolean changed = super.setVisible(visible, restart);
        if (visible && changed) {
            invalidateSelf();
        }
        return changed;
    }

    /** By night the stars twinkle, each in one of three slow breaths. */
    private void stars(Canvas canvas, Built b, float t) {
        mPaint.setShader(null);
        mPaint.setStyle(Paint.Style.FILL);
        float[] periods = {5f, 7f, 9f};
        float[] delays = {0f, 3f, 5f};
        for (int i = 0; i < b.stars.length; i++) {
            float[] s = b.stars[i];
            int k = i % 3;
            float breath = 0.65f + 0.35f * (float) Math.cos(2 * Math.PI * (t + delays[k]) / periods[k]);
            mPaint.setColor(Color.WHITE);
            mPaint.setAlpha(Math.round(255 * breath));
            canvas.drawCircle(s[0], s[1], s[2], mPaint);
        }
    }

    /** The two clouds drift to and fro, slowly: 130 and 105 seconds there and back. */
    private void clouds(Canvas canvas, Built b, float t) {
        float[] periods = {130f, 105f};
        float[] delays = {0f, 50f};
        float[] reach = {60f, -80f};
        for (int i = 0; i < b.clouds.length; i++) {
            float dx = -reach[i] * (float) Math.cos(2 * Math.PI * (t + delays[i]) / periods[i]);
            RectF at = b.cloudAt[i];
            mDst.set(at.left + dx, at.top, at.right + dx, at.bottom);
            canvas.drawBitmap(b.clouds[i], null, mDst, mBitmapPaint);
        }
    }

    /**
     * Three swifts circle the bell tower, each on its own ellipse, upright the whole way. Each wing swings at the
     * shoulder, the tip going up and down, quicker on the way down, as the launcher's birds since 17.11.2026; they fly
     * in front of the tower, never behind it.
     */
    private void swifts(Canvas canvas, Built b, float t) {
        float[][] birds = {
                // x, y, size, rx, ry, period, delay x, delay y, beat, delay beat
                {1010, 112, 0.7f, 170, 34, 9f, 0f, 4.5f, 0.7f, 0f},
                {1000, 140, 0.6f, 230, 46, 12f, 3f, 9f, 0.62f, 0.21f},
                {1030, 92, 0.55f, 120, 24, 7.5f, 6f, 2.25f, 0.8f, 0.47f},
        };
        mPaint.setShader(null);
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(b.swiftInk);
        for (float[] bird : birds) {
            float x = bird[0] - bird[3] * (float) Math.cos(Math.PI * (t + bird[6]) / bird[5]);
            float y = bird[1] - bird[4] * (float) Math.cos(Math.PI * (t + bird[7]) / bird[5]);
            float p = ((t + bird[9]) / bird[8]) % 1f;
            float angle;
            if (p < 0.38f) {
                float q = p / 0.38f;
                angle = 16f - 58f * q * q;
            } else {
                float q = 1f - (p - 0.38f) / 0.62f;
                angle = -42f + 58f * (1f - q * q);
            }
            int save = canvas.save();
            canvas.translate(x, y);
            canvas.scale(bird[2], bird[2]);
            canvas.drawOval(-2.6f, -3f, 2.6f, 5f, mPaint);
            canvas.save();
            canvas.rotate(angle);
            canvas.drawPath(wing(), mPaint);
            canvas.restore();
            canvas.scale(-1f, 1f);
            canvas.rotate(angle);
            canvas.drawPath(wing(), mPaint);
            canvas.restoreToCount(save);
        }
    }

    private Path wing() {
        if (mWing.isEmpty()) {
            mWing.moveTo(0, 0);
            mWing.cubicTo(-6, -5, -14, -8, -24, -10);
            mWing.cubicTo(-15, -5, -8, -2, 0, 4);
            mWing.close();
        }
        return mWing;
    }

    /** The near lanterns swing about the point they hang from, and the light around each breathes. */
    private void lanterns(Canvas canvas, Built b, float t) {
        float[] swayPeriods = {7f, 8.5f, 6.2f, 9.4f};
        float[] swayDelays = {0f, 2f, 4f, 6f};
        float[] swayReach = {3f, -4f, 3.5f, -2.5f};
        float[] glowPeriods = {9f, 12f, 15f};
        float[] glowDelays = {0f, 5f, 9f};
        for (Lantern l : b.lanterns) {
            int k = l.sway;
            float angle = -swayReach[k] * (float) Math.cos(2 * Math.PI * (t + swayDelays[k]) / swayPeriods[k]);
            int g = l.glow;
            float breath = 0.81f + 0.19f * (float) Math.cos(2 * Math.PI * (t + glowDelays[g]) / glowPeriods[g]);
            int save = canvas.save();
            canvas.translate(l.x, l.y);
            canvas.rotate(angle);
            l.haloPaint.setAlpha(Math.round(255 * breath));
            canvas.drawCircle(0, l.cy, l.halo, l.haloPaint);
            mDst.set(l.left, l.top, l.right, l.bottom);
            canvas.drawBitmap(l.bitmap, null, mDst, mBitmapPaint);
            canvas.restoreToCount(save);
        }
    }

    @Override
    public void setAlpha(int alpha) {
        if (alpha != mAlpha) {
            mAlpha = alpha;
            invalidateSelf();
        }
    }

    @Override
    public int getAlpha() {
        return mAlpha;
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
    }

    @Override
    public int getOpacity() {
        return mAlpha == 255 ? PixelFormat.OPAQUE : PixelFormat.TRANSLUCENT;
    }

    /** The background manager copies its drawable through this; the scene is shared, so a copy is the scene itself. */
    @Nullable
    @Override
    public ConstantState getConstantState() {
        return new ConstantState() {
            @NonNull
            @Override
            public Drawable newDrawable() {
                return TvHomeScene.this;
            }

            @Override
            public int getChangingConfigurations() {
                return 0;
            }
        };
    }

    // ----- building the pictures -----

    static final class Lantern {
        float x, y, cy, halo, left, top, right, bottom;
        int sway, glow;
        Bitmap bitmap;
        Paint haloPaint;
    }

    static final class Built {
        String key;
        int width, height, baseColor, swiftInk;
        float s, ox, oy;
        boolean night;
        Bitmap base, town;
        Bitmap[] clouds;
        RectF[] cloudAt;
        float[][] stars;
        Lantern[] lanterns;

        void recycle() {
            // The old pictures may still be on screen for a frame; the system frees them with the last reference.
        }
    }

    /** The accents in three tones each, light, strong and deep: the family's worlds, as in TV Home. */
    private static int[] tones(String accent) {
        switch (accent) {
            case "ember": return new int[] {0xFF8C4A, 0xD9530B, 0xA8340A};
            case "sunset": return new int[] {0xFFD43B, 0xFF6B6B, 0x7048E8};
            case "flamingo": return new int[] {0xFFDEEB, 0xF06595, 0xA61E4D};
            case "neon": return new int[] {0xFFB3D6, 0xFF3E8E, 0x8C0A4B};
            case "lavender": return new int[] {0xE5DBFF, 0x9775FA, 0x5F3DC4};
            case "sky": return new int[] {0xD0EBFF, 0x4DABF7, 0x1864AB};
            case "lagoon": return new int[] {0x99E9F2, 0x15AABF, 0x0B6F80};
            case "mint": return new int[] {0xE6FCF5, 0x38D9A9, 0x087F5B};
            case "forest": return new int[] {0x8CE99A, 0x2F9E44, 0x0B3D1A};
            case "lime": return new int[] {0xF4FCE3, 0xA9E34B, 0x5C940D};
            case "sun": return new int[] {0xFFF3BF, 0xFCC419, 0xE67700};
            default: return new int[] {0xFF8A8A, 0xE03438, 0x5C0011};
        }
    }

    private static int[] rgb(int n) {
        return new int[] {(n >> 16) & 255, (n >> 8) & 255, n & 255};
    }

    /** The design's mix: the share of the first color, rounded as there. */
    private static int[] mix(int[] a, int[] b, double s) {
        return new int[] {(int) Math.round(a[0] * s + b[0] * (1 - s)), (int) Math.round(a[1] * s + b[1] * (1 - s)),
                (int) Math.round(a[2] * s + b[2] * (1 - s))};
    }

    private static int argb(int[] c) {
        return 0xFF000000 | (c[0] << 16) | (c[1] << 8) | c[2];
    }

    private static int argb(int[] c, double alpha) {
        return ((int) Math.round(alpha * 255) << 24) | (c[0] << 16) | (c[1] << 8) | c[2];
    }

    /** The launcher's way to sink a tone into the dusk: darker, fuller, the warm hues pulled towards red (Look.kt). */
    private static int[] deepen(int[] c, double amount) {
        double r = c[0] / 255.0, g = c[1] / 255.0, b = c[2] / 255.0;
        double max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
        double h = 0;
        if (d > 0) {
            if (max == r) {
                h = ((g - b) / d) % 6;
            } else if (max == g) {
                h = (b - r) / d + 2;
            } else {
                h = (r - g) / d + 4;
            }
            h *= 60;
            if (h < 0) {
                h += 360;
            }
        }
        double s = max == 0 ? 0 : d / max, v = max;
        if (h >= 8 && h <= 70) {
            h -= Math.min(h - 8, 24) * amount * 0.7;
        }
        s += (1 - s) * amount * 0.6;
        v *= 1 - amount;
        return new int[] {(int) Math.round(k(5, h, s, v) * 255), (int) Math.round(k(3, h, s, v) * 255),
                (int) Math.round(k(1, h, s, v) * 255)};
    }

    private static double k(int n, double h, double s, double v) {
        double x = (n + h / 60) % 6;
        return v - v * s * Math.max(0, Math.min(x, Math.min(4 - x, 1)));
    }

    /** The design's random numbers (Park and Miller), so the town stands exactly as drawn there. */
    private static final class Rng {
        private long mSeed;

        Rng(long seed) {
            mSeed = seed;
        }

        double next() {
            mSeed = (mSeed * 16807) % 2147483647L;
            return mSeed / 2147483647.0;
        }
    }

    private static final int[] WHITE = {255, 255, 255};
    private static final int[] BLACK = {0, 0, 0};

    /** All the tones of the scene, from the accent and the hour (the design's look() and renderVals()). */
    private static final class Look {
        boolean night;
        double shadow;
        int[] base, w1, w2, w3, w4, g1, g2, flame, air, hor, deep, ink, glow, cord, cap, swift;

        Look(String accent, boolean night) {
            this.night = night;
            int[] t = tones(accent);
            int[] tint = rgb(night ? 0x6A4FD0 : 0xE0508C);
            g1 = mix(rgb(t[0]), tint, 0.92);
            g2 = mix(rgb(t[1]), tint, 0.92);
            int[] g3 = mix(rgb(t[2]), tint, 0.90);
            if (night) {
                base = mix(deepen(g3, 0.8), rgb(0x070A18), 0.35);
                w1 = deepen(g1, 0.26);
                w2 = deepen(g2, 0.30);
                w3 = deepen(g3, 0.56);
                w4 = mix(rgb(0x5A3FAE), g2, 0.4);
                shadow = 0.6;
            } else {
                base = mix(deepen(g3, 0.62), rgb(0x17122B), 0.45);
                w1 = g1;
                w2 = g2;
                w3 = deepen(g3, 0.34);
                w4 = mix(rgb(0xD9578A), g2, 0.4);
                shadow = 0.5;
            }
            flame = night ? mix(WHITE, w1, 0.55) : mix(WHITE, mix(w1, new int[] {255, 200, 130}, 0.6), 0.42);
            air = mix(w4, base, night ? 0.34 : 0.42);
            hor = mix(mix(w1, w4, 0.45), base, night ? 0.4 : 0.6);
            deep = mix(w3, BLACK, 0.55);
            ink = mix(base, BLACK, 0.5);
            glow = mix(flame, hor, 0.5);
            cord = mix(ink, air, 0.6);
            cap = mix(ink, w3, 0.6);
            swift = mix(ink, air, 0.7);
        }
    }

    /** A row of houses: walls in three tones, the shaded side, roofs and their lit faces, windows dark and lit. */
    private static final class Row {
        final Path walls = new Path(), wallsB = new Path(), wallsC = new Path(), shade = new Path(), roofs = new Path(),
                roofLit = new Path(), dark = new Path(), lit = new Path(), all = new Path(), trees = new Path(),
                treesLit = new Path();
        double k;
    }

    private static void rect(Path p, double a, double b, double c, double d) {
        p.moveTo((float) a, (float) b);
        p.lineTo((float) c, (float) b);
        p.lineTo((float) c, (float) d);
        p.lineTo((float) a, (float) d);
        p.close();
    }

    /** A window or an arch: straight sides under a round head. */
    private static void arch(Path p, double x, double y, double w, double h) {
        p.moveTo((float) x, (float) (y + h));
        p.lineTo((float) x, (float) (y + w / 2));
        p.arcTo(new RectF((float) x, (float) y, (float) (x + w), (float) (y + w)), 180, 180, false);
        p.lineTo((float) (x + w), (float) (y + h));
        p.close();
    }

    /** The design's town(): houses side by side from x0 to x1, each with its roof and its grid of windows. */
    private static Row town(long seed, double x0, double x1, double top, double jitter, double wMin, double wMax,
                            double scale, double[] skip, double depth) {
        Rng rnd = new Rng(seed);
        Row row = new Row();
        double x = x0;
        while (x < x1) {
            double w = (wMin + rnd.next() * (wMax - wMin)) * scale, y = top + (rnd.next() - 0.5) * jitter, kind = rnd.next();
            if (!(skip != null && x + w > skip[0] && x < skip[1])) {
                double tone = rnd.next();
                rect(tone < 0.3 ? row.wallsB : tone < 0.5 ? row.wallsC : row.walls, x, y, x + w, 1100);
                rect(row.shade, x + w * 0.74, y, x + w, 1100);
                rect(row.all, x, y, x + w, 1100);
                double o = 6 * scale, rh = w * (kind < 0.5 ? 0.22 : 0.14);
                for (Path p : new Path[] {row.roofs, row.all}) {
                    if (kind < 0.5) {
                        p.moveTo((float) (x - o), (float) y);
                        p.lineTo((float) (x + w / 2), (float) (y - rh));
                        p.lineTo((float) (x + w + o), (float) y);
                    } else {
                        p.moveTo((float) (x - o), (float) y);
                        p.lineTo((float) (x + w * 0.25), (float) (y - rh));
                        p.lineTo((float) (x + w * 0.75), (float) (y - rh));
                        p.lineTo((float) (x + w + o), (float) y);
                    }
                    p.close();
                }
                Path lit = row.roofLit;
                if (kind < 0.5) {
                    lit.moveTo((float) (x - o), (float) y);
                    lit.lineTo((float) (x + w / 2), (float) (y - rh));
                    lit.lineTo((float) (x + w / 2), (float) y);
                } else {
                    lit.moveTo((float) (x - o), (float) y);
                    lit.lineTo((float) (x + w * 0.25), (float) (y - rh));
                    lit.lineTo((float) (x + w * 0.75), (float) (y - rh));
                    lit.lineTo((float) (x + w * 0.62), (float) (y - rh * 0.4));
                    lit.lineTo((float) (x + w * 0.3), (float) (y - rh * 0.4));
                }
                lit.close();
                double ww = 9 * scale, wh = 17 * scale, gx = 26 * scale, gy = 40 * scale;
                int cols = (int) Math.max(1, Math.floor((w - 12 * scale) / gx));
                double ox = x + (w - (cols - 1) * gx - ww) / 2;
                if (kind > 0.2 && kind < 0.45) {
                    double cx = x + w * (0.6 + rnd.next() * 0.15), cw = 9 * scale;
                    rect(row.roofs, cx, y - rh * 0.55 - 14 * scale, cx + cw, y - rh * 0.2);
                    rect(row.roofs, cx - 2 * scale, y - rh * 0.55 - 16 * scale, cx + cw + 2 * scale, y - rh * 0.55 - 12 * scale);
                    rect(row.all, cx, y - rh * 0.55 - 14 * scale, cx + cw, y);
                }
                for (double yy = y + 22 * scale; yy < Math.min(1080, y + depth); yy += gy) {
                    for (int c = 0; c < cols; c++) {
                        double r = rnd.next(), wx = ox + c * gx;
                        // Windows that blink in the design stay lit here: behind the glass one would not see them.
                        arch(r < 0.29 ? row.lit : row.dark, wx, yy, ww, wh);
                    }
                }
            }
            x += w + (rnd.next() < 0.25 ? 4 * scale : 0);
        }
        return row;
    }

    private static Built build(String key, int width, int height, boolean night, String accent) {
        Look L = new Look(accent, night);
        Built b = new Built();
        b.key = key;
        b.width = width;
        b.height = height;
        b.night = night;
        b.s = Math.max(width / (float) DESIGN_W, height / (float) DESIGN_H);
        b.ox = (width - DESIGN_W * b.s) / 2;
        b.oy = (height - DESIGN_H * b.s) / 2;
        b.baseColor = argb(L.base);
        b.swiftInk = argb(L.swift);
        Random grain = new Random(9);

        // The sky: from the deep base through the air to the horizon, and the town's glow rising behind it.
        b.base = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas sky = design(b.base, b);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new LinearGradient(0, 0, 0, 420, new int[] {argb(L.base), argb(L.air), argb(L.hor)},
                new float[] {0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        sky.drawRect(-200, -200, 2120, 1280, paint);
        paint.setShader(new RadialGradient(1010, 420, 900, new int[] {argb(L.glow, 0.5), argb(L.glow, 0.12), argb(L.glow, 0)},
                new float[] {0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        sky.drawRect(-200, -200, 2120, 1280, paint);
        paint.setShader(null);
        grain(b.base, grain);

        // Stars, by night only.
        Rng starRnd = new Rng(13);
        b.stars = new float[night ? 120 : 0][];
        for (int i = 0; i < 120; i++) {
            float x = Math.round(starRnd.next() * 1920), y = Math.round(starRnd.next() * 230);
            float r = (float) (Math.round((0.8 + starRnd.next() * 1.4) * 10) / 10.0);
            starRnd.next();
            if (night) {
                b.stars[i] = new float[] {x, y, r};
            }
        }

        // Clouds: terraces of pills over one flat underside, each on its own small picture so it can drift.
        b.clouds = new Bitmap[2];
        b.cloudAt = new RectF[2];
        cloud(b, L, 0, 1180, 216, new double[][] {{0, 520, 22}, {80, 300, 42}, {170, 150, 60}}, 0.28);
        cloud(b, L, 1, -120, 186, new double[][] {{0, 380, 20}, {60, 200, 38}}, 0.26);

        // Hills, the town, the far festoon and the cords of the near ones: drawn once, back to front.
        b.town = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas town = design(b.town, b);
        // The rows of houses in front are the slow part: they are drawn on layers of their own while the back is
        // drawn, then laid over it in their order. Same picture, about half the wait on the TCL's four cores.
        double[][] lower = {{47, 372, 30, 0.9, 0.2}, {53, 470, 36, 1.0, 0.4}, {59, 590, 40, 1.12, 0.6}, {61, 730, 44, 1.24, 0.8},
                {67, 890, 48, 1.36, 1.0}};
        int[][] groups = {{0, 1, 2}, {3, 4}};
        Bitmap[] layers = new Bitmap[groups.length];
        Thread[] workers = new Thread[groups.length];
        for (int g = 0; g < groups.length; g++) {
            Bitmap layer = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            int[] rows = groups[g];
            layers[g] = layer;
            workers[g] = new Thread(() -> {
                Canvas canvas = design(layer, b);
                for (int i : rows) {
                    double[] r = lower[i];
                    Row row = town((long) r[0], -60 - r[0], 1990, r[1], r[2], 100, 170, r[3], null, 150 * r[3]);
                    row.k = r[4];
                    drawRow(canvas, b, L, row, false);
                }
            }, "laterna-rows");
            workers[g].start();
        }
        hill(town, b, L, 0, 5, 226, 26, 0.0034, 1.3, 30);
        hill(town, b, L, 1, 7, 262, 22, 0.0047, 4.1, 40);

        Row far = town(31, -40, 1980, 286, 26, 70, 130, 0.8, new double[] {560, 740}, 120);
        landmarks(far);
        far.k = 0;
        drawRow(town, b, L, far, true);

        Festoon back = festoon(L, new double[] {-40, 282}, new double[] {900, 410}, new double[] {1980, 276}, 1.4,
                new double[] {0.04, 0.12, 0.2, 0.28, 0.36, 0.44, 0.52, 0.6, 0.68, 0.76, 0.84, 0.92}, 7, 1);
        drawCord(town, L, back);
        for (FestoonLantern l : back.lanterns) {
            int save = town.save();
            town.translate((float) l.x, (float) l.y);
            Paint halo = haloPaint(L, l);
            town.drawCircle(0, (float) l.cy, (float) (l.size * 3.4), halo);
            drawLantern(town, L, l, false, 1f);
            town.restoreToCount(save);
        }

        Canvas flat = new Canvas(b.town);
        for (int g = 0; g < workers.length; g++) {
            boolean joined = false;
            while (!joined) {
                try {
                    workers[g].join();
                    joined = true;
                } catch (InterruptedException e) {
                    // Keep waiting: the layer is needed whole.
                }
            }
            flat.drawBitmap(layers[g], 0, 0, null);
            layers[g].recycle();
        }

        Festoon near1 = festoon(L, new double[] {420, 30}, new double[] {1500, 336}, new double[] {2000, 64}, 2,
                new double[] {0.47, 0.55, 0.63, 0.71, 0.79, 0.87, 0.95}, 13, 2);
        Festoon near2 = festoon(L, new double[] {-60, -10}, new double[] {800, 330}, new double[] {1560, -40}, 2.6,
                new double[] {0.37, 0.445, 0.52, 0.595, 0.67, 0.745}, 22, 3);
        drawCord(town, L, near1);
        drawCord(town, L, near2);
        grain(b.town, grain);

        // The near lanterns: each on its own small picture with its cord, shadow, ribs and caps; it swings live.
        List<Lantern> lanterns = new ArrayList<>();
        for (Festoon f : new Festoon[] {near1, near2}) {
            for (FestoonLantern fl : f.lanterns) {
                lanterns.add(lantern(b, L, fl));
            }
        }
        b.lanterns = lanterns.toArray(new Lantern[0]);
        return b;
    }

    /** A canvas on a picture of the screen that draws in the design's units. */
    private static Canvas design(Bitmap bitmap, Built b) {
        Canvas canvas = new Canvas(bitmap);
        canvas.translate(b.ox, b.oy);
        canvas.scale(b.s, b.s);
        return canvas;
    }

    /**
     * A soft shadow of paper under a shape, as the design's blur of 10: drawn at a quarter of the size, blurred
     * there, and laid back at full size, which looks the same and costs a sixteenth.
     */
    private static void shadow(Canvas canvas, Built b, Path path, float dx, float dy, float sigma, double alpha) {
        RectF bounds = new RectF();
        path.computeBounds(bounds, true);
        float pad = sigma * 3;
        bounds.inset(-pad, -pad);
        bounds.offset(dx, dy);
        bounds.intersect(-100, -100, 2020, 1180);
        float q = b.s / 4f;
        int w = Math.max(1, (int) Math.ceil(bounds.width() * q)), h = Math.max(1, (int) Math.ceil(bounds.height() * q));
        Bitmap small = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8);
        Canvas c = new Canvas(small);
        c.scale(q, q);
        c.translate(-bounds.left + dx, -bounds.top + dy);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.BLACK);
        // The blur follows the canvas's scale: the radius in design units gives the design's blur at any size.
        float radius = Math.max(0.5f, (sigma - 0.5f) / 0.57735f);
        paint.setMaskFilter(new BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL));
        c.drawPath(path, paint);
        Paint lay = new Paint(Paint.FILTER_BITMAP_FLAG);
        lay.setColor(Color.BLACK);
        lay.setAlpha((int) Math.round(255 * alpha));
        canvas.drawBitmap(small, null, new RectF(bounds.left, bounds.top, bounds.left + w / q, bounds.top + h / q), lay);
        small.recycle();
    }

    private static void fill(Canvas canvas, Path path, int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        canvas.drawPath(path, paint);
    }

    private static void hill(Canvas canvas, Built b, Look L, int i, long seed, double base, double amp, double k,
                             double ph, int lights) {
        Path d = new Path();
        boolean first = true;
        for (int x = -60; x <= 1980; x += 20) {
            float y = (float) (Math.round((base + amp * Math.sin(x * k + ph) + amp * 0.4 * Math.sin(x * k * 2.7 + ph * 2)) * 10) / 10.0);
            if (first) {
                d.moveTo(x, y);
                first = false;
            } else {
                d.lineTo(x, y);
            }
        }
        d.lineTo(1980, 1100);
        d.lineTo(-60, 1100);
        d.close();
        shadow(canvas, b, d, 0, -8, 10, L.shadow * 0.45);
        fill(canvas, d, argb(mix(mix(L.deep, L.air, 0.6 - i * 0.12), L.hor, 0.85)));
        Rng rnd = new Rng(seed);
        Paint light = new Paint();
        for (int n = 0; n < lights; n++) {
            double x = rnd.next() * 1920;
            double y = base + amp + 10 + rnd.next() * 40;
            double o = 0.4 + rnd.next() * 0.6;
            light.setColor(argb(L.flame, o));
            canvas.drawRect((float) x, (float) y, (float) x + 3, (float) y + 3, light);
        }
    }

    /** The bell tower, the domed church on its drum and the cypresses, all in the far row. */
    private static void landmarks(Row far) {
        rect(far.walls, 984, 134, 1040, 1100);
        rect(far.walls, 978, 196, 1046, 206);
        rect(far.walls, 980, 134, 1044, 142);
        rect(far.shade, 1026, 134, 1040, 1100);
        rect(far.all, 978, 130, 1046, 1100);
        far.all.moveTo(980, 134);
        far.all.lineTo(1012, 78);
        far.all.lineTo(1044, 134);
        far.all.close();
        far.roofs.moveTo(976, 134);
        far.roofs.lineTo(1012, 78);
        far.roofs.lineTo(1048, 134);
        far.roofs.close();
        rect(far.roofs, 1010, 64, 1014, 78);
        far.roofLit.moveTo(976, 134);
        far.roofLit.lineTo(1012, 78);
        far.roofLit.lineTo(1012, 134);
        far.roofLit.close();
        arch(far.dark, 992, 150, 14, 38);
        arch(far.dark, 1018, 150, 14, 38);
        arch(far.dark, 1000, 226, 10, 22);
        arch(far.dark, 1004, 280, 10, 22);
        arch(far.lit, 995, 160, 8, 20);

        rect(far.walls, 560, 260, 740, 1100);
        rect(far.walls, 596, 196, 704, 262);
        rect(far.shade, 690, 196, 704, 262);
        rect(far.shade, 712, 260, 740, 1100);
        rect(far.all, 560, 196, 740, 1100);
        RectF dome = new RectF(590, 140, 710, 256);
        for (Path p : new Path[] {far.all, far.roofs}) {
            p.moveTo(590, 198);
            p.arcTo(dome, 180, 180, false);
            p.close();
        }
        rect(far.roofs, 642, 128, 658, 142);
        rect(far.roofs, 638, 140, 662, 144);
        far.roofs.moveTo(550, 262);
        far.roofs.lineTo(650, 236);
        far.roofs.lineTo(750, 262);
        far.roofs.close();
        far.roofLit.moveTo(590, 198);
        far.roofLit.arcTo(dome, 180, 90, false);
        far.roofLit.lineTo(650, 198);
        far.roofLit.close();
        far.roofLit.moveTo(550, 262);
        far.roofLit.lineTo(650, 236);
        far.roofLit.lineTo(650, 262);
        far.roofLit.close();
        for (int i = 0; i < 4; i++) {
            arch(far.dark, 608 + 24 * i, 212, 12, 30);
        }
        arch(far.dark, 632, 290, 36, 60);
        arch(far.lit, 632, 212, 12, 30);
        arch(far.lit, 656, 212, 12, 30);
        arch(far.lit, 638, 296, 24, 54);

        int[][] trees = {{1272, 182, 26}, {1306, 158, 30}, {1338, 196, 24}, {452, 214, 24}, {486, 192, 28}};
        for (int[] t : trees) {
            float cx = t[0], ty = t[1], w = t[2], by = 330;
            far.trees.moveTo(cx, ty);
            far.trees.cubicTo(cx + w * 0.55f, ty + 40, cx + w * 0.62f, by - 50, cx, by);
            far.trees.cubicTo(cx - w * 0.62f, by - 50, cx - w * 0.55f, ty + 40, cx, ty);
            far.trees.close();
            far.treesLit.moveTo(cx, ty);
            far.treesLit.cubicTo(cx - w * 0.55f, ty + 40, cx - w * 0.62f, by - 50, cx, by);
            far.treesLit.cubicTo(cx - w * 0.1f, by - 80, cx - w * 0.12f, ty + 60, cx, ty);
            far.treesLit.close();
        }
    }

    private static void drawRow(Canvas canvas, Built b, Look L, Row r, boolean trees) {
        double k = r.k;
        int[] wall = mix(mix(L.deep, L.air, 0.66 - k * 0.42), L.w2, 0.9);
        int[] roof = mix(mix(L.w3, L.w2, 0.5), mix(L.deep, L.air, 0.5), 0.55 - k * 0.2);
        shadow(canvas, b, r.all, 8, -10, 10, L.shadow * 0.7);
        fill(canvas, r.walls, argb(wall));
        fill(canvas, r.wallsB, argb(mix(wall, mix(L.air, L.flame, 0.7), 0.8)));
        fill(canvas, r.wallsC, argb(mix(wall, mix(L.w3, L.w2, 0.5), 0.72)));
        fill(canvas, r.shade, 0x3D000000);
        fill(canvas, r.roofs, argb(roof));
        fill(canvas, r.roofLit, argb(mix(roof, L.flame, 0.75)));
        fill(canvas, r.dark, argb(mix(wall, BLACK, 0.55)));
        fill(canvas, r.lit, argb(L.flame));
        if (trees) {
            fill(canvas, r.trees, argb(mix(L.deep, BLACK, 0.55)));
            fill(canvas, r.treesLit, argb(mix(mix(L.deep, L.air, 0.5), BLACK, 0.85)));
        }
    }

    private static final class FestoonLantern {
        double x, y, drop, rx, ry, cy, size;
        int index;
        int[] paper;
    }

    private static final class Festoon {
        double[] p0, p1, p2;
        double width;
        final List<FestoonLantern> lanterns = new ArrayList<>();
    }

    /** A festoon: a curve between two walls out of view, lanterns at chosen points along it (the design's festoon()). */
    private static Festoon festoon(Look L, double[] p0, double[] p1, double[] p2, double width, double[] ts, double size, int seed) {
        Festoon f = new Festoon();
        f.p0 = p0;
        f.p1 = p1;
        f.p2 = p2;
        f.width = width;
        int[][] papers = {mix(WHITE, L.g1, 0.3), L.g1, mix(L.g2, L.g1, 0.55)};
        Rng rnd = new Rng(seed);
        for (int i = 0; i < ts.length; i++) {
            double t = ts[i];
            FestoonLantern l = new FestoonLantern();
            l.x = (1 - t) * (1 - t) * p0[0] + 2 * (1 - t) * t * p1[0] + t * t * p2[0];
            l.y = (1 - t) * (1 - t) * p0[1] + 2 * (1 - t) * t * p1[1] + t * t * p2[1];
            l.size = size;
            l.drop = size * (0.6 + rnd.next() * 0.5);
            l.rx = size * (0.86 + rnd.next() * 0.2);
            l.ry = size * (1.05 + rnd.next() * 0.2);
            l.cy = l.drop + l.ry;
            l.index = i;
            l.paper = papers[(i + seed) % 3];
            f.lanterns.add(l);
        }
        return f;
    }

    private static void drawCord(Canvas canvas, Look L, Festoon f) {
        Paint cord = new Paint(Paint.ANTI_ALIAS_FLAG);
        cord.setStyle(Paint.Style.STROKE);
        cord.setStrokeWidth((float) f.width);
        cord.setStrokeCap(Paint.Cap.ROUND);
        cord.setColor(argb(L.cord));
        Path p = new Path();
        p.moveTo((float) f.p0[0], (float) f.p0[1]);
        p.quadTo((float) f.p1[0], (float) f.p1[1], (float) f.p2[0], (float) f.p2[1]);
        canvas.drawPath(p, cord);
    }

    private static Paint haloPaint(Look L, FestoonLantern l) {
        Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
        float r = (float) (l.size * 3.4);
        halo.setShader(new RadialGradient(0, (float) l.cy, r, new int[] {argb(L.flame, 0.55), argb(L.flame, 0.16), argb(L.flame, 0)},
                new float[] {0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        return halo;
    }

    /**
     * One paper lantern at its point of hanging: the cord, for a near one its soft shadow, the paper, the flame
     * glowing through it, for a near one the ribs, and the caps with the tassel.
     */
    private static void drawLantern(Canvas canvas, Look L, FestoonLantern l, boolean near, float scale) {
        float rx = (float) l.rx, ry = (float) l.ry, cy = (float) l.cy, drop = (float) l.drop, size = (float) l.size;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.6f);
        paint.setColor(argb(L.cord));
        canvas.drawLine(0, 0, 0, drop, paint);
        paint.setStyle(Paint.Style.FILL);
        if (near) {
            Paint shade = new Paint(Paint.ANTI_ALIAS_FLAG);
            shade.setColor(argb(BLACK, L.shadow * 0.6));
            shade.setMaskFilter(new BlurMaskFilter((4 - 0.5f) / 0.57735f, BlurMaskFilter.Blur.NORMAL));
            float sy = cy + size * 0.35f;
            canvas.drawOval(3 - rx, sy - ry, 3 + rx, sy + ry, shade);
        }
        paint.setColor(argb(l.paper));
        canvas.drawOval(-rx, cy - ry, rx, cy + ry, paint);
        Paint lamp = new Paint(Paint.ANTI_ALIAS_FLAG);
        RadialGradient gradient = new RadialGradient(0, 0, 1, new int[] {argb(L.flame), argb(L.flame, 0.25), argb(L.flame, 0)},
                new float[] {0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
        Matrix m = new Matrix();
        m.setScale(1.4f * rx, 1.4f * ry);
        m.postTranslate(-rx + 0.84f * rx, cy - ry + 0.8f * ry);
        gradient.setLocalMatrix(m);
        lamp.setShader(gradient);
        canvas.drawOval(-rx, cy - ry, rx, cy + ry, lamp);
        if (near) {
            Paint rib = new Paint(Paint.ANTI_ALIAS_FLAG);
            rib.setStyle(Paint.Style.STROKE);
            rib.setStrokeWidth(1.2f);
            rib.setColor(argb(mix(l.paper, L.w3, 0.55)));
            Path ribs = new Path();
            for (float u : new float[] {-0.55f, 0f, 0.55f}) {
                float yy = cy + ry * u, hw = (float) (rx * Math.sqrt(1 - u * u));
                ribs.moveTo(-hw, yy);
                ribs.quadTo(0, yy + ry * 0.16f, hw, yy);
            }
            ribs.moveTo(0, drop);
            ribs.quadTo(rx * 0.55f, cy, 0, cy + ry);
            ribs.moveTo(0, drop);
            ribs.quadTo(-rx * 0.55f, cy, 0, cy + ry);
            canvas.drawPath(ribs, rib);
        }
        float cw = rx * 0.5f, ch = Math.max(3, size * 0.2f);
        Path caps = new Path();
        rect(caps, -cw, drop - ch * 0.4, cw, drop + ch * 0.7);
        rect(caps, -cw, cy + ry - ch * 0.7, cw, cy + ry + ch * 0.4);
        caps.moveTo(-1, cy + ry + ch * 0.4f);
        caps.lineTo(1, cy + ry + ch * 0.4f);
        caps.lineTo(1.5f, cy + ry + size * 0.7f);
        caps.lineTo(-1.5f, cy + ry + size * 0.7f);
        caps.close();
        paint.setColor(argb(L.cap));
        canvas.drawPath(caps, paint);
    }

    /** A near lantern on its own picture at the screen's resolution, its point of hanging kept for the swing. */
    private static Lantern lantern(Built b, Look L, FestoonLantern fl) {
        Lantern l = new Lantern();
        l.x = (float) fl.x;
        l.y = (float) fl.y;
        l.cy = (float) fl.cy;
        l.halo = (float) (fl.size * 3.4);
        l.sway = fl.index % 4;
        l.glow = fl.index % 3;
        l.haloPaint = haloPaint(L, fl);
        float pad = 16;
        l.left = (float) (-fl.rx - pad);
        l.right = (float) (fl.rx + 3 + pad);
        l.top = -2;
        l.bottom = (float) Math.max(fl.cy + fl.ry + fl.size * 0.7, fl.cy + fl.size * 0.35 + fl.ry + pad) + 2;
        int w = Math.max(1, (int) Math.ceil((l.right - l.left) * b.s));
        int h = Math.max(1, (int) Math.ceil((l.bottom - l.top) * b.s));
        l.right = l.left + w / b.s;
        l.bottom = l.top + h / b.s;
        l.bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(l.bitmap);
        canvas.scale(b.s, b.s);
        canvas.translate(-l.left, -l.top);
        drawLantern(canvas, L, fl, true, b.s);
        return l;
    }

    private static void cloud(Built b, Look L, int i, double x, double y, double[][] tiers, double k) {
        Path d = new Path();
        double top = y;
        for (double[] t : tiers) {
            double x0 = x + t[0], x1 = x + t[0] + t[1], y0 = y - t[2];
            double r = (y - y0) / 2;
            d.moveTo((float) (x0 + r), (float) y);
            d.arcTo(new RectF((float) x0, (float) y0, (float) (x0 + 2 * r), (float) y), 90, 180, false);
            d.lineTo((float) (x1 - r), (float) y0);
            d.arcTo(new RectF((float) (x1 - 2 * r), (float) y0, (float) x1, (float) y), 270, 180, false);
            d.close();
            top = Math.min(top, y0);
        }
        int[] body = mix(mix(L.air, L.base, 0.55), L.w2, 0.85);
        RectF bounds = new RectF();
        d.computeBounds(bounds, true);
        bounds.inset(-40, -40);
        bounds.bottom += 12;
        int w = (int) Math.ceil(bounds.width() * b.s), h = (int) Math.ceil(bounds.height() * b.s);
        bounds.right = bounds.left + w / b.s;
        bounds.bottom = bounds.top + h / b.s;
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.scale(b.s, b.s);
        canvas.translate(-bounds.left, -bounds.top);
        shadow(canvas, b, d, 0, 12, 10, L.shadow * 0.5);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new LinearGradient(0, (float) top, 0, (float) y,
                new int[] {argb(mix(L.flame, body, k)), argb(mix(L.flame, body, k * 0.3)), argb(mix(body, L.base, 0.8))},
                new float[] {0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawPath(d, paint);
        b.clouds[i] = bitmap;
        b.cloudAt[i] = bounds;
    }

    /**
     * The grain of the paper over a picture, as the design's fine noise laid on at 14 % in the overlay mode: dark
     * tones get darker specks, light tones lighter ones. Clear parts of the picture stay clear.
     */
    /**
     * The film grain over a whole picture. The noise comes from a fixed run of values whose length is prime, so rows
     * never line up into a pattern, and the overlay from a table: a full screen takes a fraction of the time it took
     * with a random number and the arithmetic per point, which held the first screen back by seconds on the TCL.
     */
    private static void grain(Bitmap bitmap, Random random) {
        int w = bitmap.getWidth(), h = bitmap.getHeight();
        byte[] noise = new byte[NOISE_RUN];
        for (int i = 0; i < NOISE_RUN; i++) {
            noise[i] = (byte) random.nextInt(102);
        }
        int[] table = overlayTable();
        int[] row = new int[w];
        int at = 0;
        for (int y = 0; y < h; y++) {
            bitmap.getPixels(row, 0, w, 0, y, w, 1);
            for (int x = 0; x < w; x++) {
                int c = row[x];
                int a = c >>> 24;
                if (++at == NOISE_RUN) {
                    at = 0;
                }
                if (a == 0) {
                    continue;
                }
                int t = noise[at] << 8;
                row[x] = (a << 24) | (table[t | ((c >> 16) & 255)] << 16) | (table[t | ((c >> 8) & 255)] << 8) | table[t | (c & 255)];
            }
            bitmap.setPixels(row, 0, w, 0, y, w, 1);
        }
    }

    private static final int NOISE_RUN = 65521;
    private static int[] sOverlay;

    /** overlay(c, 77 + k) for every channel value c and noise step k, at k * 256 + c. */
    private static int[] overlayTable() {
        if (sOverlay == null) {
            int[] t = new int[102 * 256];
            for (int k = 0; k < 102; k++) {
                for (int c = 0; c < 256; c++) {
                    t[k * 256 + c] = overlay(c, 77 + k);
                }
            }
            sOverlay = t;
        }
        return sOverlay;
    }

    private static int overlay(int c, int n) {
        int o = c < 128 ? 2 * c * n / 255 : 255 - 2 * (255 - c) * (255 - n) / 255;
        return c + (o - c) * 14 / 100;
    }
}
