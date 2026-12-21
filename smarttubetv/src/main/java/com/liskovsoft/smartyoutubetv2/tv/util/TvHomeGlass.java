package com.liskovsoft.smartyoutubetv2.tv.util;

import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;
import android.provider.Settings;
import android.view.View;
import android.view.animation.PathInterpolator;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.HashMap;
import java.util.Map;

/**
 * Glass, shadow, focus, type and motion of the TV Home launcher (Ui.kt, Motion.kt, Look.kt), ported for Laterna.
 * Sizes are written as on the launcher, in px of a 1920 x 1080 screen; {@link #px} scales them to the real one.
 * Colors are the launcher's dark look in the world Cherry at evening, the look of the approved design.
 */
public final class TvHomeGlass {
    private TvHomeGlass() {
    }

    // ----- colors (Look.kt, dark, Cherry, evening) -----

    /** Glass of bar and shelf, frosted. */
    public static int GLASS_TINT = 0xA81A1A1E;
    /** Glass over a video before its frost has come: dark enough to hide the picture as the frost does. */
    static final int NIGHT_GLASS = 0xE01A1820;
    /** Glass of a menu: a little milkier, so its few words stay easy to read. */
    public static int GLASS_MENU = 0xC21A1A1E;
    /** Glass of the sheets (settings): milkier again, for what is read on them. */
    public static int GLASS_STRONG = 0xCC1C1C20;
    public static final int GLASS_SHEEN = 0x17FFFFFF;
    public static final int GLASS_LINE = 0x24FFFFFF;
    public static final int FOCUS = Color.WHITE;
    /** mix(tone, white, 0.60): where the edge of light lets the light out again, lower right. */
    public static int FOCUS_END = 0xFFEC8588;
    public static final int FOCUS_FILL = 0x2EFFFFFF;
    public static final int FOCUS_FILL_END = 0x14FFFFFF;
    /** The accent itself, as the design's accglow: a focused tile glows in the color it stands in, not in white. */
    public static int FOCUS_GLOW = 0x99E03438;
    public static final int FOCUS_INNER = 0x59000000;
    public static final int TILE_SHADE = 34;
    /** mix(tone, white, 0.52): the accent for words and marks. */
    public static int ACCENT = 0xFFEF9598;

    /**
     * The colors of one look, dark or light, as Andito's Look.set gives them. The fields above are the dark look's and
     * stay for what is always dark (the player over a video); everything on a screen asks of(context), which is the
     * light look on a screen Laterna shows light (LaternaData.look) and the dark one elsewhere.
     */
    public static final class Palette {
        public final boolean light;
        /** Words, and the soft line under them. */
        public int text, soft;
        /** Glass of bar and shelf, of a menu, of the sheets; the light from above on it and its edge line. */
        public int tint, menu, strong, sheen, line;
        /** The focus: its edge from light (upper left) to the accent (lower right), the lit plate, the glow, the inner line. */
        public int focus, focusEnd, focusFill, focusFillEnd, focusGlow, focusInner;
        /** The ring around a picture tile with the focus, and the fine edge on every picture. */
        public int ring, pictureEdge;
        /** How strongly a tile without the focus is shaded, 0 to 255. */
        public int tileShade;
        /** The accent for words and marks. */
        public int accent;
        /** A small surface on the glass (a round button, a chip) and its edge; the stronger plate of a small button. */
        public int layer, layerLine, strongTop, strongBottom;
        /** The calm plate of a wide field: its veil and its ring. */
        public int calmFill, calmEdge;
        /** A scroll track and its grip. */
        public int track, grip;
        /** How strong shadows are, as a share of the dark look's. */
        public float shadow;

        Palette(boolean light) {
            this.light = light;
            if (light) {
                text = 0xFF282828;
                soft = 0xFF4A4A4A;
                sheen = alpha(Color.WHITE, 0.34f);
                line = 0xCCFFFFFF;
                focus = 0xFF1E1E1E;
                focusFill = 0x99FFFFFF;
                focusFillEnd = 0x66FFFFFF;
                focusInner = Color.WHITE;
                ring = alpha(0xFF1E1E1E, 0.92f);
                pictureEdge = alpha(Color.BLACK, 0.08f);
                tileShade = 20;
                layer = 0xA8FFFFFF;
                layerLine = 0x0F000000;
                strongTop = 0xCCFFFFFF;
                strongBottom = 0x99FFFFFF;
                calmFill = 0x80FFFFFF;
                calmEdge = alpha(0xFF1E1E1E, 0.55f);
                track = 0x14000000;
                grip = 0x73000000;
                shadow = 0.5f;
            } else {
                text = Color.WHITE;
                soft = 0xFFC8C8C8;
                sheen = GLASS_SHEEN;
                line = GLASS_LINE;
                focus = FOCUS;
                focusFill = FOCUS_FILL;
                focusFillEnd = FOCUS_FILL_END;
                focusInner = FOCUS_INNER;
                ring = alpha(Color.WHITE, 0.92f);
                pictureEdge = alpha(Color.WHITE, 0.10f);
                tileShade = TILE_SHADE;
                layer = 0x14FFFFFF;
                layerLine = 0x1AFFFFFF;
                strongTop = 0x5CFFFFFF;
                strongBottom = 0x33FFFFFF;
                calmFill = 0x14FFFFFF;
                calmEdge = 0x9EFFFFFF;
                track = 0x1FFFFFFF;
                grip = 0x8CFFFFFF;
                shadow = 1f;
            }
            accent(0xFFE03438);
            glass(1f);
        }

