package com.liskovsoft.smartyoutubetv2.tv.util;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData;

import java.util.Random;

import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.WHITE;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.argb;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.deepen;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.design;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.grain;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.mix;

/**
 * Plain: Laterna's background without a motif, after Andito's (PicturePlain.kt). The plain surface of the mode, almost
 * black in the dark and almost white in the light mode, as a stack of five very large sheets of nearly the same grey,
 * each a step nearer to the eye. Of a sheet only its one long edge shows: by the soft shadow it throws on the sheet
 * below, and by a hair of light on the edge itself. A breath of the accent lies over all of them, so the glass has
 * something to hold. Under the shelf the tone of the nearest sheet settles over everything and calms it.
 * <p>
 * The OLED cut is the same stack in black: the deepest sheet pure black, the others a step of black above it each, no
 * breath and no shadow to speak of, only the edges as fine hairs in the accent. It stays dark in the light mode.
 * <p>
 * Unlike Andito's, nothing moves: the whole stack is one picture, drawn once. Units are the design's: 1920 by 1080.
 */
final class TvHomePlain {
    private TvHomePlain() {
    }

    /** One sheet: its long edge, the rest of its outline, its two shadows, its own faint gradient and its hair. */
    private static final class Paper {
        final Path edge;
        final Path shape;
        final float wideX, wideY, closeX, closeY, hair;
        final float[] run;

        Paper(Path edge, float[] rest, float wideX, float wideY, float closeX, float closeY, float[] run, float hair) {
            this.edge = edge;
            shape = new Path(edge);
            for (int i = 0; i < rest.length; i += 2) {
                shape.lineTo(rest[i], rest[i + 1]);
            }
            shape.close();
            this.wideX = wideX;
            this.wideY = wideY;
            this.closeX = closeX;
            this.closeY = closeY;
            this.run = run;
            this.hair = hair;
        }
    }

    private static Paper[] papers() {
        float[] belowAndRight = {-60f, 1140f, 1980f, 1140f, 1980f, -60f};
        Path first = new Path();
        // Around the clock: from the top in a wide bow down to the left edge.
        first.moveTo(960f, -60f);
        first.cubicTo(930f, 300f, 640f, 520f, -60f, 600f);
        Path second = new Path();
        // The same bow again, further out, across the middle of the screen.
        second.moveTo(1560f, -60f);
        second.cubicTo(1420f, 380f, 900f, 640f, -60f, 850f);
        Path corner = new Path();
        // A sheet from the upper right corner; its edge runs the other way and crosses the bow before it.
        corner.moveTo(1180f, -60f);
        corner.cubicTo(1300f, 180f, 1640f, 400f, 1980f, 470f);
        Path nearest = new Path();
        // The nearest sheet, from the right edge down to the left under the shelf. It lies over the corner sheet.
        nearest.moveTo(1980f, 330f);
        nearest.cubicTo(1650f, 520f, 1250f, 700f, 1050f, 780f);
        nearest.cubicTo(850f, 860f, 600f, 1000f, 420f, 1140f);
        return new Paper[] {
                new Paper(first, belowAndRight, -18f, -14f, -5f, -4f, new float[] {300f, 300f, 1920f, 1080f}, 1f),
                new Paper(second, belowAndRight, -18f, -14f, -5f, -4f, new float[] {700f, 400f, 1920f, 1080f}, 1f),
                new Paper(corner, new float[] {1980f, -60f}, -14f, 16f, -4f, 5f, new float[] {1920f, 0f, 1300f, 300f}, 0.6f),
                new Paper(nearest, new float[] {1980f, 1140f}, -16f, -16f, -4f, -5f, new float[] {1200f, 600f, 1920f, 1080f}, 1f)};
    }

    /** How high each sheet lies over the one below it: its shadows fall that much further, the wide one wider. */
    private static final float[] LIFT = {0.55f, 0.8f, 1f, 1.4f};
    /** How soft each sheet's wide and close shadow is, as Andito's artboard gives it (a spread). */
    private static final float[] WIDE_BLUR = {20f, 36f, 36f, 50f};
    private static final float[] CLOSE_BLUR = {4f, 4f, 7f, 10f};
    /** How much of the hair of light each edge gets: the deeper the sheet, the less. */
    private static final float[] HAIRS = {0.6f, 0.8f, 1f, 1f};

