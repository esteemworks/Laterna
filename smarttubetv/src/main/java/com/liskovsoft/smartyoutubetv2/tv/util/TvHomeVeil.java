package com.liskovsoft.smartyoutubetv2.tv.util;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

/**
 * The veil behind the player's controls and the suggestions under them: one layer for the whole overlay, so it never
 * ends in a hard edge. A light dim over the whole picture (14 percent), then it darkens down through the title, bar
 * and buttons and reaches its deepest at the end of the controls' row; from there it simply goes on, flat, under every
 * row of suggestions, also once the controls have scrolled out of sight. Its deepest is 82 percent: the picture stays
 * a picture, and light text still reads on a bright video (70 percent was too little there, Leon 06.12.2026; 78 still
 * a little too little, and the light top a step deeper too, Leon 07.12.2026).
 * <p>
 * It stands in for SmartTube's two backgrounds (controls and suggestions) on the fragment's background view, so
 * Leanback's fade of the overlay fades it too (setAlpha). The pane of glass under the rows hangs on it (TvHomePane)
 * and fades with it.
 */
public final class TvHomeVeil extends Drawable {
    /** Laterna's night, the colour of the glass. */
    private static final int NIGHT = 0x090710;
    /** The deepest, under the buttons and below: 82 percent. */
    private static final int DEEPEST = 0xD1;
    /** Eased down the controls' row: most of the darkening lies under the title and the bar. */
    private static final float[] STOPS = {0f, 0.3f, 0.6f, 0.85f, 1f};
    private static final int[] ALPHAS = {0x30, 0x66, 0x9A, 0xBF, DEEPEST};

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final View mHost;
    @Nullable
    private RecyclerView mRows;
    private int mAlpha = 255;
    private float mShaderTop = Float.NaN;
    private float mShaderBottom = Float.NaN;
    private final int[] mHostAt = new int[2];
    private final int[] mRowsAt = new int[2];

    private TvHomeVeil(View host) {
        mHost = host;
    }

    /**
     * Puts the veil on the player's background view in place of SmartTube's backgrounds. True if Laterna is on and the
     * view wears the veil (it already did, or it does now), false to leave SmartTube's background as it is.
     */
    public static boolean take(@Nullable View background) {
        return take(background, null);
    }

    /**
     * As above, with Leanback's own fade value (its mBgAlpha). The drawable's alpha is not that: Leanback's light
     * background is a colour with a low alpha of its own, and a veil laid on after the fade in had finished kept that
     * low value until the next fade, so the veil was faint and the pane clear the first time the controls came up
     * (Leon 07.12.2026).
     */
    public static boolean take(@Nullable View background, @Nullable Object fade) {
        if (background == null || !TvHomeLook.isOn(background.getContext())) {
            return false;
        }
        if (!(background.getBackground() instanceof TvHomeVeil)) {
            int alpha = fade instanceof Integer ? (Integer) fade
                    : background.getBackground() != null ? background.getBackground().getAlpha() : 255;
            TvHomeVeil veil = new TvHomeVeil(background);
            veil.setAlpha(alpha);
            background.setBackground(veil);
        }
        return true;
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        int width = getBounds().width();
        int height = getBounds().height();
        if (width <= 0 || height <= 0 || mAlpha == 0) {
            return;
        }
        RecyclerView rows = rows();
        if (rows == null || rows.getChildCount() == 0) {
            return;
        }
        View controls = null;
        int first = Integer.MAX_VALUE;
        for (int i = 0; i < rows.getChildCount(); i++) {
            View child = rows.getChildAt(i);
            int position = rows.getChildAdapterPosition(child);
            if (position == 0) {
                controls = child;
            }
            if (position >= 0) {
                first = Math.min(first, position);
            }
        }
        int deepest = Math.round(DEEPEST * mAlpha / 255f);
        if (controls == null) {
            // The controls scrolled out of sight: the suggestions lie under the veil at its deepest.
            if (first != Integer.MAX_VALUE && first > 0) {
                canvas.drawColor(deepest << 24 | NIGHT);
            }
            return;
        }
        mHost.getLocationInWindow(mHostAt);
        rows.getLocationInWindow(mRowsAt);
        float offset = mRowsAt[1] - mHostAt[1];
        float top = offset + controls.getTop() + controls.getTranslationY();
        float bottom = offset + controls.getBottom() + controls.getTranslationY();
        if (bottom <= top) {
            return;
        }
        if (top != mShaderTop || bottom != mShaderBottom || mPaint.getShader() == null) {
            int[] colors = new int[ALPHAS.length];
            for (int i = 0; i < ALPHAS.length; i++) {
                colors[i] = ALPHAS[i] << 24 | NIGHT;
            }
            mPaint.setShader(new LinearGradient(0, top, 0, bottom, colors, STOPS, Shader.TileMode.CLAMP));
            mShaderTop = top;
            mShaderBottom = bottom;
        }
        mPaint.setAlpha(mAlpha);
        // The gradient clamps: the light dim above the row, its deepest from the row's end down to the screen's edge.
        canvas.drawRect(0, 0, width, height, mPaint);
    }

    /** The player's rows, found once beside the background view; the veil follows them as they scroll. */
    @Nullable
    private RecyclerView rows() {
        if (mRows != null) {
            return mRows;
        }
        View root = mHost.getRootView();
        if (mHost.getParent() instanceof ViewGroup) {
            root = (View) mHost.getParent();
        }
        mRows = find(root);
        if (mRows != null) {
            TvHomePane.attach(mRows, this);
            mRows.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                    invalidateSelf();
                }
            });
            mRows.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> invalidateSelf());
            mRows.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
                @Override
                public void onChildViewAttachedToWindow(@NonNull View view) {
                    invalidateSelf();
                }

                @Override
                public void onChildViewDetachedFromWindow(@NonNull View view) {
                    invalidateSelf();
                }
            });
        }
        return mRows;
    }

    @Nullable
    private static RecyclerView find(View view) {
        if (view instanceof androidx.leanback.widget.VerticalGridView) {
            return (RecyclerView) view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                RecyclerView found = find(group.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    @Override
    public void setAlpha(int alpha) {
        if (mAlpha != alpha) {
            mAlpha = alpha;
            invalidateSelf();
            if (mRows != null) {
                mRows.invalidate(); // the pane under the rows fades with the veil
            }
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
        return PixelFormat.TRANSLUCENT;
    }
}
