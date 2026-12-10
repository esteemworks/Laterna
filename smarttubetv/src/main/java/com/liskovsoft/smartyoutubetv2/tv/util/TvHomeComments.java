package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.MetricAffectingSpan;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.liskovsoft.mediaserviceinterfaces.data.CommentItem;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Comments, their replies and the live chat in Laterna (design: Laterna player redesign, D3 and D4): the sheet of the
 * dialogs instead of SmartTube's chat, one row per comment with its picture, the author in the heavy cut and the age
 * soft beside it, the text in the reading cut, and under it the likes and the replies as symbols with a number, the
 * replies in the accent. The row takes the family's focus plate; no bubbles, no separators, no emoji.
 */
public final class TvHomeComments {
    private TvHomeComments() {
    }

    public static boolean isOn(@Nullable Context context) {
        return context != null && TvHomeLook.isOn(context);
    }

    /** The comment as one text: head (author, age), the words, the foot (likes, replies, liked by you). */
    @Nullable
    public static CharSequence text(Context context, CommentItem item, @Nullable CharSequence fallback) {
        if (!isOn(context) || item == null || item.getMessage() == null || item.getMessage().trim().isEmpty()) {
            return fallback;
        }
        int soft = ContextCompat.getColor(context, R.color.tvhome_text_soft);
        SpannableStringBuilder out = new SpannableStringBuilder();
        if (!TextUtils.isEmpty(item.getAuthorName())) {
            append(out, item.getAuthorName().trim(), new Cut(TvHomeGlass.text(context, 800, 26), TvHomeGlass.px(context, 26), 0));
        }
        if (!TextUtils.isEmpty(item.getPublishedDate())) {
            out.append("   ");
            append(out, item.getPublishedDate().trim(), new Cut(TvHomeGlass.text(context, 600, 26), TvHomeGlass.px(context, 26), soft));
        }
        if (out.length() > 0) {
            out.append("\n");
        }
        out.append(item.getMessage().trim());
        boolean foot = false;
        if (!TextUtils.isEmpty(item.getLikeCount())) {
            out.append("\n");
            foot = true;
            symbol(context, out, R.drawable.tvhome_ic_thumb, soft);
            append(out, " " + item.getLikeCount().trim(), new Cut(TvHomeGlass.text(context, 700, 24), TvHomeGlass.px(context, 24), soft));
        }
        if (!TextUtils.isEmpty(item.getReplyCount())) {
            out.append(foot ? "      " : "\n");
            foot = true;
            int accent = TvHomeLook.accentLight(context);
            symbol(context, out, R.drawable.tvhome_ic_reply, accent);
            append(out, " " + item.getReplyCount().trim(), new Cut(TvHomeGlass.text(context, 700, 24), TvHomeGlass.px(context, 24), accent));
        }
        if (item.isLiked()) {
            out.append(foot ? "      " : "\n");
            symbol(context, out, R.drawable.tvhome_ic_heart, soft);
            String liked = context.getString(R.string.you_liked);
            liked = liked.isEmpty() ? liked : Character.toUpperCase(liked.charAt(0)) + liked.substring(1);
            append(out, " " + liked, new Cut(TvHomeGlass.text(context, 700, 24), TvHomeGlass.px(context, 24), soft));
        }
        return out;
    }