        void accent(int color) {
            if (light) {
                focusEnd = mix(color, 0xFF000000, 0.62f) | 0xFF000000;
                focusGlow = alpha(mix(color, 0xFF000000, 0.80f), 0.42f);
                accent = mix(color, 0xFF000000, 0.70f) | 0xFF000000;
            } else {
                focusEnd = mix(color, 0xFFFFFFFF, 0.60f) | 0xFF000000;
                focusGlow = (color & 0x00FFFFFF) | 0x99000000;
                accent = mix(color, 0xFFFFFFFF, 0.52f) | 0xFF000000;
            }
        }

        void glass(float milk) {
            if (light) {
                tint = alpha(Color.WHITE, 0xAD / 255f * milk);
                menu = alpha(Color.WHITE, 0.72f * (0.55f + 0.45f * milk));
                strong = alpha(0xFFFAFAFA, 0.74f * (0.55f + 0.45f * milk));
            } else {
                tint = alpha(0xFF1A1A1E, 0xA8 / 255f * milk);
                menu = alpha(0xFF1A1A1E, 0.76f * (0.55f + 0.45f * milk));
                strong = alpha(0xFF1C1C20, 0.80f * (0.55f + 0.45f * milk));
            }
        }

        /**
         * A glass tint of the dark look in this look: the dark glass of bar, menu or sheet becomes its light twin; any
         * other tint (one made for a place, such as the glass over a video) stays as it is.
         */
        public int glassOf(int darkTint) {
            if (!light) {
                return darkTint;
            }
            if (darkTint == GLASS_TINT || darkTint == DARK.tint) {
                return tint;
            }
            if (darkTint == GLASS_MENU || darkTint == DARK.menu) {
                return menu;
            }
            if (darkTint == GLASS_STRONG || darkTint == DARK.strong) {
                return strong;
            }
            return darkTint;
        }
    }

    public static final Palette DARK = new Palette(false);
    public static final Palette LIGHT = new Palette(true);

    /** The look of the screen this context belongs to: light on a screen Laterna shows light, else dark. */
    public static Palette of(@Nullable Context context) {
        return com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData.light(context) ? LIGHT : DARK;
    }

    /**
     * What the page steps back under while the rail is open: black in the dark look; in the light one a soft white,
     * as black there turned the glass a muddy grey.
     */
    public static int veilColor(@Nullable Context context) {
        return of(context).light ? 0xFFF4F1F2 : Color.BLACK;
    }

    // ----- motion (Motion.kt) -----

    /** Fast at first, then settling. Never easing in, that delays the answer to a key. */
    public static final TimeInterpolator EASE_OUT = new PathInterpolator(0.23f, 1f, 0.32f, 1f);
    public static final int FOCUS_IN = 140;
    public static final int FOCUS_OUT = 100;
    public static final int PRESS = 90;
    public static final int GLIDE = 280;
    public static final int MENU = 160;
    public static final int REVEAL = 180;
    public static final int SHEET_IN = 240;
    public static final int SHEET_OUT = 120;

    private static float sAnimatorScale = -1f;

    /**
     * The duration to hand to an animator so that it takes {@code real} ms on this TV. The TV runs its animations at
     * half the time (developer settings, 0.5); a glide written as 160 ms was over after 80 and looked like a jump.
     */
    /**
     * The focus and its light in the chosen accent (Laterna's settings). mix() takes the share of its first color: the
     * ring's end 60 % accent, the words' tone 52 %, the glow the accent itself (it glows in the color it has).
     */
    public static void accent(int color) {
        FOCUS_END = mix(color, 0xFFFFFFFF, 0.60f) | 0xFF000000;
        FOCUS_GLOW = (color & 0x00FFFFFF) | 0x99000000;
        ACCENT = mix(color, 0xFFFFFFFF, 0.52f) | 0xFF000000;
        DARK.accent(color);
        LIGHT.accent(color);
    }

    /**
     * How milky the glass is (Laterna's settings), by the launcher's rule (Look.kt): less milk lets more of the
     * picture through, and the blur behind it gets finer in step (Wallpaper.softness).
     */
    public static void glass(String level) {
        float milk = "soft".equals(level) ? 0.76f : "clear".equals(level) ? 0.54f : 1f;
        GLASS_TINT = alpha(0xFF1A1A1E, 0xA8 / 255f * milk);
        GLASS_MENU = alpha(0xFF1A1A1E, 0.76f * (0.55f + 0.45f * milk));
        GLASS_STRONG = alpha(0xFF1C1C20, 0.80f * (0.55f + 0.45f * milk));
        DARK.glass(milk);
        LIGHT.glass(milk);
        int across = "soft".equals(level) ? 224 : "clear".equals(level) ? 320 : 160;
        if (across != sBlurAcross) {
            sBlurAcross = across;
            sBlurRadius = "soft".equals(level) ? 3 : "clear".equals(level) ? 2 : 4;
            sBlur = null;
            sThemeBlur = null;
        }
    }

    private static int sBlurAcross = 160;
    private static int sBlurRadius = 4;

