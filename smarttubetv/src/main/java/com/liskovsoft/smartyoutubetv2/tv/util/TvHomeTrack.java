package com.liskovsoft.smartyoutubetv2.tv.util;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

/**
 * Where one is in a long list (design "Scroll-Anzeige", 04.12.2026): a thin track at the inner edge of the glass with a
 * light grip. It shows while the list moves and fades out after about a second of rest; a list that fits shows none.
 * With [fade], an entry half hidden at the top or the bottom fades into the glass instead of being cut hard.
 */
final class TvHomeTrack extends RecyclerView.ItemDecoration {
    /** The part of the list the glass shows, in the list's coordinates: top and bottom. */
    interface Window {
        int top(RecyclerView list);

        int bottom(RecyclerView list);

        /** False while the list is too narrow for a track (the closed rail). */
        default boolean track(RecyclerView list) {
            return true;
        }

        /** The track's distance from the list's end edge, where that changes with the layout; else [given]. */
        default int insetEnd(RecyclerView list, int given) {
            return given;
        }
    }

    private static final int WIDTH = 4;
    private static final int GRIP_MIN = 48;
    private static final int REST_MS = 1000;
    private static final int OUT_MS = 300;
    private static final int FADE = 56;

    private final Window mWindow;
    private final int mInsetEnd;
    private final int mTrackPad;
    private final boolean mFade;
    private boolean mFadeBottom = true;
    private final Paint mTrack = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mGrip = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mErase = new Paint();
    private final RectF mRect = new RectF();
    private float mShown;
    private int mLayer = -1;
    // Measured in onDraw for the frame: the list's whole length, what the window shows, how far it has rolled.
    private float mWhole;
    private float mSeen;
    private float mRolled;
    private float mRolledBefore = Float.NaN;
    private ValueAnimator mOut;
    private final Runnable mRest;

    /**
     * [insetEnd]: the track's distance from the list's end edge, [trackPad]: how far its ends stay inside the window,
     * both in real px.
     */
    static TvHomeTrack attach(RecyclerView list, Window window, int insetEnd, int trackPad, boolean fade) {
        return attach(list, window, insetEnd, trackPad, fade, true);
    }

