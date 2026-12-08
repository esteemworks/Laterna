package com.liskovsoft.smartyoutubetv2.tv.util;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.BLACK;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.WHITE;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.argb;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.design;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.fill;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.grain;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.k;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.mix;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.rect;

/**
 * Laterna's backgrounds in depth: the approach of the player's sample picture taken over for both motifs. Layers from
 * far to near, the farther the softer, bands of mist between them that part them like air, one light with a wide glow,
 * and calm towards the bottom, where the glass of the app lies.
 * <p>
 * The lanterns: a hill town with its bell tower and dome across a lake, two ridges behind it in the haze, the afterglow
 * of the sun behind the hills by evening, the moon and stars by night. A band of light lies on the water with short
 * glints, the shore's lights doubled in it, and one festoon hangs close in front, its lanterns swinging. The magic
 * lantern: the hall as rows of the audience seen from behind, the far ones small, pale and soft, the near ones large,
 * dark and sharp; the picture on the sheet is the one light, the lantern with its lanternist stands between the third
 * and the fourth row and throws its two beams through the haze. Each also comes as an OLED cut: the same layers in steps
 * of black with fine edges in the accent, only the lanterns, the windows or the picture in colour.
 * In the light mode (TvHomeGlass.light()) the lanterns in depth show a hazy day by the lake instead, the sun high and
 * white; the magic lantern and the OLED cuts keep their evening or night.
 * <p>
 * Drawn as the design (scene-depth.js) with the same random numbers. What stands is drawn once: the back, and for the
 * hall a front with the lantern and the two near rows. Each frame draws the stars and the glints, or the beams, the
 * slides and the dust in the beams. Units are the design's: 1920 by 1080.
 */
final class TvHomeDepth {
    private static final float DISC_X = 1040, DISC_Y = 190, DISC_R = 112;
    /** Where the hall's front picture begins: the lantern and the two rows in front of it lie below. */
    private static final float FRONT_TOP = 480;
    /** Below this the dust in the beams would cross the lantern: the beams start at its lenses. */
    private static final float MOTES_BOTTOM = 495;
    /** What is drawn of the design beyond its edges, for screens of another shape. */
    private static final float L0 = -120, T0 = -120, R0 = 2040, B0 = 1200;

    private TvHomeDepth() {
    }

    /** All that a background in depth draws each frame, built with it. */
    static final class Depth {
        boolean magica, oled;
        /** The matinee of the magic lantern in the light mode: its beams faint in the lit hall. */
        boolean day;
        Bitmap back, front;
        RectF frontAt;
        /** x, y, radius, alpha, breath (0 to 2). */
        float[][] stars = new float[0][];
        /** x, y, width, alpha, phase. */
        float[][] glints = new float[0][];
        int[] sun;
        TvHomeMagica.Pal pal;
        final Bitmap[] beams = new Bitmap[2];
        final RectF[] beamAt = new RectF[2];
        final Paint[] lensGlow = new Paint[2];
        float[][] lens;
        /** position along the beam, side (below 0 the upper lens), speed, radius. */
        float[][] motes = new float[0][];
    }

    /** The tones, from the hour and the accent as in the other backgrounds, or the OLED steps of black. */
    private static final class Pal {
        TvHomeScene.Look L;
        boolean oled;
        int[] skyTop, skyMid, horizon, sun, far, near, mist, water, edge, win;
        double glowA, mistA, winA;
        double[] edgeA;
    }

    private static Pal palette(String accent, boolean night, boolean day, boolean oled) {
        Pal P = new Pal();
        TvHomeScene.Look L = oled ? TvHomeScene.Look.oled(accent, night) : day ? TvHomeScene.Look.day(accent)
                : new TvHomeScene.Look(accent, night);
        P.L = L;
        P.oled = oled;
        if (oled) {
            P.skyTop = k(2);
            P.skyMid = k(5);
            P.horizon = k(night ? 9 : 12);
            P.sun = mix(L.lite, L.edge, 0.5);
            P.glowA = night ? 0.22 : 0.3;
            P.far = k(14);
            P.near = k(3);
            P.mist = L.edge;
            P.mistA = 0.05;
            P.water = k(2);
            P.edge = L.edge;
            P.edgeA = new double[] {0.10, 0.16, 0.22, 0.3, 0.38};
            P.win = mix(L.lite, L.edge, 0.4);
            P.winA = 0.5;
        } else {
            P.skyTop = mix(L.base, BLACK, 0.3);
            P.skyMid = mix(L.air, L.base, night ? 0.45 : 0.6);
            P.horizon = night ? mix(L.hor, L.air, 0.55) : mix(L.glow, L.hor, 0.5);
            P.sun = L.flame;
            P.glowA = night ? 0.7 : 0.95;
            P.far = mix(L.hor, L.air, 0.45);
            P.near = mix(L.ink, BLACK, 0.55);
            P.mist = night ? mix(L.w1, WHITE, 0.45) : mix(L.flame, WHITE, 0.4);
            P.mistA = 0.16;
            P.water = mix(L.base, BLACK, 0.5);
            P.edge = null;
            P.edgeA = new double[] {0, 0, 0, 0, 0};
            P.win = L.flame;
            P.winA = 0.85;
        }
        if (day && !oled) {
            // the day of the light mode: a pale sky, the sun high and white, the ridges light in the haze, the
            // water bright with the sky, the windows unlit
            P.skyTop = L.base;
            P.skyMid = L.air;
            P.horizon = L.hor;
            P.sun = new int[] {255, 250, 236};
            P.glowA = 0.55;
            P.far = mix(L.hor, L.base, 0.6);
            P.near = mix(mix(L.w3, new int[] {86, 104, 92}, 0.45), L.w4, 0.85);
            P.mist = WHITE;
            P.mistA = 0.28;
            P.water = mix(L.air, L.base, 0.45);
            P.win = L.flame;
            P.winA = 0.06;
        }
        return P;
    }