    public static long ms(Context context, int real) {
        if (!com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData.motion()) {
            return 0; // Laterna's settings: no motion
        }
        if (sAnimatorScale < 0) {
            sAnimatorScale = Settings.Global.getFloat(context.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
        }
        return sAnimatorScale > 0 ? (long) (real / sAnimatorScale) : 0;
    }

    public static boolean motion(Context context) {
        return ms(context, 100) > 0;
    }

    // ----- sizes -----

    /** The user's Scale UI, read once: a change restarts the app, as its dp do (MotherActivity caches them too). */
    private static float sUiScale = -1f;

    /**
     * A size of the 1920 x 1080 design on this screen, times the user's Scale UI, so the px sizes grow and shrink with the
     * dp ones (shelf inset, cards) and the rail stays on the shelf's edge.
     */
    public static float px(Context context, float v) {
        if (sUiScale < 0) {
            sUiScale = com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData.instance(context).getUIScale();
        }
        int w = Math.max(context.getResources().getDisplayMetrics().widthPixels, context.getResources().getDisplayMetrics().heightPixels);
        return v * w / 1920f * sUiScale;
    }

    public static int pxi(Context context, float v) {
        return Math.round(px(context, v));
    }

    // ----- type (Ui.kt, Display) -----

    private static final Map<String, Typeface> sCuts = new HashMap<>();

    /** Any cut of the family's face: weight, width in percent, optical size. */
    public static Typeface cut(Context context, int weight, int width, int optical) {
        String key = weight + " " + width + " " + optical;
        Typeface face = sCuts.get(key);
        if (face == null) {
            try {
                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    face = new Typeface.Builder(context.getAssets(), "fonts/BricolageGrotesque.ttf")
                            .setFontVariationSettings("'wght' " + weight + ", 'wdth' " + width + ", 'opsz' " + optical).build();
                } else {
                    face = fixedCut(context, weight, width, optical);
                }
            } catch (Exception e) {
                face = weight >= 600 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT;
            }
            sCuts.put(key, face);
        }
        return face;
    }

    /**
     * Before Android 8 a variable font shows its default cut only (800, 100, 96: the display one). The build for older
     * devices carries the other weights as files of their own (src/stlaternalegacy/make-cuts.py).
     */
    private static Typeface fixedCut(Context context, int weight, int width, int optical) {
        if (weight >= 750 && width >= 90 && optical > 48) {
            return Typeface.createFromAsset(context.getAssets(), "fonts/BricolageGrotesque.ttf");
        }
        int near = weight >= 750 ? 800 : weight >= 650 ? 700 : weight >= 550 ? 600 : 500;
        return Typeface.createFromAsset(context.getAssets(),
                "fonts/Bricolage-" + (width < 90 ? "600-75" : near + "-100") + ".ttf");
    }

    /** The cut for running words of {@code sizePx} (design px): small words get the open, sturdy drawing. */
    public static Typeface text(Context context, int weight, int sizePx) {
        int optical = sizePx <= 26 ? 12 : sizePx <= 32 ? 16 : sizePx <= 48 ? 24 : 48;
        return cut(context, weight, 100, optical);
    }

    /** Large figures and titles: the fine drawing. */
    public static Typeface display(Context context, int weight, int width) {
        return cut(context, weight, width, 96);
    }

    // ----- the blurred picture behind the glass (Wallpaper.blur, frosted) -----

    /** The blurred copy and the scene and width it was made of, replaced whole from the thread that made it. */
    private static final class Blur {
        final String of;
        final Bitmap bitmap;

        Blur(String of, Bitmap bitmap) {
            this.of = of;
            this.bitmap = bitmap;
        }
    }

    private static volatile Blur sBlur;
    /** What the window shows blurred, behind the glass until the scene is built, and of which picture (main thread only). */
    private static Bitmap sThemeBlur;
    private static Bitmap sThemeBlurOf;

    /**
     * Whether Laterna shows itself light: the glass, the words and the scene's day pictures, as set under Settings,
     * Laterna, Light and dark (like Andito, with the sun, light, dark). Never with an OLED background. The player over a
     * video stays dark whatever this says: its screen is made dark (LaternaData.look), and of() asks the screen.
     */
    public static boolean light() {
        return com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData.light();
    }