    /** The tones of one build: the plain grey of the mode, the steps around it and the breath of the accent. */
    private static final class Tones {
        boolean light, oled;
        int plain;
        float step, deepest, shadow;
        int breathLight, breathDeep, edge;

        int grey(float shift) {
            int r = Math.round(Math.max(0, Math.min(255, Color.red(plain) + shift * 255f)));
            int g = Math.round(Math.max(0, Math.min(255, Color.green(plain) + shift * 255f)));
            int b = Math.round(Math.max(0, Math.min(255, Color.blue(plain) + shift * 255f)));
            return Color.rgb(r, g, b);
        }
    }

    /**
     * The tones as Andito gives them (Look.kt): the plain grey of the mode, the evening's or the day's tint over the
     * accent for its breath. The OLED cut: black, a step of about one percent per sheet, the accent only on the edges.
     */
    private static Tones tones(String accent, boolean light, boolean oled) {
        Tones t = new Tones();
        t.light = light && !oled;
        t.oled = oled;
        int[] a = LaternaData.tones(accent);
        int[] tone0 = {(a[0] >> 16) & 255, (a[0] >> 8) & 255, a[0] & 255};
        int[] tone1 = {(a[1] >> 16) & 255, (a[1] >> 8) & 255, a[1] & 255};
        int[] tone2 = {(a[2] >> 16) & 255, (a[2] >> 8) & 255, a[2] & 255};
        if (oled) {
            t.plain = 0xFF000000;
            t.step = 0.016f;
            t.deepest = 0f;
            t.shadow = 0.5f;
            t.edge = argb(tone1);
            return t;
        }
        int[] tint = t.light ? new int[] {0x3B, 0x9D, 0xFF} : new int[] {0xE0, 0x50, 0x8C};
        int[] g1 = mix(tone0, tint, 0.92);
        int[] g3 = mix(tone2, tint, 0.90);
        if (t.light) {
            t.plain = 0xFFF9F9F9;
            t.step = 0.0072f;
            t.deepest = -0.0115f;
            t.shadow = 0.16f;
            t.breathLight = argb(mix(g1, WHITE, 0.42));
            t.breathDeep = argb(mix(g3, WHITE, 0.70));
        } else {
            t.plain = 0xFF202020;
            t.step = 0.012f;
            t.deepest = -0.0135f;
            t.shadow = 0.5f;
            t.breathLight = argb(g1);
            t.breathDeep = argb(deepen(g3, 0.34));
        }
        return t;
    }