    /** [fadeBottom] false: the list fades at the window's top only (it runs on past the screen's foot). */
    static TvHomeTrack attach(RecyclerView list, Window window, int insetEnd, int trackPad, boolean fade, boolean fadeBottom) {
        TvHomeTrack track = new TvHomeTrack(list, window, insetEnd, trackPad, fade);
        track.mFadeBottom = fadeBottom;
        // First of the decorations: what the others draw under the entries (cards, group lines) fades with them.
        list.addItemDecoration(track, 0);
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView view, int dx, int dy) {
                if (dy != 0) {
                    track.wake(view);
                }
            }
        });
        return track;
    }

    private TvHomeTrack(RecyclerView list, Window window, int insetEnd, int trackPad, boolean fade) {
        mWindow = window;
        mInsetEnd = insetEnd;
        mTrackPad = trackPad;
        mFade = fade;
        mTrack.setColor(TvHomeGlass.of(list.getContext()).track);
        mGrip.setColor(TvHomeGlass.of(list.getContext()).grip);
        mErase.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
        mRest = () -> {
            mOut = ValueAnimator.ofFloat(mShown, 0f);
            mOut.setDuration(TvHomeGlass.ms(list.getContext(), OUT_MS));
            mOut.addUpdateListener(a -> {
                mShown = (float) a.getAnimatedValue();
                list.invalidate();
            });
            mOut.start();
        };
    }

    private void wake(RecyclerView list) {
        if (mOut != null) {
            mOut.cancel();
            mOut = null;
        }
        mShown = 1f;
        list.removeCallbacks(mRest);
        list.postDelayed(mRest, REST_MS);
    }

    @Override
    public void onDraw(@NonNull Canvas c, @NonNull RecyclerView list, @NonNull RecyclerView.State state) {
        mLayer = -1;
        mWhole = 0f;
        if (!measure(list)) {
            return;
        }
        // Leanback rolls some lists in their layout, without a scroll event: a change of how far it has rolled wakes
        // the track as well.
        if (!Float.isNaN(mRolledBefore) && Math.abs(mRolled - mRolledBefore) > 0.5f) {
            wake(list);
        }
        mRolledBefore = mRolled;
        float fade = TvHomeGlass.px(list.getContext(), FADE);
        if (mFade && (mRolled > 0f || (mFadeBottom && mWhole - mSeen - mRolled > 0f))) {
            // The entries are drawn into a layer of their own, so the fade can erase over them. Wider than the list:
            // plates and glows lie past its sides.
            mLayer = c.saveLayer(-list.getWidth(), mWindow.top(list) - fade, 2 * list.getWidth(), list.getHeight() + fade, null);
        }
    }

    /** False where the list fits its window or has nothing to measure. */
    private boolean measure(RecyclerView list) {
        RecyclerView.Adapter<?> adapter = list.getAdapter();
        int count = adapter != null ? adapter.getItemCount() : 0;
        if (count == 0 || list.getChildCount() == 0) {
            return false;
        }
        // How long the whole list is and how far it has rolled, from the entries laid out: they differ in height,
        // so an even spread over the laid out ones stands for the rest.
        // A list laid out in reverse (the comments, newest at the bottom) has its first entry at the bottom: the
        // entry at the top of the screen is then the one with the highest position.
        boolean reversed = list.getLayoutManager() instanceof androidx.recyclerview.widget.LinearLayoutManager
                && ((androidx.recyclerview.widget.LinearLayoutManager) list.getLayoutManager()).getReverseLayout();
        int firstPos = Integer.MAX_VALUE;
        int lastPos = -1;
        int highest = Integer.MAX_VALUE;
        int lowest = Integer.MIN_VALUE;
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            int pos = list.getChildAdapterPosition(child);
            if (pos == RecyclerView.NO_POSITION) {
                continue;
            }
            int top = (int) (child.getTop() + child.getTranslationY());
            int bottom = (int) (child.getBottom() + child.getTranslationY());
            firstPos = Math.min(firstPos, pos);
            lastPos = Math.max(lastPos, pos);
            highest = Math.min(highest, top);
            lowest = Math.max(lowest, bottom);
        }
        if (lastPos < 0) {
            return false;
        }
        int top = mWindow.top(list);
        int bottom = mWindow.bottom(list);
        float each = (lowest - highest) / (float) (lastPos - firstPos + 1);
        mWhole = each * count;
        mSeen = bottom - top;
        int above = reversed ? count - 1 - lastPos : firstPos; // entries above the topmost one laid out
        mRolled = above * each + (top - highest);
        return each > 0 && mWhole > mSeen + 1; // what fits has no track and no fade
    }

    @Override
    public void onDrawOver(@NonNull Canvas c, @NonNull RecyclerView list, @NonNull RecyclerView.State state) {
        int top = mWindow.top(list);
        int bottom = mWindow.bottom(list);
        if (mLayer >= 0) {
            float fade = TvHomeGlass.px(list.getContext(), FADE);
            float rest = mWhole - mSeen - mRolled;
            erase(c, list, top, top + fade, Math.min(1f, Math.max(0f, mRolled / fade)), true);
            if (mFadeBottom) {
                erase(c, list, bottom - fade, bottom, Math.min(1f, Math.max(0f, rest / fade)), false);
            }
            c.restoreToCount(mLayer);
            mLayer = -1;
        }
        if (mShown <= 0f || mWhole <= mSeen + 1 || !mWindow.track(list)) {
            return;
        }
        float whole = mWhole;
        float seen = mSeen;
        float rolled = mRolled;
        float width = TvHomeGlass.px(list.getContext(), WIDTH);
        int insetEnd = mWindow.insetEnd(list, mInsetEnd);
        float x = list.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? insetEnd : list.getWidth() - insetEnd - width;
        float from = top + mTrackPad;
        float to = bottom - mTrackPad;
        float length = to - from;
        if (length <= 0) {
            return;
        }
        float grip = Math.max(TvHomeGlass.px(list.getContext(), GRIP_MIN), length * seen / whole);
        float at = from + (length - grip) * Math.min(1f, Math.max(0f, rolled / (whole - seen)));
        int alphaTrack = mTrack.getAlpha();
        int alphaGrip = mGrip.getAlpha();
        mTrack.setAlpha(Math.round(alphaTrack * mShown));
        mGrip.setAlpha(Math.round(alphaGrip * mShown));
        mRect.set(x, from, x + width, to);
        c.drawRoundRect(mRect, width / 2, width / 2, mTrack);
        mRect.set(x, at, x + width, at + grip);
        c.drawRoundRect(mRect, width / 2, width / 2, mGrip);
        mTrack.setAlpha(alphaTrack);
        mGrip.setAlpha(alphaGrip);
    }

    /** Erases the entries from fully at [opaqueAtStart]'s end to not at all at the other, by [strength]. */
    private void erase(Canvas c, RecyclerView list, float from, float to, float strength, boolean goneAtFrom) {
        if (strength <= 0f) {
            return;
        }
        int gone = Math.round(255 * strength) << 24;
        mErase.setShader(new LinearGradient(0, from, 0, to,
                goneAtFrom ? gone : 0, goneAtFrom ? 0 : gone, Shader.TileMode.CLAMP));
        c.drawRect(-list.getWidth(), from, 2 * list.getWidth(), to, mErase);
    }
}
