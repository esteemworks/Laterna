package com.liskovsoft.smartyoutubetv2.tv.util;

import android.animation.ValueAnimator;
import android.text.Layout;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * A title that is cut reads on by itself (kit: "Long text reads on"): after a second of rest it moves on in the direction
 * it was cut, holds at its end, goes back to its start, holds, and begins again, until its card loses the focus or the
 * text is no longer shown. A text of several lines moves up a line at a time and rests on each; a text of one line
 * moves sideways at a reading pace. The box keeps its size, the text fades at the edges it passes, and a text that fits
 * stays still. Leon, 10.12.2026, after neither a card nor the player let him read a long title to its end: SmartTube lets
 * the title run, "damit man halt den Titel von Anfang bis Ende lesen kann".
 */
public final class TvHomeTicker {
    private static final int WAIT_MS = 1000;
    private static final int LINE_MS = 420;
    private static final int LINE_HOLD_MS = 1600;
    private static final int END_HOLD_MS = 1800;
    private static final int START_HOLD_MS = 1200;
    /** Sideways, in design px a second: slow enough to read along. */
    private static final int PACE = 110;
    private static final int BACK_PACE = 600;
    /** Sideways the text fades over 32 at the edge it passes; upward only 8, a whole line stands at rest there. */
    private static final int FADE = 32;
    private static final int FADE_UP = 8;
    private static final PathInterpolator CURVE = new PathInterpolator(0.4f, 0f, 0.2f, 1f);

    private final TextView mText;
    private boolean mOn;
    private boolean mWhileShown;
    private boolean mMoving;
    private int mMaxLines;
    private TextUtils.TruncateAt mEllipsize;
    private int mHeight;
    /** One line that already scrolled sideways (setSingleLine): it keeps doing so after the run. */
    private boolean mWasWide;
    private ValueAnimator mStep;
    /** Counts each start and each rest, so a hold or a step left from an earlier run does nothing. */
    private int mRun;
    private final Runnable mBegin = this::begin;
    private final Runnable mCheck = this::check;

    private TvHomeTicker(TextView text) {
        mText = text;
    }

    private static TvHomeTicker of(TextView text) {
        Object tag = text.getTag(R.id.tvhome_ticker);
        if (tag instanceof TvHomeTicker) {
            return (TvHomeTicker) tag;
        }
        TvHomeTicker ticker = new TvHomeTicker(text);
        text.setTag(R.id.tvhome_ticker, ticker);
        return ticker;
    }

    /** A card's title: reads on while [on], the card's focus. */
    public static void follow(View view, boolean on) {
        if (!(view instanceof TextView) || !TvHomeLook.isOn(view.getContext())) {
            return;
        }
        TextView text = (TextView) view;
        TvHomeTicker ticker = of(text);
        if (on == ticker.mOn) {
            return;
        }
        ticker.mOn = on;
        if (on) {
            text.removeCallbacks(ticker.mBegin);
            text.postDelayed(ticker.mBegin, WAIT_MS);
        } else {
            ticker.rest();
        }
    }