    /**
     * Whether the scene shows the night, as the launcher's fixed dark mode picks it (Look.kt, Sun and the phase of a
     * fixed mode): evening light in the hours after sunrise and after sunset, the night by day and at night. The place
     * is the middle of Germany, as on the launcher.
     */
    public static boolean night() {
        java.util.Calendar now = java.util.Calendar.getInstance();
        int day = now.get(java.util.Calendar.DAY_OF_YEAR);
        double offset = now.getTimeZone().getOffset(now.getTimeInMillis()) / 60000.0;
        double b = 2 * Math.PI * (day - 81) / 364.0;
        double equationOfTime = 9.87 * Math.sin(2 * b) - 7.53 * Math.cos(b) - 1.5 * Math.sin(b);
        double declination = Math.toRadians(-23.44) * Math.cos(2 * Math.PI / 365.0 * (day + 10));
        double latitude = Math.toRadians(51.2);
        double cosHour = (Math.sin(Math.toRadians(-0.833)) - Math.sin(latitude) * Math.sin(declination))
                / (Math.cos(latitude) * Math.cos(declination));
        double halfDay = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, cosHour)))) * 4;
        double noon = 720 - 4 * 10.4 - equationOfTime + offset;
        int rise = (int) Math.round(noon - halfDay);
        int set = (int) Math.round(noon + halfDay);
        int minute = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE);
        boolean morning = minute >= rise && minute < Math.min(rise + 150, set);
        boolean evening = minute >= set && minute < set + 150;
        return !(morning || evening);
    }

    /** What the blurred copy depends on besides the scene: how wide it is drawn and blurred. */
    static String blurKey() {
        return sBlurAcross + "/" + sBlurRadius;
    }

    /** Whether the blurred copy of the scene that stands is ready. */
    static boolean blurredReady() {
        Blur blur = sBlur;
        return blur != null && blur.of.equals(TvHomeScene.key() + ":" + blurKey());
    }

    /**
     * A small, strongly blurred copy of the scene. Scaled up with filtering it reads as a wide blur. Builds the scene
     * first if need be and blocks while it does: never on the main thread (blurredNow() is for that).
     */
    public static Bitmap blurred(Context context) {
        TvHomeScene.prepare(context);
        synchronized (Blur.class) {
            String scene = TvHomeScene.key() + ":" + blurKey();
            Blur blur = sBlur;
            if (blur != null && blur.of.equals(scene)) {
                return blur.bitmap;
            }
            int across = sBlurAcross;
            int radius = sBlurRadius;
            // The scene still, drawn small at once: the blur needs no more than this.
            Bitmap out = blur(TvHomeScene.still(context, across), radius);
            sBlur = new Blur(scene, out);
            TvHomeScene.published();
            return out;
        }
    }

    /**
     * For the glass on the main thread: the blurred copy of the scene when it is ready, else the theme's picture
     * blurred, which is what the window shows until then; a worker is sent to make the copy, and the glass is drawn
     * anew when it is done (TvHomeScene.request()).
     */
    static Bitmap blurredNow(Context context) {
        Blur blur = sBlur;
        if (blur != null && blur.of.equals(TvHomeScene.key() + ":" + blurKey())) {
            return blur.bitmap;
        }
        TvHomeScene.request(context);
        if (blur != null && TvHomeScene.built()) {
            // The copy of a moment ago, while the new one is made: closer than the theme's picture.
            return blur.bitmap;
        }
        Bitmap standIn = TvHomeScene.standIn(context);
        if (sThemeBlur == null || sThemeBlurOf != standIn) {
            // What the window shows until the scene stands: the scene as it was last built, or the plain night.
            Bitmap theme = standIn;
            if (theme == null) {
                theme = Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888);
                theme.eraseColor(TvHomeScene.standInColor());
            }
            int h = Math.max(9, Math.round(sBlurAcross * theme.getHeight() / (float) theme.getWidth()));
            Bitmap small = Bitmap.createScaledBitmap(theme, sBlurAcross, h, true);
            if (small != theme && theme != standIn) {
                theme.recycle();
            }
            sThemeBlur = blur(small, sBlurRadius);
            sThemeBlurOf = standIn;
        }
        return sThemeBlur;
    }

    /** How many pixels across the blurred copies are, and the blur's radius in them (by the milk setting). */
    static int blurAcross() {
        return sBlurAcross;
    }

    static int blurRadius() {
        return sBlurRadius;
    }

    /** Three box blurs over a small picture, which it gives up for the result. */
    static Bitmap blur(Bitmap small, int radius) {
        int w = small.getWidth();
        int h = small.getHeight();
        int[] pixels = new int[w * h];
        small.getPixels(pixels, 0, w, 0, 0, w, h);
        for (int i = 0; i < 3; i++) {
            boxBlur(pixels, w, h, radius);
        }
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setPixels(pixels, 0, w, 0, 0, w, h);
        small.recycle();
        return out;
    }

    private static void boxBlur(int[] px, int w, int h, int radius) {
        int[] line = new int[Math.max(w, h)];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) line[x] = px[y * w + x];
            for (int x = 0; x < w; x++) px[y * w + x] = average(line, x, radius, w);
        }
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) line[y] = px[y * w + x];
            for (int y = 0; y < h; y++) px[y * w + x] = average(line, y, radius, h);
        }
    }

    private static int average(int[] line, int at, int radius, int size) {
        int r = 0, g = 0, b = 0, n = 0;
        for (int i = Math.max(0, at - radius); i <= Math.min(size - 1, at + radius); i++) {
            int c = line[i];
            r += (c >> 16) & 0xFF;
            g += (c >> 8) & 0xFF;
            b += c & 0xFF;
            n++;
        }
        return 0xFF000000 | ((r / n) << 16) | ((g / n) << 8) | (b / n);
    }

    // ----- glass (Ui.kt, GlassPanel) -----

    /**
     * Frosted glass without a live blur: the blurred scene behind the place the glass is at, a tint, a light line
     * along the edge, a light from above for glass that floats, and the soft shadow it casts on the scene.
     */
    public static final class Glass extends Drawable {
        private final View mHost;
        private final float mRadius;
        private final Paint mPicture = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        private final Paint mTint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mLight = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean mSceneBehind;
        private final boolean mSheen;
        private final Palette mPal;
        @Nullable private final SoftShadow mShadow;
        private final Matrix mFit = new Matrix();
        private final int[] mPlace = new int[2];
        private final RectF mBox = new RectF();
        private int mShown = 255;
        private int mTintColor;
        @Nullable private ColorFilter mTintFilter;
        @Nullable private Bitmap mBehind;

        public Glass(View host, float radius, int tint, boolean sheen, @Nullable SoftShadow shadow) {
            mHost = host;
            mRadius = radius;
            mSceneBehind = sceneBehind(host);
            mSheen = sheen;
            mShadow = shadow;
            mPal = of(host.getContext());
            mTintColor = mPal.glassOf(tint);
            mTint.setColor(mTintColor);
            mEdge.setStyle(Paint.Style.STROKE);
            mEdge.setStrokeWidth(px(host.getContext(), 2));
            mEdge.setColor(mPal.line);
        }

        @Override
        protected void onBoundsChange(@NonNull Rect bounds) {
            mLight.setShader(new LinearGradient(0, bounds.top, 0, bounds.top + bounds.height() * 0.5f, mPal.sheen, 0x00FFFFFF,
                    Shader.TileMode.CLAMP));
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) {
                return;
            }
            if (mShadow != null) {
                mShadow.draw(canvas, b.left, b.top, b.right, b.bottom, mShown / 255f);
            }
            mBox.set(b);
            // Over a video there is no scene to blur: the video's thumbnail, blurred, stands in for it, so the
            // player's glass is frosted as Home's is (TvHomeVideoTint.frost()).
            Bitmap blurred = mBehind != null ? mBehind : mSceneBehind ? blurredNow(mHost.getContext()) : TvHomeVideoTint.frost();
            if (blurred == null) {
                if (!mSceneBehind) {
                    // Until the thumbnail has come: dark glass that hides the video as the frost will, not a light
                    // tint the moving picture shows clear through (Leon 07.12.2026).
                    mTint.setColor(NIGHT_GLASS);
                    mTint.setAlpha(Color.alpha(NIGHT_GLASS) * mShown / 255);
                    canvas.drawRoundRect(mBox, mRadius, mRadius, mTint);
                }
                // Until the thumbnail has come: the tint alone.
                drawTop(canvas);
                return;
            }
            View root = mHost.getRootView();
            int screenW = Math.max(1, root.getWidth());
            int screenH = Math.max(1, root.getHeight());
            mHost.getLocationInWindow(mPlace);
            mFit.setScale((float) screenW / blurred.getWidth(), (float) screenH / blurred.getHeight());
            // Glass shows what lies behind the place it is at; the host's own scroll moves the canvas, not the glass.
            mFit.postTranslate(-mPlace[0] + mHost.getScrollX(), -mPlace[1] + mHost.getScrollY());
            BitmapShader shader = new BitmapShader(blurred, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            shader.setLocalMatrix(mFit);
            mPicture.setShader(shader);
            mPicture.setAlpha(mShown);
            // The tint in the same pass as the picture, as a filter on it: on the opaque picture the same as a second
            // round rect over it, but the shelf covers most of the screen and a whole pass costs the Chromecast's
            // GPU about 2 ms in every frame the scene moves.
            if (mTintFilter == null) {
                mTintFilter = new PorterDuffColorFilter(mTintColor, PorterDuff.Mode.SRC_ATOP);
            }
            mPicture.setColorFilter(mTintFilter);
            canvas.drawRoundRect(mBox, mRadius, mRadius, mPicture);
            drawTop(canvas, false);
        }

        private void drawTop(Canvas canvas) {
            drawTop(canvas, true);
        }

        private void drawTop(Canvas canvas, boolean tint) {
            if (tint) {
                mTint.setColor(mTintColor);
                mTint.setAlpha(Color.alpha(mTintColor) * mShown / 255);
                canvas.drawRoundRect(mBox, mRadius, mRadius, mTint);
            }
            if (mSheen) {
                mLight.setAlpha(mShown);
                canvas.drawRoundRect(mBox, mRadius, mRadius, mLight);
            }
            float half = mEdge.getStrokeWidth() / 2;
            mBox.inset(half, half);
            mEdge.setAlpha(Color.alpha(mPal.line) * mShown / 255);
            canvas.drawRoundRect(mBox, mRadius - half, mRadius - half, mEdge);
        }

        /**
         * A blurred picture to show through the glass in place of the scene, laid over the whole screen as the scene
         * is. Null: the scene, or over a video its blurred thumbnail.
         */
        public void setBehind(@Nullable Bitmap behind) {
            mBehind = behind;
        }

        public void setTint(int tint) {
            mTintColor = mPal.glassOf(tint);
            mTintFilter = null;
            invalidateSelf();
        }

        @Override
        public void setAlpha(int alpha) {
            mShown = alpha;
            invalidateSelf();
        }

        @Override
        public int getAlpha() {
            return mShown;
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** True where the scene lies behind the screen; over the player a video does, and glass shows its tint alone. */
    static boolean sceneBehind(View host) {
        Context context = host.getContext();
        while (context instanceof android.content.ContextWrapper && !(context instanceof android.app.Activity)) {
            context = ((android.content.ContextWrapper) context).getBaseContext();
        }
        return !(context instanceof android.app.Activity) || !context.getClass().getSimpleName().contains("Playback");
    }

    /** Glass inset into its view by these design px; the insets become the view's padding, as with an inset drawable. */
    public static Drawable glass(View host, float radius, int tint, boolean sheen, @Nullable SoftShadow shadow,
                                 int left, int top, int right, int bottom) {
        Glass glass = new Glass(host, radius, tint, sheen, shadow);
        if (left == 0 && top == 0 && right == 0 && bottom == 0) {
            return glass;
        }
        return new InsetDrawable(glass, left, top, right, bottom);
    }

    /**
     * A dark veil in the shape of a pane of glass, laid over it and what it holds: the page steps back behind the open
     * rail and its glass stays glass (a page made see-through instead showed the scene sharp behind it).
     */
    public static final class Veil extends Drawable {
        private final float mRadius;
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF mBox = new RectF();

        public Veil(float radius) {
            this(radius, Color.BLACK);
        }

        public Veil(float radius, int color) {
            mRadius = radius;
            mPaint.setColor(color);
            mPaint.setAlpha(0);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            if (mPaint.getAlpha() == 0 || getBounds().isEmpty()) {
                return;
            }
            mBox.set(getBounds());
            canvas.drawRoundRect(mBox, mRadius, mRadius, mPaint);
        }

        @Override
        public void setAlpha(int alpha) {
            if (mPaint.getAlpha() != alpha) {
                mPaint.setAlpha(alpha);
                invalidateSelf();
            }
        }

        @Override
        public int getAlpha() {
            return mPaint.getAlpha();
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    // ----- shadows (Ui.kt, SoftShadow) -----

    /**
     * The soft shadow of a rounded rectangle, made once as a small blurred picture and laid under any shape of that
     * rounding in nine parts. Shadows are what tells one layer from the next.
     */
    public static final class SoftShadow {
        private final float mRadius;
        private final float mDrop;
        private final int mPad;
        private final int mCorner;
        private final int mSize;
        private final int mKnee;
        private final int mStrip;
        private final Bitmap mPicture;
        private final Paint mPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Rect mSrc = new Rect();
        private final RectF mDst = new RectF();

        SoftShadow(float radius, float blur, float drop, float strength, int tone) {
            mRadius = radius;
            mDrop = drop;
            // Room for the whole blur: Android's blur of radius r has a sigma of 0.577 r + 0.5 and reaches some three
            // sigmas. A room of r cut every shadow and glow straight at r from its shape, where it still had about a
            // twentieth of its strength (the line above a focused card, 11.12.2026).
            mPad = (int) Math.ceil(blur * 1.75f + 2f);
            mCorner = mPad + (int) Math.ceil(radius + blur);
            mSize = mCorner * 2 + 2;
            mKnee = mPad + (int) Math.ceil(radius + Math.max(drop, blur * 0.75f));
            mStrip = mPad + (int) Math.ceil(drop) + 2;
            mPicture = Bitmap.createBitmap(mSize, mSize, Bitmap.Config.ARGB_8888);
            Paint soft = new Paint(Paint.ANTI_ALIAS_FLAG);
            soft.setColor((tone & 0x00FFFFFF) | (Math.round(255 * Math.max(0f, Math.min(1f, strength))) << 24));
            soft.setMaskFilter(new BlurMaskFilter(Math.max(0.5f, blur), BlurMaskFilter.Blur.NORMAL));
            new Canvas(mPicture).drawRoundRect(mPad, mPad, mSize - mPad, mSize - mPad, radius, radius, soft);
        }

        private void part(Canvas canvas, int sl, int st, int sr, int sb, float dl, float dt, float dr, float db) {
            mSrc.set(sl, st, sr, sb);
            mDst.set(dl, dt, dr, db);
            canvas.drawBitmap(mPicture, mSrc, mDst, mPaint);
        }

        /** Under an opaque shape with these bounds: only the rim of the shadow is drawn. */
        public void draw(Canvas canvas, float left, float top, float right, float bottom, float strength) {
            if (strength <= 0f || right - left < 2 * (mKnee - mPad) || bottom - top < 2 * (mKnee - mPad)) {
                return;
            }
            mPaint.setAlpha((int) (Math.min(1f, strength) * 255));
            float l = left - mPad;
            float t = top - mPad + mDrop;
            float r = right + mPad;
            float b = bottom + mPad + mDrop;
            float k = mKnee;
            float s = mStrip;
            part(canvas, 0, 0, mKnee, mKnee, l, t, l + k, t + k);
            part(canvas, mSize - mKnee, 0, mSize, mKnee, r - k, t, r, t + k);
            part(canvas, 0, mSize - mKnee, mKnee, mSize, l, b - k, l + k, b);
            part(canvas, mSize - mKnee, mSize - mKnee, mSize, mSize, r - k, b - k, r, b);
            part(canvas, mCorner, 0, mCorner + 2, mStrip, l + k, t, r - k, t + s);
            part(canvas, mCorner, mSize - mStrip, mCorner + 2, mSize, l + k, b - s, r - k, b);
            part(canvas, 0, mCorner, mStrip, mCorner + 2, l, t + k, l + s, b - k);
            part(canvas, mSize - mStrip, mCorner, mSize, mCorner + 2, r - s, t + k, r, b - k);
        }

        private static final Map<String, SoftShadow> sMade = new HashMap<>();

        private static SoftShadow of(float radius, float blur, float drop, float strength, int tone) {
            String key = radius + " " + blur + " " + drop + " " + strength + " " + tone;
            SoftShadow shadow = sMade.get(key);
            if (shadow == null) {
                shadow = new SoftShadow(radius, blur, drop, strength, tone);
                sMade.put(key, shadow);
            }
            return shadow;
        }

        /** Around the tile with the focus: light in the color of the accent, wider than the shadow and all around. */
        public static SoftShadow glow(Context c) {
            // The design's 0 18px 50px: wide, and more below the tile than above it.
            int glow = TvHomeGlass.of(c).focusGlow;
            return of(px(c, 24), px(c, 40), px(c, 14), Color.alpha(glow) / 255f, glow | 0xFF000000);
        }

        /** Under a tile: close and short, the tile lies on the glass. */
        public static SoftShadow tile(Context c) {
            return of(px(c, 24), px(c, 14), px(c, 6), 0.38f * TvHomeGlass.of(c).shadow, Color.BLACK);
        }

        /** Under bar, shelf and the small clock: wide and faint, glass that floats over the picture. */
        public static SoftShadow panel(Context c, float radius) {
            return of(radius, px(c, 40), px(c, 10), 0.42f * TvHomeGlass.of(c).shadow, Color.BLACK);
        }

        /** Under the section drawer: a layer in front of the page, clearer than the shelf's and reaching further. */
        public static SoftShadow drawer(Context c, float radius) {
            return of(radius, px(c, 48), px(c, 12), 0.7f * TvHomeGlass.of(c).shadow, Color.BLACK);
        }

        /** Under what opens over the screen, a menu or the settings: the highest layer, the deepest shadow. */
        public static SoftShadow floating(Context c, float radius) {
            return of(radius, px(c, 36), px(c, 14), 0.55f * TvHomeGlass.of(c).shadow, Color.BLACK);
        }
    }

    // ----- focus (Ui.kt, glassEdge, FocusPlate, Tile) -----

    /**
     * The edge of a piece of glass with the focus: it catches the light at the upper left corner, white, and lets it
     * out again at the lower right, in the accent. In between the edge is only half there.
     */
    public static Shader glassEdge(float left, float top, float right, float bottom) {
        return glassEdge(DARK, left, top, right, bottom);
    }

    /** The edge of light in a look: in the light one it runs from near black to the deepened accent. */
    public static Shader glassEdge(Palette pal, float left, float top, float right, float bottom) {
        int FOCUS = pal.focus;
        int FOCUS_END = pal.focusEnd;
        float corner = (float) (Math.atan2(bottom - top, right - left) / (2 * Math.PI));
        corner = Math.max(0.03f, Math.min(0.22f, corner));
        int faint = alpha(FOCUS, 0.38f);
        int side = alpha(mix(FOCUS, FOCUS_END, 0.5f), 0.55f);
        return new SweepGradient((left + right) / 2, (top + bottom) / 2,
                new int[] {side, FOCUS_END, faint, faint, FOCUS, alpha(FOCUS, 0.62f), side},
                new float[] {0f, corner, 0.27f, 0.5f - corner, 0.5f + corner, 1f - corner, 1f});
    }

    /** The calm plate's veil and ring (FocusPlate.calm). */
    private static final int CALM_FILL = 0x14FFFFFF;
    private static final int CALM_EDGE = 0x9EFFFFFF;

    /** The focus on a row or a button: a plate lit from above, with an edge of light. Fade it with setAlpha. */
    public static final class FocusPlate extends Drawable {
        private final float mRadius;
        private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int mShown = 255;
        private final RectF mBox = new RectF();
        private final Palette mPal;
        private int mFillTop;
        private int mFillBottom;
        private int mCut;
        private int mCutStart;
        private boolean mStale;
        private boolean mCalm;

        public FocusPlate(Context context, float radius) {
            mRadius = radius;
            mPal = of(context);
            mFillTop = mPal.focusFill;
            mFillBottom = mPal.focusFillEnd;
            mEdge.setStyle(Paint.Style.STROKE);
            mEdge.setStrokeWidth(px(context, 3));
        }

        /** A stronger plate for small round buttons over the scene, where the row's plate would read only as a ring. */
        public FocusPlate strong() {
            mFillTop = mPal.strongTop;
            mFillBottom = mPal.strongBottom;
            onBoundsChange(getBounds());
            return this;
        }

        /**
         * A calm plate for a wide field (the search): an even veil of light and an even ring, no light from above and
         * no sweep along the edge. On a field 1500 wide the row's plate read as a glare over its upper half with a
         * hot spot at one corner (Leon, 07.12.2026: "zu doll ... ein bisschen zu billig").
         */
        public FocusPlate calm() {
            mCalm = true;
            onBoundsChange(getBounds());
            return this;
        }

        /**
         * The plate drawn [end] px short of its bounds' end: a row laid out wider than it shows (TvHomeMenu, while
         * the list opens and closes). Its light is made again only when it is drawn.
         */
        public void cut(int end) {
            if (end != mCut) {
                mCut = end;
                mStale = true;
                if (mShown != 0) {
                    invalidateSelf();
                }
            }
        }

        /** The plate drawn [start] px short of its bounds' start: the drawer's rows, whose symbols stand at the end. */
        public void cutStart(int start) {
            if (start != mCutStart) {
                mCutStart = start;
                mStale = true;
                if (mShown != 0) {
                    invalidateSelf();
                }
            }
        }

        @Override
        protected void onBoundsChange(@NonNull Rect b) {
            int left = Math.min(b.right, b.left + mCutStart);
            int right = Math.max(left, b.right - mCut);
            if (mCalm) {
                mFill.setShader(null);
                mEdge.setShader(null);
                mStale = false;
                return;
            }
            mFill.setShader(new LinearGradient(0, b.top, 0, b.bottom, mFillTop, mFillBottom, Shader.TileMode.CLAMP));
            mEdge.setShader(glassEdge(mPal, left, b.top, right, b.bottom));
            mStale = false;
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            if (mShown == 0) {
                return;
            }
            Rect b = getBounds();
            if (mStale) {
                onBoundsChange(b);
            }
            float half = mEdge.getStrokeWidth() / 2;
            if (mCalm) {
                mFill.setColor(mPal.calmFill);
                mFill.setAlpha(Color.alpha(mPal.calmFill) * mShown / 255);
                mEdge.setColor(mPal.calmEdge);
                mEdge.setAlpha(Color.alpha(mPal.calmEdge) * mShown / 255);
            } else {
                mFill.setAlpha(mShown);
                mEdge.setAlpha(mShown);
            }
            int left = Math.min(b.right, b.left + mCutStart);
            mBox.set(left, b.top, Math.max(left, b.right - mCut), b.bottom);
            canvas.drawRoundRect(mBox, mRadius, mRadius, mFill);
            mBox.inset(half, half);
            canvas.drawRoundRect(mBox, mRadius - half, mRadius - half, mEdge);
        }

        @Override
        public void setAlpha(int alpha) {
            mShown = alpha;
            invalidateSelf();
        }

        @Override
        public int getAlpha() {
            return mShown;
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /**
     * The focus of a picture tile, as on the launcher's shelf, in two layers that share one state. Under the picture:
     * the shadow the tile casts and, with the focus, the light it throws. Over it: a breath of light from above and a
     * fine inner edge (the same light on every picture), a shade while it has no focus, and with the focus a ring of
     * light outside the picture, apart from it by a small gap. The tile does not grow.
     */
    /**
     * Held OK on a tile: a soft light over the tile's own round shape that fades in and out, instead of Leanback's ripple,
     * whose hard-edged circle grew past the card and was cut off by the next one (Leon, 10.12.2026: "nicht smooth, der
     * ist hart abgeschnitten"). White 14 percent on dark glass, black 8 percent on light.
     */
    public static Drawable pressLight(Context context, float radius) {
        android.graphics.drawable.GradientDrawable light = new android.graphics.drawable.GradientDrawable();
        light.setCornerRadius(radius);
        light.setColor(of(context).light ? 0x14000000 : 0x24FFFFFF);
        android.graphics.drawable.StateListDrawable states = new android.graphics.drawable.StateListDrawable();
        states.addState(new int[] {android.R.attr.state_pressed}, light);
        states.addState(new int[0], new android.graphics.drawable.ColorDrawable(0));
        states.setEnterFadeDuration((int) ms(context, 220));
        states.setExitFadeDuration((int) ms(context, 280));
        return states;
    }

    public static final class TileFocus {
        private final View mHost;
        private final float mRadius;
        private float mLit;
        private ValueAnimator mFade;
        public final Drawable under;
        public final Drawable over;

        public TileFocus(View host, float radius) {
            mHost = host;
            mRadius = radius;
            under = new Layer(true);
            over = new Layer(false);
        }

        public float radius() {
            return mRadius;
        }

        public void light(boolean on) {
            float to = on ? 1f : 0f;
            if (mFade != null) {
                mFade.cancel();
            }
            Context context = mHost.getContext();
            if (!motion(context) || !mHost.isLaidOut()) {
                mLit = to;
                mHost.invalidate();
                return;
            }
            mFade = ValueAnimator.ofFloat(mLit, to);
            mFade.setDuration(ms(context, on ? FOCUS_IN : FOCUS_OUT));
            mFade.setInterpolator(EASE_OUT);
            mFade.addUpdateListener(a -> {
                mLit = (float) a.getAnimatedValue();
                mHost.invalidate();
            });
            mFade.start();
        }

        private final class Layer extends Drawable {
            private final boolean mUnder;
            private final Paint mSheen = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint mInnerEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint mRing = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint mInner = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF mBox = new RectF();
            private final Palette mPal;

            Layer(boolean under) {
                mUnder = under;
                Context c = mHost.getContext();
                mPal = of(c);
                mInnerEdge.setStyle(Paint.Style.STROKE);
                mInnerEdge.setStrokeWidth(px(c, 2));
                mInnerEdge.setColor(mPal.pictureEdge);
                mRing.setStyle(Paint.Style.STROKE);
                mRing.setStrokeWidth(px(c, 4));
                // White all round, not the plates' edge of light: on a card its accent half sank into the tinted
                // glass and the lantern light, and the focus has to read from across the room. The accent stays
                // in the glow under the tile.
                mRing.setColor(mPal.ring);
                mInner.setStyle(Paint.Style.STROKE);
                mInner.setStrokeWidth(px(c, 2));
                mInner.setColor(mPal.focusInner);
            }

            private float mSheenShade = -1f;

            @Override
            protected void onBoundsChange(@NonNull Rect b) {
                mSheenShade = -1f;
            }

            /**
             * The breath of light from above and the shade of a tile without the focus in one gradient, so every
             * card costs one pass over it instead of two: per stop, the one color that over the picture gives the
             * same as the shade first and the light over it.
             */
            private void sheen(Rect b, float shade) {
                if (shade == mSheenShade) {
                    return;
                }
                mSheenShade = shade;
                float[] at = {0f, 0.1f, 0.2f, 0.3f, 0.4f, 1f};
                int[] colors = new int[at.length];
                for (int i = 0; i < at.length; i++) {
                    float light = 0.08f * Math.max(0f, 1f - at[i] / 0.4f);
                    float a = 1f - (1f - shade) * (1f - light);
                    int grey = a > 0f ? Math.round(255 * light / a) : 0;
                    colors[i] = Color.argb(Math.round(255 * a), grey, grey, grey);
                }
                mSheen.setShader(new LinearGradient(0, b.top, 0, b.bottom, colors, at, Shader.TileMode.CLAMP));
            }

            @Override
            public void draw(@NonNull Canvas canvas) {
                Rect b = getBounds();
                Context c = mHost.getContext();
                float r = mRadius;
                if (mUnder) {
                    SoftShadow.tile(c).draw(canvas, b.left, b.top, b.right, b.bottom, 1f);
                    if (mLit > 0f) {
                        SoftShadow.glow(c).draw(canvas, b.left, b.top, b.right, b.bottom, mLit);
                    }
                    return;
                }
                mBox.set(b);
                sheen(b, Math.round((1f - Math.min(1f, Math.max(0f, mLit))) * mPal.tileShade) / 255f);
                canvas.drawRoundRect(mBox, r, r, mSheen);
                float half = mInnerEdge.getStrokeWidth() / 2;
                mBox.inset(half, half);
                canvas.drawRoundRect(mBox, r - half, r - half, mInnerEdge);
                if (mLit <= 0f) {
                    return;
                }
                float gap = px(c, 5);
                float out = gap + mRing.getStrokeWidth() / 2;
                mRing.setAlpha((int) (mLit * 235));
                mBox.set(b.left - out, b.top - out, b.right + out, b.bottom + out);
                canvas.drawRoundRect(mBox, r + out, r + out, mRing);
                float near = gap - mInner.getStrokeWidth() / 2;
                mInner.setAlpha((int) (mLit * Color.alpha(mPal.focusInner)));
                mBox.set(b.left - near, b.top - near, b.right + near, b.bottom + near);
                canvas.drawRoundRect(mBox, r + near, r + near, mInner);
            }

            @Override
            public void setAlpha(int alpha) {
            }

            @Override
            public void setColorFilter(@Nullable ColorFilter colorFilter) {
            }

            @Override
            public int getOpacity() {
                return PixelFormat.TRANSLUCENT;
            }
        }
    }

    // ----- color helpers (Look.kt) -----

    public static int mix(int a, int b, float share) {
        float rest = 1 - share;
        return Color.rgb(Math.round(Color.red(a) * share + Color.red(b) * rest), Math.round(Color.green(a) * share + Color.green(b) * rest),
                Math.round(Color.blue(a) * share + Color.blue(b) * rest));
    }

    public static int alpha(int color, float share) {
        return (color & 0x00FFFFFF) | (Math.round(255 * share) << 24);
    }
}
