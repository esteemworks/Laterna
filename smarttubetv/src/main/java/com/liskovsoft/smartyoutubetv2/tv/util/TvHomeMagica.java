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
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.deepen;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.design;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.fill;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.grain;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.k;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.mix;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.rect;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.rim;
import static com.liskovsoft.smartyoutubetv2.tv.util.TvHomeScene.shadow;

/**
 * Laterna's second background, the magic lantern show: a hall seen from the gallery at its back, the sheet on the stage
 * between drapes, the audience in rows, and in the middle aisle a biunial lantern on a little table with the lanternist
 * beside it. The lantern stands on the axis of the sheet and throws its beam straight ahead; its two lenses dissolve one
 * painted slide into the next, as the dissolving views did: a sea piece, a windmill, a montgolfière, the town of the
 * other background. As the other background it also comes as an OLED cut: the same hall in steps of black with fine
 * edges in the accent, and only the picture in colour.
 * <p>
 * Perspective and scale: the end wall with the stage spans 600 to 1480 across and 30 to 430 up, 1 m is 57 units there.
 * The eye is on the gallery, 4 m above the floor, so the horizon lies at 202 and the vanishing point straight ahead at
 * (1040, 202), level with the picture. A point drawn at (x, y) on the plane of the end wall and brought s times nearer
 * is at VP + s * ((x, y) - VP). Units are the design's: 1920 by 1080.
 * <p>
 * The hall is drawn once, the lantern with its lanternist and the rows nearer than it on a second picture laid over
 * the beam. Each frame draws the beams, the picture on the sheet with the slides, dust in the beams and the smoke.
 */
final class TvHomeMagica {
    private static final float VPX = 1040, VPY = 202;
    private static final float X0 = 600, X1 = 1480, TOP = 30, FLOOR = 430;
    private static final float DISC_X = 1040, DISC_Y = 190, DISC_R = 112;
    /** The lantern in the aisle: the back of its lamp houses at s 2.1, the lenses in front at s 2.0. */
    private static final float LANT = 2.1f, FRONT = 2.0f;
    /** The two lenses, upper and lower, 1.5 m and 1.25 m up. */
    private static final float[][] LENS = {{1040, 487}, {1040, 516}};
    /** Where the picture over the beam begins: the rows nearer than the lantern lie below it. */
    private static final float FRONT_TOP = 360;
    private static final float SLIDE_HOLD = 11, SLIDE_FADE = 3;
    private static final int SLIDES = 4;

    private TvHomeMagica() {
    }

    private static float[] hp(double s, double x, double y) {
        return new float[] {(float) (VPX + s * (x - VPX)), (float) (VPY + s * (y - VPY))};
    }

    private static void quad(Path p, float[] a, float[] b, float[] c, float[] d) {
        p.moveTo(a[0], a[1]);
        p.lineTo(b[0], b[1]);
        p.lineTo(c[0], c[1]);
        p.lineTo(d[0], d[1]);
        p.close();
    }

    /** All that the show draws each frame, built with the hall. */
    static final class Show {
        boolean oled;
        /** The matinee of the light mode: the house lights up, the beams faint in the lit hall. */
        boolean day;
        int[] lamp, wall;
        Pal pal;
        Bitmap hall, front;
        RectF frontAt;
        Bitmap[] beams = new Bitmap[2];
        RectF[] beamAt = new RectF[2];
        Paint glow;
        float[] chim;
        float[][] motes;
    }

    /** The tones of the painted slides, seen in the lamp's light, and the gradients they are painted with. */
    static final class Pal {
        int skyTop, skyLow, far, ground, ink, light, accent, deep, balloon;
        Shader seaSky, seaMoon, seaGround, millSky, balloonSky, balloonSheen, townSky, townGround;
        Shader[] townGlow = new Shader[7];
        final float[][] townLanterns = new float[7][];
    }

    // ----- building -----

    static void build(TvHomeScene.Built b, String accent, boolean night, boolean day, boolean oled,
                      TvHomeScene.Layers layers) {
        TvHomeScene.Look L = new TvHomeScene.Look(accent, night);
        TvHomeScene.Look O = TvHomeScene.Look.oled(accent, night);
        int[] warm = mix(L.w1, L.w4, 0.6);
        int[] lamp = night ? mix(WHITE, L.w1, 0.62) : mix(WHITE, mix(warm, new int[] {255, 200, 130}, 0.5), 0.55);
        int[] wallTop = mix(L.base, BLACK, 0.45);
        int[] wall = mix(mix(L.deep, L.base, 0.45), L.air, 0.8);
        int[] curtain = deepen(L.g2, night ? 0.62 : 0.52);
        int[] cloth = mix(mix(L.air, WHITE, 0.6), L.base, 0.42);
        int[] brass = mix(mix(L.w1, new int[] {214, 170, 96}, 0.4), L.deep, 0.5);
        int[] tin = mix(mix(L.deep, L.base, 0.5), BLACK, 0.55);
        int[] wood = mix(mix(L.w3, new int[] {90, 52, 30}, 0.5), BLACK, 0.55);
        int[] ink = mix(L.base, BLACK, 0.45);
        if (day) {
            // The matinee: the house lights up, plaster walls warmed by the sun through the windows, the drapes velvet
            // in the accent, the sheet near white; the lamp still burns, its beams faint in the lit hall.
            lamp = mix(WHITE, new int[] {255, 232, 196}, 0.55);
            wallTop = mix(new int[] {240, 232, 226}, L.g2, 0.92);
            wall = mix(WHITE, wallTop, 0.4);
            curtain = deepen(L.g2, 0.3);
            cloth = mix(WHITE, wall, 0.75);
            brass = mix(new int[] {214, 170, 96}, WHITE, 0.85);
            tin = mix(new int[] {118, 116, 124}, L.g2, 0.85);
            wood = mix(new int[] {170, 120, 84}, WHITE, 0.85);
            ink = mix(mix(curtain, new int[] {60, 50, 56}, 0.5), BLACK, 0.8);
        }

        Show m = new Show();
        m.oled = oled;
        m.day = day;
        m.lamp = lamp;
        m.wall = wall;
        m.pal = palette(L, lamp);
        b.show = m;
        b.baseColor = oled ? 0xFF000000 : argb(wallTop);
        b.swiftInk = 0;
        b.stars = new float[0][];
        b.clouds = new Bitmap[0];
        b.cloudAt = new RectF[0];
        b.lanterns = new TvHomeScene.Lantern[0];

        Shapes S = new Shapes();
        m.chim = S.chimTop;
        // The hall and the picture over the beam: read from disk when they were kept, else drawn.
        // The picture over the beam: the screen from FRONT_TOP in design units down, in the screen's own pixels.
        int frontH = Math.max(1, Math.min(b.height, (int) Math.ceil(b.height - b.oy - FRONT_TOP * b.s)));
        m.frontAt = new RectF(-b.ox / b.s, FRONT_TOP, (b.width - b.ox) / b.s, FRONT_TOP + frontH / b.s);
        m.hall = layers.load("hall", b.width, b.height);
        m.front = m.hall != null ? layers.load("front", b.width, frontH) : null;
        if (m.front == null) {
            m.hall = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888);
            m.front = Bitmap.createBitmap(b.width, frontH, Bitmap.Config.ARGB_8888);
            Canvas c = design(m.hall, b);
            Canvas f = new Canvas(m.front);
            f.translate(b.ox, -FRONT_TOP * b.s);
            f.scale(b.s, b.s);
            hall(b, m, S, L, O, oled, c, f, lamp, wallTop, wall, curtain, cloth, brass, tin, wood, ink);
            layers.keep("hall", m.hall);
            layers.keep("front", m.front);
        }