    // ----- building -----

    static void build(TvHomeScene.Built b, String accent, boolean night, boolean day, boolean oled, boolean magica,
                      TvHomeScene.Layers layers) {
        Depth d = new Depth();
        d.magica = magica;
        d.oled = oled;
        b.depth = d;
        b.show = null;
        b.swifts = false;
        b.swiftInk = 0;
        b.stars = new float[0][];
        b.clouds = new Bitmap[0];
        b.cloudAt = new RectF[0];
        b.lanterns = new TvHomeScene.Lantern[0];
        if (magica) {
            d.day = day;
            buildHall(b, d, accent, night, day, oled, layers);
        } else {
            buildLake(b, d, accent, night, day, oled, layers);
        }
    }

    /** The lanterns: a hill town across a lake, the festoon close in front. */
    private static void buildLake(TvHomeScene.Built b, Depth d, String accent, boolean night, boolean day,
                                  boolean oled, TvHomeScene.Layers layers) {
        Pal P = palette(accent, night, day, oled);
        TvHomeScene.Look L = P.L;
        TvHomeScene.Rng rng = new TvHomeScene.Rng(oled ? 29 : 31);
        // the light: the moon high by night, the sun high by day, by evening its glow low behind the ridges
        float sx = 1210, sy = night || day ? 150 : 318;
        b.baseColor = argb(P.skyTop);
        d.sun = P.sun;

        // stars only in the upper part of the sky, by night, never on the moon
        List<float[]> stars = new ArrayList<>();
        if (night) {
            double[] radii = {0.8, 1, 1.2, 1.6, 2};
            for (int i = 0; i < (oled ? 50 : 150); i++) {
                double x = rng.next() * 1920, y = rng.next() * 300, r = radii[(int) Math.floor(rng.next() * 5)];
                double o = 0.35 + rng.next() * 0.55;
                if (Math.hypot(x - sx, y - sy) > 90) {
                    stars.add(new float[] {(float) x, (float) y, (float) r, (float) (o * (oled ? 0.6 : 1)), i % 3});
                }
            }
        }
        d.stars = stars.toArray(new float[0][]);

        // the glints on the water under the light, swaying a little
        float wy = 612;
        TvHomeScene.Rng gr = new TvHomeScene.Rng(41);
        d.glints = new float[22][];
        for (int i = 0; i < 22; i++) {
            double yy = wy + 8 + i * i * 0.5, ww = 50 + gr.next() * 160;
            double x = sx - ww / 2 + (gr.next() - 0.5) * 50;
            d.glints[i] = new float[] {(float) x, (float) yy, (float) ww, (float) ((oled ? 0.26 : 0.38) - i * 0.015),
                    (float) (gr.next() * 6.28)};
        }

        // the festoon, nearest of all and sharp, hanging close in front; its lanterns swing live
        TvHomeScene.Festoon near = TvHomeScene.festoon(L, new double[] {-60, -30}, new double[] {880, 380},
                new double[] {1980, -40}, 2.4, new double[] {0.3, 0.38, 0.46, 0.54, 0.62, 0.7, 0.78}, 21, 2);
        List<TvHomeScene.Lantern> lanterns = new ArrayList<>();
        for (TvHomeScene.FestoonLantern fl : near.lanterns) {
            lanterns.add(TvHomeScene.lantern(b, L, fl));
        }
        b.lanterns = lanterns.toArray(new TvHomeScene.Lantern[0]);

        d.back = layers.load("dback", b.width, b.height);
        if (d.back != null) {
            return;
        }
        d.back = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888);
        Canvas c = design(d.back, b);
        skyAndLight(c, b, P, sx, sy, night ? 30 : 40, 600);

        // the far ridges: far to near, each one less soft, mist between them
        float[][] ridges = {{300, 64, 6}, {360, 54, 2.5f}};
        for (int i = 0; i < ridges.length; i++) {
            Ridge R = ridge(rng, ridges[i][0], ridges[i][1], 0.55, 6);
            layer(c, b, R.path, mix(P.far, P.near, 1 - i * 0.22), P.edge, P.edgeA[i], ridges[i][2]);
            if (i == 1 && !oled) {
                Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
                for (int j = 0; j < 26; j++) {
                    double x = rng.next() * 1920, y = R.at(x) + 8 + rng.next() * 14;
                    dot.setColor(argb(P.win, 0.35 + rng.next() * 0.3));
                    c.drawRect((float) x, (float) y, (float) (x + 2.5), (float) (y + 2.5), dot);
                }
            }
            mist(c, ridges[i][0] + 30, P.mist, P.mistA, 160);
        }

