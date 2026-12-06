package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.bumptech.glide.Glide;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The player's tooltips in Laterna (design: Laterna player redesign, Round 3, T1 and T2). The focused button's name hangs
 * under the glass of its group, 14 below it, in dark glass with a pointer on the button: one line, never wider than 520,
 * never over the bar or the times, kept inside the screen's margin. Next and previous show where they lead: next as a
 * small card with the video's thumbnail and its title in two lines at most. The channel button names the channel. The
 * tooltip comes after a short rest on a button and goes with the controls.
 * <p>
 * It replaced the names that grew inside the buttons (32.87.7): long names and the next video's whole title pushed the
 * second group into a row of its own.
 */
public final class TvHomeTooltip {
    /** How long the focus rests on a button before its tooltip shows. */
    private static final int REST_MS = 260;
    /** How often a shown tooltip checks that its button is still to be seen (the controls fade by alpha). */
    private static final int WATCH_MS = 150;

    private TvHomeTooltip() {
    }

    /** Hangs the tooltip into the player's root once; called with the notch, which knows the root. */
    static void attach(@Nullable ViewGroup root) {
        if (root == null || root.findViewById(R.id.tvhome_tooltip) != null) {
            return;
        }
        Tip tip = new Tip(root.getContext());
        tip.setId(R.id.tvhome_tooltip);
        root.addView(tip, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START));
    }

    /** The video next leads to, as the player knows it; null when it does not know one. */
    public static void next(@Nullable View view, @Nullable Video next) {
        if (view == null) {
            return;
        }
        View tip = view.getRootView().findViewById(R.id.tvhome_tooltip);
        if (tip instanceof Tip) {
            ((Tip) tip).mNext = next;
        }
    }

    /** A player button's action, kept on the button when it is bound, so the tooltip knows what it names. */
    public static void bind(@Nullable View button, @Nullable androidx.leanback.widget.Action action) {
        if (button != null && action != null) {
            button.setTag(R.id.tvhome_action_id, action.getId());
        }
    }

    static final class Tip extends LinearLayout {
        private final Bubble mBubble;
        private final ImageView mThumb;
        private final TextView mSmall;
        private final TextView mText;
        private final TextView mSoft;
        private final int mMargin;
        private final int mGap;
        private final int mMaxOne;
        private final int mMaxCard;
        @Nullable
        Video mNext;
        @Nullable
        private View mButton;
        private final Runnable mShow = this::showNow;
        private final Runnable mWatch = this::watch;
        private final ViewTreeObserver.OnGlobalFocusChangeListener mFocus = (oldFocus, newFocus) -> focus(newFocus);

        Tip(Context c) {
            super(c);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setFocusable(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            setAlpha(0f);
            setVisibility(GONE);
            mMargin = TvHomeGlass.pxi(c, 48);
            mGap = TvHomeGlass.pxi(c, 14);
            mMaxOne = TvHomeGlass.pxi(c, 520);
            mMaxCard = TvHomeGlass.pxi(c, 600);
            mBubble = new Bubble(c);
            setBackground(mBubble);
            setElevation(TvHomeGlass.px(c, 12));

            mThumb = new ImageView(c);
            mThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            float corner = TvHomeGlass.px(c, 12);
            mThumb.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override
                public void getOutline(View view, android.graphics.Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), corner);
                }
            });
            mThumb.setClipToOutline(true);
            LayoutParams thumb = new LayoutParams(TvHomeGlass.pxi(c, 136), TvHomeGlass.pxi(c, 76));
            thumb.setMarginEnd(TvHomeGlass.pxi(c, 18));
            addView(mThumb, thumb);

            LinearLayout words = new LinearLayout(c);
            words.setOrientation(VERTICAL);
            mSmall = text(c, 700, 22, R.color.tvhome_text_soft);
            mText = text(c, 700, 26, R.color.tvhome_text);
            mSoft = text(c, 600, 24, R.color.tvhome_text_soft);
            words.addView(mSmall);
            LinearLayout line = new LinearLayout(c);
            line.setOrientation(HORIZONTAL);
            line.setBaselineAligned(true);
            line.addView(mText, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0f));
            LayoutParams soft = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            soft.setMarginStart(mGap);
            line.addView(mSoft, soft);
            words.addView(line);
            addView(words, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        private static TextView text(Context c, int weight, int size, int color) {
            TextView t = new TextView(c);
            t.setTypeface(TvHomeGlass.text(c, weight, size));
            t.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, size));
            t.setTextColor(ContextCompat.getColor(c, color));
            t.setIncludeFontPadding(false);
            t.setEllipsize(TextUtils.TruncateAt.END);
            return t;
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            getViewTreeObserver().addOnGlobalFocusChangeListener(mFocus);
        }

        @Override
        protected void onDetachedFromWindow() {
            getViewTreeObserver().removeOnGlobalFocusChangeListener(mFocus);
            removeCallbacks(mShow);
            removeCallbacks(mWatch);
            super.onDetachedFromWindow();
        }

        private void focus(@Nullable View focused) {
            removeCallbacks(mShow);
            if (focused != null && focused.getId() == R.id.button && dock(focused) != null) {
                mButton = focused;
                if (getVisibility() == VISIBLE) {
                    hide(false);
                }
                postDelayed(mShow, REST_MS);
            } else {
                mButton = null;
                hide(true);
            }
        }

        @Nullable
        private static View dock(View button) {
            View v = button;
            while (v != null && v.getTag(R.id.tvhome_player_dock) == null) {
                v = v.getParent() instanceof View ? (View) v.getParent() : null;
            }
            return v;
        }

        /** Shown only while the controls are: Leanback fades them by alpha, the button keeps the focus. */
        private static boolean seen(View view) {
            if (!view.isShown()) {
                return false;
            }
            float alpha = 1f;
            View v = view;
            while (v != null) {
                alpha *= v.getAlpha();
                v = v.getParent() instanceof View ? (View) v.getParent() : null;
            }
            return alpha > 0.6f;
        }

        private void showNow() {
            View button = mButton;
            if (button == null || !seen(button) || !fill(button)) {
                return;
            }
            setVisibility(VISIBLE);
            // Measured with the screen's width less the margins, then placed under the group, the pointer on the button.
            View parent = (View) getParent();
            int width = parent.getWidth();
            measure(MeasureSpec.makeMeasureSpec(width - 2 * mMargin, MeasureSpec.AT_MOST),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            int[] at = new int[2];
            int[] base = new int[2];
            parent.getLocationOnScreen(base);
            View dock = dock(button);
            dock.getLocationOnScreen(at);
            int top = at[1] - base[1] + dock.getHeight() + mGap;
            button.getLocationOnScreen(at);
            float centre = at[0] - base[0] + button.getWidth() / 2f;
            int left = Math.round(centre - getMeasuredWidth() / 2f);
            left = Math.max(mMargin, Math.min(left, width - mMargin - getMeasuredWidth()));
            mBubble.pointAt(centre - left);
            setTranslationX(left);
            setTranslationY(top);
            animate().cancel();
            if (TvHomeGlass.motion(getContext())) {
                animate().alpha(1f).setDuration(TvHomeGlass.ms(getContext(), 160)).start();
            } else {
                setAlpha(1f);
            }
            removeCallbacks(mWatch);
            postDelayed(mWatch, WATCH_MS);
        }

        private void watch() {
            if (getVisibility() != VISIBLE) {
                return;
            }
            if (mButton == null || !seen(mButton) || !mButton.isFocused()) {
                hide(true);
                return;
            }
            postDelayed(mWatch, WATCH_MS);
        }

        private void hide(boolean fade) {
            removeCallbacks(mWatch);
            animate().cancel();
            if (getVisibility() != VISIBLE) {
                return;
            }
            if (fade && TvHomeGlass.motion(getContext())) {
                animate().alpha(0f).setDuration(TvHomeGlass.ms(getContext(), 120)).withEndAction(() -> setVisibility(GONE)).start();
            } else {
                setAlpha(0f);
                setVisibility(GONE);
            }
        }

        /** What the tooltip says for [button]; false when it has nothing to say. */
        private boolean fill(View button) {
            Context c = getContext();
            Object id = button.getTag(R.id.tvhome_action_id);
            CharSequence name = button.getContentDescription();
            if (!(id instanceof Integer) && name != null) {
                // A button bound before the tooltip was there (the channel's picture is drawn over its own plate):
                // known by its name.
                if (TextUtils.equals(name, c.getString(R.string.action_channel))) {
                    id = R.id.action_channel;
                } else if (TextUtils.equals(name, c.getString(androidx.leanback.R.string.lb_playback_controls_skip_next))) {
                    id = R.id.lb_control_skip_next;
                } else if (TextUtils.equals(name, c.getString(androidx.leanback.R.string.lb_playback_controls_skip_previous))) {
                    id = R.id.lb_control_skip_previous;
                } else if (mNext != null && !TextUtils.isEmpty(mNext.getTitle())
                        && name.toString().startsWith(mNext.getTitle())) {
                    // SmartTube names the next button after the next video ("Title • Channel").
                    id = R.id.lb_control_skip_next;
                }
            }
            Video next = mNext;
            int pad = TvHomeGlass.pxi(c, 14);
            int padH = TvHomeGlass.pxi(c, 24);
            int pointer = mBubble.pointerHeight();
            boolean card = id instanceof Integer && (Integer) id == R.id.lb_control_skip_next && next != null
                    && !TextUtils.isEmpty(next.getTitle());
            mThumb.setVisibility(card ? VISIBLE : GONE);
            mSmall.setVisibility(card ? VISIBLE : GONE);
            mSoft.setVisibility(GONE);
            if (card) {
                mSmall.setText(R.string.tvhome_tip_next);
                mText.setText(next.getTitle());
                mText.setSingleLine(false);
                mText.setMaxLines(2);
                mText.setLineSpacing(TvHomeGlass.px(c, 4), 1f);
                // The card's width: the thumbnail, its gap and the title's room, together at most 600.
                mText.setMaxWidth(mMaxCard - 2 * pad - TvHomeGlass.pxi(c, 136 + 18));
                mText.setLayoutParams(new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                setPadding(pad, pad + pointer, pad, pad);
                if (!TextUtils.isEmpty(next.cardImageUrl)) {
                    Glide.with(c).load(next.cardImageUrl).into(mThumb);
                } else {
                    mThumb.setImageDrawable(null);
                }
                return true;
            }
            mText.setSingleLine(true);
            mText.setMaxLines(1);
            mText.setLineSpacing(0f, 1f);
            if (id instanceof Integer && (Integer) id == R.id.lb_control_skip_next) {
                name = c.getString(R.string.tvhome_tip_next);
            } else if (id instanceof Integer && (Integer) id == R.id.lb_control_skip_previous) {
                name = c.getString(R.string.tvhome_tip_previous);
            } else if (id instanceof Integer && (Integer) id == R.id.action_channel) {
                Video video = PlaybackPresenter.instance(c).getVideo();
                String author = video != null ? video.getAuthor() : null;
                if (!TextUtils.isEmpty(author)) {
                    mSoft.setText(author);
                    mSoft.setVisibility(VISIBLE);
                }
            }
            name = TvHomeNotifications.words(name); // no bullets in a name
            if (TextUtils.isEmpty(name)) {
                return false;
            }
            mText.setText(name);
            // One line, never wider than 520 with the channel's name beside it.
            mText.setMaxWidth(mMaxOne - 2 * padH);
            mSoft.setMaxWidth(TvHomeGlass.pxi(c, 220));
            mSoft.setSingleLine(true);
            setPadding(padH, pad + pointer, padH, pad);
            return true;
        }
    }

    /** Dark glass with the family's edge, 20 round, and a pointer up at the button. */
    static final class Bubble extends Drawable {
        private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path mPath = new Path();
        private final RectF mBox = new RectF();
        private final float mRadius;
        private final int mPointer;
        private final float mPointerHalf;
        private float mPointAt = -1f;

        Bubble(Context c) {
            mFill.setColor(0xF00E0C14);
            mEdge.setColor(0x1FFFFFFF);
            mEdge.setStyle(Paint.Style.STROKE);
            mEdge.setStrokeWidth(TvHomeGlass.px(c, 2));
            mRadius = TvHomeGlass.px(c, 20);
            mPointer = TvHomeGlass.pxi(c, 10);
            mPointerHalf = TvHomeGlass.px(c, 12);
        }

        int pointerHeight() {
            return mPointer;
        }

        void pointAt(float x) {
            mPointAt = x;
            invalidateSelf();
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            float inset = mEdge.getStrokeWidth() / 2f;
            mBox.set(b.left + inset, b.top + mPointer + inset, b.right - inset, b.bottom - inset);
            mPath.reset();
            mPath.addRoundRect(mBox, mRadius, mRadius, Path.Direction.CW);
            if (mPointAt >= 0f) {
                float x = Math.max(b.left + mRadius + mPointerHalf, Math.min(b.right - mRadius - mPointerHalf, b.left + mPointAt));
                Path tip = new Path();
                tip.moveTo(x - mPointerHalf, mBox.top + 1);
                tip.lineTo(x, b.top + inset);
                tip.lineTo(x + mPointerHalf, mBox.top + 1);
                tip.close();
                mPath.op(tip, Path.Op.UNION);
            }
            canvas.drawPath(mPath, mFill);
            canvas.drawPath(mPath, mEdge);
        }

        @Override
        public void setAlpha(int alpha) {
            mFill.setAlpha(Math.round(0xF0 * alpha / 255f));
            mEdge.setAlpha(Math.round(0x1F * alpha / 255f));
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            mFill.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
