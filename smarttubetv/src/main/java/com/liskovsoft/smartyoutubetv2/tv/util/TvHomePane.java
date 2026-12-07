package com.liskovsoft.smartyoutubetv2.tv.util;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.leanback.widget.BaseGridView;
import androidx.leanback.widget.HorizontalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The pane of glass under the player's rows (suggestions, chapters, the channel's videos and whatever else SmartTube
 * adds below the controls). While the focus is on the controls there is none: the controls and the veil stay as they
 * are. As soon as the focus goes down into the rows, the pane slides up from the screen's foot behind them, the same
 * glass as Home's shelf, and it slides back down
 * when the focus returns to the controls. With motion off it simply is there, or not.
 * <p>
 * Over a video there is no scene to blur, and the player's dark tint on the dark veil could not be told from the veil:
 * the pane read as clear, and white over the tint did not change that on the TCL. So it shows the video's thumbnail,
 * small and blurred, through its glass, as Home's glass shows its scene, with the tint and the light from above:
 * frosted glass, not a darker window onto the moving picture. Until the thumbnail has come, milk over the tint.
 * <p>
 * Its top follows the first row, 24 above its heading, and stops 40 below the screen's top edge; the pane runs past
 * the screen's foot. What scrolls past its top is cut at the glass and fades into it, rows sink into its sides as on
 * Home, and a thin track at its inner right edge shows where one is while the rows move (Kit, Scroll track). It fades
 * with the overlay: its strength is the veil's (TvHomeVeil).
 */
final class TvHomePane extends RecyclerView.ItemDecoration {
    /** Screen edge to glass, on every side. */
    private static final int EDGE = 40;
    /** Above the first row's heading. */
    private static final int ABOVE = 24;
    /** Text and the first card stand this far from the screen's edge: 40 of edge and 56 inside the glass. */
    private static final int INSET = 96;
    /** Between cards at least, as on Home. */
    private static final int GAP = 24;
    private static final int RADIUS = 44;
    /** White over the tint at full milk; less milk, less white, by the menus' rule (TvHomeGlass.glass). */
    private static final float MILK = 0.14f;
    /** What scrolls past the top fades over this much, what runs past the foot over the lower one. */
    private static final int FADE_TOP = 40;
    private static final int FADE_BOTTOM = 48;
    private static final int SLIDE_IN_MS = 280;
    private static final int SLIDE_OUT_MS = 200;
    // The track, as on Home's shelf.
    private static final int TRACK_WIDTH = 4;
    private static final int TRACK_INSET = 22;
    private static final int TRACK_PAD = 44;
    private static final int GRIP_MIN = 48;
    private static final int REST_MS = 1000;
    private static final int OUT_MS = 300;

    private final RecyclerView mList;
    /** The veil the pane fades with: the one on the background view now (Leanback puts a new one there on a restart). */
    private TvHomeVeil mVeil;
    private final TvHomeGlass.Glass mGlass;
    private final Paint mErase = new Paint();
    private final Paint mMilk = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mTrack = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mGrip = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mRect = new RectF();
    private final int[] mListAt = new int[2];
    private final int[] mAt = new int[2];

    /** How far the pane is up: 0 down out of sight, 1 behind the rows. */
    private float mUp;
    private boolean mWant;
    @Nullable
    private ValueAnimator mSlide;
    // Measured before each frame, in the list's coordinates.
    private boolean mShows;
    /** Where the glass's top is drawn now, on its way up or down. */
    private float mTop;
    /** Where its top stands once up: rows are cut and fade there, also while the glass is still on its way. */
    private float mRestTop;
    private float mLeft;
    private float mRight;
    private float mFoot;
    private float mTopFade;
    private float mBottomFade;
    private int mLayer = -1;
    // The track: what share of the rows one sees and how far they have rolled.
    private float mWhole;
    private float mSeen;
    private float mRolled;
    private float mRolledBefore = Float.NaN;
    private float mTrackShown;
    @Nullable
    private ValueAnimator mTrackOut;
    private final Runnable mRest;

