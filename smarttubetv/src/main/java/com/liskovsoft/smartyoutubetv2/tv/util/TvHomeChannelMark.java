package com.liskovsoft.smartyoutubetv2.tv.util;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.OnChildViewHolderSelectedListener;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The chosen channel in the list of Channels, marked as the drawer marks the shown section (Leon, 10.12.2026: one did
 * not see which channel the videos beside the list belong to). With the focus elsewhere an accent ring lies around the
 * chosen channel's picture and its name is in full light; with the focus on it, the ring glides into a bar left of the
 * row (Leon: "links daneben"; the list has its room there, the videos follow right after it), on the drawer's curve
 * and time (TvHomeMenu.morphTo).
 */
final class TvHomeChannelMark extends RecyclerView.ItemDecoration {
    private static final PathInterpolator CURVE = new PathInterpolator(0.4f, 0f, 0.2f, 1f);
    private static final int RING = 3;
    /** Room between the picture and the ring (Leon: "etwas spacing zum Profilbild"). */
    private static final int RING_GAP = 4;
    private static final int MARK_WIDTH = 6;
    private static final int MARK_HEIGHT = 24;
    private static final int MARK_GAP = 8;
    private static final int MORPH_MS = 240;

    private final Paint mMark = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float mRing;
    private final float mRingGap;
    private final int mGlowTone;
    private final Paint mGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.Matrix mGlowAt = new android.graphics.Matrix();
    private float mGlowFor;
    private final float mWidth;
    private final float mHeight;
    private final float mGap;
    private float mMorph;
    private float mTarget = -1f;
    private ValueAnimator mAnim;

    private TvHomeChannelMark(Context c) {
        mMark.setColor(TvHomeLook.accent(c));
        mMark.setStyle(Paint.Style.STROKE);
        mMark.setStrokeJoin(Paint.Join.ROUND);
        mRing = TvHomeGlass.px(c, RING);
        mRingGap = TvHomeGlass.px(c, RING_GAP);
        mGlowTone = TvHomeGlass.of(c).focusGlow | 0xFF000000;
        mWidth = TvHomeGlass.px(c, MARK_WIDTH);
        mHeight = TvHomeGlass.px(c, MARK_HEIGHT);
        mGap = TvHomeGlass.px(c, MARK_GAP);
    }

