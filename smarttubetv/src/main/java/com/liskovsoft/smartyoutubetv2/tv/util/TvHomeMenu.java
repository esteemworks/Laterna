package com.liskovsoft.smartyoutubetv2.tv.util;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.animation.PathInterpolator;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.leanback.app.BrowseSupportFragment;
import androidx.leanback.app.HeadersSupportFragment;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ItemBridgeAdapter;
import androidx.leanback.widget.ObjectAdapter;
import androidx.leanback.widget.OnChildViewHolderSelectedListener;
import androidx.leanback.widget.PageRow;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.SectionHeaderItem;

/**
 * The section list as the launcher's bar (HomeActivity, buildBar and syncBar): closed it is the slim rail of icons at
 * the left edge, with the focus it grows to the right over the page and the names fade in. The page does not move.
 * Home stands apart at the top, Settings at the bottom; between them the sections one can switch on and off.
 */
public final class TvHomeMenu {
    /** The glass in design px: 40 from the edges, 100 wide while closed, 400 while open. */
    private static final int EDGE = 40;
    private static final int CLOSED = 100;
    private static final int OPEN = 400;
    /** Room right of the glass for its shadow. */
    private static final int SHADOW = 28;
    private static final int TILE = 58;
    /** The gap that sets Home and Settings apart, a fine line in its middle. */
    private static final int GAP = 30;
    private static final int PAD = 18;
    private static final PathInterpolator CURVE = new PathInterpolator(0.4f, 0f, 0.2f, 1f);

    private TvHomeMenu() {
    }

    /** Leanback moves the list out of sight and the page to the right; here the list stays as the rail, the page stays put. */
    public static void noShift(BrowseSupportFragment browse) {
        Context context = browse.getContext();
        if (context == null || !TvHomeLook.isOn(context)) {
            return;
        }
        Helpers.setField(browse, "mContainerListMarginStart", 0);
        browse.setHeadersOverlay(true);
    }

    /** The list's glass, its entries in the rail's places, the parting lines, the current section's tile. */
    public static void panel(HeadersSupportFragment headers) {
        View root = headers.getView();
        VerticalGridView list = headers.getVerticalGridView();
        if (root == null || list == null) {
            return;
        }
        Context c = root.getContext();
        headers.setChildrenAlwaysVisible(true);
        View edge = root.findViewById(R.id.fade_out_edge);
        if (edge != null) {
            edge.setVisibility(View.GONE);
        }
        int left = px(c, EDGE);
        int top = px(c, EDGE);
        int right = px(c, SHADOW);
        float radius = TvHomeGlass.px(c, 32);
        root.setBackground(TvHomeGlass.glass(root, radius, TvHomeGlass.GLASS_TINT, false,
                TvHomeGlass.SoftShadow.panel(c, radius), left, top, right, top));
        root.setPaddingRelative(left, top, right, top);
        if (root instanceof ViewGroup) {
            ((ViewGroup) root).setClipChildren(false);
        }
        ViewGroup.LayoutParams params = list.getLayoutParams();
        params.width = ViewGroup.LayoutParams.MATCH_PARENT;
        params.height = ViewGroup.LayoutParams.MATCH_PARENT;
        list.setLayoutParams(params);
        int side = px(c, (CLOSED - TILE) / 2);
        list.setPadding(side, px(c, PAD), side, px(c, PAD));
        list.setClipToPadding(false);
        list.setClipChildren(false);
        list.setWindowAlignment(VerticalGridView.WINDOW_ALIGN_BOTH_EDGE);
        list.addItemDecoration(new Groups(c));
        list.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> fit(list));
        list.addOnChildViewHolderSelectedListener(new OnChildViewHolderSelectedListener() {
            @Override
            public void onChildViewHolderSelected(RecyclerView parent, RecyclerView.ViewHolder child, int position, int subposition) {
                markCurrent(list);
            }
        });
        list.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
            @Override
            public void onChildViewAttachedToWindow(@NonNull View child) {
                labels(child, labelAlpha(root));
                list.post(() -> markCurrent(list));
            }