    /** Builds the plain background, the stack as one picture over the whole screen; read from disk when it was kept. */
    static void build(TvHomeScene.Built b, String accent, boolean light, boolean oled, TvHomeScene.Layers layers) {
        Tones t = tones(accent, light, oled);
        b.night = false;
        b.swifts = false;
        b.plain = true;
        b.starAlpha = 0f;
        b.stars = new float[0][];
        b.clouds = new Bitmap[0];
        b.cloudAt = new android.graphics.RectF[0];
        b.lanterns = new TvHomeScene.Lantern[0];
        b.baseColor = t.grey(t.deepest);
        b.base = layers.load("plain", b.width, b.height);
        if (b.base != null) {
            return;
        }
        b.base = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888);
        Canvas canvas = design(b.base, b);
        // The deepest sheet, a little past the design's edges for screens of another shape.
        b.base.eraseColor(t.grey(t.deepest));
        breath(canvas, t);
        Paper[] papers = papers();
        for (int i = 0; i < papers.length; i++) {
            paper(canvas, t, papers[i], i);
        }
        calm(canvas, t);
        if (!oled) {
            // A fine grain breaks up the steps a wide gradient shows on a TV, as on the other backgrounds.
            grain(b.base, new Random(29));
        }
        layers.keep("plain", b.base);
    }

    /** The breath of the accent: its light tone from the upper left, its deep tone from the right. Not in the OLED cut. */
    private static void breath(Canvas canvas, Tones t) {
        if (t.oled) {
            return;
        }
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        field(canvas, paint, 0.12f, 0.08f, 1100f, t.breathLight, 0.22f);
        field(canvas, paint, 0.92f, 0.38f, 1200f, t.breathDeep, 0.20f);
    }

    private static void field(Canvas canvas, Paint paint, float x, float y, float radius, int color, float strength) {
        paint.setShader(new RadialGradient(1920f * x, 1080f * y, radius,
                new int[] {alpha(color, strength), alpha(color, strength * 0.5f), alpha(color, 0f)},
                new float[] {0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(-120f, -120f, 2040f, 1200f, paint);
    }

    /** Under the shelf, from y 780 down, the tone of the nearest sheet settles over everything. */
    private static void calm(Canvas canvas, Tones t) {
        int c = t.grey(t.deepest + 4 * t.step);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        paint.setShader(new LinearGradient(0f, 780f, 0f, 1080f, new int[] {alpha(c, 0f), alpha(c, 0.5f), alpha(c, 0.7f)},
                new float[] {0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(-120f, 780f, 2040f, 1200f, paint);
    }

    /** One sheet with its two shadows, its faint gradient, the breath of the accent on it and the light along its edge. */
    private static void paper(Canvas canvas, Tones t, Paper it, int index) {
        float up = LIFT[index];
        // Andito gives its blurs as a spread; Android wants a radius, about 1.7 times as much for the wide shadow.
        shadow(canvas, it.shape, it.wideX * up, it.wideY * up, WIDE_BLUR[index] * 61.5f / 36f, t.shadow * 0.9f * (0.75f + up * 0.3f));
        shadow(canvas, it.shape, it.closeX * up, it.closeY * up, CLOSE_BLUR[index] * 11f / 7f, t.shadow * 0.55f);
        // Each sheet one step above the one below it, running by a little more than half a step across itself.
        float tone = t.deepest + (index + 1) * t.step;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        paint.setShader(new LinearGradient(it.run[0], it.run[1], it.run[2], it.run[3],
                new int[] {t.grey(tone + t.step * 0.6f), t.grey(tone), t.grey(tone - t.step * 0.6f)}, null, Shader.TileMode.CLAMP));
        canvas.drawPath(it.shape, paint);

        canvas.save();
        canvas.clipPath(it.shape);
        breath(canvas, t);
        // The sheet lifts towards its edge: a wide soft band of light along it, strong on white paper and hardly
        // there on black, and on the edge itself a hair of light. The outline cuts both, so only their inner half shows.
        // In the OLED cut both are the accent, faint, so the stack shows as fine lines in it.
        Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(150f);
        int light = t.oled ? t.edge : Color.WHITE;
        line.setColor(alpha(light, t.oled ? 0.035f : t.light ? 0.55f : 0.05f));
        line.setMaskFilter(new BlurMaskFilter(68.5f, BlurMaskFilter.Blur.NORMAL));
        canvas.drawPath(it.edge, line);
        line.setMaskFilter(null);
        line.setStrokeWidth(t.oled ? 3f : 4f);
        line.setColor(alpha(light, (t.oled ? 0.55f : t.light ? 0.9f : 0.11f) * it.hair * HAIRS[index]));
        canvas.drawPath(it.edge, line);
        canvas.restore();
    }

    private static void shadow(Canvas canvas, Path path, float dx, float dy, float blur, float strength) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(alpha(Color.BLACK, Math.max(0f, Math.min(1f, strength))));
        paint.setMaskFilter(new BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL));
        canvas.save();
        canvas.translate(dx, dy);
        canvas.drawPath(path, paint);
        canvas.restore();
    }

    private static int alpha(int color, float share) {
        return (Math.round(Math.max(0f, Math.min(1f, share)) * 255) << 24) | (color & 0x00FFFFFF);
    }
}