    /** A title on its own (the player's): reads on whenever it is shown, from its start each time it shows again. */
    public static void whileShown(TextView text) {
        if (text == null || !TvHomeLook.isOn(text.getContext())) {
            return;
        }
        TvHomeTicker ticker = of(text);
        if (ticker.mWhileShown) {
            return;
        }
        ticker.mWhileShown = true;
        ticker.mOn = true;
        text.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                // A new title starts over; setText inside a run of ours does not come here (we never set text).
                ticker.rest();
                ticker.mOn = true;
                text.postDelayed(ticker.mCheck, WAIT_MS);
            }
        });
        // Out of the window it rests; back in it, it looks again (the player's title outlives a pause of the screen).
        text.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                ticker.mOn = true;
                text.removeCallbacks(ticker.mCheck);
                text.postDelayed(ticker.mCheck, WAIT_MS);
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                ticker.rest();
                ticker.mOn = true;
                text.removeCallbacks(ticker.mCheck);
            }
        });
        text.postDelayed(ticker.mCheck, WAIT_MS);
    }

    /** While shown: begin when shown, rest when hidden, and look again shortly. */
    private void check() {
        mText.removeCallbacks(mCheck);
        if (!mWhileShown) {
            return;
        }
        if (!mText.isAttachedToWindow()) {
            rest();
            mOn = true;
            return;
        }
        if (mText.isShown()) {
            if (!mMoving) {
                begin();
            }
        } else if (mMoving) {
            rest();
            mOn = true;
        }
        mText.postDelayed(mCheck, 400);
    }

    private void begin() {
        if (!mOn || mMoving || !mText.isAttachedToWindow() || !TvHomeGlass.motion(mText.getContext())) {
            return;
        }
        Layout layout = mText.getLayout();
        if (layout == null || layout.getLineCount() == 0 || !cut(layout)) {
            return;
        }
        mMoving = true;
        mMaxLines = mText.getMaxLines();
        mEllipsize = mText.getEllipsize();
        ViewGroup.LayoutParams params = mText.getLayoutParams();
        mHeight = params != null ? params.height : ViewGroup.LayoutParams.WRAP_CONTENT;
        mWasWide = layout.getWidth() > 4 * Math.max(1, room());
        boolean lines = mMaxLines > 1;
        if (params != null) {
            // The box keeps its size while the text inside it moves.
            params.height = mText.getHeight();
            mText.setLayoutParams(params);
        }
        mText.setFadingEdgeLength(TvHomeGlass.pxi(mText.getContext(), lines ? FADE_UP : FADE));
        if (lines) {
            mText.setVerticalFadingEdgeEnabled(true);
            mText.setMaxLines(Integer.MAX_VALUE);
        } else {
            mText.setHorizontalFadingEdgeEnabled(true);
            mText.setHorizontallyScrolling(true);
        }
        mText.setEllipsize(null);
        int run = ++mRun;
        // After the text has been laid out anew without its ellipsis.
        mText.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                if (mText.getLayout() == null) {
                    return true;
                }
                mText.getViewTreeObserver().removeOnPreDrawListener(this);
                if (mMoving && run == mRun) {
                    if (lines) {
                        up(1);
                    } else {
                        sideways();
                    }
                }
                return true;
            }
        });
    }

    private boolean cut(Layout layout) {
        int last = layout.getLineCount() - 1;
        return layout.getEllipsisCount(last) > 0 || layout.getLineCount() > mText.getMaxLines()
                || (mText.getMaxLines() == 1 && layout.getLineWidth(0) > room());
    }

    private int room() {
        return mText.getWidth() - mText.getTotalPaddingLeft() - mText.getTotalPaddingRight();
    }

    /** Up a line at a time, resting on each, until the last line is in the box; then back to the top. */
    private void up(int line) {
        Layout layout = mText.getLayout();
        if (!mMoving || layout == null) {
            return;
        }
        int box = mText.getHeight() - mText.getTotalPaddingTop() - mText.getTotalPaddingBottom();
        int end = Math.max(0, layout.getHeight() - box);
        if (end <= 0) {
            return;
        }
        if (line >= layout.getLineCount() || mText.getScrollY() >= end) {
            hold(END_HOLD_MS, () -> move(mText.getScrollY(), 0, false, Math.max(LINE_MS, 2 * LINE_MS),
                    () -> hold(START_HOLD_MS, () -> up(1))));
            return;
        }
        int to = Math.min(end, layout.getLineTop(line));
        move(mText.getScrollY(), to, false, LINE_MS, () -> hold(LINE_HOLD_MS, () -> up(line + 1)));
    }

    /** Sideways at a reading pace to the end, then back faster. */
    private void sideways() {
        Layout layout = mText.getLayout();
        if (!mMoving || layout == null) {
            return;
        }
        int end = Math.round(layout.getLineWidth(0) - room());
        if (end <= 0) {
            return;
        }
        float pace = TvHomeGlass.px(mText.getContext(), PACE);
        float back = TvHomeGlass.px(mText.getContext(), BACK_PACE);
        int there = Math.round(1000f * end / pace);
        int home = Math.max(LINE_MS, Math.round(1000f * end / back));
        move(0, end, true, there, () -> hold(END_HOLD_MS, () -> move(end, 0, true, home,
                () -> hold(START_HOLD_MS, this::sideways))));
    }

    private void move(int from, int to, boolean sideways, int ms, Runnable then) {
        if (!mMoving) {
            return;
        }
        ValueAnimator step = ValueAnimator.ofInt(from, to);
        step.setDuration(ms);
        step.setInterpolator(sideways && Math.abs(to) > Math.abs(from) ? new android.view.animation.LinearInterpolator() : CURVE);
        step.addUpdateListener(a -> {
            int at = (int) a.getAnimatedValue();
            if (sideways) {
                mText.scrollTo(at, 0);
            } else {
                mText.scrollTo(0, at);
            }
        });
        step.addListener(new android.animation.AnimatorListenerAdapter() {
            private boolean mCancelled;

            @Override
            public void onAnimationCancel(android.animation.Animator animation) {
                mCancelled = true;
            }

            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (!mCancelled && mStep == animation && mMoving) {
                    then.run();
                }
            }
        });
        mStep = step;
        step.start();
    }

    private void hold(int ms, Runnable then) {
        if (!mMoving) {
            return;
        }
        mStep = null;
        int run = mRun;
        mText.postDelayed(() -> {
            if (mMoving && run == mRun && mStep == null) {
                then.run();
            }
        }, ms);
    }

    /** Back to the start, as it was before it moved. */
    private void rest() {
        mOn = false;
        mRun++;
        mText.removeCallbacks(mBegin);
        if (!mWhileShown) {
            mText.removeCallbacks(mCheck);
        }
        if (mStep != null) {
            ValueAnimator step = mStep;
            mStep = null;
            step.cancel();
        }
        if (!mMoving) {
            return;
        }
        mMoving = false;
        mText.scrollTo(0, 0);
        mText.setVerticalFadingEdgeEnabled(false);
        mText.setHorizontalFadingEdgeEnabled(false);
        if (mMaxLines == 1 && !mWasWide) {
            mText.setHorizontallyScrolling(false);
        }
        mText.setMaxLines(mMaxLines);
        mText.setEllipsize(mEllipsize);
        ViewGroup.LayoutParams params = mText.getLayoutParams();
        if (params != null) {
            params.height = mHeight;
            mText.setLayoutParams(params);
        }
    }
}