    static void attach(VerticalGridView list) {
        if (list.getTag(R.id.tvhome_channel_mark) != null) {
            return;
        }
        TvHomeChannelMark mark = new TvHomeChannelMark(list.getContext());
        list.setTag(R.id.tvhome_channel_mark, mark);
        list.addItemDecoration(mark);
        mark.mMorph = list.hasFocus() ? 1f : 0f;
        TvHomeLook.globalFocus(list, (was, now) -> {
            mark.to(list, list.hasFocus() ? 1f : 0f);
            // After the rows' own focus listeners, which put a row without the focus back to the soft colour.
            list.post(() -> names(list));
        });
        list.addOnChildViewHolderSelectedListener(new OnChildViewHolderSelectedListener() {
            @Override
            public void onChildViewHolderSelected(@NonNull RecyclerView parent, RecyclerView.ViewHolder child, int position, int subposition) {
                parent.invalidate();
                parent.post(() -> names(list));
            }
        });
        list.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
            @Override
            public void onChildViewAttachedToWindow(@NonNull View view) {
                list.post(() -> names(list));
            }

            @Override
            public void onChildViewDetachedFromWindow(@NonNull View view) {
            }
        });
    }

    /** The chosen channel's name in full light while the focus is elsewhere; the others as the rows set them. */
    private static void names(VerticalGridView list) {
        if (list.hasFocus()) {
            return; // the row with the focus is the chosen one and lights itself
        }
        int chosen = list.getSelectedPosition();
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            View name = child.findViewById(R.id.channel_title);
            if (name instanceof TextView) {
                boolean on = list.getChildAdapterPosition(child) == chosen;
                ((TextView) name).setTextColor(ContextCompat.getColor(list.getContext(),
                        on ? R.color.tvhome_text : R.color.tvhome_text_soft));
            }
        }
    }

    private void to(RecyclerView list, float target) {
        if (target == mTarget) {
            return;
        }
        mTarget = target;
        if (mAnim != null) {
            mAnim.cancel();
            mAnim = null;
        }
        Context c = list.getContext();
        if (mMorph == target || !TvHomeGlass.motion(c)) {
            mMorph = target;
            list.invalidate();
            return;
        }
        mAnim = ValueAnimator.ofFloat(mMorph, target);
        mAnim.setDuration(Math.round(TvHomeGlass.ms(c, MORPH_MS) * Math.abs(target - mMorph)));
        mAnim.setInterpolator(CURVE);
        mAnim.addUpdateListener(a -> {
            mMorph = (Float) a.getAnimatedValue();
            list.invalidate();
        });
        mAnim.start();
    }

    @Override
    public void onDraw(@NonNull Canvas canvas, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        if (!(parent instanceof VerticalGridView)) {
            return;
        }
        int chosen = ((VerticalGridView) parent).getSelectedPosition();
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if (parent.getChildAdapterPosition(child) != chosen) {
                continue;
            }
            View picture = child.findViewById(R.id.channel_image);
            if (picture == null || picture.getWidth() == 0) {
                return; // the filter field above the channels
            }
            float x0 = 0f;
            float y0 = 0f;
            for (View v = picture; v != null && v != parent; v = v.getParent() instanceof View ? (View) v.getParent() : null) {
                x0 += v.getLeft() + v.getTranslationX();
                y0 += v.getTop() + v.getTranslationY();
            }
            // One stroke: around the picture, a ring with room to it; at the row's side, so wide that it is the bar.
            // Its middle line goes from the ring's to the bar's, its width from the ring's to the bar's.
            float out = mRingGap + mRing / 2;
            float l0 = x0 - out;
            float t0 = y0 - out;
            float r0 = x0 + picture.getWidth() + out;
            float b0 = y0 + picture.getHeight() + out;
            float x = child.getLeft() + child.getTranslationX() - mGap - mWidth / 2;
            float y = (child.getTop() + child.getBottom()) / 2f + child.getTranslationY();
            float l1 = x - 0.01f;
            float r1 = x + 0.01f;
            float t1 = y - mHeight / 2 + mWidth / 2;
            float b1 = y + mHeight / 2 - mWidth / 2;
            float b = mMorph;
            float stroke = mRing + (mWidth - mRing) * b;
            float radius = (r0 - l0) / 2 * (1f - b);
            float l = l0 + (l1 - l0) * b;
            float t = t0 + (t1 - t0) * b;
            float r = r0 + (r1 - r0) * b;
            float bottom = b0 + (b1 - b0) * b;
            if (b < 1f) {
                // The rail's lit point: the launcher's glow under the ring (its tone, 0.6 strong, 18 soft, 6 down),
                // gone as it turns into the bar. Round, as the ring: the rail's SoftShadow skips shapes smaller than
                // its corner, and a disc is all corner.
                float ring = (r0 - l0 + mRing) / 2;
                float soft = mGap * 2.25f;
                float reach = ring + soft;
                if (mGlowFor != reach) {
                    int tone = mGlowTone & 0x00FFFFFF;
                    int strong = tone | (Math.round(255 * 0.6f) << 24);
                    mGlow.setShader(new android.graphics.RadialGradient(0f, 0f, reach,
                            new int[] {strong, strong, tone},
                            new float[] {0f, (ring - mRing) / reach, 1f}, android.graphics.Shader.TileMode.CLAMP));
                    mGlowFor = reach;
                }
                float cx = (l0 + r0) / 2;
                float cy = (t0 + b0) / 2 + mGap * 0.75f;
                mGlowAt.setTranslate(cx, cy);
                mGlow.getShader().setLocalMatrix(mGlowAt);
                mGlow.setAlpha(Math.round(255 * (1f - b)));
                canvas.drawCircle(cx, cy, reach, mGlow);
            }
            mMark.setStrokeWidth(stroke);
            canvas.drawRoundRect(l, t, r, bottom, radius, radius, mMark);
            return;
        }
    }
}
