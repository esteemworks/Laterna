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
import android.view.View;
import android.util.DisplayMetrics;
import android.view.Choreographer;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.io.File;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Laterna's backgrounds, chosen in its settings (LaternaData.background()). The first is the lantern festoons: we
 * stand on a terrace at dusk, festoons of paper lanterns hang from its posts and from the pergola over our heads, and
 * beyond the balustrade lies a hill town, a bell tower and a domed church at the top, its wall below. Every tone comes
 * from the chosen accent, pulled towards the hour as TV Home does (Look.kt); by night the same town under stars. The
 * second is the magic lantern show (TvHomeMagica). Each also comes as an OLED cut: the same scene in steps of black,
 * fine edges in the accent, only its heart in colour. Both motifs also come in depth (TvHomeDepth), after the player's
 * sample picture: a lake town and the hall built as layers from far to near, the far ones soft, mist between them.
 * In the light mode (TvHomeGlass.light()) the lanterns, in both forms, show the same place by day: a pale sky, walls
 * and air warmed by the sun, the lanterns unlit paper, no lit windows. The magic lantern, in both forms, plays a
 * matinee with the house lights up (TvHomeMagica.hallDay); the plain background turns almost white. The OLED cuts
 * keep theirs.
 * <p>
 * The still parts are drawn once into two pictures (the sky, then hills, town and terrace with their shadows and the
 * grain of the paper); what moves is drawn each frame over them: the stars twinkle, the clouds drift, three swifts
 * circle the tower beating their wings at the shoulder, and the near lanterns swing on their cords while their light
 * breathes. The OLED cut keeps only the lanterns and a few faint stars moving. Units are the design's: 1920 by 1080.
 */
public final class TvHomeScene extends Drawable {
    private static final int DESIGN_W = 1920;
    private static final int DESIGN_H = 1080;
    /** The frame time while moving: 20 a second. The quickest motion, a swift's wing, needs no more. */
    private static final long FRAME_MS = 50;
    /**
     * How often the slow part of the scene is drawn anew: the sky with its stars and clouds and the town, or the hall
     * with its beams. In between it stands ready as one picture, so a frame is that picture and what moves quickly.
     */
    private static final long SLOW_MS = 250;
    /** How long the scene holds still after the last key or animation of a screen, so they have the frames alone. */
    private static final long HOLD_MS = 1800;
    /** How long the theme's picture takes to give way to the scene once it is built. */
    private static final long FADE_MS = 400;
    /** Raise when the drawing changes in a way the stamp of the installed app does not catch. */
    private static final int LAYERS_VERSION = 2;

    /** The pictures in use; replaced whole, from the thread that built them. */
    private static volatile Built sBuilt;
    /** Held while a scene is built, so two threads never build the same one. Never taken on the main thread. */
    private static final Object sBuildLock = new Object();
    /** What a worker was last sent to make ready (main thread only). */
    private static String sRequested;
    private static final long sEpoch = SystemClock.uptimeMillis();
    /** Since when the scene holds still (0 while it moves), and how long it held before (main thread only). */
    private static long sHeldAt;
    private static long sHeldFor;
    /** Whether the screens over the scenes are kept as pictures (main thread only). */
    private static boolean sStill;
    private static final Runnable sResume = TvHomeScene::resume;
    private static final android.os.Handler sMain = new android.os.Handler(android.os.Looper.getMainLooper());
    /** The scenes and screens to tell when a build is done (main thread only). */
    private static final List<java.lang.ref.WeakReference<TvHomeScene>> sScenes = new ArrayList<>();
    private static final List<java.lang.ref.WeakReference<android.app.Activity>> sScreens = new ArrayList<>();

    private final boolean mAnimated;
    @Nullable private final Drawable mTheme;
    private final Paint mBitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mWing = new Path();
    private final RectF mDst = new RectF();
    private TvHomeMagica.Drawer mMagica;
    private TvHomeDepth.Drawer mDepth;
    private int mAlpha = 255;
    private boolean mPosted;
    /** The slow part as one picture kept on the graphics chip (a RenderNode, Android 10 and later). */
    @Nullable private Object mSlow;
    @Nullable private Built mSlowOf;
    private float mSlowAt = -1;
    /** Whether this scene has shown the theme's picture, and when the scene began to come in over it. */
    private boolean mShowedTheme;
    private long mFadeFrom;