    private TvHomePane(RecyclerView list, TvHomeVeil veil) {
        mList = list;
        mVeil = veil;
        Context c = list.getContext();
        float radius = TvHomeGlass.px(c, RADIUS);
        mGlass = new TvHomeGlass.Glass(list, radius, tint(list), true, TvHomeGlass.SoftShadow.panel(c, radius));
        mErase.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
        mTrack.setColor(0x1FFFFFFF);
        mGrip.setColor(0x8CFFFFFF);
        mRest = () -> {
            mTrackOut = ValueAnimator.ofFloat(mTrackShown, 0f);
            mTrackOut.setDuration(TvHomeGlass.ms(c, OUT_MS));
            mTrackOut.setInterpolator(TvHomeGlass.EASE_OUT);
            mTrackOut.addUpdateListener(a -> {
                mTrackShown = (float) a.getAnimatedValue();
                mList.invalidate();
            });
            mTrackOut.start();
        };
    }

    /** Lays the pane under the player's rows, once. */
    static void attach(RecyclerView list, TvHomeVeil veil) {
        Object was = list.getTag(R.id.tvhome_player_pane);
        if (was instanceof TvHomePane) {
            // A new veil after the player started again (Leanback swaps the background on onStart, Laterna lays its
            // veil anew): the pane follows it. Bound to the old one, it took that one's last alpha, often almost
            // none, and the pane was nearly clear over the video (Leon 07.12.2026).
            ((TvHomePane) was).mVeil = veil;
            list.invalidate();
            return;
        }
        TvHomePane pane = new TvHomePane(list, veil);
        list.setTag(R.id.tvhome_player_pane, pane);
        list.addItemDecoration(pane);
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView view, int dx, int dy) {
                if (dy != 0 && pane.mWant) {
                    pane.wake();
                }
            }
        });
        TvHomeLook.preDraw(list, pane::measure);
    }

    /** The glass of the player's buttons: their tint taken from the video, at the strength of Home's glass. */
    private static int tint(View list) {
        int tint = TvHomeVideoTint.BASE;
        View buttons = list.getRootView().findViewById(R.id.tvhome_player_buttons);
        if (buttons instanceof ViewGroup && ((ViewGroup) buttons).getChildCount() > 0) {
            Object was = ((ViewGroup) buttons).getChildAt(0).getTag(R.id.tvhome_video_tint);
            if (was instanceof Integer) {
                tint = (Integer) was;
            }
        }
        return (tint & 0x00FFFFFF) | (Color.alpha(TvHomeGlass.GLASS_TINT) << 24);
    }

    /** Before each frame: where the pane stands, what it cuts, how the rows sink into its edges. */
    private void measure() {
        RecyclerView list = mList;
        if (!list.isAttachedToWindow() || list.getWidth() == 0) {
            return;
        }
        Context c = list.getContext();
        int selected = list instanceof BaseGridView ? ((BaseGridView) list).getSelectedPosition() : 0;
        boolean want = selected > 0;
        if (want != mWant) {
            mWant = want;
            slide(want);
        }
        View root = list.getRootView();
        list.getLocationInWindow(mListAt);
        float edge = TvHomeGlass.px(c, EDGE);
        mLeft = edge - mListAt[0];
        mRight = root.getWidth() - edge - mListAt[0];
        mFoot = root.getHeight() - mListAt[1];
        float highest = edge - mListAt[1];

        View first = null;
        int firstRow = Integer.MAX_VALUE;
        int lastRow = -1;
        float firstRowTop = 0;
        float lastRowBottom = 0;
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            int position = list.getChildAdapterPosition(child);
            if (position <= 0) {
                continue;
            }
            float top = child.getTop() + child.getTranslationY();
            float bottom = child.getBottom() + child.getTranslationY();
            if (position < firstRow) {
                firstRow = position;
                firstRowTop = top;
            }
            if (position > lastRow) {
                lastRow = position;
                lastRowBottom = bottom;
            }
            if (position == 1) {
                first = child;
            }
        }
        if (lastRow < 0) {
            mShows = false;
            return;
        }
        float above = TvHomeGlass.px(c, ABOVE);
        float rest = first != null ? Math.max(highest, firstRowTop - above) : highest;
        float up = TvHomeGlass.EASE_OUT.getInterpolation(mUp);
        mRestTop = rest;
        mTop = mFoot + (rest - mFoot) * up;
        mShows = mUp > 0f && mTop < mFoot;

        // A row that scrolled past the top fades in from the glass's edge; the first row in its place keeps its heading.
        float fadeTop = TvHomeGlass.px(c, FADE_TOP);
        mTopFade = first != null ? clamp((rest + above - firstRowTop) / fadeTop) : 1f;
        int count = list.getAdapter() != null ? list.getAdapter().getItemCount() : 0;
        float fadeBottom = TvHomeGlass.px(c, FADE_BOTTOM);
        mBottomFade = lastRow < count - 1 ? 1f : clamp((lastRowBottom - mFoot + fadeBottom) / fadeBottom);

        // The track: the rows' whole length, from the ones laid out, against what the pane shows of them.
        float each = (lastRowBottom - firstRowTop) / (lastRow - firstRow + 1);
        mWhole = each * Math.max(0, count - 1);
        mSeen = mFoot - rest;
        mRolled = (firstRow - 1) * each + (rest - firstRowTop);
        if (!Float.isNaN(mRolledBefore) && Math.abs(mRolled - mRolledBefore) > 0.5f && mWant && mUp >= 1f) {
            wake(); // Leanback rolls the rows in its layout too, without a scroll event
        }
        mRolledBefore = mRolled;

        cutRows(list, c);
    }

    /** Rows are cut at the glass's top and sink into its sides; the controls above are left alone. */
    private void cutRows(RecyclerView list, Context c) {
        int keep = TvHomeGlass.pxi(c, 10); // the focus ring of the first card stays whole
        int fade = TvHomeGlass.pxi(c, 56);
        int edge = TvHomeGlass.pxi(c, 2);
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            if (list.getChildAdapterPosition(child) <= 0) {
                continue;
            }
            float childTop = child.getTop() + child.getTranslationY();
            int cut = Math.round(mRestTop + edge - childTop);
            Rect want = !mShows || cut <= 0 ? null : new Rect(-child.getWidth(), cut, child.getWidth() * 2, child.getHeight() * 2);
            Rect has = child.getClipBounds();
            if (want == null ? has != null : !want.equals(has)) {
                child.setClipBounds(want);
            }
            View content = child.findViewById(R.id.row_content);
            if (content instanceof HorizontalGridView && content.getWidth() > 0) {
                HorizontalGridView row = (HorizontalGridView) content;
                // Heading and first card at the content inset, 96 from the screen's edge as on Home (Leanback's margin
                // inside a row is wider): the row moves sideways, its own alignment stays as it is.
                row.getLocationInWindow(mAt);
                float start = mAt[0] - child.getTranslationX() + row.getPaddingLeft();
                float shift = Math.round(TvHomeGlass.px(c, INSET) - start);
                if (Math.abs(child.getTranslationX() - shift) > 0.5f) {
                    child.setTranslationX(shift);
                }
                spread(row, c);
                TvHomeLook.GlassFade sides = (TvHomeLook.GlassFade) row.getTag(R.id.tvhome_glass_fade);
                if (sides == null) {
                    // Leanback's own fading edge draws the row into a bitmap in software, a hard square strip.
                    row.setFadingLeftEdge(false);
                    row.setFadingRightEdge(false);
                    sides = new TvHomeLook.GlassFade();
                    row.setTag(R.id.tvhome_glass_fade, sides);
                    row.addItemDecoration(sides);
                    row.setLayerType(View.LAYER_TYPE_HARDWARE, null);
                }
                row.getLocationInWindow(mAt);
                int left = Math.round(mLeft + mListAt[0]) + edge;
                int right = Math.round(mRight + mListAt[0]) - edge;
                int lowEdge = Math.max(0, left - mAt[0]);
                int lowEnd = Math.max(lowEdge, row.getPaddingLeft() - keep);
                int highEdge = Math.min(row.getWidth(), right - mAt[0]);
                int highStart = Math.max(0, Math.min(highEdge - fade, row.getWidth() - row.getPaddingRight() + keep));
                if (sides.set(lowEdge, lowEnd, highStart, highEdge)) {
                    row.invalidate();
                }
            }
        }
    }

    /**
     * The cards of a short row spread over the pane's whole width: SmartTube cuts the suggestions into rows of as many
     * cards as fit at Leanback's spacing, and those ended well before the glass's right edge. In a row whose cards all
     * fit, the gap grows until the last card ends at the right text edge; a longer row runs on past the edge and sinks
     * into the glass, there is no empty room to fill.
     * <p>
     * The cards are moved as a layer (translation), not laid out anew: Leanback lays out a row that is already shown
     * again with its cards where they stood, and ignored both a new spacing and a decoration until a key moved the row.
     * A row that fits never scrolls, so the move is the same at every moment.
     */
    private void spread(HorizontalGridView row, Context c) {
        View card = row.getChildCount() > 0 ? row.getChildAt(0) : null;
        int width = card != null ? card.getWidth() : 0;
        RecyclerView.Adapter<?> adapter = row.getAdapter();
        if (width <= 0 || adapter == null) {
            return;
        }
        float base = TvHomeGlass.px(c, GAP);
        float inner = mRight - mLeft - 2 * TvHomeGlass.px(c, INSET - EDGE);
        int fit = Math.max(1, (int) ((inner + base) / (width + base)));
        int count = adapter.getItemCount();
        float extra = 0f;
        if (count > 1 && count <= fit) {
            float gap = (inner - fit * width) / (fit - 1); // the gap of a full row, so short rows keep the same columns
            extra = Math.max(0f, gap - row.getHorizontalSpacing());
        }
        float sign = row.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? -1f : 1f;
        for (int i = 0; i < row.getChildCount(); i++) {
            View child = row.getChildAt(i);
            int position = row.getChildAdapterPosition(child);
            float move = position > 0 ? Math.round(sign * extra * position) : 0f;
            if (child.getTranslationX() != move) {
                child.setTranslationX(move);
            }
        }
    }

    private void slide(boolean up) {
        if (mSlide != null) {
            mSlide.cancel();
            mSlide = null;
        }
        float to = up ? 1f : 0f;
        long ms = TvHomeGlass.ms(mList.getContext(), up ? SLIDE_IN_MS : SLIDE_OUT_MS);
        if (up) {
            mGlass.setTint(tint(mList)); // the video's color may have changed since
        }
        if (ms <= 0) {
            mUp = to;
            mList.invalidate();
            return;
        }
        // Linear here: the ease out is laid on the way in measure, so a turn halfway starts at once from where it is.
        mSlide = ValueAnimator.ofFloat(mUp, to);
        mSlide.setDuration(Math.max(1, Math.round(ms * Math.abs(to - mUp))));
        mSlide.setInterpolator(null);
        mSlide.addUpdateListener(a -> {
            mUp = (float) a.getAnimatedValue();
            mList.invalidate();
        });
        mSlide.start();
    }

    private void wake() {
        if (mTrackOut != null) {
            mTrackOut.cancel();
            mTrackOut = null;
        }
        mTrackShown = 1f;
        mList.removeCallbacks(mRest);
        mList.postDelayed(mRest, REST_MS);
    }

    /** The overlay's strength, as the veil's: Leanback fades both together. */
    private int strength() {
        return mVeil.getAlpha();
    }

    @Override
    public void onDraw(@NonNull Canvas canvas, @NonNull RecyclerView list, @NonNull RecyclerView.State state) {
        mLayer = -1;
        int alpha = strength();
        if (!mShows || alpha == 0) {
            return;
        }
        Context c = list.getContext();
        mGlass.setBounds(Math.round(mLeft), Math.round(mTop), Math.round(mRight),
                Math.round(mFoot + TvHomeGlass.px(c, RADIUS)));
        mGlass.setAlpha(alpha);
        android.graphics.Bitmap frost = TvHomeVideoTint.frost();
        mGlass.setBehind(frost);
        mGlass.draw(canvas);
        if (frost == null) {
            // Until the thumbnail has come: milk over the tint, and a look again soon.
            float milk = Color.alpha(TvHomeGlass.GLASS_TINT) / (float) 0xA8;
            mMilk.setColor(Color.WHITE);
            mMilk.setAlpha(Math.round(255 * MILK * (0.55f + 0.45f * Math.min(1f, milk)) * alpha / 255f));
            mRect.set(mGlass.getBounds());
            float radius = TvHomeGlass.px(c, RADIUS);
            canvas.drawRoundRect(mRect, radius, radius, mMilk);
            list.postInvalidateDelayed(400);
        }
        if (mTopFade > 0f || mBottomFade > 0f) {
            // The rows are drawn into a layer of their own, so the fades can erase over them and not the glass. The
            // layer spans the whole list: a layer clips, and one of the pane's size hid the controls above it.
            mLayer = canvas.saveLayer(-list.getWidth(), 0, 2 * list.getWidth(), list.getHeight(), null);
        }
    }

    @Override
    public void onDrawOver(@NonNull Canvas canvas, @NonNull RecyclerView list, @NonNull RecyclerView.State state) {
        if (mLayer >= 0) {
            Context c = list.getContext();
            float fadeTop = TvHomeGlass.px(c, FADE_TOP);
            float fadeBottom = TvHomeGlass.px(c, FADE_BOTTOM);
            erase(canvas, list, mRestTop, mRestTop + fadeTop, mTopFade, true);
            erase(canvas, list, mFoot - fadeBottom, mFoot, mBottomFade, false);
            canvas.restoreToCount(mLayer);
            mLayer = -1;
        }
        int alpha = strength();
        if (!mShows || alpha == 0 || mTrackShown <= 0f || mUp < 1f || mWhole <= mSeen + 1) {
            return;
        }
        Context c = list.getContext();
        float width = TvHomeGlass.px(c, TRACK_WIDTH);
        float x = mRight - TvHomeGlass.px(c, TRACK_INSET) - width;
        float from = mRestTop + TvHomeGlass.px(c, TRACK_PAD);
        float to = mFoot - TvHomeGlass.px(c, FADE_BOTTOM);
        float length = to - from;
        if (length <= 0) {
            return;
        }
        float grip = Math.max(TvHomeGlass.px(c, GRIP_MIN), length * mSeen / mWhole);
        float at = from + (length - grip) * clamp(mRolled / (mWhole - mSeen));
        float shown = mTrackShown * alpha / 255f;
        int trackAlpha = mTrack.getAlpha();
        int gripAlpha = mGrip.getAlpha();
        mTrack.setAlpha(Math.round(trackAlpha * shown));
        mGrip.setAlpha(Math.round(gripAlpha * shown));
        mRect.set(x, from, x + width, to);
        canvas.drawRoundRect(mRect, width / 2, width / 2, mTrack);
        mRect.set(x, at, x + width, at + grip);
        canvas.drawRoundRect(mRect, width / 2, width / 2, mGrip);
        mTrack.setAlpha(trackAlpha);
        mGrip.setAlpha(gripAlpha);
    }

    /** Erases the rows from fully at one end of the strip to not at all at the other, by [strength]. */
    private void erase(Canvas canvas, RecyclerView list, float from, float to, float strength, boolean goneAtFrom) {
        if (strength <= 0f || to <= from) {
            return;
        }
        int gone = Math.round(255 * strength) << 24;
        mErase.setShader(new LinearGradient(0, from, 0, to, goneAtFrom ? gone : 0, goneAtFrom ? 0 : gone, Shader.TileMode.CLAMP));
        canvas.drawRect(-list.getWidth(), from, 2 * list.getWidth(), to, mErase);
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