            @Override
            public void onChildViewDetachedFromWindow(@NonNull View child) {
            }
        });
        apply(root, 0f, false);
    }

    /** An entry: the tile's glow may lie outside it, the frame Leanback puts around it spans the list. */
    public static void headerItem(View view) {
        if (view instanceof ViewGroup) {
            ((ViewGroup) view).setClipChildren(false);
        }
        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                ViewParent frame = v.getParent();
                if (frame instanceof ViewGroup) {
                    ((ViewGroup) frame).setClipChildren(false);
                }
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
            }
        });
    }

    /** At the start of Leanback's switch: its own slide is not needed, the glass grows or shrinks instead. */
    public static void transition(BrowseSupportFragment browse, boolean open, @Nullable View titleView) {
        Object running = Helpers.getField(browse, "mHeadersTransition");
        if (running instanceof android.transition.Transition) {
            android.transition.Transition transition = (android.transition.Transition) running;
            transition.setDuration(1);
            transition.setStartDelay(0);
            if (transition instanceof android.transition.TransitionSet) {
                android.transition.TransitionSet set = (android.transition.TransitionSet) transition;
                for (int i = 0; i < set.getTransitionCount(); i++) {
                    set.getTransitionAt(i).setStartDelay(0);
                    set.getTransitionAt(i).setDuration(1);
                }
            }
        }
        HeadersSupportFragment headers = browse.getHeadersSupportFragment();
        if (headers != null && headers.getView() != null) {
            animate(headers.getView(), open);
        }
        TvHomeLook.sectionTitleAside(titleView, open);
    }

    /** After a switch, or when the screen comes back: the glass as the list is, without a motion. */
    public static void settle(@Nullable HeadersSupportFragment headers, boolean open) {
        View root = headers != null ? headers.getView() : null;
        if (root == null || root.getTag(R.id.tvhome_menu_anim) != null) {
            return;
        }
        Object at = root.getTag(R.id.tvhome_menu_open);
        if (!(at instanceof Float) || (Float) at != (open ? 1f : 0f)) {
            apply(root, open ? 1f : 0f, open);
        }
    }

    /** How far the list is open, 0 closed to 1 open. */
    private static float openness(View root) {
        Object at = root.getTag(R.id.tvhome_menu_open);
        return at instanceof Float ? (Float) at : 0f;
    }

    private static void animate(View root, boolean open) {
        Object running = root.getTag(R.id.tvhome_menu_anim);
        if (running instanceof ValueAnimator) {
            ((ValueAnimator) running).cancel();
        }
        float from = openness(root);
        float to = open ? 1f : 0f;
        Context c = root.getContext();
        if (!TvHomeGlass.motion(c) || from == to) {
            apply(root, to, open);
            return;
        }
        ValueAnimator anim = ValueAnimator.ofFloat(from, to);
        // The launcher's bar: 280 ms on its curve.
        anim.setDuration(Math.round(TvHomeGlass.ms(c, 280) * Math.abs(to - from)));
        anim.setInterpolator(CURVE);
        anim.addUpdateListener(a -> apply(root, (Float) a.getAnimatedValue(), open));
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (root.getTag(R.id.tvhome_menu_anim) == animation) {
                    root.setTag(R.id.tvhome_menu_anim, null);
                }
            }
        });
        root.setTag(R.id.tvhome_menu_anim, anim);
        anim.start();
    }

    /** The glass [f] of the way open: its width, and the names, which come late while it opens and go at once while it closes. */
    private static void apply(View root, float f, boolean opening) {
        Context c = root.getContext();
        root.setTag(R.id.tvhome_menu_open, f);
        root.setTag(R.id.tvhome_menu_on, opening);
        int width = px(c, EDGE) + Math.round(TvHomeGlass.px(c, CLOSED + (OPEN - CLOSED) * f)) + px(c, SHADOW);
        ViewGroup.LayoutParams params = root.getLayoutParams();
        if (params != null && params.width != width) {
            params.width = width;
            root.setLayoutParams(params);
        }
        float alpha = labelAlpha(root);
        VerticalGridView list = root.findViewById(R.id.browse_headers);
        if (list != null) {
            for (int i = 0; i < list.getChildCount(); i++) {
                labels(list.getChildAt(i), alpha);
            }
        }
    }

    private static float labelAlpha(View root) {
        float f = openness(root);
        boolean opening = Boolean.TRUE.equals(root.getTag(R.id.tvhome_menu_on));
        float a = opening ? (f - 0.6f) / 0.4f : (f - 0.7f) / 0.3f;
        return Math.max(0f, Math.min(1f, a));
    }

    private static void labels(View child, float alpha) {
        View label = child.findViewById(R.id.header_label);
        if (label != null) {
            label.setAlpha(alpha);
            label.setVisibility(alpha > 0f ? View.VISIBLE : View.INVISIBLE);
        }
    }

    /** The current section carries the accent tile, open or closed; it alone stays at full strength. */
    static void markCurrent(VerticalGridView list) {
        int current = list.getSelectedPosition();
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            ImageView icon = child.findViewById(R.id.header_icon);
            if (icon == null) {
                continue;
            }
            boolean on = list.getChildAdapterPosition(child) == current;
            if (!Boolean.valueOf(on).equals(icon.getTag(R.id.tvhome_menu_on))) {
                icon.setTag(R.id.tvhome_menu_on, on);
                icon.setBackground(on ? TvHomeRail.railOn(icon.getContext()) : null);
            }
            View entry = child.findViewById(R.id.header_label) != null ? (View) icon.getParent() : child;
            if (on) {
                entry.setAlpha(1f);
            }
        }
    }

    /** Whether the entry is current, for the strength of its row (IconHeaderItemPresenter dims the others). */
    static boolean isCurrent(View entry) {
        ImageView icon = entry.findViewById(R.id.header_icon);
        return icon != null && Boolean.TRUE.equals(icon.getTag(R.id.tvhome_menu_on));
    }

    /** The gaps between the entries: as in the design while they fit, closer when many sections are on. */
    private static void fit(VerticalGridView list) {
        RecyclerView.Adapter<?> adapter = list.getAdapter();
        int n = adapter != null ? adapter.getItemCount() : 0;
        if (n < 2 || list.getHeight() == 0) {
            return;
        }
        Context c = list.getContext();
        int avail = list.getHeight() - list.getPaddingTop() - list.getPaddingBottom();
        int gaps = (homeFirst(list) ? 1 : 0) + (settingsLast(list, n) ? 1 : 0);
        int spacing = (avail - n * px(c, TILE) - gaps * px(c, GAP)) / (n - 1);
        spacing = Math.max(px(c, 4), Math.min(px(c, 16), spacing));
        if (list.getVerticalSpacing() != spacing) {
            list.setVerticalSpacing(spacing);
        }
        int rest = Math.max(0, avail - n * px(c, TILE) - (n - 1) * spacing - gaps * px(c, GAP));
        Object had = list.getTag(R.id.tvhome_menu_open);
        if (!(had instanceof Integer) || (Integer) had != rest) {
            list.setTag(R.id.tvhome_menu_open, rest);
            list.post(list::invalidateItemDecorations);
        }
    }

    private static int icon(RecyclerView list, int position) {
        RecyclerView.Adapter<?> adapter = list.getAdapter();
        if (!(adapter instanceof ItemBridgeAdapter) || position < 0) {
            return 0;
        }
        ObjectAdapter items = (ObjectAdapter) Helpers.getField(adapter, "mAdapter");
        if (items == null || position >= items.size() || !(items.get(position) instanceof PageRow)) {
            return 0;
        }
        HeaderItem header = ((PageRow) items.get(position)).getHeaderItem();
        return header instanceof SectionHeaderItem ? ((SectionHeaderItem) header).getResId() : 0;
    }

    private static boolean homeFirst(RecyclerView list) {
        return icon(list, 0) == R.drawable.icon_home;
    }

    private static boolean settingsLast(RecyclerView list, int n) {
        return n > 2 && icon(list, n - 1) == R.drawable.icon_settings;
    }

    /** Home apart at the top, Settings at the bottom, each behind a fine line; the room left over lies above Settings. */
    private static final class Groups extends RecyclerView.ItemDecoration {
        private final Paint mLine = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int mGap;
        private final float mInset;
        private final float mThick;

        Groups(Context c) {
            mLine.setColor(0x26FFFFFF);
            mGap = px(c, GAP);
            mInset = TvHomeGlass.px(c, 8);
            mThick = TvHomeGlass.px(c, 2);
        }

        @Override
        public void getItemOffsets(@NonNull Rect out, @NonNull View view, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
            int position = parent.getChildAdapterPosition(view);
            int n = state.getItemCount();
            if (position == 1 && homeFirst(parent)) {
                out.top = mGap;
            } else if (position == n - 1 && settingsLast(parent, n)) {
                Object rest = parent.getTag(R.id.tvhome_menu_open);
                out.top = mGap + (rest instanceof Integer ? (Integer) rest : 0);
            }
        }

        @Override
        public void onDraw(@NonNull Canvas canvas, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
            int n = state.getItemCount();
            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                int position = parent.getChildAdapterPosition(child);
                boolean apart = (position == 1 && homeFirst(parent)) || (position == n - 1 && settingsLast(parent, n));
                if (!apart) {
                    continue;
                }
                float y = child.getTop() + child.getTranslationY() - mGap / 2f;
                float l = parent.getPaddingLeft() + mInset;
                float r = parent.getWidth() - parent.getPaddingRight() - mInset;
                canvas.drawRoundRect(l, y - mThick / 2, r, y + mThick / 2, mThick / 2, mThick / 2, mLine);
            }
        }
    }

    private static int px(Context c, int designPx) {
        return TvHomeGlass.pxi(c, designPx);
    }
}