    /**
     * The scene for a window. Animated, it moves while it is shown and motion is on in Laterna's settings. Until the
     * pictures are built it shows the same scene as it was last built (standIn()), or the night of the start window
     * when there is none yet, and fades over to the scene. Never an older picture: that was the first thing seen
     * after an update, for the seconds the new drawing took.
     */
    public TvHomeScene(@Nullable Context context, boolean animated) {
        mAnimated = animated;
        Bitmap standIn = context != null ? standIn(context) : null;
        mTheme = standIn != null ? new android.graphics.drawable.BitmapDrawable(context.getResources(), standIn) : null;
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            sScenes.add(new java.lang.ref.WeakReference<>(this));
        }
    }

    /**
     * Makes the pictures for this screen, the background, the accent and the hour ready without waiting for them:
     * when they or the blurred copy behind the glass are not, a worker builds them, and the scenes and screens shown
     * meanwhile are drawn anew once it is done. For the main thread; cheap when all is ready.
     */
    public static void request(Context context) {
        String wanted = key(context) + ":" + TvHomeGlass.blurKey();
        Built b = sBuilt;
        if (b != null && b.key.equals(key(context)) && TvHomeGlass.blurredReady()) {
            return;
        }
        if (wanted.equals(sRequested)) {
            return;
        }
        sRequested = wanted;
        Context app = context.getApplicationContext();
        Thread worker = new Thread(() -> {
            try {
                prepare(app);
                TvHomeGlass.blurred(app);
            } catch (RuntimeException | OutOfMemoryError e) {
                android.util.Log.e("TvHomeScene", "Scene not built", e);
            }
            sMain.post(() -> {
                if (wanted.equals(sRequested)) {
                    sRequested = null;
                }
            });
        }, "laterna-scene");
        worker.start();
    }

    /** Remembers a screen whose glass is drawn anew once the scene and its blurred copy are ready. */
    public static void watch(android.app.Activity activity) {
        sScreens.add(new java.lang.ref.WeakReference<>(activity));
    }

    /**
     * Builds the pictures for this screen, the background, the accent and the hour, once; again only when one of
     * them changed. A later start finds the large pictures on disk and only reads them. Blocks while it builds:
     * never on the main thread (request() is for that).
     */
    public static void prepare(Context context) {
        String key = key(context);
        Built b = sBuilt;
        if (b != null && b.key.equals(key)) {
            return;
        }
        synchronized (sBuildLock) {
            b = sBuilt;
            if (b != null && b.key.equals(key)) {
                return;
            }
            DisplayMetrics metrics = context.getResources().getDisplayMetrics();
            int w = Math.max(metrics.widthPixels, metrics.heightPixels);
            int h = Math.min(metrics.widthPixels, metrics.heightPixels);
            long start = SystemClock.uptimeMillis();
            // The scene is what the first screen waits to show: built at the priority of drawing, not behind the
            // rest of the start.
            int tid = android.os.Process.myTid();
            int priority = android.os.Process.getThreadPriority(tid);
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_DISPLAY);
            Layers layers = new Layers(context, key);
            Built built;
            try {
                String background = LaternaData.background();
                built = build(key, w, h, TvHomeGlass.night(), day(background), LaternaData.accent(), background, layers);
            } finally {
                android.os.Process.setThreadPriority(priority);
            }
            sBuilt = built;
            android.util.Log.i("TvHomeScene", "Scene " + key + " ready in " + (SystemClock.uptimeMillis() - start) + " ms, "
                    + layers.loaded + " pictures read from disk");
            published();
            layers.save();
            if (layers.loaded == 0 || !standInFile(context, key).isFile()) {
                keepStandIn(context, key);
            }
        }
    }

    /** The night of the start window (laterna_splash_night), shown when there is no picture of the scene yet. */
    static final int NIGHT = 0xFF1B1027;
    /** How wide the picture for the next start is kept: a quarter of the pixels of the screen is plenty for seconds. */
    private static final int STAND_IN_WIDTH = 960;
    /** How many looks keep their picture: one for each background, accent and cut used lately. */
    private static final int STAND_INS = 4;
    private static String sStandInKey;
    @Nullable private static Bitmap sStandIn;

    /**
     * The scene for this look as it stood when it was last built, small, or null when it never was. Kept apart from
     * the large pictures and without the stamp of the installed app, so it is there on the first start after an
     * update too, while the new drawing is made.
     */
    @Nullable
    static synchronized Bitmap standIn(Context context) {
        String key = key(context);
        if (!key.equals(sStandInKey)) {
            sStandInKey = key;
            File file = standInFile(context, key);
            sStandIn = file.isFile() ? android.graphics.BitmapFactory.decodeFile(file.getPath()) : null;
        }
        return sStandIn;
    }

    private static File standInFile(Context context, String key) {
        return new File(new File(context.getCacheDir(), "laterna-standin"), Integer.toHexString(key.hashCode()) + ".jpg");
    }

    /** Keeps the scene just built, small, for the next start; the oldest of the other looks give way. */
    private static void keepStandIn(Context context, String key) {
        File file = standInFile(context, key);
        File dir = file.getParentFile();
        if (dir == null || (!dir.isDirectory() && !dir.mkdirs())) {
            return;
        }
        File part = new File(dir, file.getName() + ".part");
        Bitmap still = still(context, STAND_IN_WIDTH);
        try (java.io.FileOutputStream out = new java.io.FileOutputStream(part)) {
            still.compress(Bitmap.CompressFormat.JPEG, 90, out);
        } catch (java.io.IOException | RuntimeException e) {
            part.delete();
            return;
        } finally {
            still.recycle();
        }
        if (!part.renameTo(file)) {
            part.delete();
            return;
        }
        File[] all = dir.listFiles((d, name) -> name.endsWith(".jpg"));
        if (all != null && all.length > STAND_INS) {
            java.util.Arrays.sort(all, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
            for (int i = STAND_INS; i < all.length; i++) {
                all[i].delete();
            }
        }
    }

    /** Tells the scenes and screens shown that new pictures stand (from any thread). */
    static void published() {
        sMain.post(() -> {
            for (int i = sScenes.size() - 1; i >= 0; i--) {
                TvHomeScene scene = sScenes.get(i).get();
                if (scene == null) {
                    sScenes.remove(i);
                } else {
                    scene.invalidateSelf();
                }
            }
            for (int i = sScreens.size() - 1; i >= 0; i--) {
                android.app.Activity screen = sScreens.get(i).get();
                android.view.View root = screen != null && screen.getWindow() != null ? screen.getWindow().peekDecorView() : null;
                if (screen == null || screen.isDestroyed()) {
                    sScreens.remove(i);
                } else if (root != null) {
                    invalidateAll(root);
                }
            }
        });
    }

    /** Every view of a screen drawn anew, so the glass on it takes up the new blurred copy. */
    private static void invalidateAll(android.view.View view) {
        view.invalidate();
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                invalidateAll(group.getChildAt(i));
            }
        }
    }

    /** Which pictures stand: when this changes, the blurred copy behind the glass is made anew too. */
    public static String key() {
        Built b = sBuilt;
        return b != null ? b.key : "";
    }

    /** Whether the pictures that stand are those of the look now (not those of a moment ago). */
    static boolean current(Context context) {
        Built b = sBuilt;
        return b != null && b.key.equals(key(context));
    }

    /** Whether pictures stand at all; they may be those of a moment ago while the new ones are built. */
    public static boolean built() {
        return sBuilt != null;
    }

    private static String key(Context context) {
        DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        int w = Math.max(metrics.widthPixels, metrics.heightPixels);
        int h = Math.min(metrics.widthPixels, metrics.heightPixels);
        String background = LaternaData.background();
        return w + "x" + h + ":" + background + ":" + LaternaData.accentKey() + ":"
                + (day(background) ? "day" : TvHomeGlass.night() ? "night" : "evening");
    }

    /**
     * Whether the scene shows its day picture: in the light mode every background has one (the lanterns by day, the
     * magic lantern as a matinee with the house lights up, plain almost white); the OLED cuts stay dark.
     */
    private static boolean day(String background) {
        return TvHomeGlass.light() && (LaternaData.BACKGROUND_LANTERNS.equals(background)
                || LaternaData.BACKGROUND_DEPTH_LANTERNS.equals(background) || LaternaData.BACKGROUND_PLAIN.equals(background)
                || LaternaData.BACKGROUND_MAGICA.equals(background) || LaternaData.BACKGROUND_DEPTH_MAGICA.equals(background));
    }

    /** The colour the window shows before the scene stands: the light grey of the day picture, or the night. */
    static int standInColor() {
        return day(LaternaData.background()) ? 0xFFEEEAEE : NIGHT;
    }

    /** The scene still, at the given width, for the blurred copy behind the glass. Blocks as prepare() does. */
    public static Bitmap still(Context context, int width) {
        prepare(context);
        Built b = sBuilt;
        int height = Math.max(9, Math.round(width * b.height / (float) b.width));
        Bitmap out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        TvHomeScene scene = new TvHomeScene(null, false);
        scene.setBounds(0, 0, width, height);
        scene.draw(canvas);
        return out;
    }

    /**
     * The large pictures of one scene on disk, raw as they are in memory, so a later start reads them in a fraction
     * of the time it takes to draw them. Only the scene in use is kept; the stamp of the installed app is part of the
     * name, so an update never shows pictures of an older drawing.
     */
    static final class Layers {
        private final File mDir;
        private final String mStamp;
        private final String mPrefix;
        private final List<Object[]> mKeep = new ArrayList<>();
        int loaded;

        Layers(Context context, String key) {
            mDir = new File(context.getCacheDir(), "laterna-scene");
            long installed = 0;
            try {
                installed = context.getPackageManager().getPackageInfo(context.getPackageName(), 0).lastUpdateTime;
            } catch (android.content.pm.PackageManager.NameNotFoundException e) {
                // Then the version alone tells the pictures apart.
            }
            mStamp = key + ":" + installed + ":" + LAYERS_VERSION;
            mPrefix = Integer.toHexString(mStamp.hashCode()) + "-";
        }

        /** The picture of that name as it was kept, or null when there is none for this scene. */
        @Nullable
        Bitmap load(String name, int width, int height) {
            File file = new File(mDir, mPrefix + name);
            if (!file.isFile()) {
                return null;
            }
            try (java.io.FileInputStream in = new java.io.FileInputStream(file)) {
                java.io.DataInputStream head = new java.io.DataInputStream(in);
                if (!mStamp.equals(head.readUTF()) || head.readInt() != width || head.readInt() != height) {
                    return null;
                }
                java.nio.ByteBuffer pixels = java.nio.ByteBuffer.allocateDirect(width * height * 4);
                java.nio.channels.FileChannel channel = in.getChannel();
                while (pixels.hasRemaining() && channel.read(pixels) > 0) {
                    // read on
                }
                if (pixels.hasRemaining()) {
                    return null;
                }
                pixels.rewind();
                Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
                bitmap.copyPixelsFromBuffer(pixels);
                loaded++;
                return bitmap;
            } catch (java.io.IOException | RuntimeException e) {
                return null;
            }
        }

        /** Keeps a freshly drawn picture once the scene stands (save()). */
        void keep(String name, Bitmap bitmap) {
            mKeep.add(new Object[] {name, bitmap});
        }

        /** Writes the pictures kept, and lets go of those of other scenes. */
        void save() {
            if (mKeep.isEmpty()) {
                return;
            }
            File[] old = mDir.listFiles();
            if (old != null) {
                for (File f : old) {
                    if (!f.getName().startsWith(mPrefix)) {
                        f.delete();
                    }
                }
            }
            if (!mDir.isDirectory() && !mDir.mkdirs()) {
                return;
            }
            for (Object[] k : mKeep) {
                String name = (String) k[0];
                Bitmap bitmap = (Bitmap) k[1];
                File part = new File(mDir, mPrefix + name + ".part");
                try (java.io.FileOutputStream out = new java.io.FileOutputStream(part)) {
                    java.io.DataOutputStream head = new java.io.DataOutputStream(out);
                    head.writeUTF(mStamp);
                    head.writeInt(bitmap.getWidth());
                    head.writeInt(bitmap.getHeight());
                    head.flush();
                    java.nio.ByteBuffer pixels = java.nio.ByteBuffer.allocateDirect(bitmap.getByteCount());
                    bitmap.copyPixelsToBuffer(pixels);
                    pixels.rewind();
                    java.nio.channels.FileChannel channel = out.getChannel();
                    while (pixels.hasRemaining()) {
                        channel.write(pixels);
                    }
                } catch (java.io.IOException | RuntimeException e) {
                    part.delete();
                    continue;
                }
                if (!part.renameTo(new File(mDir, mPrefix + name))) {
                    part.delete();
                }
            }
            mKeep.clear();
        }
    }

    // ----- drawing each frame -----

    @Override
    public void draw(@NonNull Canvas canvas) {
        Built b = sBuilt;
        Rect bounds = getBounds();
        if (bounds.isEmpty()) {
            return;
        }
        if (b == null) {
            // Not built yet: the scene as it was last built stands, else the night of the start window.
            mShowedTheme = true;
            if (mTheme != null) {
                mTheme.setBounds(bounds);
                mTheme.draw(canvas);
            } else {
                canvas.drawColor(NIGHT);
            }
            return;
        }
        long now = SystemClock.uptimeMillis();
        int fade = 255;
        if (mShowedTheme) {
            if (mFadeFrom == 0) {
                mFadeFrom = now;
            }
            float u = Math.min(1f, (now - mFadeFrom) / (float) FADE_MS);
            fade = Math.round(255 * u * u * (3 - 2 * u));
            if (u >= 1f) {
                mShowedTheme = false;
            } else if (mTheme != null) {
                mTheme.setBounds(bounds);
                mTheme.draw(canvas);
            } else {
                canvas.drawColor(NIGHT);
            }
        }
        boolean moving = running();
        // Held, the scene stands where it was and goes on from there; without motion it stands at its start.
        float t = mAnimated && LaternaData.motion() ? clock(now) : 0f;
        float slow = (float) (Math.floor(t * 1000 / SLOW_MS) * SLOW_MS / 1000);
        int alpha = mAlpha * fade / 255;
        int save = alpha < 255 ? canvas.saveLayerAlpha(bounds.left, bounds.top, bounds.right, bounds.bottom, alpha)
                : canvas.save();
        canvas.translate(bounds.left, bounds.top);
        canvas.scale(bounds.width() / (float) b.width, bounds.height() / (float) b.height);
        // The pictures fill the whole screen in its own pixels; the moving parts are drawn in design units.
        if (b.show != null && mMagica == null) {
            mMagica = new TvHomeMagica.Drawer();
        }
        if (b.depth != null && mDepth == null) {
            mDepth = new TvHomeDepth.Drawer();
        }
        if (!(android.os.Build.VERSION.SDK_INT >= 29 && canvas.isHardwareAccelerated() && slowLayer(canvas, b, slow))) {
            drawSlow(canvas, b, slow);
        }
        canvas.translate(b.ox, b.oy);
        canvas.scale(b.s, b.s);
        if (b.plain) {
            // Nothing moves on the plain background.
        } else if (b.show != null) {
            mMagica.drawQuick(canvas, b, t);
        } else {
            if (b.depth != null) {
                mDepth.drawQuick(canvas, b, t);
            }
            if (b.swifts) {
                swifts(canvas, b, t);
            }
            lanterns(canvas, b, t);
        }
        canvas.restoreToCount(save);
        if ((moving || mShowedTheme) && !mPosted && getCallback() != null) {
            mPosted = true;
            Choreographer.getInstance().postFrameCallbackDelayed(mFrame, mShowedTheme ? 0 : FRAME_MS);
        }
    }

    private final Choreographer.FrameCallback mFrame = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            mPosted = false;
            if (running() && !sStill) {
                still(true); // the first time the scene moves: no key has come yet
            }
            if (running() || (mShowedTheme && isVisible())) {
                invalidateSelf();
            }
        }
    };

    /**
     * The slow part, in the pictures' pixels: the sky, its stars and clouds, and the town; or the hall, its beams and
     * the rows in front of them.
     */
    private void drawSlow(Canvas canvas, Built b, float t) {
        int save = canvas.save();
        if (b.show != null) {
            canvas.translate(b.ox, b.oy);
            canvas.scale(b.s, b.s);
            mMagica.drawSlow(canvas, b, t);
        } else if (b.depth != null) {
            canvas.translate(b.ox, b.oy);
            canvas.scale(b.s, b.s);
            mDepth.drawSlow(canvas, b, t);
        } else if (b.plain) {
            mDst.set(0, 0, b.width, b.height);
            canvas.drawBitmap(b.base, null, mDst, mBitmapPaint);
        } else {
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
        }
        canvas.restoreToCount(save);
    }

    /**
     * Draws the slow part as one picture the graphics chip keeps, drawn anew only when its moment changed. Every other
     * frame, and every frame of a screen's own animation over the scene, is then one picture and the quick parts.
     */
    @androidx.annotation.RequiresApi(29)
    private boolean slowLayer(Canvas canvas, Built b, float t) {
        android.graphics.RenderNode node = (android.graphics.RenderNode) mSlow;
        if (node == null) {
            node = new android.graphics.RenderNode("laterna-scene");
            node.setUseCompositingLayer(true, null);
            mSlow = node;
        }
        if (node.getWidth() != b.width || node.getHeight() != b.height) {
            node.setPosition(0, 0, b.width, b.height);
            mSlowOf = null;
        }
        if (mSlowOf != b || mSlowAt != t || !node.hasDisplayList()) {
            Canvas slow = node.beginRecording(b.width, b.height);
            try {
                drawSlow(slow, b, t);
            } finally {
                node.endRecording();
            }
            mSlowOf = b;
            mSlowAt = t;
        }
        canvas.drawRenderNode(node);
        return true;
    }

    private boolean running() {
        Built b = sBuilt;
        return mAnimated && LaternaData.motion() && sHeldAt == 0 && isVisible() && getCallback() != null
                && (b == null || !b.plain);
    }

    /** The scene's own time in seconds: it does not run on while the scene holds still. */
    private static float clock(long now) {
        return ((sHeldAt != 0 ? sHeldAt : now) - sEpoch - sHeldFor) / 1000f;
    }

    /**
     * Holds the scene still for a moment: while the remote is used and the screens animate, they have the frames to
     * themselves. The scene goes on from where it stood once nothing happened for a short while. Cheap, any thread.
     */
    public static void hold() {
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            sMain.post(TvHomeScene::hold);
            return;
        }
        if (sHeldAt == 0) {
            sHeldAt = SystemClock.uptimeMillis();
            still(false);
        }
        sMain.removeCallbacks(sResume);
        sMain.postDelayed(sResume, HOLD_MS);
    }

    /** True for a moment after a key or an animation of a screen (TvHomeScene.hold). Main thread. */
    public static boolean held() {
        return sHeldAt != 0;
    }

    private static void resume() {
        if (sHeldAt == 0) {
            return;
        }
        sHeldFor += SystemClock.uptimeMillis() - sHeldAt;
        sHeldAt = 0;
        for (int i = sScenes.size() - 1; i >= 0; i--) {
            TvHomeScene scene = sScenes.get(i).get();
            if (scene == null) {
                sScenes.remove(i);
            } else {
                scene.invalidateSelf();
            }
        }
        still(true);
    }

    /**
     * While the scene moves, nothing else on the screen does: the screen over it is kept as one picture (a hardware
     * layer on the window's content), and each frame of the scene draws the scene and that picture, not every shelf,
     * card and shadow again. On the Chromecast that is the difference between about 27 ms and a few ms a frame. The
     * picture goes with the first key, before the screen changes, so moving through it costs no more than before.
     */
    private static void still(boolean on) {
        sStill = on;
        for (int i = sScenes.size() - 1; i >= 0; i--) {
            TvHomeScene scene = sScenes.get(i).get();
            Object host = scene != null && scene.mAnimated ? scene.getCallback() : null;
            while (host instanceof Drawable) {
                host = ((Drawable) host).getCallback(); // Leanback's BackgroundManager holds the scene in its layers
            }
            if (!(host instanceof View)) {
                continue;
            }
            View content = ((View) host).findViewById(android.R.id.content);
            int want = on && LaternaData.motion() && scene.isVisible() ? View.LAYER_TYPE_HARDWARE : View.LAYER_TYPE_NONE;
            if (content != null && content.getLayerType() != want) {
                content.setLayerType(want, null);
            }
        }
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
            mPaint.setAlpha(Math.round(255 * breath * b.starAlpha));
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
        float s, ox, oy, starAlpha = 1;
        boolean night, swifts;
        /** The plain background (TvHomePlain): one still picture, nothing drawn over it, nothing that moves. */
        boolean plain;
        /** The magic lantern show, when that is the background; then the fields below for the lanterns stay empty. */
        TvHomeMagica.Show show;
        /** One of the backgrounds in depth (TvHomeDepth); its near lanterns, if any, are in the field below. */
        TvHomeDepth.Depth depth;
        Bitmap base, town;
        Bitmap[] clouds;
        RectF[] cloudAt;
        float[][] stars;
        Lantern[] lanterns;

        void recycle() {
            // The old pictures may still be on screen for a frame; the system frees them with the last reference.
        }
    }

    /** The accents in three tones each, light, strong and deep: the family's worlds, as in TV Home (LaternaData). */
    private static int[] tones(String accent) {
        int[] t = LaternaData.tones(accent);
        return new int[] {t[0] & 0xFFFFFF, t[1] & 0xFFFFFF, t[2] & 0xFFFFFF};
    }

    private static int[] rgb(int n) {
        return new int[] {(n >> 16) & 255, (n >> 8) & 255, n & 255};
    }

    /** The design's mix: the share of the first color, rounded as there. */
    static int[] mix(int[] a, int[] b, double s) {
        return new int[] {(int) Math.round(a[0] * s + b[0] * (1 - s)), (int) Math.round(a[1] * s + b[1] * (1 - s)),
                (int) Math.round(a[2] * s + b[2] * (1 - s))};
    }

    static int argb(int[] c) {
        return 0xFF000000 | (c[0] << 16) | (c[1] << 8) | c[2];
    }

    static int argb(int[] c, double alpha) {
        return ((int) Math.round(alpha * 255) << 24) | (c[0] << 16) | (c[1] << 8) | c[2];
    }

    /** The launcher's way to sink a tone into the dusk: darker, fuller, the warm hues pulled towards red (Look.kt). */
    static int[] deepen(int[] c, double amount) {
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
    static final class Rng {
        private long mSeed;

        Rng(long seed) {
            mSeed = seed;
        }

        double next() {
            mSeed = (mSeed * 16807) % 2147483647L;
            return mSeed / 2147483647.0;
        }
    }

    static final int[] WHITE = {255, 255, 255};
    static final int[] BLACK = {0, 0, 0};

    /** All the tones of the scene, from the accent and the hour (the design's look() and renderVals()). */
    static final class Look {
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
            haloC = flame;
        }

        /** The day picture of the light mode: set by day(), never with the OLED cut. */
        boolean day;

        /**
         * The day of the light mode: the accent pulled towards a clear sky, the horizon hazy and near white, walls
         * and air warmed by the sun, the lanterns unlit paper with no halo to speak of (the design's dayLook()).
         */
        static Look day(String accent) {
            Look L = new Look(accent, false);
            int[] t = tones(accent);
            int[] sky = {128, 178, 228};
            L.day = true;
            L.g1 = mix(rgb(t[0]), sky, 0.5);
            L.g2 = mix(rgb(t[1]), sky, 0.55);
            int[] g3 = mix(rgb(t[2]), sky, 0.5);
            L.base = mix(sky, L.g2, 0.72);
            L.w1 = mix(WHITE, L.g1, 0.45);
            L.w2 = mix(new int[] {255, 240, 222}, L.g2, 0.6);
            L.w3 = mix(g3, new int[] {158, 100, 74}, 0.45);
            L.w4 = mix(new int[] {250, 222, 206}, L.g1, 0.6);
            L.shadow = 0.22;
            L.flame = mix(WHITE, new int[] {255, 236, 200}, 0.55);
            L.air = mix(WHITE, mix(L.base, new int[] {236, 200, 170}, 0.45), 0.4);
            L.hor = mix(WHITE, L.w4, 0.55);
            L.deep = mix(L.w3, BLACK, 0.62);
            L.ink = mix(mix(g3, new int[] {60, 70, 80}, 0.5), WHITE, 0.85);
            L.glow = mix(WHITE, L.hor, 0.5);
            L.cord = mix(L.ink, L.air, 0.6);
            L.cap = mix(L.ink, L.w3, 0.6);
            L.swift = mix(L.ink, L.air, 0.7);
            L.haloC = L.air;
            return L;
        }

        /** The OLED cut: the same look with black in a few steps, the accent itself for the lanterns and fine edges. */
        boolean oled;
        int[] edge, lite, haloC;
        int[][] acc;

        static Look oled(String accent, boolean night) {
            Look o = new Look(accent, night);
            int[] t = tones(accent);
            o.oled = true;
            o.acc = new int[][] {rgb(t[0]), rgb(t[1]), rgb(t[2])};
            o.edge = o.acc[1];
            o.lite = o.acc[0];
            o.g1 = o.acc[1];
            o.g2 = mix(o.acc[2], o.acc[1], 0.5);
            o.w3 = mix(o.acc[2], BLACK, 0.4);
            o.flame = mix(WHITE, o.acc[0], 0.4);
            o.haloC = mix(o.acc[0], o.acc[1], 0.4);
            o.cord = new int[] {34, 34, 38};
            o.cap = new int[] {26, 26, 30};
            o.shadow = 0;
            return o;
        }
    }

    /** A step of black for the OLED cut, a hint cool. */
    static int[] k(int v) {
        return new int[] {v, v, v + 2};
    }

    /** A shape in black with its top edge in the accent: filled once in the edge colour lifted a little, then itself. */
    static void rim(Canvas canvas, Path path, int[] body, int[] edge, double alpha, float lift) {
        int save = canvas.save();
        canvas.translate(0, -lift);
        fill(canvas, path, argb(edge, alpha));
        canvas.restoreToCount(save);
        fill(canvas, path, argb(body));
    }

    static void fill(Canvas canvas, Path path, Shader shader) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(shader);
        canvas.drawPath(path, paint);
    }

    /** A row of houses: walls in three tones, the shaded side, roofs and their lit faces, windows dark and lit. */
    private static final class Row {
        final Path walls = new Path(), wallsB = new Path(), wallsC = new Path(), shade = new Path(), roofs = new Path(),
                roofLit = new Path(), dark = new Path(), lit = new Path(), all = new Path(), trees = new Path(),
                treesLit = new Path();
        double k;
    }

    static void rect(Path p, double a, double b, double c, double d) {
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
                            double scale, double[] skip, double depth, double litShare) {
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
                        arch(r < litShare ? row.lit : row.dark, wx, yy, ww, wh);
                    }
                }
            }
            x += w + (rnd.next() < 0.25 ? 4 * scale : 0);
        }
        return row;
    }

    private static Built build(String key, int width, int height, boolean night, boolean day, String accent,
                               String background, Layers layers) {
        Built b = new Built();
        b.key = key;
        b.width = width;
        b.height = height;
        night = night && !day;
        b.night = night;
        b.s = Math.max(width / (float) DESIGN_W, height / (float) DESIGN_H);
        b.ox = (width - DESIGN_W * b.s) / 2;
        b.oy = (height - DESIGN_H * b.s) / 2;
        boolean oled = LaternaData.BACKGROUND_LANTERNS_OLED.equals(background) || LaternaData.BACKGROUND_MAGICA_OLED.equals(background)
                || LaternaData.BACKGROUND_DEPTH_LANTERNS_OLED.equals(background) || LaternaData.BACKGROUND_DEPTH_MAGICA_OLED.equals(background);
        if (LaternaData.BACKGROUND_PLAIN.equals(background) || LaternaData.BACKGROUND_PLAIN_OLED.equals(background)) {
            TvHomePlain.build(b, accent, day, LaternaData.BACKGROUND_PLAIN_OLED.equals(background), layers);
            return b;
        }
        if (background.startsWith("depth_")) {
            TvHomeDepth.build(b, accent, night, day && !oled, oled, background.startsWith("depth_magica"), layers);
            return b;
        }
        if (LaternaData.BACKGROUND_MAGICA.equals(background) || LaternaData.BACKGROUND_MAGICA_OLED.equals(background)) {
            TvHomeMagica.build(b, accent, night, day && !oled, oled, layers);
            return b;
        }
        Look L = oled ? Look.oled(accent, night) : day ? Look.day(accent) : new Look(accent, night);
        b.baseColor = oled ? 0xFF000000 : argb(L.base);
        b.swiftInk = argb(L.swift);
        b.swifts = !oled;
        b.starAlpha = oled ? 0.4f : 1f;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        // The sky: from the deep base through the air to the horizon, and the town's glow rising behind it. In the
        // OLED cut black, with a breath of the accent where the town lies. Read from disk when it was kept.
        b.base = layers.load("base", width, height);
        if (b.base == null) {
            b.base = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            sky(b, L, oled, paint);
            layers.keep("base", b.base);
        }

        // Stars, by night only; in the OLED cut every third, faint.
        Rng starRnd = new Rng(13);
        List<float[]> stars = new ArrayList<>();
        for (int i = 0; i < 120; i++) {
            float x = Math.round(starRnd.next() * 1920), y = Math.round(starRnd.next() * 230);
            float r = (float) (Math.round((0.8 + starRnd.next() * 1.4) * 10) / 10.0);
            starRnd.next();
            if (night && stars.size() < (oled ? 36 : 120) && (!oled || i % 3 == 0)) {
                stars.add(new float[] {x, y, r});
            }
        }
        b.stars = stars.toArray(new float[0][]);

        // Clouds: terraces of pills over one flat underside, each on its own small picture so it can drift.
        b.clouds = new Bitmap[oled ? 0 : 2];
        b.cloudAt = new RectF[b.clouds.length];
        if (!oled) {
            cloud(b, L, 0, 1180, 150, new double[][] {{0, 520, 22}, {80, 300, 42}, {170, 150, 60}}, 0.28);
            cloud(b, L, 1, -120, 128, new double[][] {{0, 380, 20}, {60, 200, 38}}, 0.26);
        }

        // The festoons on the terrace's posts and on the pergola over our heads.
        Festoon back = festoon(L, new double[] {POSTS[0], POST_TOP + 10}, new double[] {960, 440}, new double[] {POSTS[1], POST_TOP + 10},
                1.4, new double[] {0.06, 0.14, 0.22, 0.3, 0.38, 0.46, 0.54, 0.62, 0.7, 0.78, 0.86, 0.94}, 9, 1);
        Festoon near2 = festoon(L, new double[] {-60, BEAM}, new double[] {800, 340}, new double[] {1560, BEAM}, 2.6,
                new double[] {0.37, 0.445, 0.52, 0.595, 0.67, 0.745}, 22, 3);
        Festoon near1 = festoon(L, new double[] {420, BEAM}, new double[] {1470, 336}, new double[] {2000, BEAM}, 2.2,
                new double[] {0.45, 0.53, 0.61, 0.69, 0.77, 0.85, 0.93}, 18, 2);

        // Hills, town, wall and terrace: one picture, read from disk when it was kept.
        b.town = layers.load("town", width, height);
        if (b.town == null) {
            b.town = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            town(b, L, oled, paint, back, near1, near2);
            layers.keep("town", b.town);
        }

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

    private static void sky(Built b, Look L, boolean oled, Paint paint) {
        Canvas sky = design(b.base, b);
        if (oled) {
            sky.drawColor(Color.BLACK);
            paint.setShader(new RadialGradient(1010, 420, 900, new int[] {argb(L.acc[2], 0.16), argb(L.acc[2], 0.04), argb(L.acc[2], 0)},
                    new float[] {0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
            sky.drawRect(-200, -200, 2120, 1280, paint);
        } else {
            paint.setShader(new LinearGradient(0, 0, 0, 420, new int[] {argb(L.base), argb(L.air), argb(L.hor)},
                    new float[] {0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            sky.drawRect(-200, -200, 2120, 1280, paint);
            paint.setShader(new RadialGradient(1010, 420, 900, new int[] {argb(L.glow, 0.5), argb(L.glow, 0.12), argb(L.glow, 0)},
                    new float[] {0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            sky.drawRect(-200, -200, 2120, 1280, paint);
            grain(b.base, new Random(9));
        }
        paint.setShader(null);
    }

    /** Hills, the far row with the tower and the church, two rows under it, the town wall, then the terrace. */
    private static void town(Built b, Look L, boolean oled, Paint paint, Festoon back, Festoon near1, Festoon near2) {
        Canvas town = design(b.town, b);
        Row far = town(31, -40, 1980, 286, 26, 70, 130, 0.8, new double[] {560, 740}, 120, oled ? 0.1 : 0.29);
        landmarks(far);
        // a narrow house in the gap the church leaves at its left
        rect(far.walls, 500, 294, 562, 1100);
        rect(far.all, 500, 280, 562, 1100);
        rect(far.shade, 548, 294, 562, 1100);
        for (Path p : new Path[] {far.roofs, far.all}) {
            p.moveTo(494, 294);
            p.lineTo(531, 280);
            p.lineTo(568, 294);
            p.close();
        }
        far.roofLit.moveTo(494, 294);
        far.roofLit.lineTo(531, 280);
        far.roofLit.lineTo(531, 294);
        far.roofLit.close();
        arch(far.lit, 512, 312, 7, 14);
        arch(far.dark, 530, 312, 7, 14);
        Row row1 = town(47, -107, 1990, 372, 30, 100, 170, 0.9, null, 76, oled ? 0.06 : 0.2);
        row1.k = 0.2;
        Row row2 = town(53, -113, 1990, 446, 24, 100, 160, 1.0, new double[] {520, 1380}, 52, oled ? 0.05 : 0.18);
        row2.k = 0.4;
        if (oled) {
            rim(town, hillPath(226, 26, 0.0034, 1.3), k(5), L.edge, 0.1, 2);
            rim(town, hillPath(262, 22, 0.0047, 4.1), k(7), L.edge, 0.14, 2);
            oledRow(town, L, far, k(11), 0.4, 0.6);
            oledRow(town, L, row1, k(14), 0.26, 0.5);
            oledRow(town, L, row2, k(17), 0.2, 0.45);
            Path wall = along(-60, 1980, 20, 0);
            wall.lineTo(1980, 800);
            wall.lineTo(-60, 800);
            wall.close();
            rim(town, wall, k(9), L.edge, 0.18, 2);
        } else {
            hill(town, b, L, 0, 5, 226, 26, 0.0034, 1.3, 30, new double[] {262, 22, 0.0047, 4.1});
            hill(town, b, L, 1, 7, 262, 22, 0.0047, 4.1, 40, new double[] {270});
            drawRow(town, b, L, far, true, 0.55);
            drawRow(town, b, L, row1, false, 0.42);
            drawRow(town, b, L, row2, false, 0.42);
            townWall(town, b, L, 800);
        }

        // The terrace we stand on.
        Terrace S = new Terrace();
        if (oled) {
            terraceOled(town, L, S, back);
        } else {
            terraceBold(town, b, L, S, back);
        }
        drawCord(town, L, near1);
        drawCord(town, L, near2);
        if (!oled) {
            grain(b.town, new Random(11));
        }
    }

    // ----- the terrace -----

    // Perspective and scale: at the balustrade 1 m is 144 units (the railing, coping to floor, is 1 m). The eye stands
    // 1.55 m above the floor, so the horizon and the vanishing point lie 1.55 m above the floor line there. Everything
    // on the terrace is sized from that: tiles 0.55 m, pots 0.37 m, lanterns about 0.14 m across, near or far. The near
    // festoons hang from the front beam of a pergola over our end of the terrace, 0.4 of the way to the balustrade and
    // 3 m up: there 1 m is some 360 units, so lanterns of the same size as the back ones are 2.5 times larger. The beam
    // itself is above the picture: drawn at its top edge it read as a band across the screen, not as a beam.
    private static final float VPX = 960, VPY = 520;
    private static final float CAP_TOP = 600, CAP_BOT = 620, BAL_BOT = 724, FLOOR = 744, BAL_X0 = 292, BAL_X1 = 1628;
    private static final float PILLAR_TOP = 582, POST_TOP = 290, BEAM = -30;
    private static final float[][] PILLARS = {{232, 292}, {1628, 1688}}, PIERS = {{722, 758}, {1162, 1198}};
    private static final float[] POSTS = {262, 1658};

    /** A line towards the vanishing point through (250, y): its height at x. */
    private static float onRay(float x, float yAt250) {
        return VPY + (x - VPX) * (yAt250 - VPY) / (250 - VPX);
    }

    /** The shapes of the terrace, the same for both cuts. */
    private static final class Terrace {
        final Path balusters = new Path(), balLit = new Path(), coping = new Path(), plinth = new Path(), piers = new Path(),
                pillars = new Path(), pillarCaps = new Path(), walls = new Path(), wallCaps = new Path(), floor = new Path(),
                joints = new Path(), posts = new Path(), knobs = new Path(),
                pots = new Path(), potRims = new Path(), crowns = new Path(), crownLit = new Path(), garden = new Path(),
                gardenLit = new Path();

        Terrace() {
            // the balustrade: two piers split it into three bays of balusters
            float[][] bays = {{BAL_X0, PIERS[0][0]}, {PIERS[0][1], PIERS[1][0]}, {PIERS[1][1], BAL_X1}};
            for (float[] bay : bays) {
                int n = Math.round((bay[1] - bay[0]) / 38);
                float step = (bay[1] - bay[0]) / n;
                for (int i = 0; i < n; i++) {
                    float cx = bay[0] + step * (i + 0.5f);
                    baluster(balusters, cx);
                    rect(balLit, cx - 12, CAP_BOT, cx - 7, BAL_BOT);
                }
            }
            rect(coping, PILLARS[0][1] - 4, CAP_TOP, PILLARS[1][0] + 4, CAP_BOT);
            rect(plinth, PILLARS[0][1] - 4, BAL_BOT, PILLARS[1][0] + 4, FLOOR);
            for (float[] p : PIERS) {
                rect(piers, p[0], CAP_BOT, p[1], BAL_BOT);
            }
            for (float[] p : PILLARS) {
                rect(pillars, p[0], PILLAR_TOP + 10, p[1], FLOOR);
                rect(pillarCaps, p[0] - 6, PILLAR_TOP, p[1] + 6, PILLAR_TOP + 12);
            }
            // the side walls run towards us: their inner faces, and their copings seen from above
            for (int m = 0; m < 2; m++) {
                poly(walls, m == 1, -80, onRay(-80, CAP_TOP), 250, CAP_TOP, 250, FLOOR, -80, onRay(-80, FLOOR));
                poly(wallCaps, m == 1, -80, onRay(-80, CAP_TOP) - 34, 236, CAP_TOP - 10, 250, CAP_TOP, -80, onRay(-80, CAP_TOP));
            }
            // the floor between them, and the joints of its tiles: along towards the vanishing point, across at even
            // steps of depth
            floor.moveTo(250, FLOOR);
            floor.lineTo(DESIGN_W - 250, FLOOR);
            floor.lineTo(DESIGN_W + 80, onRay(-80, FLOOR));
            floor.lineTo(DESIGN_W + 80, 1100);
            floor.lineTo(-80, 1100);
            floor.lineTo(-80, onRay(-80, FLOOR));
            floor.close();
            float spread = (1100 - VPY) / (FLOOR - VPY);
            for (int i = 0; i <= 18; i++) {
                float x = 250 + i * (DESIGN_W - 500) / 18f;
                joints.moveTo(x, FLOOR);
                joints.lineTo(VPX + (x - VPX) * spread, 1100);
            }
            for (int i = 1; i < 12; i++) {
                float y = (float) (VPY + (FLOOR - VPY) / (1 - i * 0.07));
                if (y > 1090) {
                    break;
                }
                joints.moveTo(-80, y);
                joints.lineTo(DESIGN_W + 80, y);
            }
            // the iron posts on the corner pillars that carry the back festoon
            for (float x : POSTS) {
                rect(posts, x - 4, POST_TOP, x + 4, PILLAR_TOP);
                knobs.addCircle(x, POST_TOP, 8, Path.Direction.CW);
            }
            // two pots with a slim cypress each, at the corners of the floor
            for (float cx : new float[] {200, DESIGN_W - 200}) {
                float y = 1010, ty = y - 470, by = y - 96, w = 54;
                pots.moveTo(cx - 58, y - 92);
                pots.lineTo(cx + 58, y - 92);
                pots.lineTo(cx + 44, y + 30);
                pots.lineTo(cx - 44, y + 30);
                pots.close();
                rect(potRims, cx - 66, y - 106, cx + 66, y - 88);
                crowns.moveTo(cx, ty);
                crowns.cubicTo(cx + w * 0.62f, ty + 90, cx + w * 0.7f, by - 90, cx, by);
                crowns.cubicTo(cx - w * 0.7f, by - 90, cx - w * 0.62f, ty + 90, cx, ty);
                crowns.close();
                crownLit.moveTo(cx, ty);
                crownLit.cubicTo(cx - w * 0.62f, ty + 90, cx - w * 0.7f, by - 90, cx, by);
                crownLit.cubicTo(cx - w * 0.12f, by - 140, cx - w * 0.14f, ty + 120, cx, ty);
                crownLit.close();
            }
            // the tops of a few cypresses in the garden below the terrace, rising above the balustrade
            float[][] trees = {{404, 506, 46}, {450, 530, 40}, {1236, 516, 44}, {1278, 498, 50}, {1322, 534, 40}, {1530, 520, 46}};
            for (float[] t : trees) {
                float cx = t[0], ty = t[1], w = t[2], by = CAP_TOP + 40;
                garden.moveTo(cx, ty);
                garden.cubicTo(cx + w * 0.6f, ty + 34, cx + w * 0.66f, by - 30, cx + w * 0.5f, by);
                garden.lineTo(cx - w * 0.5f, by);
                garden.cubicTo(cx - w * 0.66f, by - 30, cx - w * 0.6f, ty + 34, cx, ty);
                garden.close();
                gardenLit.moveTo(cx, ty);
                gardenLit.cubicTo(cx - w * 0.6f, ty + 34, cx - w * 0.66f, by - 30, cx - w * 0.5f, by);
                gardenLit.lineTo(cx - w * 0.12f, by);
                gardenLit.cubicTo(cx - w * 0.14f, by - 40, cx - w * 0.1f, ty + 40, cx, ty);
                gardenLit.close();
            }
        }

        /** A closed shape through the given points, mirrored about the middle of the view if asked. */
        private static void poly(Path p, boolean mirror, float... xy) {
            for (int i = 0; i < xy.length; i += 2) {
                float x = mirror ? DESIGN_W - xy[i] : xy[i];
                if (i == 0) {
                    p.moveTo(x, xy[i + 1]);
                } else {
                    p.lineTo(x, xy[i + 1]);
                }
            }
            p.close();
        }

        /** One baluster, a vase turned on the lathe. */
        private static void baluster(Path p, float cx) {
            float a = CAP_BOT, b = BAL_BOT;
            p.moveTo(cx - 12, a);
            p.lineTo(cx + 12, a);
            p.lineTo(cx + 12, a + 8);
            p.lineTo(cx + 5, a + 11);
            p.quadTo(cx + 4, a + 30, cx + 9, a + 50);
            p.quadTo(cx + 15, a + 74, cx + 6, a + 92);
            p.lineTo(cx + 12, a + 94);
            p.lineTo(cx + 12, b);
            p.lineTo(cx - 12, b);
            p.lineTo(cx - 12, a + 94);
            p.lineTo(cx - 6, a + 92);
            p.quadTo(cx - 15, a + 74, cx - 9, a + 50);
            p.quadTo(cx - 4, a + 30, cx - 5, a + 11);
            p.lineTo(cx - 12, a + 8);
            p.close();
        }
    }

    /** The terrace in the scene's colours: warm stone lit by the lanterns. */
    private static void terraceBold(Canvas t, Built b, Look L, Terrace S, Festoon back) {
        int[] stone = mix(mix(L.deep, L.air, 0.44), L.w2, 0.86), lit = mix(stone, L.flame, 0.5);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // what we see between the balusters: the valley in shade under the town
        paint.setShader(new LinearGradient(0, CAP_TOP, 0, FLOOR, argb(mix(mix(L.deep, L.air, 0.5), L.w2, 0.9)),
                argb(mix(L.deep, L.air, 0.7)), Shader.TileMode.CLAMP));
        t.drawRect(-80, CAP_TOP, DESIGN_W + 80, FLOOR, paint);
        shadow(t, b, S.garden, 6, -8, 8, L.shadow * 0.6);
        fill(t, S.garden, argb(mix(mix(L.deep, BLACK, 0.5), L.air, 0.6)));
        fill(t, S.gardenLit, argb(mix(mix(L.deep, L.air, 0.5), L.flame, 0.8), 0.6));
        // the floor, its tiles faint, warm pools under the lanterns
        fill(t, S.floor, new LinearGradient(0, FLOOR, 0, 1080, argb(mix(stone, BLACK, 0.5)), argb(mix(stone, BLACK, 0.72)),
                Shader.TileMode.CLAMP));
        int save = t.save();
        t.clipPath(S.floor);
        float[][] pools = {{960, 760, 620, 0.2f}, {520, 900, 420, 0.14f}, {1400, 900, 420, 0.14f}};
        for (float[] p : pools) {
            paint.setShader(new RadialGradient(p[0], p[1], p[2], argb(L.flame, p[3]), argb(L.flame, 0), Shader.TileMode.CLAMP));
            t.drawRect(-80, FLOOR, DESIGN_W + 80, FLOOR + 420, paint);
        }
        paint.setShader(null);
        stroke(t, S.joints, 0x29000000, 2);
        t.restoreToCount(save);
        // the balustrade: the plinth, the balusters with their lit flank, the piers, the coping lit from above
        Path front = new Path();
        front.addPath(S.balusters);
        front.addPath(S.piers);
        front.addPath(S.coping);
        front.addPath(S.plinth);
        shadow(t, b, front, 4, -10, 9, L.shadow * 0.75);
        fill(t, S.balusters, new LinearGradient(0, CAP_BOT, 0, FLOOR, argb(stone), argb(mix(stone, BLACK, 0.72)), Shader.TileMode.CLAMP));
        save = t.save();
        t.clipPath(S.balusters);
        fill(t, S.balLit, argb(lit, 0.55));
        t.restoreToCount(save);
        fill(t, S.piers, argb(mix(stone, BLACK, 0.9)));
        fill(t, S.plinth, argb(mix(stone, BLACK, 0.66)));
        fill(t, S.coping, argb(stone));
        paint.setShader(new LinearGradient(0, CAP_TOP, 0, CAP_TOP + 8, argb(lit), argb(stone), Shader.TileMode.CLAMP));
        t.drawRect(PILLARS[0][1] - 4, CAP_TOP, PILLARS[1][0] + 4, CAP_TOP + 8, paint);
        paint.setShader(null);
        paint.setColor(0x3D000000);
        t.drawRect(PILLARS[0][1], CAP_BOT, PILLARS[1][0], CAP_BOT + 5, paint);
        // the iron posts, and the festoon across between them
        fill(t, S.posts, argb(L.cap));
        fill(t, S.knobs, argb(L.cap));
        paint.setColor(argb(L.flame, 0.35));
        for (float x : POSTS) {
            t.drawRect(x - 4, POST_TOP + 6, x - 2, PILLAR_TOP, paint);
        }
        drawBackFestoon(t, L, back);
        // the corner pillars, then the side walls coming towards us
        shadow(t, b, S.pillars, 6, -10, 10, L.shadow * 0.7);
        fill(t, S.pillars, new LinearGradient(0, PILLAR_TOP, 0, FLOOR, argb(stone), argb(mix(stone, BLACK, 0.7)), Shader.TileMode.CLAMP));
        for (float[] p : PILLARS) {
            paint.setColor(0x33000000);
            t.drawRect(p[1] - 16, PILLAR_TOP + 12, p[1], FLOOR, paint);
            paint.setColor(argb(lit, 0.5));
            t.drawRect(p[0], PILLAR_TOP + 12, p[0] + 6, FLOOR, paint);
        }
        fill(t, S.pillarCaps, argb(lit));
        shadow(t, b, S.walls, 0, -10, 12, L.shadow * 0.8);
        fill(t, S.walls, new LinearGradient(0, 560, 0, 1000, argb(mix(stone, BLACK, 0.5)), argb(mix(stone, BLACK, 0.3)), Shader.TileMode.CLAMP));
        fill(t, S.wallCaps, argb(mix(stone, L.flame, 0.7)));
        // the pots with their small trees
        int[] leaf = mix(mix(L.deep, BLACK, 0.5), L.air, 0.55);
        shadow(t, b, S.crowns, 8, -6, 8, L.shadow * 0.6);
        fill(t, S.crowns, argb(leaf));
        fill(t, S.crownLit, argb(mix(leaf, L.flame, 0.75), 0.5));
        shadow(t, b, S.pots, 0, -8, 10, L.shadow * 0.7);
        int[] clay = mix(mix(L.w3, L.flame, 0.8), BLACK, 0.55);
        fill(t, S.pots, argb(clay));
        fill(t, S.potRims, argb(mix(clay, L.flame, 0.7)));
    }

    /** The terrace in the OLED cut: steps of black, the top edges in the accent, a faint pool of its light on the floor. */
    private static void terraceOled(Canvas t, Look O, Terrace S, Festoon back) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.BLACK);
        t.drawRect(-80, CAP_TOP, DESIGN_W + 80, FLOOR, paint);
        rim(t, S.garden, k(8), O.edge, 0.2, 2);
        fill(t, S.floor, argb(k(3)));
        int save = t.save();
        t.clipPath(S.floor);
        paint.setShader(new RadialGradient(960, 760, 620, argb(O.edge, 0.07), argb(O.edge, 0), Shader.TileMode.CLAMP));
        t.drawRect(-80, FLOOR, DESIGN_W + 80, FLOOR + 420, paint);
        paint.setShader(null);
        stroke(t, S.joints, 0x06FFFFFF, 2);
        t.restoreToCount(save);
        fill(t, S.balusters, argb(k(12)));
        fill(t, S.piers, argb(k(12)));
        fill(t, S.plinth, argb(k(8)));
        rim(t, S.coping, k(13), O.edge, 0.55, 2);
        fill(t, S.posts, argb(k(24)));
        fill(t, S.knobs, argb(k(24)));
        drawBackFestoon(t, O, back);
        rim(t, S.pillars, k(14), O.edge, 0.3, 2);
        rim(t, S.pillarCaps, k(18), O.edge, 0.5, 2);
        fill(t, S.walls, argb(k(6)));
        rim(t, S.wallCaps, k(10), O.edge, 0.35, 2);
        rim(t, S.crowns, k(7), O.edge, 0.22, 2);
        rim(t, S.pots, k(9), O.edge, 0.2, 2);
        rim(t, S.potRims, k(13), O.edge, 0.35, 2);
    }

    /** A row of houses in the OLED cut: a black silhouette, its roofs edged in the accent, a few windows lit. */
    private static void oledRow(Canvas t, Look O, Row r, int[] body, double edgeAlpha, double windowAlpha) {
        rim(t, r.all, body, O.edge, edgeAlpha, 2);
        rim(t, r.trees, k(body[0] + 3), O.edge, edgeAlpha * 0.7, 2);
        fill(t, r.lit, argb(O.lite, windowAlpha));
    }

    /** The back festoon between the posts: its cord, and each lantern with its light. */
    private static void drawBackFestoon(Canvas canvas, Look L, Festoon back) {
        drawCord(canvas, L, back);
        for (FestoonLantern l : back.lanterns) {
            int save = canvas.save();
            canvas.translate((float) l.x, (float) l.y);
            canvas.drawCircle(0, (float) l.cy, (float) (l.size * 3.4), haloPaint(L, l));
            drawLantern(canvas, L, l, false, 1f);
            canvas.restoreToCount(save);
        }
    }

    private static void stroke(Canvas canvas, Path path, int color, float width) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(width);
        paint.setColor(color);
        canvas.drawPath(path, paint);
    }

    /** The top of the town wall below the houses. */
    private static double wallTop(double x) {
        return 506 + 9 * Math.sin(x * 0.0034 + 0.5) + 4 * Math.sin(x * 0.011 + 2);
    }

    /** A line along the top of the town wall, dy below it. */
    private static Path along(float x0, float x1, float step, float dy) {
        Path p = new Path();
        p.moveTo(x0, (float) wallTop(x0) + dy);
        for (float x = x0 + step; x <= x1; x += step) {
            p.lineTo(x, (float) wallTop(x) + dy);
        }
        return p;
    }

    /** The town wall below the houses down behind the balustrade: stone lit warm by the town, three towers. */
    private static void townWall(Canvas canvas, Built b, Look L, float bottom) {
        int[] stone = mix(mix(mix(L.deep, L.air, 0.66), L.w2, 0.86), L.flame, 0.86);
        Path d = along(-60, 1980, 20, 0);
        d.lineTo(1980, bottom);
        d.lineTo(-60, bottom);
        d.close();
        float[][] towers = {{176, 62}, {1188, 56}, {1752, 66}};
        Path tw = new Path(), lit = new Path(), slit = new Path();
        for (float[] tower : towers) {
            float cx = tower[0], w = tower[1], y = (float) wallTop(cx) - 44;
            rect(tw, cx - w / 2, y, cx + w / 2, bottom);
            for (float mx = cx - w / 2; mx < cx + w / 2 - 6; mx += 16) {
                rect(tw, mx, y - 9, mx + 9, y + 1);
            }
            rect(lit, cx - w / 2, y - 9, cx - w / 2 + 9, bottom);
            rect(slit, cx - 3, y + 18, cx + 3, y + 34);
        }
        Path all = new Path();
        all.addPath(d);
        all.addPath(tw);
        shadow(canvas, b, all, 6, -10, 10, L.shadow * 0.7);
        fill(canvas, d, new LinearGradient(0, 500, 0, 600, argb(stone), argb(mix(stone, L.deep, 0.62)), Shader.TileMode.CLAMP));
        fill(canvas, tw, new LinearGradient(0, 450, 0, 600, argb(mix(stone, L.flame, 0.8)), argb(mix(stone, L.deep, 0.7)),
                Shader.TileMode.CLAMP));
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(0x38000000);
        for (float[] tower : towers) {
            float cx = tower[0], w = tower[1], y = (float) wallTop(cx) - 53;
            canvas.drawRect(cx + w / 2 - 14, y, cx + w / 2, y + 700, paint);
        }
        int save = canvas.save();
        canvas.clipPath(tw);
        fill(canvas, lit, argb(mix(stone, L.flame, 0.6), 0.5));
        canvas.restoreToCount(save);
        fill(canvas, slit, argb(mix(stone, BLACK, 0.45)));
        stroke(canvas, along(-60, 1980, 20, 1.5f), argb(mix(stone, L.flame, 0.5), 0.8), 3);
        stroke(canvas, along(-60, 1980, 20, 26), 0x12000000, 2);
        stroke(canvas, along(-60, 1980, 20, 52), 0x12000000, 2);
    }

    /** A canvas on a picture of the screen that draws in the design's units. */
    static Canvas design(Bitmap bitmap, Built b) {
        Canvas canvas = new Canvas(bitmap);
        canvas.translate(b.ox, b.oy);
        canvas.scale(b.s, b.s);
        return canvas;
    }

    /**
     * A soft shadow of paper under a shape, as the design's blur of 10: drawn at a quarter of the size, blurred
     * there, and laid back at full size, which looks the same and costs a sixteenth.
     */
    static void shadow(Canvas canvas, Built b, Path path, float dx, float dy, float sigma, double alpha) {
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

    static void fill(Canvas canvas, Path path, int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        canvas.drawPath(path, paint);
    }

    private static Path hillPath(double base, double amp, double k, double ph) {
        Path d = new Path();
        boolean first = true;
        for (int x = -60; x <= 1980; x += 20) {
            float y = (float) (Math.round(ridge(x, base, amp, k, ph) * 10) / 10.0);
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
        return d;
    }

    private static double ridge(double x, double base, double amp, double k, double ph) {
        return base + amp * Math.sin(x * k + ph) + amp * 0.4 * Math.sin(x * k * 2.7 + ph * 2);
    }

    /**
     * A hill with farms lit just under its ridge, where the hill or the town in front does not hide them. The front is
     * the next hill's ridge (base, amplitude, frequency, phase) or a flat line (its height alone).
     */
    private static void hill(Canvas canvas, Built b, Look L, int i, long seed, double base, double amp, double k,
                             double ph, int lights, double[] front) {
        Path d = hillPath(base, amp, k, ph);
        shadow(canvas, b, d, 0, -8, 10, L.shadow * 0.45);
        fill(canvas, d, argb(mix(mix(L.deep, L.air, 0.6 - i * 0.12), L.hor, 0.85)));
        Rng rnd = new Rng(seed);
        Paint light = new Paint();
        for (int n = 0; n < lights; n++) {
            double x = rnd.next() * 1920;
            double y = ridge(x, base, amp, k, ph) + 5 + rnd.next() * 12;
            double o = 0.4 + rnd.next() * 0.6;
            double hide = front.length == 1 ? front[0] : ridge(x, front[0], front[1], front[2], front[3]);
            if (y > hide - 4) {
                continue;
            }
            if (L.day) {
                continue; // by day no light shows on the hills
            }
            light.setColor(argb(L.flame, o * 0.7));
            canvas.drawRect((float) x, (float) y, (float) x + 2.5f, (float) y + 2.5f, light);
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

    private static void drawRow(Canvas canvas, Built b, Look L, Row r, boolean trees, double darkWindows) {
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
        fill(canvas, r.dark, argb(mix(wall, BLACK, darkWindows)));
        // by day the lit windows are dark ones like the rest
        fill(canvas, r.lit, L.day ? argb(mix(wall, BLACK, darkWindows)) : argb(L.flame));
        if (trees) {
            fill(canvas, r.trees, argb(mix(L.deep, BLACK, 0.55)));
            fill(canvas, r.treesLit, argb(mix(mix(L.deep, L.air, 0.5), BLACK, 0.85)));
        }
    }

    static final class FestoonLantern {
        double x, y, drop, rx, ry, cy, size;
        int index;
        int[] paper;
    }

    static final class Festoon {
        double[] p0, p1, p2;
        double width;
        final List<FestoonLantern> lanterns = new ArrayList<>();
    }

    /** A festoon: a curve between two walls out of view, lanterns at chosen points along it (the design's festoon()). */
    static Festoon festoon(Look L, double[] p0, double[] p1, double[] p2, double width, double[] ts, double size, int seed) {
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

    static void drawCord(Canvas canvas, Look L, Festoon f) {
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
        halo.setShader(new RadialGradient(0, (float) l.cy, r, new int[] {argb(L.haloC, 0.55), argb(L.haloC, 0.16), argb(L.haloC, 0)},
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
        if (near && L.shadow > 0) {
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
    static Lantern lantern(Built b, Look L, FestoonLantern fl) {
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
    static void grain(Bitmap bitmap, Random random) {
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