        // the town hill, nearer: a long hill whose crest carries the town; slightly soft
        Path[] town = town(new TvHomeScene.Rng(17), 780);
        layer(c, b, town[0], mix(P.far, P.near, 0.42), P.edge, P.edgeA[2], 1.2f);
        soft(c, b, town[1], argb(P.win, P.winA), 1.2f);

        // houses down the slope to the water, their lights doubled in it
        Ridge slope = ridge(new TvHomeScene.Rng(8), 540, 18, 0.5, 4);
        mist(c, 500, P.mist, P.mistA * 0.9, 160);
        layer(c, b, slope.path, mix(P.far, P.near, 0.2), P.edge, P.edgeA[3], 0);
        Paint light = new Paint(Paint.ANTI_ALIAS_FLAG);
        Path doubled = new Path();
        for (int i = 0; i < (oled ? 14 : 40); i++) {
            double x = 140 + rng.next() * 1640, y = slope.at(x) + 10 + rng.next() * (606 - slope.at(x) - 18);
            light.setColor(argb(P.win, P.winA * (0.5 + rng.next() * 0.5)));
            c.drawRect((float) x, (float) y, (float) (x + 3), (float) (y + 4), light);
            double ry = wy + (wy - y) * 0.9 + 4;
            rect(doubled, x - 3, ry, x + 6, ry + 2);
        }

        // the lake: flat and dark, the light's column on it, the shore's lights as short strokes under their places
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(argb(P.water));
        c.drawRect(L0, wy, R0, B0, paint);
        paint.setColor(argb(P.sun, oled ? 0.4 : 0.25));
        c.drawRect(L0, wy, R0, wy + 2, paint);
        Path column = new Path();
        column.addOval(new RectF(sx - 60, wy + 110 - 240, sx + 60, wy + 110 + 240), Path.Direction.CW);
        soft(c, b, column, argb(P.sun, oled ? 0.1 : 0.2), 40);
        soft(c, b, doubled, argb(P.win, P.winA * 0.35), 1.5f);