    /**
     * The comments' sheet: the glass and the head of the other sheets, the rows 40 from its edges, fading at the top
     * and the bottom, each row restyled as it comes in.
     */
    public static void sheet(@Nullable View root, @Nullable RecyclerView list) {
        if (root == null || !isOn(root.getContext())) {
            return;
        }
        TvHomeLook.preferencePanel(root);
        if (list == null) {
            return;
        }
        Context c = root.getContext();
        int side = TvHomeGlass.pxi(c, 20);
        // The fades lie on the list's own edges: with room inside them (padding without clipping) a comment went on
        // past the fade, plain. The room before the first and after the last comment is an offset of those rows.
        list.setPaddingRelative(side, 0, side, 0);
        list.setClipToPadding(true);
        list.setVerticalFadingEdgeEnabled(true);
        list.setFadingEdgeLength(TvHomeGlass.pxi(c, 56));
        if (list.getTag(R.id.tvhome_sheet_rows) != null) {
            return;
        }
        list.setTag(R.id.tvhome_sheet_rows, Boolean.TRUE);
        // Where one is in a long thread, as in the other sheets: in the 20 beside the rows, its ends 56 inside, clear
        // of the fades and the round corners. The list fades itself, the track does not.
        TvHomeTrack.attach(list, new TvHomeTrack.Window() {
            @Override
            public int top(RecyclerView view) {
                return 0;
            }

            @Override
            public int bottom(RecyclerView view) {
                return view.getHeight();
            }
        }, TvHomeGlass.pxi(c, 8), TvHomeGlass.pxi(c, 56), false);
        int before = TvHomeGlass.pxi(c, 12);
        int after = TvHomeGlass.pxi(c, 40);
        list.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(@NonNull android.graphics.Rect out, @NonNull View child, @NonNull RecyclerView parent,
                                       @NonNull RecyclerView.State state) {
                int position = parent.getChildAdapterPosition(child);
                int count = state.getItemCount();
                // Chatkit lists the newest first from the bottom (reversed): the ends are the ends on screen.
                boolean reversed = parent.getLayoutManager() instanceof androidx.recyclerview.widget.LinearLayoutManager
                        && ((androidx.recyclerview.widget.LinearLayoutManager) parent.getLayoutManager()).getReverseLayout();
                int top = reversed ? count - 1 : 0;
                int bottom = reversed ? 0 : count - 1;
                out.top = position == top ? before : 0;
                out.bottom = position == bottom ? after : 0;
            }
        });
        // When the list's own scroll to the focus ends, the comment with the focus is moved clear of the fades.
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                View focused = recyclerView.getFocusedChild();
                if (newState == RecyclerView.SCROLL_STATE_IDLE && focused != null) {
                    clearOfFades(recyclerView, focused);
                }
            }
        });
        list.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
            @Override
            public void onChildViewAttachedToWindow(@NonNull View child) {
                row(child);
            }

            @Override
            public void onChildViewDetachedFromWindow(@NonNull View child) {
            }
        });
    }

    /** One comment: the plate on the whole row, the picture 56 round at the top, the words beside it. */
    static void row(View row) {
        Context c = row.getContext();
        View bubble = row.findViewById(com.stfalcon.chatkit.R.id.bubble);
        TextView text = row.findViewById(com.stfalcon.chatkit.R.id.messageText);
        if (bubble == null || text == null) {
            return; // the loading line, the date header
        }
        if (row.getTag(R.id.tvhome_comment_row) == null) {
            row.setTag(R.id.tvhome_comment_row, Boolean.TRUE);
            StateListDrawable plate = new StateListDrawable();
            plate.addState(new int[] {android.R.attr.state_focused}, new TvHomeGlass.FocusPlate(c, TvHomeGlass.px(c, 16)));
            plate.addState(new int[] {}, new ColorDrawable(0));
            row.setBackground(plate);
            int padH = TvHomeGlass.pxi(c, 26);
            int padV = TvHomeGlass.pxi(c, 22);
            row.setPadding(padH, padV, padH, padV);
            if (row.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) row.getLayoutParams();
                lp.leftMargin = 0;
                lp.rightMargin = 0;
                lp.topMargin = 0;
                lp.bottomMargin = TvHomeGlass.pxi(c, 4);
                row.setLayoutParams(lp);
            }
            View avatar = row.findViewById(com.stfalcon.chatkit.R.id.messageUserAvatar);
            if (avatar instanceof ImageView) {
                ViewGroup.LayoutParams p = avatar.getLayoutParams();
                p.width = TvHomeGlass.pxi(c, 56);
                p.height = TvHomeGlass.pxi(c, 56);
                if (p instanceof RelativeLayout.LayoutParams) {
                    ((RelativeLayout.LayoutParams) p).topMargin = TvHomeGlass.pxi(c, 2);
                    ((RelativeLayout.LayoutParams) p).setMarginEnd(TvHomeGlass.pxi(c, 22));
                    ((RelativeLayout.LayoutParams) p).rightMargin = TvHomeGlass.pxi(c, 22);
                }
                avatar.setLayoutParams(p);
            }
            if (bubble.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) bubble.getLayoutParams();
                lp.rightMargin = 0;
                lp.setMarginEnd(0);
                bubble.setLayoutParams(lp);
            }
        }
        // Chatkit sets its bubble again with each new holder, and its focus listener lays its grey bubble back on
        // each focus change (a box beside the picture, out of line with the plate): kept clear each time.
        bubble.setBackground(null);
        bubble.setPadding(0, 0, 0, 0);
        View.OnFocusChangeListener focus = row.getOnFocusChangeListener();
        if (!(focus instanceof ClearBubble)) {
            row.setOnFocusChangeListener(new ClearBubble(focus, bubble));
        }
        text.setTypeface(TvHomeGlass.text(c, 500, 29));
        text.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 29));
        text.setTextColor(0xFFF1EFF4);
        text.setLinkTextColor(TvHomeLook.accentLight(c));
        text.setLineSpacing(TvHomeGlass.px(c, 8), 1f);
        text.setIncludeFontPadding(false);
    }

    /** Chatkit's focus listener first (it tells the list which comment has the focus), then the bubble clear again. */
    private static final class ClearBubble implements View.OnFocusChangeListener {
        @Nullable
        private final View.OnFocusChangeListener mInner;
        private final View mBubble;

        ClearBubble(@Nullable View.OnFocusChangeListener inner, View bubble) {
            mInner = inner;
            mBubble = bubble;
        }

        @Override
        public void onFocusChange(View v, boolean hasFocus) {
            if (mInner != null) {
                mInner.onFocusChange(v, hasFocus);
            }
            mBubble.setBackground(null);
            mBubble.setPadding(0, 0, 0, 0);
            if (hasFocus && v.getParent() instanceof RecyclerView) {
                RecyclerView list = (RecyclerView) v.getParent();
                list.postDelayed(() -> clearOfFades(list, v), 120);
            }
        }
    }

    /**
     * The comment with the focus stands clear of the fades: the list only scrolls it just into sight, which left it
     * half under the fade at the bottom. A comment taller than the room between the fades shows its start.
     */
    static void clearOfFades(RecyclerView list, View row) {
        if (row.getParent() != list || !row.hasFocus() && !row.isFocused()) {
            return;
        }
        int fade = list.getVerticalFadingEdgeLength();
        int top = row.getTop() - fade;
        int bottom = row.getBottom() - (list.getHeight() - fade);
        int by = 0;
        if (top < 0) {
            by = top;
        } else if (bottom > 0) {
            by = Math.min(bottom, top);
        }
        // Only while the list can still move that way: at its end a scroll that cannot move would end at once and
        // call for another.
        if (by != 0 && list.canScrollVertically(by > 0 ? 1 : -1)) {
            list.smoothScrollBy(0, by);
        }
    }

    private static void append(SpannableStringBuilder out, CharSequence part, Object span) {
        int start = out.length();
        out.append(part);
        out.setSpan(span, start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private static void symbol(Context context, SpannableStringBuilder out, int drawable, int color) {
        Drawable icon = ContextCompat.getDrawable(context, drawable);
        if (icon == null) {
            return;
        }
        icon = icon.mutate();
        icon.setTint(color);
        int size = TvHomeGlass.pxi(context, 24);
        icon.setBounds(0, 0, size, size);
        int start = out.length();
        out.append(" ");
        // Centred on the digits of the foot beside it: at the bottom of the line (ALIGN_BOTTOM) the symbol hung
        // below the count, as the line is as high as the words' larger type.
        out.setSpan(new Mark(icon, Mark.lift(TvHomeGlass.text(context, 700, 24), TvHomeGlass.px(context, 24))),
                start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    /** A symbol in the text whose middle stands [lift] above the baseline, as high as the middle of the digits. */
    static final class Mark extends android.text.style.ReplacementSpan {
        /** How far above the baseline the middle of a digit stands in [face] at [size]. */
        static float lift(Typeface face, float size) {
            Paint digits = new Paint(Paint.ANTI_ALIAS_FLAG);
            digits.setTypeface(face);
            digits.setTextSize(size);
            android.graphics.Rect box = new android.graphics.Rect();
            digits.getTextBounds("0", 0, 1, box);
            return -box.exactCenterY();
        }

        private final Drawable mIcon;
        private final float mLift;

        Mark(Drawable icon, float lift) {
            mIcon = icon;
            mLift = lift;
        }

        @Override
        public int getSize(@NonNull Paint paint, CharSequence text, int start, int end, @Nullable Paint.FontMetricsInt fm) {
            return mIcon.getBounds().width();
        }

        @Override
        public void draw(@NonNull android.graphics.Canvas canvas, CharSequence text, int start, int end, float x, int top,
                         int y, int bottom, @NonNull Paint paint) {
            canvas.save();
            canvas.translate(x, y - mLift - mIcon.getBounds().height() / 2f);
            mIcon.draw(canvas);
            canvas.restore();
        }
    }

    /** A cut of the family's face, its size and color for a part of the text (TypefaceSpan takes a face only on 28). */
    private static final class Cut extends MetricAffectingSpan {
        private final Typeface mFace;
        private final float mSize;
        private final int mColor;

        Cut(Typeface face, float size, int color) {
            mFace = face;
            mSize = size;
            mColor = color;
        }

        @Override
        public void updateMeasureState(@NonNull TextPaint paint) {
            apply(paint);
        }

        @Override
        public void updateDrawState(TextPaint paint) {
            apply(paint);
            if (mColor != 0) {
                paint.setColor(mColor);
            }
        }

        private void apply(Paint paint) {
            paint.setTypeface(mFace);
            paint.setTextSize(mSize);
        }
    }
}