        // the beams, each drawn once at full power and laid on with the screen's blend at the power of the moment
        for (int i = 0; i < 2; i++) {
            beam(b, m, i, lamp);
        }
        m.glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        m.glow.setShader(new RadialGradient(DISC_X, DISC_Y, DISC_R * 1.6f,
                new int[] {argb(lamp, oled ? 0.22 : day ? 0.2 : 0.4), argb(lamp, oled ? 0.08 : day ? 0.06 : 0.16), argb(lamp, 0)},
                new float[] {0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
        m.glow.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SCREEN));
        // dust in the beams
        TvHomeScene.Rng rnd = new TvHomeScene.Rng(23);
        m.motes = new float[oled ? 0 : 18][];
        for (int i = 0; i < m.motes.length; i++) {
            m.motes[i] = new float[] {(float) rnd.next(), (float) (rnd.next() - 0.5), (float) (0.025 + rnd.next() * 0.02),
                    (float) (1 + rnd.next() * 1.4)};
        }
    }

    private static void hall(TvHomeScene.Built b, Show m, Shapes S, TvHomeScene.Look L, TvHomeScene.Look O, boolean oled,
                             Canvas c, Canvas f, int[] lamp, int[] wallTop, int[] wall, int[] curtain, int[] cloth,
                             int[] brass, int[] tin, int[] wood, int[] ink) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (m.day) {
            hallDay(b, m, S, L, c, f, lamp, wallTop, wall, curtain, cloth, brass, tin, wood, ink, paint);
        } else if (oled) {
            c.drawColor(Color.BLACK);
            fill(c, S.end, argb(k(5)));
            for (Path w : S.walls) {
                fill(c, w, argb(k(4)));
            }
            fill(c, S.floor, argb(k(2)));
            fill(c, S.panels, argb(k(3)));
            stroke(c, S.dado, argb(O.edge, 0.22), 1.5f);
            fill(c, S.windows, argb(k(7)));
            fill(c, S.winFrames, argb(O.edge, 0.25));
            rim(c, S.pilasters, k(8), O.edge, 0.12, 1.5f);
            for (float[] sc : S.sconces) {
                paint.setColor(argb(O.lite, 0.55));
                c.drawCircle(sc[0], sc[1], 1.6f * sc[2], paint);
            }
            fill(c, S.stageTop, argb(k(9)));
            fill(c, S.stageFront, argb(k(5)));
            float[] sf0 = hp(1.07, X0, 392), sf1 = hp(1.07, X1, 392);
            paint.setColor(argb(O.edge, 0.3));
            c.drawRect(sf0[0], sf0[1], sf1[0], sf0[1] + 1.5f, paint);
            fill(c, S.sheet, argb(k(15)));
            screen(c, new RadialGradient(DISC_X, DISC_Y, 560, new int[] {argb(O.edge, 0.12), argb(O.edge, 0.035), argb(O.edge, 0)},
                    new float[] {0f, 0.4f, 1f}, Shader.TileMode.CLAMP), -100, -100, 2020, 1180, 255);
            paint.setColor(argb(k(28)));
            c.drawRect(756, 44, 1324, 50, paint);
            for (Path p : S.drapes) {
                fill(c, p, argb(k(7)));
                int save = c.save();
                c.clipPath(p);
                stroke(c, p, argb(O.edge, 0.3), 3);
                c.restoreToCount(save);
            }
            paint.setColor(argb(O.edge, 0.45));
            for (float[] t : S.ties) {
                c.drawOval(t[0] - 22, t[1] - 4, t[0] + 22, t[1] + 4, paint);
            }
            fill(c, S.pelmet, argb(k(5)));
            paint.setColor(argb(O.edge, 0.4));
            c.drawRect(X0 - 20, 58, X1 + 20, 60, paint);
            for (Shapes.Row r : S.rows) {
                Canvas into = r.s > LANT ? f : c;
                fill(into, r.p, argb(k((int) Math.round(Math.max(3, 12 - r.n * 1.4)))));
                crowns(into, r.heads, argb(O.edge, Math.max(0.1, 0.34 - r.n * 0.04)), 1.2f + r.s * 0.4f);
                if (r.s < LANT && S.rows.get(r.n + 1).s > LANT) {
                    lanternOled(f, S, O);
                }
            }
        } else {
            // walls in the dark, lit a little from the picture; the side walls a step darker than the end wall
            c.drawColor(argb(wallTop));
            fill(c, S.ceiling, argb(mix(wallTop, BLACK, 0.7)));
            fill(c, S.end, new LinearGradient(0, TOP, 0, FLOOR, new int[] {argb(wallTop), argb(wall), argb(mix(wall, BLACK, 0.7))},
                    new float[] {0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            for (int i = 0; i < 2; i++) {
                fill(c, S.walls[i], new LinearGradient(i == 1 ? 1920 : 0, 0, i == 1 ? X1 : X0, 0,
                        argb(mix(wallTop, BLACK, 0.6)), argb(mix(wall, BLACK, 0.8)), Shader.TileMode.CLAMP));
            }
            fill(c, S.floor, new LinearGradient(0, FLOOR, 0, 1080, argb(mix(wood, wall, 0.6)), argb(mix(wood, BLACK, 0.5)),
                    Shader.TileMode.CLAMP));
            fill(c, S.panels, 0x38000000);
            stroke(c, S.dado, argb(mix(wall, lamp, 0.75), 0.35), 2);
            fill(c, S.windows, argb(mix(curtain, BLACK, 0.22)));
            fill(c, S.winFrames, argb(mix(wall, lamp, 0.7)));
            shadow(c, b, S.pilasters, 6, 0, 8, L.shadow * 0.6);
            fill(c, S.pilasters, argb(mix(wall, BLACK, 0.85)));
            for (float[] sc : S.sconces) {
                float x = sc[0], y = sc[1], r = 26 * sc[2];
                paint.setShader(new RadialGradient(x, y, r, new int[] {argb(lamp, 0.42), argb(lamp, 0.12), argb(lamp, 0)},
                        new float[] {0f, 0.3f, 1f}, Shader.TileMode.CLAMP));
                c.drawRect(x - r, y - r, x + r, y + r, paint);
                paint.setShader(null);
                paint.setColor(argb(brass));
                c.drawRect(x - 0.6f * sc[2], y, x + 0.6f * sc[2], y + 6 * sc[2], paint);
                paint.setColor(argb(mix(WHITE, lamp, 0.4)));
                c.drawCircle(x, y, 2.4f * sc[2], paint);
            }
            fill(c, S.stageTop, argb(mix(wood, lamp, 0.8)));
            fill(c, S.stageFront, argb(mix(wood, BLACK, 0.7)));
            shadow(c, b, S.sheet, 6, 10, 14, L.shadow * 0.9);
            fill(c, S.sheet, new LinearGradient(0, 50, 0, 340, argb(cloth), argb(mix(cloth, wall, 0.75)), Shader.TileMode.CLAMP));
            int save = c.save();
            c.clipPath(S.sheet);
            Path folds = new Path();
            for (float x : new float[] {830, 930, 1150, 1250}) {
                folds.moveTo(x, 50);
                folds.quadTo(x + 6, 200, x - 4, 340);
            }
            stroke(c, folds, 0x0D000000, 10);
            c.restoreToCount(save);
            paint.setColor(argb(brass));
            c.drawRect(756, 44, 1324, 50, paint);
            c.drawCircle(756, 47, 6, paint);
            c.drawCircle(1324, 47, 6, paint);
            screen(c, new RadialGradient(DISC_X, DISC_Y, 900, new int[] {argb(lamp, 0.26), argb(lamp, 0.08), argb(lamp, 0)},
                    new float[] {0f, 0.35f, 1f}, Shader.TileMode.CLAMP), -100, -100, 2020, 1180, 255);
            for (int i = 0; i < 2; i++) {
                int s = i == 1 ? 1 : -1;
                Path p = S.drapes[i];
                shadow(c, b, p, 8 * -s, 6, 12, L.shadow * 0.9);
                float x0 = s < 0 ? 600 : 1480, x1 = s < 0 ? 806 : 1274;
                int[] colors = new int[9];
                float[] stops = new float[9];
                for (int j = 0; j <= 8; j++) {
                    colors[j] = argb(mix(mix(curtain, lamp, 0.62 + 0.3 * j / 8), BLACK, j % 2 == 1 ? 0.78 : 1));
                    stops[j] = j / 8f;
                }
                fill(c, p, new LinearGradient(x0, 0, x1, 0, colors, stops, Shader.TileMode.CLAMP));
            }
            paint.setColor(argb(brass));
            for (float[] t : S.ties) {
                c.drawOval(t[0] - 22, t[1] - 5, t[0] + 22, t[1] + 5, paint);
            }
            shadow(c, b, S.pelmet, 0, 8, 10, L.shadow);
            fill(c, S.pelmet, new LinearGradient(0, 0, 0, 80, argb(mix(curtain, BLACK, 0.6)), argb(mix(curtain, lamp, 0.8)),
                    Shader.TileMode.CLAMP));
            paint.setColor(argb(brass));
            c.drawRect(X0 - 20, 58, X1 + 20, 61, paint);
            for (Shapes.Row r : S.rows) {
                Canvas into = r.s > LANT ? f : c;
                shadow(into, b, r.p, 0, -6, 8, L.shadow * 0.6);
                fill(into, r.p, argb(mix(mix(ink, wall, 0.8 - r.n * 0.1), BLACK, 0.85 - r.n * 0.05)));
                crowns(into, r.heads, argb(lamp, Math.max(0.06, 0.24 - r.n * 0.03)), 1.2f + r.s * 0.45f);
                if (r.s < LANT && S.rows.get(r.n + 1).s > LANT) {
                    lanternBold(f, b, S, L, lamp, tin, brass, wood, ink);
                }
            }
            grain(m.hall, new Random(7));
        }
    }

    /**
     * The hall of the matinee: the same room with the house lights up. Daylight in the windows, the walls light
     * plaster a step darker towards the floor and the side walls, the drapes lit velvet, the rows of seats in the
     * accent's upholstery with the audience's heads a little darker than the hall, the lamp's round on the sheet faint.
     */
    private static void hallDay(TvHomeScene.Built b, Show m, Shapes S, TvHomeScene.Look L, Canvas c, Canvas f, int[] lamp,
                                int[] wallTop, int[] wall, int[] curtain, int[] cloth, int[] brass, int[] tin, int[] wood,
                                int[] ink, Paint paint) {
        double shade = 0.22;
        c.drawColor(argb(wallTop));
        fill(c, S.ceiling, argb(mix(wallTop, BLACK, 0.9)));
        fill(c, S.end, new LinearGradient(0, TOP, 0, FLOOR, new int[] {argb(wallTop), argb(wall), argb(mix(wall, BLACK, 0.9))},
                new float[] {0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        for (int i = 0; i < 2; i++) {
            fill(c, S.walls[i], new LinearGradient(i == 1 ? 1920 : 0, 0, i == 1 ? X1 : X0, 0,
                    argb(mix(wallTop, BLACK, 0.88)), argb(mix(wall, BLACK, 0.95)), Shader.TileMode.CLAMP));
        }
        fill(c, S.floor, new LinearGradient(0, FLOOR, 0, 1080, argb(mix(wood, wall, 0.7)), argb(mix(wood, BLACK, 0.82)),
                Shader.TileMode.CLAMP));
        fill(c, S.panels, 0x12000000);
        stroke(c, S.dado, argb(mix(brass, wall, 0.5), 0.5), 2);
        // the windows bright with the day outside, their frames white
        fill(c, S.windows, new LinearGradient(0, TOP, 0, FLOOR, argb(mix(new int[] {196, 220, 242}, WHITE, 0.75)),
                argb(mix(new int[] {236, 230, 214}, WHITE, 0.6)), Shader.TileMode.CLAMP));
        fill(c, S.winFrames, argb(mix(WHITE, wall, 0.7)));
        shadow(c, b, S.pilasters, 6, 0, 8, shade * 0.6);
        fill(c, S.pilasters, argb(mix(wall, WHITE, 0.8)));
        for (float[] sc : S.sconces) {
            float x = sc[0], y = sc[1], r = 22 * sc[2];
            paint.setShader(new RadialGradient(x, y, r, new int[] {argb(lamp, 0.5), argb(lamp, 0.14), argb(lamp, 0)},
                    new float[] {0f, 0.3f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(x - r, y - r, x + r, y + r, paint);
            paint.setShader(null);
            paint.setColor(argb(brass));
            c.drawRect(x - 0.6f * sc[2], y, x + 0.6f * sc[2], y + 6 * sc[2], paint);
            paint.setColor(argb(WHITE));
            c.drawCircle(x, y, 2.4f * sc[2], paint);
        }
        fill(c, S.stageTop, argb(mix(wood, WHITE, 0.85)));
        fill(c, S.stageFront, argb(mix(wood, BLACK, 0.78)));
        shadow(c, b, S.sheet, 6, 10, 14, shade * 0.9);
        fill(c, S.sheet, new LinearGradient(0, 50, 0, 340, argb(cloth), argb(mix(cloth, wall, 0.7)), Shader.TileMode.CLAMP));
        int save = c.save();
        c.clipPath(S.sheet);
        Path folds = new Path();
        for (float x : new float[] {830, 930, 1150, 1250}) {
            folds.moveTo(x, 50);
            folds.quadTo(x + 6, 200, x - 4, 340);
        }
        stroke(c, folds, 0x0A000000, 10);
        c.restoreToCount(save);
        paint.setColor(argb(brass));
        c.drawRect(756, 44, 1324, 50, paint);
        c.drawCircle(756, 47, 6, paint);
        c.drawCircle(1324, 47, 6, paint);
        for (int i = 0; i < 2; i++) {
            int s = i == 1 ? 1 : -1;
            Path p = S.drapes[i];
            shadow(c, b, p, 8 * -s, 6, 12, shade);
            float x0 = s < 0 ? 600 : 1480, x1 = s < 0 ? 806 : 1274;
            int[] colors = new int[9];
            float[] stops = new float[9];
            for (int j = 0; j <= 8; j++) {
                colors[j] = argb(mix(mix(curtain, WHITE, 0.82 + 0.12 * j / 8), BLACK, j % 2 == 1 ? 0.8 : 1));
                stops[j] = j / 8f;
            }
            fill(c, p, new LinearGradient(x0, 0, x1, 0, colors, stops, Shader.TileMode.CLAMP));
        }
        paint.setColor(argb(brass));
        for (float[] t : S.ties) {
            c.drawOval(t[0] - 22, t[1] - 5, t[0] + 22, t[1] + 5, paint);
        }
        shadow(c, b, S.pelmet, 0, 8, 10, shade);
        fill(c, S.pelmet, new LinearGradient(0, 0, 0, 80, argb(mix(curtain, BLACK, 0.78)), argb(mix(curtain, WHITE, 0.88)),
                Shader.TileMode.CLAMP));
        paint.setColor(argb(brass));
        c.drawRect(X0 - 20, 58, X1 + 20, 61, paint);
        int[] seat = mix(curtain, wall, 0.55);
        for (Shapes.Row r : S.rows) {
            Canvas into = r.s > LANT ? f : c;
            shadow(into, b, r.p, 0, -6, 8, shade * 0.6);
            fill(into, r.p, argb(mix(mix(seat, wall, 0.45 + r.n * 0.08), BLACK, 0.96 - r.n * 0.03)));
            crowns(into, r.heads, argb(mix(ink, wall, 0.6), Math.min(0.7, 0.4 + r.n * 0.05)), 1.2f + r.s * 0.45f);
            if (r.s < LANT && S.rows.get(r.n + 1).s > LANT) {
                lanternBold(f, b, S, L, lamp, tin, brass, wood, ink);
            }
        }
        grain(m.hall, new Random(7));
    }

    static Pal palette(TvHomeScene.Look L, int[] lw) {
        Pal P = new Pal();
        int[] skyTop = mix(deepen(L.g2, 0.45), lw, 0.6), skyLow = mix(L.g1, lw, 0.42), far = mix(mix(L.g2, L.w3, 0.5), lw, 0.5);
        int[] ground = mix(deepen(L.g2, 0.55), lw, 0.4), ink = mix(deepen(L.g2, 0.82), BLACK, 0.35), light = mix(WHITE, lw, 0.35);
        int[] accent = mix(L.g2, lw, 0.28), deep = mix(deepen(L.g2, 0.7), lw, 0.6);
        P.skyTop = argb(skyTop);
        P.skyLow = argb(skyLow);
        P.far = argb(far);
        P.ground = argb(ground);
        P.ink = argb(ink);
        P.light = argb(light);
        P.accent = argb(accent);
        P.deep = argb(deep);
        P.balloon = argb(mix(accent, ink, 0.72));
        Shader.TileMode cl = Shader.TileMode.CLAMP;
        P.seaSky = new LinearGradient(0, -100, 0, 20, P.ink, P.skyLow, cl);
        P.seaMoon = new RadialGradient(-40, -46, 40, argb(light, 0.5), argb(light, 0), cl);
        P.seaGround = new LinearGradient(0, 22, 0, 100, P.ground, P.ink, cl);
        P.millSky = new LinearGradient(0, -100, 0, 40, new int[] {P.deep, P.skyLow, P.light}, new float[] {0f, 0.7f, 1f}, cl);
        P.balloonSky = new LinearGradient(0, -100, 0, 100, P.skyTop, P.light, cl);
        P.balloonSheen = new LinearGradient(-40, 0, 40, 0, new int[] {argb(light, 0.35), argb(light, 0), argb(ink, 0.35)},
                new float[] {0f, 0.45f, 1f}, cl);
        P.townSky = new LinearGradient(0, -100, 0, 40, P.ink, P.skyLow, cl);
        P.townGround = new LinearGradient(0, 40, 0, 100, P.ground, P.ink, cl);
        for (int i = 1; i < 8; i++) {
            float u = i / 8f;
            float x = (1 - u) * (1 - u) * -100 + u * u * 100, y = (1 - u) * (1 - u) * -6 + 2 * (1 - u) * u * 50 + u * u * -10;
            P.townLanterns[i - 1] = new float[] {x, y};
            P.townGlow[i - 1] = new RadialGradient(x, y + 8, 12, argb(light, 0.6), argb(light, 0), cl);
        }
        return P;
    }

    /** The shapes of the hall, the same for both cuts. */
    private static final class Shapes {
        final Path end = new Path(), ceiling = new Path(), floor = new Path(), dado = new Path(), panels = new Path(),
                windows = new Path(), winFrames = new Path(), pilasters = new Path(), stageTop = new Path(),
                stageFront = new Path(), sheet = new Path(), pelmet = new Path(), table = new Path(), box = new Path(),
                boxTop = new Path(), chim = new Path(), vents = new Path(), bands = new Path(), man = new Path();
        final Path[] walls = new Path[2], drapes = new Path[2];
        final List<float[]> sconces = new ArrayList<>();
        final float[][] ties = {hp(1, 720, 250), hp(1, 1360, 250)};
        final List<Row> rows = new ArrayList<>();
        float[] chimTop, manAt;

        static final class Row {
            final Path p = new Path();
            final List<float[]> heads = new ArrayList<>();
            float s;
            int n;
        }

        Shapes() {
            rect(end, X0, TOP, X1, FLOOR);
            quad(ceiling, hp(1, X0, TOP), hp(1, X1, TOP), hp(4, X1, TOP), hp(4, X0, TOP));
            quad(floor, hp(1, X0, FLOOR), hp(1, X1, FLOOR), hp(6, X1, FLOOR), hp(6, X0, FLOOR));
            float[] sides = {X0, X1};
            for (int i = 0; i < 2; i++) {
                float xe = sides[i];
                walls[i] = new Path();
                quad(walls[i], hp(1, xe, TOP), hp(1, xe, FLOOR), hp(4, xe, FLOOR), hp(4, xe, TOP));
                // panelling below a rail at 1.2 m, tall windows with their curtains drawn for the show, pilasters with
                // lamps turned low
                quad(panels, hp(1, xe, 362), hp(1, xe, FLOOR), hp(4, xe, FLOOR), hp(4, xe, 362));
                float[] a = hp(1, xe, 362), z = hp(4, xe, 362);
                dado.moveTo(a[0], a[1]);
                dado.lineTo(z[0], z[1]);
                for (double[] w : new double[][] {{1.07, 1.25}, {1.42, 1.66}, {1.9, 2.22}}) {
                    quad(windows, hp(w[0], xe, 112), hp(w[1], xe, 112), hp(w[1], xe, 300), hp(w[0], xe, 300));
                    quad(winFrames, hp(w[0], xe, 106), hp(w[1], xe, 106), hp(w[1], xe, 112), hp(w[0], xe, 112));
                }
                for (double s : new double[] {1.0, 1.33, 1.78, 2.4}) {
                    quad(pilasters, hp(s, xe, TOP), hp(s * 1.04, xe, TOP), hp(s * 1.04, xe, FLOOR), hp(s, xe, FLOOR));
                    if (s > 1) {
                        float[] at = hp(s * 1.02, xe, 168);
                        sconces.add(new float[] {at[0], at[1], (float) s});
                    }
                }
            }
            // the stage, a low platform before the end wall
            quad(stageTop, hp(1, X0, 392), hp(1, X1, 392), hp(1.07, X1, 392), hp(1.07, X0, 392));
            quad(stageFront, hp(1.07, X0, 392), hp(1.07, X1, 392), hp(1.07, X1, FLOOR), hp(1.07, X0, FLOOR));
            // the sheet on its rod, the drapes tied back, the pelmet with its scallops
            sheet.moveTo(770, 50);
            sheet.lineTo(1310, 50);
            sheet.lineTo(1310, 336);
            sheet.quadTo(1040, 346, 770, 336);
            sheet.close();
            for (int i = 0; i < 2; i++) {
                boolean right = i == 1;
                Path p = new Path();
                p.moveTo(dx(right, 600), 40);
                p.lineTo(dx(right, 806), 40);
                p.cubicTo(dx(right, 798), 130, dx(right, 770), 210, dx(right, 726), 250);
                p.cubicTo(dx(right, 712), 290, dx(right, 736), 350, dx(right, 758), 392);
                p.lineTo(dx(right, 600), 392);
                p.close();
                drapes[i] = p;
            }
            pelmet.moveTo(X0 - 20, 0);
            pelmet.lineTo(X1 + 20, 0);
            pelmet.lineTo(X1 + 20, 66);
            for (float x = X1 + 20; x > X0 - 20; x -= 110) {
                pelmet.quadTo(x - 55, 88, x - 110, 66);
            }
            pelmet.close();
            // the audience in rows, far to near, a gap for the middle aisle; heads 1.2 m up when seated, 0.11 m across
            TvHomeScene.Rng rnd = new TvHomeScene.Rng(17);
            double[] depths = {1.25, 1.6, 2.0, 2.5, 3.2, 4.2};
            for (int n = 0; n < depths.length; n++) {
                Row row = new Row();
                row.s = (float) depths[n];
                row.n = n;
                double sz = 10.5 * depths[n];
                for (double xe = X0 + 14 + rnd.next() * 20; xe < X1 - 12; xe += 38 + rnd.next() * 12) {
                    if (Math.abs(xe - 1040) < 36) {
                        continue;
                    }
                    boolean child = rnd.next() < 0.12;
                    int kind = (int) Math.floor(rnd.next() * 5);
                    double ss = child ? sz * 0.8 : sz;
                    double px = xe + (rnd.next() - 0.5) * 6;
                    double py = 362 + (child ? 8 : (rnd.next() - 0.5) * 4);
                    float[] at = hp(depths[n], px, py);
                    row.heads.add(person(row.p, at[0], at[1] + 0.98 * ss, ss, child ? 0 : kind));
                }
                rows.add(row);
            }
            // the lantern: a biunial, two lamp houses one above the other on a small table, seen from behind; the
            // lanternist beside it
            quad(table, hp(LANT + 0.08, 1022, 374), hp(LANT + 0.08, 1058, 374), hp(FRONT - 0.08, 1058, 374),
                    hp(FRONT - 0.08, 1022, 374));
            for (float xe : new float[] {1024, 1054}) {
                float[] a = hp(LANT + 0.06, xe, 374), z = hp(LANT + 0.06, xe + 2, 430);
                rect(table, a[0], a[1], z[0], z[1]);
            }
            float[] b0 = hp(LANT, 1030, 334), b1 = hp(LANT, 1050, 373);
            rect(box, b0[0], b0[1], b1[0], b1[1]);
            quad(boxTop, hp(LANT, 1030, 334), hp(LANT, 1050, 334), hp(FRONT, 1050, 334), hp(FRONT, 1030, 334));
            float[] c0 = hp(LANT - 0.05, 1036.5, 318), c1 = hp(LANT - 0.05, 1043.5, 334);
            rect(chim, c0[0], c0[1], c1[0], c1[1]);
            float[] mid = hp(LANT, 1040, 353.5);
            rect(bands, b0[0], mid[1] - 1.5, b1[0], mid[1] + 1.5);
            for (float y : new float[] {342, 362}) {
                for (int i = 0; i < 3; i++) {
                    float[] v0 = hp(LANT, 1034 + i * 4.5, y), v1 = hp(LANT, 1036.5 + i * 4.5, y + 1);
                    rect(vents, v0[0], v0[1], v1[0], v1[1]);
                }
            }
            chimTop = hp(LANT - 0.05, 1040, 318);
            double s = 2.18;
            float[] head = hp(s, 1074, 338);
            float hx = head[0], hy = head[1], r = (float) (0.11 * 57 * s);
            man.addOval(new RectF(hx - r, hy - r * 1.1f, hx + r, hy + r * 1.1f), Path.Direction.CW);
            float sh = hp(s, 1074, 348)[1], ft = hp(s, 1074, 430)[1], w = (float) (0.24 * 57 * s);
            man.moveTo(hx - w, sh + r * 0.6f);
            man.quadTo(hx - w, sh, hx, sh);
            man.quadTo(hx + w, sh, hx + w, sh + r * 0.6f);
            man.lineTo(hx + w * 0.85f, ft);
            man.lineTo(hx - w * 0.9f, ft);
            man.close();
            man.moveTo(hx - w * 0.8f, sh + r * 0.5f);
            man.lineTo(b1[0] + 2, hp(LANT, 1050, 352)[1]);
            man.lineTo(b1[0] + 2, hp(LANT, 1050, 357)[1]);
            man.lineTo(hx - w * 0.6f, sh + r * 1.6f);
            man.close();
            manAt = new float[] {hx, hy, r};
        }

        private static float dx(boolean right, float x) {
            return right ? 2080 - x : x;
        }
    }

    /** One of the audience from behind: shoulders down out of the picture, a head, and what is on it. */
    static float[] person(Path p, double xd, double based, double sd, int kind) {
        float x = (float) xd, base = (float) based, s = (float) sd;
        p.moveTo(x - 1.7f * s, base + 3 * s);
        p.cubicTo(x - 1.7f * s, base - 0.1f * s, x - 1.2f * s, base - 0.45f * s, x - 0.35f * s, base - 0.5f * s);
        p.lineTo(x + 0.35f * s, base - 0.5f * s);
        p.cubicTo(x + 1.2f * s, base - 0.45f * s, x + 1.7f * s, base - 0.1f * s, x + 1.7f * s, base + 3 * s);
        p.close();
        float hy = base - 0.98f * s, hr = 0.6f * s;
        p.addOval(new RectF(x - hr, hy - hr * 1.12f, x + hr, hy + hr * 1.12f), Path.Direction.CW);
        if (kind == 1) {
            rect(p, x - 0.5 * s, hy - 1.5 * s, x + 0.5 * s, hy - 0.45 * s);
            rect(p, x - 0.86 * s, hy - 0.55 * s, x + 0.86 * s, hy - 0.4 * s);
        } else if (kind == 2) {
            p.moveTo(x - 0.8f * s, hy + 0.2f * s);
            p.cubicTo(x - 0.9f * s, hy - 1.1f * s, x + 0.9f * s, hy - 1.1f * s, x + 0.8f * s, hy + 0.2f * s);
            p.close();
        } else if (kind == 3) {
            p.addOval(new RectF(x - 0.02f * s, hy - 0.92f * s, x + 0.62f * s, hy - 0.32f * s), Path.Direction.CW);
        } else if (kind == 4) {
            p.moveTo(x - 0.72f * s, hy - 0.35f * s);
            p.quadTo(x, hy - 1.05f * s, x + 0.72f * s, hy - 0.35f * s);
            p.lineTo(x + 1.0f * s, hy - 0.28f * s);
            p.lineTo(x - 0.72f * s, hy - 0.25f * s);
            p.close();
        }
        return new float[] {x, hy, hr, kind};
    }

    /** The light of the picture on the crowns and shoulders of a row: a thin line from above and ahead. */
    private static void crowns(Canvas c, List<float[]> heads, int color, float width) {
        Path p = new Path();
        for (float[] h : heads) {
            float x = h[0], hy = h[1], hr = h[2];
            int kind = (int) h[3];
            float top = kind == 1 ? hy - 1.5f * hr / 0.62f : hy - hr * 1.12f;
            if (kind == 1) {
                p.moveTo(x - hr * 0.8f, top);
                p.lineTo(x + hr * 0.8f, top);
            } else {
                p.moveTo(x - hr * 0.7f, top + hr * 0.35f);
                p.quadTo(x, top - hr * 0.08f, x + hr * 0.7f, top + hr * 0.35f);
            }
        }
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(width);
        paint.setColor(color);
        c.drawPath(p, paint);
    }

    private static void lanternBold(Canvas f, TvHomeScene.Built b, Shapes S, TvHomeScene.Look L, int[] lamp, int[] tin,
                                    int[] brass, int[] wood, int[] ink) {
        float[] at = hp(LANT, 1040, 352);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new RadialGradient(at[0], at[1], 150, new int[] {argb(lamp, 0.28), argb(lamp, 0.08), argb(lamp, 0)},
                new float[] {0f, 0.4f, 1f}, Shader.TileMode.CLAMP));
        f.drawRect(at[0] - 150, at[1] - 150, at[0] + 150, at[1] + 150, paint);
        shadow(f, b, S.table, 4, -4, 6, L.shadow * 0.7);
        fill(f, S.table, argb(wood));
        Path body = new Path();
        body.addPath(S.box);
        body.addPath(S.boxTop);
        body.addPath(S.chim);
        shadow(f, b, body, 4, -4, 6, L.shadow * 0.8);
        fill(f, S.box, argb(tin));
        fill(f, S.boxTop, argb(mix(tin, lamp, 0.8)));
        fill(f, S.chim, argb(mix(tin, brass, 0.6)));
        fill(f, S.bands, argb(brass));
        fill(f, S.vents, argb(lamp, 0.7));
        shadow(f, b, S.man, 6, -4, 8, L.shadow * 0.7);
        fill(f, S.man, argb(mix(ink, BLACK, 0.7)));
        float hx = S.manAt[0], hy = S.manAt[1], r = S.manAt[2];
        Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(2);
        edge.setColor(argb(lamp, 0.35));
        f.drawArc(new RectF(hx - r, hy - r, hx + r, hy + r), 135, 90, false, edge);
    }

    private static void lanternOled(Canvas f, Shapes S, TvHomeScene.Look O) {
        fill(f, S.table, argb(k(8)));
        rim(f, S.box, k(14), O.edge, 0.4, 1.5f);
        fill(f, S.boxTop, argb(k(18)));
        rim(f, S.chim, k(16), O.edge, 0.35, 1.5f);
        fill(f, S.bands, argb(O.edge, 0.3));
        fill(f, S.vents, argb(O.lite, 0.55));
        rim(f, S.man, k(9), O.edge, 0.22, 1.5f);
    }

    /** A beam from a lens to the round of the picture, at full power, on a small picture of its own. */
    private static void beam(TvHomeScene.Built b, Show m, int i, int[] lamp) {
        float lx = LENS[i][0], ly = LENS[i][1];
        float dx = DISC_X - lx, dy = DISC_Y - ly, len = (float) Math.hypot(dx, dy), px = -dy / len, py = dx / len;
        Path p = new Path();
        p.moveTo(lx + px * 10, ly + py * 10);
        p.lineTo(DISC_X + px * DISC_R, DISC_Y + py * DISC_R);
        p.lineTo(DISC_X - px * DISC_R, DISC_Y - py * DISC_R);
        p.lineTo(lx - px * 10, ly - py * 10);
        p.close();
        RectF at = new RectF();
        p.computeBounds(at, true);
        at.inset(-48, -48);
        int w = (int) Math.ceil(at.width() * b.s), h = (int) Math.ceil(at.height() * b.s);
        at.right = at.left + w / b.s;
        at.bottom = at.top + h / b.s;
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bitmap);
        c.scale(b.s, b.s);
        c.translate(-at.left, -at.top);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (!m.oled) {
            paint.setShader(beamShader(lx, ly, lamp, 0.22, 0.05));
            paint.setMaskFilter(new BlurMaskFilter((14 - 0.5f) / 0.57735f, BlurMaskFilter.Blur.NORMAL));
            c.drawPath(p, paint);
            paint.setMaskFilter(null);
        }
        paint.setShader(beamShader(lx, ly, lamp, m.oled ? 0.26 : 0.34, m.oled ? 0.07 : 0.09));
        c.drawPath(p, paint);
        paint.setShader(new RadialGradient(lx, ly, 34, new int[] {argb(lamp, 0.9), argb(lamp, 0.35), argb(lamp, 0)},
                new float[] {0f, 0.3f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(lx - 40, ly - 40, lx + 40, ly + 40, paint);
        m.beams[i] = bitmap;
        m.beamAt[i] = at;
    }

    private static Shader beamShader(float lx, float ly, int[] lamp, double a0, double a1) {
        return new LinearGradient(lx, ly, DISC_X, DISC_Y, new int[] {argb(lamp, a0), argb(lamp, Math.min(1, a1 * 1.4)), argb(lamp, a1)},
                new float[] {0f, 0.6f, 1f}, Shader.TileMode.CLAMP);
    }

    private static void screen(Canvas c, Shader shader, float l, float t, float r, float bt, int alpha) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(shader);
        paint.setAlpha(alpha);
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SCREEN));
        c.drawRect(l, t, r, bt, paint);
    }

    private static void stroke(Canvas c, Path p, int color, float width) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(width);
        paint.setColor(color);
        c.drawPath(p, paint);
    }

    // ----- each frame -----

    /** Draws the scene in two parts, the slow and the quick, in design units. Paints and paths are kept. */
    static final class Drawer {
        private final Paint mBitmap = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        private final Paint mScreen = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mLine = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path mPath = new Path();
        private final Path mDisc = new Path();
        private final RectF mRect = new RectF();
        private final RectF mDst = new RectF();
        private final Shader mVignette = new RadialGradient(DISC_X, DISC_Y, DISC_R, new int[] {0, 0, 0x8C000000},
                new float[] {0f, 0.78f, 1f}, Shader.TileMode.CLAMP);

        Drawer() {
            mScreen.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SCREEN));
            mLine.setStyle(Paint.Style.STROKE);
            mDisc.addCircle(DISC_X, DISC_Y, DISC_R, Path.Direction.CW);
        }

        /** The flicker of the lamp at a moment: the light dips by up to three in a hundred. */
        static float flick(float t) {
            return 1 - 0.03f * (float) (Math.sin(t * 2.3) + Math.sin(t * 3.7 + 1)) / 2;
        }

        /** Which slide stands at a moment, and how far the next has come in over it (0 to 1, eased). */
        static int slideAt(float t) {
            return (int) Math.floor(t / (SLIDE_HOLD + SLIDE_FADE)) % SLIDES;
        }

        static float fadeAt(float t) {
            float f = t % (SLIDE_HOLD + SLIDE_FADE);
            float w = f > SLIDE_HOLD ? (f - SLIDE_HOLD) / SLIDE_FADE : 0;
            return w * w * (3 - 2 * w);
        }

        /** How much of the light goes through the upper lens: slides on even turns are in it, odd in the lower. */
        static float upperAt(float t) {
            float w = fadeAt(t);
            return slideAt(t) % 2 == 0 ? 1 - w : w;
        }

        /**
         * The slow part, in design units: the hall, the two beams of the biunial with the round of light they throw,
         * and the lantern, its lanternist and the rows nearer than it, which stand in front of the beams.
         */
        void drawSlow(Canvas canvas, TvHomeScene.Built b, float t) {
            Show m = b.show;
            mDst.set(-b.ox / b.s, -b.oy / b.s, (b.width - b.ox) / b.s, (b.height - b.oy) / b.s);
            canvas.drawBitmap(m.hall, null, mDst, mBitmap);
            float upper = upperAt(t);
            float flick = flick(t);
            float power = m.oled ? 0.4f : m.day ? 0.4f : 1f;
            float[] powers = {upper * flick * power, (1 - upper) * flick * power};
            for (int i = 0; i < 2; i++) {
                if (powers[i] > 0.01f) {
                    mScreen.setAlpha(Math.round(255 * Math.min(1, powers[i])));
                    canvas.drawBitmap(m.beams[i], null, m.beamAt[i], mScreen);
                }
            }
            m.glow.setAlpha(Math.round(255 * flick));
            canvas.drawRect(DISC_X - 200, DISC_Y - 200, DISC_X + 200, DISC_Y + 200, m.glow);
            canvas.drawBitmap(m.front, null, m.frontAt, mBitmap);
        }

        /**
         * What moves quickly, over the slow part: the painted slide on the sheet, dust drifting up the beams above the
         * rows, smoke from the chimney of the lamp house. The sheet and the dust are above the front rows, the smoke
         * in front of them, so all of it can be drawn last.
         */
        void drawQuick(Canvas canvas, TvHomeScene.Built b, float t) {
            Show m = b.show;
            int k = slideAt(t);
            float w = fadeAt(t);
            float upper = upperAt(t);
            float flick = flick(t);
            slide(canvas, m.pal, k, t, flick);
            if (w > 0) {
                slide(canvas, m.pal, (k + 1) % SLIDES, t, w * flick);
            }
            if (!m.oled) {
                int save = canvas.save();
                canvas.clipRect(-10000, -10000, 10000, FRONT_TOP);
                mFill.setShader(null);
                for (float[] mote : m.motes) {
                    float u = (mote[0] + t * mote[2] * 0.25f) % 1f;
                    float[] lens = LENS[mote[1] < 0 ? 0 : 1];
                    float x = lens[0] + (DISC_X - lens[0]) * (0.08f + u * 0.8f), y = lens[1] + (DISC_Y - lens[1]) * (0.08f + u * 0.8f);
                    float wd = 10 + (DISC_R - 10) * (0.08f + u * 0.8f), off = (Math.abs(mote[1]) * 2 - 0.5f) * wd * 0.9f;
                    float dx = DISC_X - lens[0], dy = DISC_Y - lens[1], len = (float) Math.hypot(dx, dy);
                    float a = (float) Math.sin(u * Math.PI) * 0.5f * (mote[1] < 0 ? upper : 1 - upper) + 0.05f;
                    mFill.setColor(argb(m.lamp, Math.max(0, Math.min(1, a))));
                    canvas.drawCircle(x - dy / len * off, y + dx / len * off, mote[3], mFill);
                }
                canvas.restoreToCount(save);
                for (int i = 0; i < 3; i++) {
                    float u = ((t / 9) + i / 3f) % 1f;
                    float cx = m.chim[0] + (float) Math.sin(u * 5 + i) * 5 + u * 8, cy = m.chim[1] - 3 - u * 60;
                    float rx = 3 + u * 9 + 3, ry = 2.5f + u * 5 + 3;
                    int color = argb(mix(m.wall, m.lamp, 0.6), 0.2 * Math.sin(u * Math.PI));
                    mFill.setShader(new RadialGradient(0, 0, 1, color, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
                    int smoke = canvas.save();
                    canvas.translate(cx, cy);
                    canvas.scale(rx, ry);
                    canvas.drawCircle(0, 0, 1, mFill);
                    canvas.restoreToCount(smoke);
                }
                mFill.setShader(null);
            }
        }

        /** One painted slide in the round of the picture, at the given strength, its edge softened into the dark. */
        void slide(Canvas canvas, Pal P, int k, float t, float alpha) {
            mRect.set(DISC_X - DISC_R, DISC_Y - DISC_R, DISC_X + DISC_R, DISC_Y + DISC_R);
            int save = canvas.saveLayerAlpha(mRect, Math.round(255 * Math.max(0, Math.min(1, alpha))));
            canvas.clipPath(mDisc);
            int inner = canvas.save();
            canvas.translate(DISC_X, DISC_Y);
            canvas.scale(DISC_R / 100f, DISC_R / 100f);
            switch (k) {
                case 0:
                    sea(canvas, P, t);
                    break;
                case 1:
                    mill(canvas, P, t);
                    break;
                case 2:
                    balloon(canvas, P, t);
                    break;
                default:
                    town(canvas, P, t);
                    break;
            }
            canvas.restoreToCount(inner);
            mFill.setColor(Color.BLACK);
            mFill.setShader(mVignette);
            canvas.drawRect(mRect, mFill);
            mFill.setShader(null);
            canvas.restoreToCount(save);
        }

        private void color(int c) {
            mFill.setShader(null);
            mFill.setColor(c);
        }

        private void color(int c, double alpha) {
            mFill.setShader(null);
            mFill.setColor((c & 0x00FFFFFF) | ((int) Math.round(255 * alpha) << 24));
        }

        private void shade(Shader s) {
            mFill.setColor(Color.BLACK);
            mFill.setShader(s);
        }

        private void line(int c, double alpha, float width) {
            mLine.setColor((c & 0x00FFFFFF) | ((int) Math.round(255 * alpha) << 24));
            mLine.setStrokeWidth(width);
        }

        private void dot(Canvas c, float x, float y, float r) {
            c.drawCircle(x, y, r, mFill);
        }

        /** Moonlit sea, a three-master that heaves and rocks on the swell, its pennant flying. */
        private void sea(Canvas c, Pal P, float t) {
            shade(P.seaSky);
            c.drawRect(-100, -100, 100, 25, mFill);
            color(P.light, 0.8);
            float[][] stars = {{-70, -60, 1.3f}, {-20, -80, 1}, {30, -66, 1.2f}, {70, -40, 1}, {55, -82, 1.4f}, {-80, -20, 1}};
            for (float[] s : stars) {
                dot(c, s[0], s[1], s[2]);
            }
            shade(P.seaMoon);
            c.drawRect(-100, -100, 100, 20, mFill);
            color(P.light);
            dot(c, -40, -46, 13);
            color(P.far);
            mPath.reset();
            mPath.moveTo(30, 22);
            mPath.quadTo(60, 8, 100, 12);
            mPath.lineTo(100, 24);
            mPath.close();
            c.drawPath(mPath, mFill);
            shade(P.seaGround);
            c.drawRect(-100, 22, 100, 102, mFill);
            color(P.light, 0.55);
            for (int i = 0; i < 6; i++) {
                float y = 28 + i * 9, w = 22 - i * 2.2f, x = -40 - w / 2 + (float) Math.sin(t * 1.3 + i) * 2;
                c.drawRect(x, y, x + w, y + 1.6f, mFill);
            }
            int save = c.save();
            c.translate(14, 30 + (float) Math.sin(t * 2 * Math.PI / 6) * 1.6f);
            c.rotate((float) Math.toDegrees(Math.sin(t * 2 * Math.PI / 6 + 0.8) * 0.045));
            color(P.ink);
            mPath.reset();
            mPath.moveTo(-40, -4);
            mPath.lineTo(44, -4);
            mPath.quadTo(38, 8, 28, 10);
            mPath.lineTo(-30, 10);
            mPath.quadTo(-38, 6, -40, -4);
            mPath.close();
            c.drawPath(mPath, mFill);
            c.drawRect(-40, -8, -30, -3, mFill);
            line(P.ink, 1, 1.6f);
            float[][] masts = {{-18, 56}, {4, 64}, {24, 50}};
            mPath.reset();
            for (float[] mt : masts) {
                mPath.moveTo(mt[0], -4);
                mPath.lineTo(mt[0], -4 - mt[1]);
            }
            mPath.moveTo(44, -4);
            mPath.lineTo(58, -18);
            c.drawPath(mPath, mLine);
            color(P.light, 0.92);
            mPath.reset();
            for (float[] mt : masts) {
                float x = mt[0], h = mt[1];
                for (int k = 0; k < 3; k++) {
                    float y0 = -4 - h + 6 + k * (h - 10) / 3, hh = (h - 10) / 3 - 3;
                    float w = 12 + (k == 2 ? 3 : 0) - (h < 55 ? 2 : 0);
                    mPath.moveTo(x - w, y0);
                    mPath.lineTo(x + w, y0);
                    mPath.quadTo(x + w + 2, y0 + hh / 2, x + w, y0 + hh);
                    mPath.lineTo(x - w, y0 + hh);
                    mPath.quadTo(x - w + 2, y0 + hh / 2, x - w, y0);
                    mPath.close();
                }
            }
            mPath.moveTo(24, -50);
            mPath.lineTo(56, -17);
            mPath.lineTo(27, -12);
            mPath.close();
            c.drawPath(mPath, mFill);
            color(P.accent);
            mPath.reset();
            mPath.moveTo(4, -68);
            mPath.lineTo(18, -65 + (float) Math.sin(t * 3) * 1.5f);
            mPath.lineTo(4, -62);
            mPath.close();
            c.drawPath(mPath, mFill);
            c.restoreToCount(save);
            line(P.light, 0.35, 1.4f);
            mPath.reset();
            for (int i = 0; i < 4; i++) {
                float y = 46 + i * 12, ph = t * 0.6f + i;
                mPath.moveTo(-100, y);
                for (int x = -100; x <= 100; x += 10) {
                    mPath.lineTo(x, y + (float) Math.sin(x * 0.08 + ph) * 1.6f);
                }
            }
            c.drawPath(mPath, mLine);
        }

        /** A windmill on the hills at dusk, its sails turning about the hub as on a rackwork slide; birds over it. */
        private void mill(Canvas c, Pal P, float t) {
            shade(P.millSky);
            c.drawRect(-100, -100, 100, 45, mFill);
            color(P.light, 0.9);
            dot(c, 46, 26, 18);
            color(P.far);
            mPath.reset();
            mPath.moveTo(-100, 34);
            mPath.quadTo(-30, 18, 20, 30);
            mPath.quadTo(70, 40, 100, 28);
            mPath.lineTo(100, 100);
            mPath.lineTo(-100, 100);
            mPath.close();
            c.drawPath(mPath, mFill);
            color(P.ground);
            mPath.reset();
            mPath.moveTo(-100, 48);
            mPath.quadTo(-40, 18, 10, 40);
            mPath.quadTo(60, 60, 100, 56);
            mPath.lineTo(100, 100);
            mPath.lineTo(-100, 100);
            mPath.close();
            c.drawPath(mPath, mFill);
            color(P.ink);
            mPath.reset();
            mPath.moveTo(-40, 42);
            mPath.lineTo(-12, 42);
            mPath.lineTo(-17, -8);
            mPath.lineTo(-35, -8);
            mPath.close();
            mPath.moveTo(-38, -8);
            mPath.lineTo(-14, -8);
            mPath.quadTo(-26, -26, -38, -8);
            mPath.close();
            c.drawPath(mPath, mFill);
            color(P.light, 0.85);
            mPath.reset();
            mPath.moveTo(-29, 42);
            mPath.lineTo(-29, 34);
            mPath.arcTo(new RectF(-29, 31, -23, 37), 180, 180, false);
            mPath.lineTo(-23, 42);
            mPath.close();
            c.drawPath(mPath, mFill);
            c.drawRect(-28, 12, -24, 18, mFill);
            int save = c.save();
            c.translate(-26, -14);
            c.rotate((float) Math.toDegrees(t * 2 * Math.PI / 16));
            color(P.ink);
            line(P.ink, 1, 1);
            for (int k = 0; k < 4; k++) {
                int arm = c.save();
                c.rotate(k * 90);
                c.drawRect(-1.2f, -50, 1.2f, 0, mFill);
                c.drawRect(1.2f, -48, 10.2f, -8, mLine);
                mPath.reset();
                for (int y = -44; y < -8; y += 7) {
                    mPath.moveTo(1.2f, y);
                    mPath.lineTo(10.2f, y);
                }
                c.drawPath(mPath, mLine);
                c.restoreToCount(arm);
            }
            dot(c, 0, 0, 3);
            c.restoreToCount(save);
            color(P.ink);
            mPath.reset();
            mPath.moveTo(40, 54);
            mPath.lineTo(40, 42);
            mPath.lineTo(52, 34);
            mPath.lineTo(64, 42);
            mPath.lineTo(64, 54);
            mPath.close();
            c.drawPath(mPath, mFill);
            color(P.light);
            c.drawRect(48, 44, 53, 49, mFill);
            line(P.ink, 1, 1.3f);
            mPath.reset();
            for (float[] bird : new float[][] {{20, -50}, {34, -60}}) {
                float x = bird[0], y = bird[1], fl = (float) Math.sin(t * 4 + x) * 2;
                mPath.moveTo(x - 6, y - fl);
                mPath.quadTo(x - 3, y - 3, x, y);
                mPath.quadTo(x + 3, y - 3, x + 6, y - fl);
            }
            c.drawPath(mPath, mLine);
        }

        /** A montgolfière over the land: a pear of paper in gores, a band, the basket on four cords; it drifts a little. */
        private void balloon(Canvas c, Pal P, float t) {
            shade(P.balloonSky);
            c.drawRect(-100, -100, 100, 100, mFill);
            color(P.light, 0.75);
            pill(c, -90 + (t * 1.5f) % 30, -70, 60, 12);
            pill(c, -80 + (t * 1.5f) % 30, -78, 34, 12);
            pill(c, 30 - t % 20, -30, 70, 10);
            pill(c, 44 - t % 20, -38, 36, 10);
            color(P.far);
            mPath.reset();
            mPath.moveTo(-100, 64);
            mPath.quadTo(-40, 44, 20, 60);
            mPath.quadTo(70, 70, 100, 56);
            mPath.lineTo(100, 100);
            mPath.lineTo(-100, 100);
            mPath.close();
            c.drawPath(mPath, mFill);
            color(P.ground);
            mPath.reset();
            mPath.moveTo(-100, 80);
            mPath.quadTo(0, 62, 100, 80);
            mPath.lineTo(100, 100);
            mPath.lineTo(-100, 100);
            mPath.close();
            c.drawPath(mPath, mFill);
            color(P.ink);
            for (float x : new float[] {-64, -50, 52, 66}) {
                c.drawRect(x - 0.8f, 70, x + 0.8f, 78, mFill);
                dot(c, x, 68, 5);
            }
            int save = c.save();
            c.translate((float) Math.sin(t * 2 * Math.PI / 13) * 6, -8 + (float) Math.sin(t * 2 * Math.PI / 9) * 5);
            mPath.reset();
            mPath.moveTo(0, -54);
            mPath.cubicTo(34, -54, 42, -26, 34, -4);
            mPath.cubicTo(28, 12, 14, 20, 9, 28);
            mPath.lineTo(-9, 28);
            mPath.cubicTo(-14, 20, -28, 12, -34, -4);
            mPath.cubicTo(-42, -26, -34, -54, 0, -54);
            mPath.close();
            color(P.balloon);
            c.drawPath(mPath, mFill);
            int clip = c.save();
            c.clipPath(mPath);
            shade(P.balloonSheen);
            c.drawRect(-45, -60, 45, 32, mFill);
            line(P.ink, 0.45, 1);
            Path gores = new Path();
            for (float g : new float[] {-0.62f, -0.25f, 0.25f, 0.62f}) {
                gores.moveTo(0, -54);
                gores.cubicTo(g * 50, -48, g * 52, -10, g * 12, 28);
            }
            c.drawPath(gores, mLine);
            color(P.light, 0.7);
            c.drawRect(-45, -10, 45, -6, mFill);
            c.drawRect(-45, 8, 45, 10.5f, mFill);
            c.restoreToCount(clip);
            line(P.ink, 1, 0.9f);
            c.drawLine(-9, 28, -6, 40, mLine);
            c.drawLine(-3, 28, -2, 40, mLine);
            c.drawLine(3, 28, 2, 40, mLine);
            c.drawLine(9, 28, 6, 40, mLine);
            color(P.ink);
            c.drawRect(-7, 40, 7, 49, mFill);
            c.restoreToCount(save);
        }

        private void pill(Canvas c, float x, float y, float w, float h) {
            c.drawRoundRect(x, y, x + w, y + h, h / 2, h / 2, mFill);
        }

        /** The hill town of the other background, houses stepping up to its bell tower, a festoon breathing in front. */
        private void town(Canvas c, Pal P, float t) {
            shade(P.townSky);
            c.drawRect(-100, -100, 100, 45, mFill);
            color(P.light, 0.75);
            float[][] stars = {{-60, -70, 1.2f}, {-10, -88, 1}, {40, -76, 1.3f}, {75, -56, 1}, {-84, -40, 1.1f}, {16, -60, 0.9f}};
            for (float[] s : stars) {
                dot(c, s[0], s[1], s[2]);
            }
            color(P.far);
            mPath.reset();
            mPath.moveTo(-100, 30);
            mPath.quadTo(-40, 12, 10, 22);
            mPath.quadTo(60, 32, 100, 18);
            mPath.lineTo(100, 100);
            mPath.lineTo(-100, 100);
            mPath.close();
            c.drawPath(mPath, mFill);
            float[][] houses = {{-92, 20, 18}, {-74, 12, 16}, {-58, 6, 20}, {-38, 2, 18}, {-20, -4, 16}, {14, -2, 18}, {32, 4, 16},
                    {48, 10, 20}, {68, 16, 18}, {86, 22, 16}};
            color(P.ink);
            mPath.reset();
            for (float[] h : houses) {
                float x = h[0], y = h[1], w = h[2];
                mPath.addRect(x, y, x + w, y + 100, Path.Direction.CW);
                mPath.moveTo(x - 2, y);
                mPath.lineTo(x + w / 2, y - 7);
                mPath.lineTo(x + w + 2, y);
                mPath.close();
            }
            mPath.addRect(-4, -40, 12, 100, Path.Direction.CW);
            mPath.moveTo(-6, -40);
            mPath.lineTo(4, -56);
            mPath.lineTo(14, -40);
            mPath.close();
            c.drawPath(mPath, mFill);
            color(P.light, 0.9);
            float[][] lights = {{-86, 30}, {-52, 16}, {-32, 12}, {20, 8}, {54, 20}, {74, 28}, {-68, 22}, {38, 14}, {1, -30}};
            for (float[] l : lights) {
                c.drawRect(l[0], l[1], l[0] + 3.5f, l[1] + 5, mFill);
            }
            shade(P.townGround);
            c.drawRect(-100, 46, 100, 106, mFill);
            line(P.ink, 1, 1.2f);
            mPath.reset();
            mPath.moveTo(-100, -6);
            mPath.quadTo(0, 50, 100, -10);
            c.drawPath(mPath, mLine);
            for (int i = 1; i < 8; i++) {
                float x = P.townLanterns[i - 1][0], y = P.townLanterns[i - 1][1];
                float br = 0.75f + 0.25f * (float) Math.sin(t * 1.2 + i * 1.7);
                shade(P.townGlow[i - 1]);
                mFill.setAlpha(Math.round(255 * br));
                c.drawRect(x - 12, y - 4, x + 12, y + 20, mFill);
                mFill.setAlpha(255);
                color(i % 2 == 1 ? P.light : P.accent);
                c.drawOval(x - 4, y + 3, x + 4, y + 13, mFill);
                c.drawLine(x, y, x, y + 3, mLine);
            }
        }
    }
}