        // the near bank, our side: a dark rise with two cypresses at the left, calm and nearly flat
        Path bank = new Path();
        bank.moveTo(-20, 1100);
        bank.lineTo(-20, 900);
        bank.cubicTo(300, 880, 520, 940, 760, 1000);
        bank.lineTo(760, 1100);
        bank.close();
        for (float[] q : new float[][] {{150, 520, 34}, {215, 430, 28}}) {
            float qx = q[0], qh = q[1], qw = q[2], top = 900 - qh;
            bank.moveTo(qx, top);
            bank.cubicTo(qx + qw, top + qh * 0.3f, qx + qw * 1.05f, top + qh * 0.8f, qx, 940);
            bank.cubicTo(qx - qw * 1.05f, top + qh * 0.8f, qx - qw, top + qh * 0.3f, qx, top);
            bank.close();
        }
        layer(c, b, bank, P.near, P.edge, P.edgeA[4], 0);
        TvHomeScene.drawCord(c, L, near);
        if (!oled) {
            grain(d.back, new Random(19));
        }
        layers.keep("dback", d.back);
    }

    /** The sky from its top to the horizon, the wide glow of the one light, and the moon or the low sun itself. */
    private static void skyAndLight(Canvas c, TvHomeScene.Built b, Pal P, float sx, float sy, float sunR, float horizonY) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new LinearGradient(0, 0, 0, horizonY, new int[] {argb(P.skyTop), argb(P.skyMid), argb(P.horizon)},
                new float[] {0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(L0, T0, R0, B0, paint);
        paint.setShader(new RadialGradient(sx, sy, 0.45f * 1920, new int[] {argb(P.sun, P.glowA), argb(P.sun, P.glowA * 0.58),
                argb(P.sun, P.glowA * 0.13), argb(P.sun, 0)}, new float[] {0f, 0.08f, 0.4f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(L0, T0, R0, B0, paint);
        if (sunR > 0) {
            Path disc = new Path();
            disc.addCircle(sx, sy, sunR, Path.Direction.CW);
            soft(c, b, disc, argb(P.oled ? P.L.lite : P.sun, P.oled ? 0.55 : 0.92), 2.5f);
        }
    }

    /** The town hill: a broad mound whose top is the town's highest point, its slopes running out to both sides. */
    private static double hill(double x) {
        return 470 - (470 - 250) * Math.exp(-Math.pow((x - 780) / 400, 2)) + 6 * Math.sin(x * 0.009 + 1) + 3 * Math.sin(x * 0.023);
    }

    /** The hill with the houses stepping down both slopes, the bell tower and the dome at the top; and the lit windows. */
    private static Path[] town(TvHomeScene.Rng rng, double cx) {
        Path p = new Path(), lit = new Path();
        p.moveTo(-20, 1100);
        for (int x = -20; x <= 1940; x += 10) {
            p.lineTo(x, (float) hill(x));
        }
        p.lineTo(1940, 1100);
        p.close();
        double x = cx - 520;
        while (x < cx + 470) {
            double w = 30 + rng.next() * 28, ground = Math.max(hill(x), hill(x + w));
            double near = Math.exp(-Math.pow((x + w / 2 - cx) / 300, 2));
            double hgt = 26 + near * 22 + rng.next() * 14, y = ground - hgt, rh = w * (rng.next() < 0.5 ? 0.26 : 0.15);
            rect(p, x, y, x + w, ground + 30);
            p.moveTo((float) (x - 3), (float) y);
            p.lineTo((float) (x + w / 2), (float) (y - rh));
            p.lineTo((float) (x + w + 3), (float) y);
            p.close();
            for (double yy = y + 10; yy < ground - 4; yy += 18) {
                for (double wx = x + 6; wx < x + w - 7; wx += 13) {
                    if (rng.next() < 0.32) {
                        rect(lit, wx, yy, wx + 4, yy + 6);
                    }
                }
            }
            x += w + (rng.next() < 0.3 ? 6 + rng.next() * 14 : 0);
        }
        double tx = cx + 50, tg = hill(tx + 20) - 40, ty = tg - 150;
        rect(p, tx, ty, tx + 40, tg + 40);
        p.moveTo((float) (tx - 4), (float) ty);
        p.lineTo((float) (tx + 20), (float) (ty - 52));
        p.lineTo((float) (tx + 44), (float) ty);
        p.close();
        rect(p, tx + 18.5, ty - 66, tx + 21.5, ty - 50);
        rect(lit, tx + 15, ty + 14, tx + 25, ty + 34);
        double dx = cx - 200, dg = hill(dx) - 30, dy = dg - 80;
        rect(p, dx - 70, dy, dx + 70, dg + 40);
        rect(p, dx - 44, dy - 46, dx + 44, dy + 2);
        p.moveTo((float) (dx - 44), (float) (dy - 44));
        p.arcTo(new RectF((float) (dx - 44), (float) (dy - 90), (float) (dx + 44), (float) (dy + 2)), 180, 180, false);
        p.close();
        rect(p, dx - 4, dy - 104, dx + 4, dy - 86);
        for (int i = 0; i < 3; i++) {
            rect(lit, dx - 26 + i * 20, dy - 34, dx - 20 + i * 20, dy - 18);
        }
        for (double[] q : new double[][] {{dx - 112, 110}, {dx - 92, 140}, {tx + 96, 120}, {cx + 330, 90}}) {
            float qx = (float) q[0], qh = (float) q[1], top = (float) (hill(qx) - 20 - qh);
            p.moveTo(qx, top);
            p.cubicTo(qx + 12, top + qh * 0.3f, qx + 13, top + qh * 0.8f, qx, top + qh + 30);
            p.cubicTo(qx - 13, top + qh * 0.8f, qx - 12, top + qh * 0.3f, qx, top);
            p.close();
        }
        return new Path[] {p, lit};
    }

    /** The magic lantern: the hall in layers, from the lit sheet far off to the gallery rail close by. */
    private static void buildHall(TvHomeScene.Built b, Depth d, String accent, boolean night, boolean day, boolean oled,
                                  TvHomeScene.Layers layers) {
        Pal P = palette(accent, night, false, oled);
        TvHomeScene.Look L = P.L;
        // the hall's tones as in the other magic lantern (TvHomeMagica.build), from the look of the hour
        TvHomeScene.Look N = new TvHomeScene.Look(accent, night);
        int[] warm = mix(N.w1, N.w4, 0.6);
        int[] mLamp = night ? mix(WHITE, N.w1, 0.62) : mix(WHITE, mix(warm, new int[] {255, 200, 130}, 0.5), 0.55);
        int[] mWallTop = mix(N.base, BLACK, 0.45);
        int[] mWall = mix(mix(N.deep, N.base, 0.45), N.air, 0.8);
        int[] mCurtain = TvHomeScene.deepen(N.g2, night ? 0.62 : 0.52);
        int[] mCloth = mix(mix(N.air, WHITE, 0.6), N.base, 0.42);
        int[] mBrass = mix(mix(N.w1, new int[] {214, 170, 96}, 0.4), N.deep, 0.5);
        int[] mTin = mix(mix(N.deep, N.base, 0.5), BLACK, 0.55);
        int[] mWood = mix(mix(N.w3, new int[] {90, 52, 30}, 0.5), BLACK, 0.55);
        if (day) {
            // the matinee, as in the other magic lantern (TvHomeMagica.build): the house lights up
            mLamp = mix(WHITE, new int[] {255, 232, 196}, 0.55);
            mWallTop = mix(new int[] {240, 232, 226}, N.g2, 0.92);
            mWall = mix(WHITE, mWallTop, 0.4);
            mCurtain = TvHomeScene.deepen(N.g2, 0.3);
            mCloth = mix(WHITE, mWall, 0.75);
            mBrass = mix(new int[] {214, 170, 96}, WHITE, 0.85);
            mTin = mix(new int[] {118, 116, 124}, N.g2, 0.85);
            mWood = mix(new int[] {170, 120, 84}, WHITE, 0.85);
            P.far = mix(mix(mCurtain, mWall, 0.3), mWall, 0.5);
            // the near rows in the lit hall: a dusty rose of the upholstery, not the dark of the evening
            P.near = mix(mix(mCurtain, new int[] {90, 70, 76}, 0.6), WHITE, 0.75);
            P.mist = mix(WHITE, mWall, 0.6);
            P.mistA = 0.18;
        } else if (!oled) {
            // in the dark hall the far rows are lit only by what the sheet throws back: dimmer than the hazy hills outside
            P.far = mix(mix(mWall, BLACK, 0.35), mLamp, 0.86);
            P.mist = mix(mLamp, WHITE, 0.6);
            P.mistA = 0.1;
        }
        int[] lamp = oled ? mix(L.lite, L.edge, 0.5) : mLamp;
        d.sun = lamp;
        d.pal = TvHomeMagica.palette(N, mLamp);
        b.baseColor = oled ? 0xFF000000 : argb(day ? mWallTop : mix(mWallTop, BLACK, 0.35));

        float lx = 1040, ly = 600;
        d.lens = new float[][] {{lx - 8, ly - 86}, {lx + 8, ly - 86}};
        for (int i = 0; i < 2; i++) {
            beam(b, d, i, lamp);
            Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
            glow.setShader(new RadialGradient(d.lens[i][0], d.lens[i][1], 40, new int[] {argb(lamp, day ? 0.6 : 0.95), argb(lamp, day ? 0.2 : 0.4), argb(lamp, 0)},
                    new float[] {0f, 0.3f, 1f}, Shader.TileMode.CLAMP));
            glow.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SCREEN));
            d.lensGlow[i] = glow;
        }
        TvHomeScene.Rng mr = new TvHomeScene.Rng(71);
        d.motes = new float[oled ? 0 : 70][];
        for (int i = 0; i < 70; i++) {
            double u0 = mr.next(), side = mr.next() < 0.5 ? -mr.next() : mr.next(), sp = 0.3 + mr.next() * 0.7, r = 0.8 + mr.next() * 1.6;
            if (!oled) {
                d.motes[i] = new float[] {(float) u0, (float) side, (float) sp, (float) r};
            }
        }

        // the picture over the beams: the screen from FRONT_TOP in design units down, in the screen's own pixels
        int frontH = Math.max(1, Math.min(b.height, (int) Math.ceil(b.height - b.oy - FRONT_TOP * b.s)));
        d.frontAt = new RectF(-b.ox / b.s, FRONT_TOP, (b.width - b.ox) / b.s, FRONT_TOP + frontH / b.s);
        d.back = layers.load("dback", b.width, b.height);
        d.front = d.back != null ? layers.load("dfront", b.width, frontH) : null;
        if (d.front != null) {
            return;
        }
        d.back = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888);
        d.front = Bitmap.createBitmap(b.width, frontH, Bitmap.Config.ARGB_8888);
        Canvas c = design(d.back, b);
        Canvas f = new Canvas(d.front);
        f.translate(b.ox, -FRONT_TOP * b.s);
        f.scale(b.s, b.s);

        // the end wall in the dark, the sheet lit by the picture on it: the one light of the hall
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        int[] wall = oled ? k(4) : day ? mWallTop : mix(mWallTop, BLACK, 0.35);
        int[] wall2 = oled ? k(8) : day ? mix(mWall, BLACK, 0.9) : mix(mWall, BLACK, 0.45);
        paint.setShader(new LinearGradient(0, 0, 0, 700, argb(wall), argb(wall2), Shader.TileMode.CLAMP));
        c.drawRect(L0, T0, R0, B0, paint);
        paint.setShader(new RadialGradient(DISC_X, DISC_Y, 0.45f * 1920, new int[] {argb(lamp, oled ? 0.3 : day ? 0.3 : 0.75),
                argb(lamp, oled ? 0.16 : day ? 0.12 : 0.42), argb(lamp, oled ? 0.04 : day ? 0.02 : 0.1), argb(lamp, 0)}, new float[] {0f, 0.08f, 0.4f, 1f},
                Shader.TileMode.CLAMP));
        c.drawRect(L0, T0, R0, B0, paint);
        paint.setShader(null);

        // the far layer, soft: the stage with the sheet between drapes, the pelmet, the pilasters of the side walls
        Path cloth = new Path();
        rect(cloth, 770, 40, 1310, 370);
        soft(c, b, cloth, argb(oled ? k(20) : day ? mCloth : mix(mCloth, BLACK, 0.25)), 6);
        int[] curtain = oled ? k(10) : day ? mix(mCurtain, WHITE, 0.85) : mix(mCurtain, BLACK, 0.5);
        layer(c, b, drape(560, 820, 790), curtain, P.edge, P.edgeA[0], 6);
        layer(c, b, drape(1520, 1260, 1290), curtain, P.edge, P.edgeA[0], 6);
        Path pelmet = new Path();
        rect(pelmet, 520, 0, 1560, 52);
        soft(c, b, pelmet, argb(oled ? k(7) : day ? mix(mCurtain, BLACK, 0.85) : mix(mCurtain, BLACK, 0.3)), 6);
        Path stage = new Path();
        rect(stage, 540, 392, 1540, 414);
        soft(c, b, stage, argb(oled ? k(9) : day ? mix(mWood, BLACK, 0.8) : mix(mWood, BLACK, 0.1)), 6);
        Path pilasters = new Path();
        for (float x : new float[] {380, 1660, 160, 1880}) {
            rect(pilasters, x - 24, 0, x + 24, 600);
        }
        soft(c, b, pilasters, argb(oled ? k(7) : day ? mix(mWall, WHITE, 0.8) : mix(mWall, BLACK, 0.5)), 6);
        mist(c, 400, P.mist, P.mistA * 0.8, 200);

        // the audience, row by row from far to near: smaller, paler and softer far off, dark and sharp close by. The
        // rows behind the lantern go on the back picture; the lantern and the two rows in front of it on the front one.
        TvHomeScene.Rng rng = new TvHomeScene.Rng(oled ? 61 : 67);
        float[][] rows = {{440, 12, 3}, {486, 16, 2}, {548, 22, 1.2f}, {636, 31, 0.5f}, {760, 44, 0}};
        for (int i = 0; i < rows.length; i++) {
            if (i == 3) {
                lantern(f, lx, ly, oled ? k(10) : mTin, oled ? L.edge : mBrass, lamp, oled ? L.edge : null, oled);
            }
            Canvas on = i < 3 ? c : f;
            Path row = headRow(rng, rows[i][0], rows[i][1]);
            int[] body = mix(P.near, P.far, 0.15 + 0.85 * i / (rows.length - 1));
            layer(on, b, row, body, P.edge, P.edgeA[Math.min(4, i)], rows[i][2]);
            if (i < rows.length - 1) {
                mist(on, rows[i][0] + rows[i][1] * 1.6f, P.mist, P.mistA * (1 - i * 0.12), 140);
            }
        }
        // the gallery rail at the bottom, nearest of all
        paint.setColor(argb(oled ? k(2) : day ? mix(mWood, BLACK, 0.7) : mix(P.near, BLACK, 0.4)));
        f.drawRect(L0, 952, R0, B0, paint);
        paint.setColor(argb(oled ? L.edge : mBrass, oled ? 0.35 : 0.5));
        f.drawRect(L0, 952, R0, 954, paint);
        if (!oled) {
            grain(d.back, new Random(7));
        }
        layers.keep("dback", d.back);
        layers.keep("dfront", d.front);
    }

    /** A drape from the pelmet down to the stage, gathered towards the sheet. */
    private static Path drape(float x0, float x1, float inner) {
        Path p = new Path();
        float dir = x1 > x0 ? -1 : 1;
        p.moveTo(x0, 20);
        p.lineTo(x1, 20);
        p.cubicTo(inner, 160, inner + 30 * dir, 300, x1 + 60 * dir, 400);
        p.lineTo(x0, 400);
        p.close();
        return p;
    }

    /** A row of the audience from behind: the shoulders as one band, heads of unequal size, now and then a hat. */
    private static Path headRow(TvHomeScene.Rng rng, double y, double s) {
        Path p = new Path();
        double x0 = -60, x1 = 1980;
        rect(p, x0, y + 0.9 * s, x1, 1100);
        for (double x = x0 + rng.next() * s; x < x1; x += s * (2.2 + rng.next() * 1.6)) {
            if (rng.next() < 0.12) {
                x += s * 1.5;
                continue;
            }
            double z = 0.82 + rng.next() * 0.3, hx = x + (rng.next() - 0.5) * 0.6 * s, hy = y - (rng.next() - 0.3) * 0.5 * s;
            s *= z;
            p.addOval(new RectF((float) (hx - 1.9 * s), (float) (y + 0.5 * s), (float) (hx + 1.9 * s), (float) (y + 2.3 * s)),
                    Path.Direction.CW);
            p.addOval(new RectF((float) (hx - 0.6 * s), (float) (hy - 0.7 * s), (float) (hx + 0.6 * s), (float) (hy + 0.7 * s)),
                    Path.Direction.CW);
            if (rng.next() < 0.18) {
                p.moveTo((float) (hx - 0.85 * s), (float) (hy - 0.35 * s));
                p.quadTo((float) hx, (float) (hy - 1.15 * s), (float) (hx + 0.85 * s), (float) (hy - 0.35 * s));
                p.lineTo((float) (hx + 1.1 * s), (float) (hy - 0.25 * s));
                p.lineTo((float) (hx - 1.1 * s), (float) (hy - 0.25 * s));
                p.close();
            }
            s /= z;
        }
        return p;
    }

    /**
     * The lantern on its table in the aisle, seen from behind and above: the lamp house with its chimney, the two lens
     * tubes reaching forward (up in the picture), the table, and the lanternist beside it.
     */
    private static void lantern(Canvas f, float lx, float ly, int[] body, int[] brass, int[] lamp, int[] edge, boolean oled) {
        Path lan = new Path();
        lan.addRoundRect(new RectF(lx - 44, ly - 60, lx + 44, ly + 18), 10, 10, Path.Direction.CW);
        rect(lan, lx - 9, ly - 96, lx + 9, ly - 58);
        rect(lan, lx - 15, ly - 104, lx + 15, ly - 94);
        rect(lan, lx - 12, ly - 84, lx - 3, ly - 58);
        rect(lan, lx + 3, ly - 84, lx + 12, ly - 58);
        rect(lan, lx - 70, ly + 18, lx + 70, ly + 30);
        rect(lan, lx - 62, ly + 30, lx - 54, ly + 140);
        rect(lan, lx + 54, ly + 30, lx + 62, ly + 140);
        TvHomeMagica.person(lan, lx + 118, ly + 18, 30, 0);
        if (edge != null) {
            int save = f.save();
            f.translate(0, -1.6f);
            fill(f, lan, argb(edge, 0.5));
            f.restoreToCount(save);
        }
        fill(f, lan, argb(body));
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(argb(brass, oled ? 0.7 : 0.85));
        f.drawRect(lx - 44, ly - 60, lx + 44, ly - 57, paint);
        f.drawRect(lx - 70, ly + 18, lx + 70, ly + 20, paint);
        f.drawRect(lx - 15, ly - 104, lx + 15, ly - 102, paint);
        paint.setColor(argb(lamp, oled ? 0.35 : 0.5));
        f.drawRect(lx - 30, ly - 30, lx + 30, ly - 26, paint);
    }

    /** A beam from a lens to the round of the picture, soft and sharp together, at full power on a picture of its own. */
    private static void beam(TvHomeScene.Built b, Depth d, int i, int[] lamp) {
        float lx = d.lens[i][0], ly = d.lens[i][1];
        float dx = DISC_X - lx, dy = DISC_Y - ly, len = (float) Math.hypot(dx, dy), px = -dy / len, py = dx / len;
        Path p = new Path();
        p.moveTo(lx + px * 9, ly + py * 9);
        p.lineTo(DISC_X + px * DISC_R, DISC_Y + py * DISC_R);
        p.lineTo(DISC_X - px * DISC_R, DISC_Y - py * DISC_R);
        p.lineTo(lx - px * 9, ly - py * 9);
        p.close();
        RectF at = new RectF();
        p.computeBounds(at, true);
        at.inset(-60, -60);
        int w = (int) Math.ceil(at.width() * b.s), h = (int) Math.ceil(at.height() * b.s);
        at.right = at.left + w / b.s;
        at.bottom = at.top + h / b.s;
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bitmap);
        c.scale(b.s, b.s);
        c.translate(-at.left, -at.top);
        double a = d.oled ? 0.45 : 1;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new LinearGradient(lx, ly, DISC_X, DISC_Y, argb(lamp, 0.3 * a), argb(lamp, 0.06 * a), Shader.TileMode.CLAMP));
        paint.setMaskFilter(new BlurMaskFilter((18 - 0.5f) / 0.57735f, BlurMaskFilter.Blur.NORMAL));
        c.drawPath(p, paint);
        paint.setMaskFilter(null);
        paint.setShader(new LinearGradient(lx, ly, DISC_X, DISC_Y, new int[] {argb(lamp, 0.3 * a), argb(lamp, 0.12 * a),
                argb(lamp, 0.08 * a)}, new float[] {0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(p, paint);
        d.beams[i] = bitmap;
        d.beamAt[i] = at;
    }

    // ----- the parts -----

    /** A ridge of summed sine waves, as the sample picture's: six octaves, each smaller by the roughness. */
    private static final class Ridge {
        final Path path = new Path();
        final float[] top = new float[197];

        float at(double x) {
            int i = (int) Math.max(0, Math.min(top.length - 1, Math.round((x + 20) / 10)));
            return top[i];
        }
    }

    private static Ridge ridge(TvHomeScene.Rng rng, double y, double amp, double rough, int n) {
        double[] ph = new double[n], fr = new double[n];
        for (int i = 0; i < n; i++) {
            ph[i] = rng.next() * 6.28;
            fr[i] = (i + 1) * (0.6 + rng.next() * 0.8);
        }
        Ridge R = new Ridge();
        R.path.moveTo(-20, 1100);
        int j = 0;
        for (int x = -20; x <= 1940; x += 10, j++) {
            double v = 0;
            for (int i = 0; i < n; i++) {
                v += Math.sin(x / 1920.0 * Math.PI * 2 * fr[i] + ph[i]) * Math.pow(rough, i);
            }
            float yy = (float) (y - v * amp);
            R.path.lineTo(x, yy);
            R.top[j] = yy;
        }
        R.path.lineTo(1940, 1100);
        R.path.close();
        return R;
    }

    /** A band of mist: clear, then up to [peak], then clear again, [h] high, as in the sample picture. */
    private static void mist(Canvas c, float y, int[] color, double peak, float h) {
        Paint paint = new Paint();
        paint.setShader(new LinearGradient(0, y - h / 2, 0, y + h / 2, new int[] {argb(color, 0), argb(color, peak), argb(color, 0)},
                new float[] {0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(L0, y - h / 2, R0, y + h / 2, paint);
    }

    /** A shape in its colour, softened as given, and for the OLED cut a fine edge in the accent along its top first. */
    private static void layer(Canvas c, TvHomeScene.Built b, Path path, int[] body, int[] edge, double edgeA, float sigma) {
        if (edge != null && edgeA > 0) {
            int save = c.save();
            c.translate(0, -1.6f);
            soft(c, b, path, argb(edge, edgeA), sigma);
            c.restoreToCount(save);
        }
        soft(c, b, path, argb(body), sigma);
    }

    /**
     * A shape in a colour, as the design's blur of [sigma]. Drawn on a picture of its own, smaller the softer it is,
     * blurred there and laid back at full size, which looks the same and costs a fraction. For canvases in design units.
     */
    private static void soft(Canvas c, TvHomeScene.Built b, Path path, int color, float sigma) {
        if (sigma <= 0) {
            fill(c, path, color);
            return;
        }
        RectF bounds = new RectF();
        path.computeBounds(bounds, true);
        float pad = sigma * 3;
        bounds.inset(-pad, -pad);
        if (!bounds.intersect(L0, T0, R0, B0)) {
            return;
        }
        float q = b.s / Math.max(1f, Math.min(4f, sigma / 2f));
        int w = Math.max(1, (int) Math.ceil(bounds.width() * q)), h = Math.max(1, (int) Math.ceil(bounds.height() * q));
        Bitmap small = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8);
        Canvas s = new Canvas(small);
        s.scale(q, q);
        s.translate(-bounds.left, -bounds.top);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.BLACK);
        // The blur follows the canvas's scale: the radius in design units gives the design's blur at any size.
        paint.setMaskFilter(new BlurMaskFilter(Math.max(0.5f, (sigma - 0.5f) / 0.57735f), BlurMaskFilter.Blur.NORMAL));
        s.drawPath(path, paint);
        Paint lay = new Paint(Paint.FILTER_BITMAP_FLAG);
        lay.setColor(color);
        c.drawBitmap(small, null, new RectF(bounds.left, bounds.top, bounds.left + w / q, bounds.top + h / q), lay);
        small.recycle();
    }

    // ----- each frame -----

    /** Draws a background in depth in two parts, the slow and the quick, in design units. Paints are kept. */
    static final class Drawer {
        private final Paint mBitmap = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        private final Paint mScreen = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF mDst = new RectF();
        private final TvHomeMagica.Drawer mSlides = new TvHomeMagica.Drawer();
        private static final float[] PERIODS = {5f, 7f, 9f}, DELAYS = {0f, 3f, 5f};

        Drawer() {
            mScreen.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SCREEN));
        }

        /**
         * The slow part: the back, and over it the stars twinkling and the glints on the water; or the beams of the
         * lantern, the lantern with the near rows, and the glow of its lenses.
         */
        void drawSlow(Canvas canvas, TvHomeScene.Built b, float t) {
            Depth d = b.depth;
            mDst.set(-b.ox / b.s, -b.oy / b.s, (b.width - b.ox) / b.s, (b.height - b.oy) / b.s);
            canvas.drawBitmap(d.back, null, mDst, mBitmap);
            if (d.magica) {
                float upper = TvHomeMagica.Drawer.upperAt(t), flick = TvHomeMagica.Drawer.flick(t);
                float power = d.day ? 0.45f : 1f;
                float[] powers = {upper * flick * power, (1 - upper) * flick * power};
                for (int i = 0; i < 2; i++) {
                    if (powers[i] > 0.01f) {
                        mScreen.setAlpha(Math.round(255 * Math.min(1, powers[i])));
                        canvas.drawBitmap(d.beams[i], null, d.beamAt[i], mScreen);
                    }
                }
                canvas.drawBitmap(d.front, null, d.frontAt, mBitmap);
                for (int i = 0; i < 2; i++) {
                    if (powers[i] > 0.01f) {
                        float lx = d.lens[i][0], ly = d.lens[i][1];
                        d.lensGlow[i].setAlpha(Math.round(255 * Math.min(1, powers[i])));
                        canvas.drawRect(lx - 44, ly - 44, lx + 44, ly + 44, d.lensGlow[i]);
                    }
                }
                return;
            }
            mFill.setShader(null);
            for (float[] s : d.stars) {
                int k = (int) s[4];
                float breath = 0.65f + 0.35f * (float) Math.cos(2 * Math.PI * (t + DELAYS[k]) / PERIODS[k]);
                mFill.setColor(argb(WHITE, Math.max(0, Math.min(1, s[3] * breath))));
                canvas.drawCircle(s[0], s[1], s[2], mFill);
            }
            for (float[] g : d.glints) {
                if (g[3] > 0) {
                    float x = g[0] + 8 * (float) Math.sin(t * 0.6 + g[4]);
                    mFill.setColor(argb(d.sun, g[3]));
                    canvas.drawRect(x, g[1], x + g[2], g[1] + 2, mFill);
                }
            }
        }

        /** What moves quickly: the painted slides on the sheet and the dust drifting up the beams. */
        void drawQuick(Canvas canvas, TvHomeScene.Built b, float t) {
            Depth d = b.depth;
            if (!d.magica) {
                return;
            }
            int k = TvHomeMagica.Drawer.slideAt(t);
            float w = TvHomeMagica.Drawer.fadeAt(t), upper = TvHomeMagica.Drawer.upperAt(t), flick = TvHomeMagica.Drawer.flick(t);
            mSlides.slide(canvas, d.pal, k, t, flick);
            if (w > 0) {
                mSlides.slide(canvas, d.pal, (k + 1) % 4, t, w * flick);
            }
            if (d.motes.length == 0) {
                return;
            }
            int save = canvas.save();
            canvas.clipRect(-10000, -10000, 10000, MOTES_BOTTOM);
            mFill.setShader(null);
            for (float[] m : d.motes) {
                float u = (m[0] + t * m[2] * 0.06f) % 1f, side = m[1];
                float[] lens = d.lens[side < 0 ? 0 : 1];
                float q = 0.06f + u * 0.86f;
                float x = lens[0] + (DISC_X - lens[0]) * q + side * (10 + DISC_R * q) * 0.8f, y = lens[1] + (DISC_Y - lens[1]) * q;
                double a = Math.sin(u * Math.PI) * 0.5 * (side < 0 ? upper : 1 - upper) + 0.04;
                mFill.setColor(argb(d.sun, Math.max(0, Math.min(1, a))));
                canvas.drawCircle(x, y, m[3], mFill);
            }
            canvas.restoreToCount(save);
        }
    }
}
