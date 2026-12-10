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
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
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
 * The section list as a drawer (Leon, 09.12.2026: "von links aus dem Bildschirmrand kommt und sich ausfährt"): closed
 * it is the slim rail of icons lying against the screen's left edge, the current section a tile in the accent, as high
 * as its entries need and centred. With the focus it slides out of the edge on the launcher's curve, the symbols riding
 * at its end, the names fading in left of them; the tile gives way to a short bar in the accent right of the current
 * section, and the page stays where it is and dims. Home stands apart at the top, Settings at the bottom; between them
 * the sections one can switch on and off.
 */
public final class TvHomeMenu {
    /**
     * The glass in design px: against the left edge, 100 wide while closed, 400 while open (Sections); at least 40
     * from the top and the bottom, and no higher than its entries need.
     */
    private static final int EDGE = 40;
    /** How far the glass reaches past the screen's left edge, so its left corners lie outside and the edge is straight. */
    private static final int BEYOND = 48;
    private static final int CLOSED = 100;
    static final int OPEN = 400;
    /** While open the entries move in a little from the glass's edge, room for the bar of the current section. */
    private static final int INDENT = 12;
    /** How much the page dims behind the open list: to 55 %, as in the design. */
    private static final float DIM = 0.45f;
    /** Room right of the glass for its shadow. */
    private static final int SHADOW = 56;
    /** How much the whole screen behind the open drawer is tinted: a breath, not a veil (Leon, 10.12.2026). */
    private static final float TINT = 0.14f;
    private static final float TINT_LIGHT = 0.08f;
    /** A row of the launcher's menus: 72, the focus plate fills it. */
    private static final int TILE = 72;
    /** The gap that sets Home and Settings apart, a fine line in its middle. */
    private static final int GAP = 16;
    private static final int PAD = 14;
    /** Between the account and Home: more than between two sections. */
    private static final int ACCOUNT_GAP = 32;
    /** The strength of the entries that are neither current nor focused (IconHeaderItemPresenter). */
    public static final float SOFT = 0.72f;
    private static final PathInterpolator CURVE = new PathInterpolator(0.4f, 0f, 0.2f, 1f);

    private TvHomeMenu() {
    }

    private static java.lang.ref.WeakReference<View> sAccount = new java.lang.ref.WeakReference<>(null);
    private static java.lang.ref.WeakReference<View> sRoot = new java.lang.ref.WeakReference<>(null);

    /** The account's orb from the title; it moves to the top of the list as soon as both are there. */
    public static void account(View orb) {
        sAccount = new java.lang.ref.WeakReference<>(orb);
        View root = sRoot.get();
        View row = root != null ? root.findViewById(R.id.tvhome_account_row) : null;
        if (row != null && isInside(orb, row) && row.getTag(R.id.tvhome_menu_row) instanceof TvHomeGlass.FocusPlate) {
            // Styled again (the title renews its orbs, after the search for one): the round plate stays off here.
            hookOrb(orb, row, (TvHomeGlass.FocusPlate) row.getTag(R.id.tvhome_menu_row), root);
            return;
        }
        if (row instanceof ViewGroup && ((ViewGroup) row).getChildAt(0) instanceof FrameLayout
                && row.getTag(R.id.tvhome_menu_row) instanceof TvHomeGlass.FocusPlate
                && activityOf(orb.getContext()) == activityOf(root.getContext())) {
            // The window built anew (the look changed): the row may hold the orb of the window before, styled in
            // the old look. The new title's orb takes its place.
            FrameLayout slot = (FrameLayout) ((ViewGroup) row).getChildAt(0);
            if (orb.getParent() instanceof ViewGroup) {
                ((ViewGroup) orb.getParent()).removeView(orb);
            }
            slot.removeAllViews();
            slot.addView(orb, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
            hookOrb(orb, row, (TvHomeGlass.FocusPlate) row.getTag(R.id.tvhome_menu_row), root);
            return;
        }
        adopt();
    }

    private static void adopt() {
        View orb = sAccount.get();
        View root = sRoot.get();
        if (orb == null || !(root instanceof ViewGroup) || root.findViewById(R.id.tvhome_account_row) != null) {
            return;
        }
        if (activityOf(orb.getContext()) != activityOf(root.getContext())) {
            // The orb of a window before (the look changed and the window was built anew): the new title brings its own.
            return;
        }
        Context c = root.getContext();
        if (orb.getParent() instanceof ViewGroup) {
            ((ViewGroup) orb.getParent()).removeView(orb);
        }
        // A row as high as an entry: the orb in the rail's place, the name beside it, shown while the list is open.
        LinearLayout row = new LinearLayout(c);
        row.setId(R.id.tvhome_account_row);
        row.setOrientation(LinearLayout.HORIZONTAL);
        // As the entries: the picture at the drawer's end, the name left of it.
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        FrameLayout slot = new FrameLayout(c);
        slot.setClipChildren(false);
        slot.addView(orb, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        row.addView(slot, new LinearLayout.LayoutParams(px(c, CLOSED), px(c, TILE)));
        TextView label = new TextView(c);
        label.setId(R.id.tvhome_account_label);
        label.setTypeface(TvHomeGlass.text(c, 600, 28));
        label.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 28));
        label.setTextColor(TvHomeGlass.of(c).text);
        label.setSingleLine(true);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        label.setText(accountName(c));
        label.setAlpha(labelAlpha(root));
        label.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        label.setTextAlignment(View.TEXT_ALIGNMENT_GRAVITY);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        labelParams.setMarginStart(px(c, 6 - (CLOSED - TILE) / 2));
        // 24 from the plate's start to the name, as the entries' names.
        labelParams.setMarginEnd(px(c, (CLOSED - TILE) / 2 + 20));
        label.setPadding(px(c, 26), 0, 0, 0);
        row.addView(label, labelParams);
        // Focused, the row lights up as every entry of the list does, the plate as wide as theirs.
        TvHomeGlass.FocusPlate plate = new TvHomeGlass.FocusPlate(c, TvHomeGlass.px(c, 16));
        plate.setAlpha(orb.hasFocus() ? 255 : 0);
        row.setBackground(new Shifted(plate));
        row.setTag(R.id.tvhome_menu_row, plate);
        hookOrb(orb, row, plate, root);
        // The row's plate follows the focus itself, whoever sets the orb's listener later on.
        // Asked of the row itself, not of the change: when SmartTube renews the orb or a dialog closes, the focus
        // leaves without a change that names the row, and the plate stayed lit beside a focus elsewhere.
        row.setTag(R.id.tvhome_account_lit, orb.hasFocus());
        root.getViewTreeObserver().addOnGlobalFocusChangeListener((was, now) -> lit(row, plate, root));
        root.getViewTreeObserver().addOnWindowFocusChangeListener(window -> row.post(() -> lit(row, plate, root)));
        android.widget.RelativeLayout.LayoutParams params = new android.widget.RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, px(c, TILE));
        params.addRule(android.widget.RelativeLayout.ALIGN_PARENT_TOP);
        params.topMargin = px(c, PAD);
        ((ViewGroup) root).addView(row, params);
    }

    /** The row's plate as the focus is now; the shown section's bar keeps the focus company only in the list. */
    private static void lit(View row, TvHomeGlass.FocusPlate plate, View root) {
        boolean has = row.hasFocus();
        if (!Boolean.valueOf(has).equals(row.getTag(R.id.tvhome_account_lit))) {
            row.setTag(R.id.tvhome_account_lit, has);
            TvHomeLook.fade(row, plate, has);
            VerticalGridView list = root.findViewById(R.id.browse_headers);
            if (list != null) {
                list.post(() -> markCurrent(list));
            }
        }
    }

    /** SmartTube's own listener only on the orb: the row's plate is the focus, the orb's round plate stays off. */
    private static void hookOrb(View orb, View row, TvHomeGlass.FocusPlate plate, View root) {
        Object own = orb.getTag(R.id.tvhome_orb_focus);
        View.OnFocusChangeListener before = own instanceof View.OnFocusChangeListener ? (View.OnFocusChangeListener) own : null;
        orb.setOnFocusChangeListener(before);
        plate.setAlpha(orb.hasFocus() ? 255 : 0);
        row.setTag(R.id.tvhome_account_lit, orb.hasFocus());
        row.invalidate();
    }

    /**
     * The name beside the orb as it is now: the row is made once, often before the accounts are loaded, and someone
     * may sign in or switch later. Asked again each time the list opens.
     */
    private static void accountLabel(View root) {
        View label = root.findViewById(R.id.tvhome_account_label);
        if (label instanceof TextView) {
            String name = accountName(root.getContext());
            if (!name.contentEquals(((TextView) label).getText())) {
                ((TextView) label).setText(name);
            }
        }
    }

    static String accountName(Context c) {
        com.liskovsoft.mediaserviceinterfaces.oauth.Account current =
                com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager.instance().getSelectedAccount();
        if (current != null && current.getName() != null) {
            return current.getName();
        }
        // Nobody signed in: what the orb does then, not SmartTube's "None".
        return c.getString(R.string.dialog_add_account);
    }

    /**
     * The account above the list: up from the first section, down back into the list. Anything else as Leanback
     * does it.
     */
    public static View focus(BrowseSupportFragment browse, View focused, int direction) {
        if (browse instanceof com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFragment) {
            View search = TvHomeSearch.focus((com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFragment) browse, focused, direction);
            if (search != null) {
                return search;
            }
        }
        View empty = emptyAction(browse, focused, direction);
        if (empty != null) {
            return empty;
        }
        HeadersSupportFragment headers = browse.getHeadersSupportFragment();
        View root = headers != null ? headers.getView() : null;
        // The orb in the account row, not the last one a title handed over: the search page's own title hands over its
        // orb too, and after a search Up from Home then went to the search instead of the account (07.12.2026).
        View row = root != null ? root.findViewById(R.id.tvhome_account_row) : null;
        View inRow = row != null ? row.findViewById(R.id.account_orb) : null;
        View orb = inRow != null ? inRow : sAccount.get();
        if (orb == null || root == null || orb.getParent() == null || !isInside(orb, root) || orb.getVisibility() != View.VISIBLE) {
            return null;
        }
        boolean onOrb = isInside(focused, orb);
        if (!onOrb && direction == View.FOCUS_UP && isInside(focused, headers.getVerticalGridView())) {
            return orb;
        }
        if (onOrb) {
            if (direction == View.FOCUS_DOWN) {
                return headers.getVerticalGridView();
            }
            if (direction == View.FOCUS_UP || direction == View.FOCUS_LEFT) {
                return focused;
            }
        }
        return null;
    }

    /**
     * Down from the bar at the top onto a page that shows only its message (signed out, nothing found): to the
     * message's button. Leanback looks for rows there and finds none, so the focus stayed in the bar.
     */
    @Nullable
    private static View emptyAction(BrowseSupportFragment browse, View focused, int direction) {
        View title = browse.getTitleView();
        View root = browse.getView();
        if (direction != View.FOCUS_DOWN || title == null || root == null || !isInside(focused, title)) {
            return null;
        }
        View message = root.findViewById(R.id.error_frame);
        View button = message != null && message.isShown() ? message.findViewById(R.id.button) : null;
        return button != null && button.isShown() && button.isFocusable() ? button : null;
    }

    private static Context activityOf(Context context) {
        while (context instanceof android.content.ContextWrapper && !(context instanceof android.app.Activity)) {
            context = ((android.content.ContextWrapper) context).getBaseContext();
        }
        return context;
    }

    private static boolean isInside(View view, View ancestor) {
        for (View v = view; v != null; v = v.getParent() instanceof View ? (View) v.getParent() : null) {
            if (v == ancestor) {
                return true;
            }
        }
        return false;
    }

    private static boolean sBackDown;

    /**
     * Back in steps, before SmartTube's own: in the open list first to Home (its page too), from the page first to
     * its first video, and only from there on as before (the list opens, then the question to leave). Whatever Back
     * did on its way down, it does on its way up too.
     */
    public static boolean back(android.app.Activity activity, android.view.KeyEvent event) {
        if (event.getKeyCode() != android.view.KeyEvent.KEYCODE_BACK || !TvHomeLook.isOn(activity)
                || !(activity instanceof androidx.fragment.app.FragmentActivity)) {
            return false;
        }
        if (event.getAction() == android.view.KeyEvent.ACTION_UP) {
            boolean had = sBackDown;
            sBackDown = false;
            return had;
        }
        if (event.getAction() != android.view.KeyEvent.ACTION_DOWN || event.getRepeatCount() > 0) {
            return sBackDown;
        }
        androidx.fragment.app.Fragment found = ((androidx.fragment.app.FragmentActivity) activity)
                .getSupportFragmentManager().findFragmentById(R.id.main_frame);
        if (!(found instanceof com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFragment)) {
            return false;
        }
        com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFragment browse = (com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFragment) found;
        sBackDown = TvHomeSearch.back(browse, activity.getCurrentFocus()) || backInList(browse)
                || backInPage(browse, activity.getCurrentFocus());
        return sBackDown;
    }

    /** The open list, the focus not on Home or another page shown: to Home, the list stays open. */
    private static boolean backInList(com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFragment browse) {
        HeadersSupportFragment headers = browse.getHeadersSupportFragment();
        View root = headers != null ? headers.getView() : null;
        VerticalGridView list = headers != null ? headers.getVerticalGridView() : null;
        if (!browse.isShowingHeaders() || root == null || list == null || !root.hasFocus() || !homeFirst(list)) {
            return false;
        }
        int shown = browse.getSelectedPosition();
        boolean onHome = list.hasFocus() && list.getSelectedPosition() == 0;
        if (onHome && shown == 0) {
            return false;
        }
        if (shown != 0) {
            choose(headers, 0, shown);
            browse.selectSection(0, false);
        } else {
            headers.setSelectedPosition(0, true);
        }
        // From the account too: back into the list, on Home.
        list.requestFocus();
        return true;
    }

    /** On the page, the focus not on its first video: to the first video, the list stays closed. */
    private static boolean backInPage(BrowseSupportFragment browse, @Nullable View focus) {
        androidx.fragment.app.Fragment main = browse.getMainFragment();
        View page = main != null ? main.getView() : null;
        if (browse.isShowingHeaders() || page == null || focus == null || !isInside(focus, page)) {
            return false;
        }
        // The list the focus is in (a row) and the list of all of them (the page).
        androidx.leanback.widget.BaseGridView inner = null;
        androidx.leanback.widget.BaseGridView outer = null;
        for (View v = focus; v != null && v != page.getParent(); v = v.getParent() instanceof View ? (View) v.getParent() : null) {
            if (v instanceof androidx.leanback.widget.BaseGridView) {
                if (inner == null) {
                    inner = (androidx.leanback.widget.BaseGridView) v;
                }
                outer = (androidx.leanback.widget.BaseGridView) v;
            }
        }
        if (outer == null || (outer.getSelectedPosition() <= 0 && inner.getSelectedPosition() <= 0)) {
            return false;
        }
        if (main instanceof androidx.leanback.app.RowsSupportFragment && inner != outer) {
            ((androidx.leanback.app.RowsSupportFragment) main).setSelectedPosition(0, true,
                    new androidx.leanback.widget.ListRowPresenter.SelectItemViewHolderTask(0));
            return true;
        }
        if (inner != outer) {
            inner.setSelectedPositionSmooth(0);
        }
        outer.setSelectedPositionSmooth(0);
        return true;
    }

    /**
     * SmartTube reloads an empty or failed section every 30 seconds and puts the focus on the page each time. While
     * someone is moving through the list they opened, that would close it under their hands: the page reloads, the
     * list stays.
     */
    public static boolean keepOpen(BrowseSupportFragment browse) {
        Context context = browse.getContext();
        HeadersSupportFragment headers = browse.getHeadersSupportFragment();
        View root = headers != null ? headers.getView() : null;
        return sOpenedByHand && context != null && TvHomeLook.isOn(context) && browse.isShowingHeaders() && root != null
                && root.hasFocus();
    }

    /** The list was opened by someone, not shown by Leanback at the start; only then it stays open on a reload. */
    private static boolean sOpenedByHand;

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
        int top = px(c, EDGE);
        int right = px(c, SHADOW);
        float radius = TvHomeGlass.px(c, 32);
        // The view keeps the open width; the glass's end moves in and out (apply). Its start lies past the screen's
        // edge, so only its right corners are round.
        // A clearer shadow than the other glass: the drawer is a layer in front of the page (Leon, 10.12.2026).
        root.setBackground(new Shifted(new TvHomeGlass.Glass(root, radius, TvHomeGlass.GLASS_TINT, false,
                TvHomeGlass.SoftShadow.drawer(c, radius)), top, top));
        root.setPaddingRelative(0, top, right, top);
        if (root instanceof ViewGroup) {
            ((ViewGroup) root).setClipChildren(false);
        }
        ViewGroup.LayoutParams params = list.getLayoutParams();
        params.width = ViewGroup.LayoutParams.MATCH_PARENT;
        params.height = ViewGroup.LayoutParams.MATCH_PARENT;
        list.setLayoutParams(params);
        int side = px(c, (CLOSED - TILE) / 2);
        // The account is a point of the top bar since 10.12.2026; the drawer holds the sections alone.
        list.setPadding(side, px(c, PAD), side, px(c, PAD));
        list.setClipToPadding(false);
        list.setClipChildren(false);
        list.setWindowAlignment(VerticalGridView.WINDOW_ALIGN_BOTH_EDGE);
        list.addItemDecoration(new Groups(c));
        // Where one is in the open menu, and entries half hidden at its ends fading into the glass (TvHomeTrack).
        TvHomeTrack.attach(list, new TvHomeTrack.Window() {
            @Override
            public int top(RecyclerView view) {
                return view.getPaddingTop();
            }

            @Override
            public int bottom(RecyclerView view) {
                return view.getHeight() - view.getPaddingBottom();
            }

            @Override
            public boolean track(RecyclerView view) {
                return view.getParent() instanceof View && openness((View) view.getParent()) > 0.5f;
            }
            // Its ends clear of the fades and the glass's round corners (32), as in the sheets.
        }, px(c, 16), px(c, 56), true);
        list.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            fit(list);
            // Rows that scroll up end below the account instead of sliding under it; sideways the marks and plates
            // keep drawing past the list's edges.
            clip(list);
        });
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView view, int dx, int dy) {
                clip(list);
            }
        });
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
                cut(child, list);
                list.post(() -> markCurrent(list));
            }

            @Override
            public void onChildViewDetachedFromWindow(@NonNull View child) {
            }
        });
        apply(root, 0f, false);
        sRoot = new java.lang.ref.WeakReference<>(root);
        adopt();
    }

    /**
     * Rows that roll up end below the account instead of sliding under it. At rest Home's tile keeps 8 above it for its
     * glow; rolled, the edge lies right at the list's top, so no sliver of a hidden entry shows.
     */
    private static void clip(VerticalGridView list) {
        int w = list.getWidth();
        View first = list.getChildCount() > 0 ? list.getLayoutManager().findViewByPosition(0) : null;
        boolean rest = first != null && first.getTop() >= list.getPaddingTop() - 1;
        int top = list.getPaddingTop() - (rest ? px(list.getContext(), 8) : 0);
        // At the left the screen's edge, where the glass starts: names that ride out with the drawer begin there.
        Object start = list.getTag(R.id.tvhome_menu_clip);
        int left = start instanceof Integer ? (Integer) start : -w;
        android.graphics.Rect had = list.getClipBounds();
        if (had == null || had.top != top || had.left != left || had.bottom != list.getHeight()) {
            list.setClipBounds(new android.graphics.Rect(left, top, 2 * w, list.getHeight()));
        }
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
        sOpenedByHand = open;
        Object running = Helpers.getField(browse, "mHeadersTransition");
        if (running instanceof android.transition.TransitionSet) {
            // Even a slide of 1 ms took the whole screen's measure twice and built an animator for every view, about
            // 150 ms on a Chromecast. Without parts, and aimed at a view that is never there, the scene changes at once
            // and the end is still reported.
            android.transition.TransitionSet set = (android.transition.TransitionSet) running;
            while (set.getTransitionCount() > 0) {
                set.removeTransition(set.getTransitionAt(0));
            }
            set.addTarget(R.id.tvhome_no_target);
        } else if (running instanceof android.transition.Transition) {
            android.transition.Transition transition = (android.transition.Transition) running;
            transition.setDuration(1);
            transition.setStartDelay(0);
        }
        HeadersSupportFragment headers = browse.getHeadersSupportFragment();
        if (headers != null && headers.getView() != null) {
            VerticalGridView list = headers.getVerticalGridView();
            if (!open && list != null) {
                // Left without OK: the list's focus goes back to the section that is shown.
                int active = active(list);
                if (active >= 0 && list.getSelectedPosition() != active) {
                    headers.setSelectedPosition(active, false);
                }
            }
            animate(headers.getView(), open);
        }
    }

    /**
     * OK on a section: it becomes the one shown. True if that is another than [shown], which the caller then opens;
     * the focus alone no longer switches the page (BrowseFragment).
     */
    public static boolean choose(@Nullable HeadersSupportFragment headers, int position, int shown) {
        VerticalGridView list = headers != null ? headers.getVerticalGridView() : null;
        if (list == null || !TvHomeLook.isOn(list.getContext())) {
            return false;
        }
        list.setTag(R.id.tvhome_active, position);
        markCurrent(list);
        return position != shown;
    }

    /** The section that is shown, after every switch, also one made by the app itself. */
    public static void shown(@Nullable HeadersSupportFragment headers, int position) {
        VerticalGridView list = headers != null ? headers.getVerticalGridView() : null;
        if (list == null || position < 0) {
            return;
        }
        list.setTag(R.id.tvhome_active, position);
        markCurrent(list);
    }

    /** No section is shown: the search takes the page (TvHomeSearch), the rail marks none. */
    static void none(@Nullable HeadersSupportFragment headers) {
        VerticalGridView list = headers != null ? headers.getVerticalGridView() : null;
        if (list == null) {
            return;
        }
        list.setTag(R.id.tvhome_active, -1);
        markCurrent(list);
    }

    /** The section shown on the page, which is not always the one the focus is on. */
    static int active(RecyclerView list) {
        Object at = list.getTag(R.id.tvhome_active);
        if (at instanceof Integer) {
            return (Integer) at;
        }
        return list instanceof VerticalGridView ? ((VerticalGridView) list).getSelectedPosition() : -1;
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
        if (open) {
            accountLabel(root);
        }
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
        View page = root.getRootView().findViewById(R.id.browse_container_dock);
        if (page != null) {
            // Faded as a whole, not drawn again each frame: one layer whose strength changes.
            veil(page, 0);
            page.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        }
        ValueAnimator anim = ValueAnimator.ofFloat(from, to);
        // The launcher's bar: 280 ms on its curve.
        anim.setDuration(Math.round(TvHomeGlass.ms(c, 280) * Math.abs(to - from)));
        anim.setInterpolator(CURVE);
        anim.addUpdateListener(a -> {
            TvHomeScene.hold(); // the scene stands still while the glass moves, every frame for the menu
            apply(root, (Float) a.getAnimatedValue(), open);
        });
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (root.getTag(R.id.tvhome_menu_anim) == animation) {
                    root.setTag(R.id.tvhome_menu_anim, null);
                    if (page != null) {
                        page.setLayerType(View.LAYER_TYPE_NONE, null);
                    }
                }
            }
        });
        root.setTag(R.id.tvhome_menu_anim, anim);
        anim.start();
    }

    /**
     * The glass [f] of the way open: its width, and the names, which come late while it opens and go at once while it
     * closes. Laid out once at the open width, so that no frame measures the list again: the glass's end, the plates'
     * ends and a clip move, the entries slide.
     */
    private static void apply(View root, float f, boolean opening) {
        Context c = root.getContext();
        root.setTag(R.id.tvhome_menu_open, f);
        root.setTag(R.id.tvhome_menu_on, opening);
        int full = Math.round(TvHomeGlass.px(c, OPEN));
        int shown = Math.round(TvHomeGlass.px(c, CLOSED + (OPEN - CLOSED) * f));
        int width = full + px(c, SHADOW);
        ViewGroup.LayoutParams params = root.getLayoutParams();
        if (params != null && params.width != width) {
            params.width = width;
            root.setLayoutParams(params);
        }
        if (root.getBackground() instanceof Shifted) {
            ((Shifted) root.getBackground()).set(-px(c, BEYOND), px(c, SHADOW) + full - shown);
        }
        float alpha = labelAlpha(root);
        int side = px(c, (CLOSED - TILE) / 2);
        int indentFull = Math.round(TvHomeGlass.px(c, INDENT));
        int indent = Math.round(TvHomeGlass.px(c, INDENT) * f);
        VerticalGridView list = root.findViewById(R.id.browse_headers);
        if (list != null) {
            // The same room left and right of the plates; while open both grow, room for the bar at the right. The
            // padding stays the open one: the entries ride out with the glass's end instead, the symbols at the end,
            // and their plates show as wide as there is room.
            int start = side + indentFull;
            if (list.getPaddingLeft() != start || list.getPaddingRight() != start) {
                list.setPadding(start, list.getPaddingTop(), start, list.getPaddingBottom());
            }
            int slide = shown - full + indentFull - indent;
            list.setTranslationX(slide);
            int seen = shown - 2 * (side + indent);
            list.setTag(R.id.tvhome_menu_seen, seen);
            list.setTag(R.id.tvhome_menu_clip, -slide);
            clip(list);
            for (int i = 0; i < list.getChildCount(); i++) {
                View child = list.getChildAt(i);
                labels(child, alpha);
                cut(child, list);
            }
            markCurrent(list);
            list.invalidate();
        }
        View accountLabel = root.findViewById(R.id.tvhome_account_label);
        if (accountLabel != null) {
            accountLabel.setAlpha(alpha);
            View row = (View) accountLabel.getParent();
            if (row.getBackground() instanceof Shifted) {
                // The plate where the entries' plates are: in from the glass's edge, and further in while open.
                ((Shifted) row.getBackground()).set(side + indent, side + indent + full - shown);
            }
            // Picture and name ride with the entries' symbols and names, the picture at the glass's end.
            if (row instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) row;
                for (int i = 0; i < group.getChildCount(); i++) {
                    group.getChildAt(i).setTranslationX(shown - full - indent);
                }
            }
            int h = Math.max(1, row.getHeight());
            row.setClipBounds(new Rect(0, -h, shown, 2 * h));
        }
        // The page stays where it is under the drawer and steps back as the bar and the clock at the top right do:
        // what lies on the glass fades, the glass itself stays milky glass and is not darkened (Leon, 10.12.2026: a
        // faded glass lost its frost). Behind it all, the whole screen takes a light tint.
        View top = root.getRootView();
        View dock = top.findViewById(R.id.browse_container_dock);
        float faded = 1f - DIM * f;
        if (dock != null) {
            dock.setTranslationX(0f);
            dock.setAlpha(1f);
            recede(dock, faded);
        }
        tint(root, f);
        View section = top.findViewById(R.id.tvhome_section_title);
        if (section != null) {
            section.setTranslationX(0f);
            section.setAlpha(1f - DIM * f);
        }
        View corner = top.findViewById(R.id.tvhome_top_right);
        if (corner instanceof ViewGroup) {
            // The bar and the clock chip keep their glass; their points and words fade.
            ViewGroup row = (ViewGroup) corner;
            for (int i = 0; i < row.getChildCount(); i++) {
                View part = row.getChildAt(i);
                if (part.getId() == R.id.tvhome_title_bar || part.getId() == R.id.tvhome_clock_chip) {
                    for (int j = 0; j < ((ViewGroup) part).getChildCount(); j++) {
                        ((ViewGroup) part).getChildAt(j).setAlpha(faded);
                    }
                } else {
                    part.setAlpha(faded);
                }
            }
        }
    }

    /** The veil a shelf of glass starts with: none, what lies on it fades under the open drawer (recede). */
    static int veilNow() {
        return 0;
    }

    /** How strong what lies on the page's glass is now: 1 with the drawer closed, less while it is open. */
    static float pageAlpha() {
        View root = sRoot.get();
        return root == null ? 1f : 1f - DIM * openness(root);
    }

    /** What lies on every shelf of glass under [view] fades to [alpha]; the shelves' glass stays (shelfGlass). */
    private static void recede(View view, float alpha) {
        if (view.getTag(R.id.tvhome_shelf_veil) != null && view instanceof ViewGroup) {
            ViewGroup host = (ViewGroup) view;
            for (int i = 0; i < host.getChildCount(); i++) {
                if (host.getChildAt(i).getAlpha() != alpha) {
                    host.getChildAt(i).setAlpha(alpha);
                }
            }
            return;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                recede(group.getChildAt(i), alpha);
            }
        }
    }

    /** The light tint over the whole screen behind the open drawer, under the drawer itself. */
    private static void tint(View root, float f) {
        View headersDock = root.getRootView().findViewById(R.id.browse_headers_dock);
        if (headersDock == null || !(headersDock.getParent() instanceof ViewGroup)) {
            return;
        }
        ViewGroup frame = (ViewGroup) headersDock.getParent();
        View tint = frame.findViewById(R.id.tvhome_menu_tint);
        if (tint == null) {
            if (f <= 0f) {
                return;
            }
            tint = new View(root.getContext());
            tint.setId(R.id.tvhome_menu_tint);
            tint.setFocusable(false);
            tint.setClickable(false);
            frame.addView(tint, frame.indexOfChild(headersDock), new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        float strength = TvHomeGlass.of(root.getContext()).light ? TINT_LIGHT : TINT;
        tint.setBackgroundColor(Math.round(255 * strength * f) << 24);
        tint.setVisibility(f > 0f ? View.VISIBLE : View.GONE);
    }

    /** Sets the veil over every shelf of glass under [view] (TvHomeLook.shelfGlass). */
    private static void veil(View view, int alpha) {
        if (view.getTag(R.id.tvhome_shelf_veil) != null && android.os.Build.VERSION.SDK_INT >= 23 && view.getForeground() != null) {
            view.getForeground().setAlpha(alpha);
            return;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                veil(group.getChildAt(i), alpha);
            }
        }
    }

    /**
     * The paint the moving page is put on the screen with: the veil's colour over it as far as it is dimmed, the same
     * as the shelves' veils over their glass, without drawing the page again.
     */
    private static Paint dim(Context context, int alpha) {
        Paint paint = new Paint();
        int veil = TvHomeGlass.veilColor(context);
        paint.setColorFilter(new android.graphics.PorterDuffColorFilter((veil & 0x00FFFFFF) | (alpha << 24),
                android.graphics.PorterDuff.Mode.SRC_ATOP));
        return paint;
    }

    /** An entry's plate as wide as the entry shows, while the list is narrower than laid out. */
    private static void cut(View child, RecyclerView list) {
        Object seen = list.getTag(R.id.tvhome_menu_seen);
        // The plate lies on the entry, inside the frame Leanback puts around it.
        View entry = child;
        if (!(entry.getBackground() instanceof TvHomeGlass.FocusPlate) && child instanceof ViewGroup
                && ((ViewGroup) child).getChildCount() > 0) {
            entry = ((ViewGroup) child).getChildAt(0);
        }
        if (seen instanceof Integer && entry.getBackground() instanceof TvHomeGlass.FocusPlate) {
            // Not laid out yet: as wide as the list's room, as it will be.
            int width = entry.getWidth() > 0 ? entry.getWidth() : list.getWidth() - list.getPaddingLeft() - list.getPaddingRight();
            // Short at its start: the symbol stands at the entry's end, the glass's end, and the names come from the left.
            ((TvHomeGlass.FocusPlate) entry.getBackground()).cutStart(Math.max(0, width - (Integer) seen));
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

    /**
     * The current section: closed, the accent tile; open, the bar right of it (Groups), the tile gone, so that the focus
     * plate alone frames the entry. It alone stays at full strength.
     */
    static void markCurrent(VerticalGridView list) {
        morphTo(list, list.hasFocus() && list.getSelectedPosition() == active(list) ? 1f : 0f);
        paint(list);
    }

    /**
     * How far the shown section's tile has turned into the bar right of it: as far as the list is open, while the focus
     * is on that section. With the focus elsewhere the tile stays, so the shown section is always marked.
     */
    private static float bar(RecyclerView list) {
        float f = list.getParent() instanceof View ? openness((View) list.getParent()) : 0f;
        Object m = list.getTag(R.id.tvhome_morph);
        return f * (m instanceof Float ? (Float) m : 1f);
    }

    /** The focus comes to the shown section or leaves it: the tile glides into the bar or back, on the launcher's curve. */
    private static void morphTo(VerticalGridView list, float target) {
        Object had = list.getTag(R.id.tvhome_morph_target);
        if (had instanceof Float && (Float) had == target) {
            return;
        }
        list.setTag(R.id.tvhome_morph_target, target);
        Object running = list.getTag(R.id.tvhome_morph_anim);
        if (running instanceof ValueAnimator) {
            ((ValueAnimator) running).cancel();
        }
        Object now = list.getTag(R.id.tvhome_morph);
        float from = now instanceof Float ? (Float) now : target;
        Context c = list.getContext();
        boolean open = list.getParent() instanceof View && openness((View) list.getParent()) > 0f;
        if (!open || from == target || !TvHomeGlass.motion(c)) {
            list.setTag(R.id.tvhome_morph, target);
            return;
        }
        ValueAnimator anim = ValueAnimator.ofFloat(from, target);
        anim.setDuration(Math.round(TvHomeGlass.ms(c, 240) * Math.abs(target - from)));
        anim.setInterpolator(CURVE);
        anim.addUpdateListener(a -> {
            list.setTag(R.id.tvhome_morph, (Float) a.getAnimatedValue());
            paint(list);
        });
        list.setTag(R.id.tvhome_morph_anim, anim);
        anim.start();
    }

    private static void paint(VerticalGridView list) {
        int current = active(list);
        int tile = Math.round(255 * (1f - bar(list)));
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            ImageView icon = child.findViewById(R.id.header_icon);
            if (icon == null) {
                continue;
            }
            boolean on = list.getChildAdapterPosition(child) == current;
            if (!Boolean.valueOf(on).equals(icon.getTag(R.id.tvhome_menu_on))) {
                boolean was = Boolean.TRUE.equals(icon.getTag(R.id.tvhome_menu_on));
                icon.setTag(R.id.tvhome_menu_on, on);
                if (was && !on) {
                    // The section left: back to the soft strength of the others, not only once the focus has passed
                    // over it (Leon, 10.12.2026: the old section's name stayed light).
                    View left = child.findViewById(R.id.header_label) != null ? (View) icon.getParent() : child;
                    if (!left.hasFocus() && !child.hasFocus()) {
                        left.setAlpha(SOFT);
                    }
                }
                icon.setBackground(on ? TvHomeRail.railOn(icon.getContext()) : null);
                if (!on) {
                    icon.setImageTintList(null);
                }
            }
            if (on && icon.getBackground() != null) {
                icon.getBackground().setAlpha(tile);
                if (TvHomeGlass.of(icon.getContext()).light) {
                    // In the light look the symbols are dark, but the current one stands white on its accent tile;
                    // as the tile fades while the menu opens, the symbol goes dark with it.
                    int dark = androidx.core.content.ContextCompat.getColor(icon.getContext(), R.color.tvhome_icon);
                    icon.setImageTintList(android.content.res.ColorStateList.valueOf(
                            TvHomeGlass.mix(0xFFFFFFFF, dark, tile / 255f) | 0xFF000000));
                }
            }
            View entry = child.findViewById(R.id.header_label) != null ? (View) icon.getParent() : child;
            if (on) {
                entry.setAlpha(1f);
            }
        }
        list.invalidate();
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
        int gaps = (homeFirst(list) ? 1 : 0) + (settingsLast(list, n) ? 1 : 0);
        if (height(list, n, gaps)) {
            return; // laid out again at the new height, and fitted then
        }
        int avail = list.getHeight() - list.getPaddingTop() - list.getPaddingBottom();
        int spacing = (avail - n * px(c, TILE) - gaps * px(c, GAP)) / (n - 1);
        spacing = Math.max(0, Math.min(px(c, 8), spacing));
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

    /**
     * The glass as high as its entries need, at most the screen less 40 above and below, and centred on the screen:
     * more sections, a taller drawer growing both ways (Leon, 10.12.2026, after trying it flush with the shelf's top:
     * the different radii looked off and the open drawer covered the shelf's edge). True if it changed, so the list is
     * laid out again.
     */
    private static boolean height(VerticalGridView list, int n, int gaps) {
        if (!(list.getParent() instanceof View)) {
            return false;
        }
        View root = (View) list.getParent();
        Context c = root.getContext();
        int whole = root.getHeight();
        if (whole == 0) {
            return false;
        }
        int need = px(c, PAD) + n * px(c, TILE) + (n - 1) * px(c, 8) + gaps * px(c, GAP) + px(c, PAD);
        int pad = Math.max(px(c, EDGE), (whole - need) / 2);
        if (root.getPaddingTop() == pad && root.getPaddingBottom() == pad) {
            return false;
        }
        root.setPaddingRelative(root.getPaddingStart(), pad, root.getPaddingEnd(), pad);
        if (root.getBackground() instanceof Shifted) {
            ((Shifted) root.getBackground()).vertical(pad, pad);
        }
        return true;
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
        private final Paint mMark = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float mMarkWidth;
        private final float mMarkHeight;
        private final float mMarkGap;
        private final float mTileRadius;
        private final float mTileInset;
        private final float[] mAt = new float[2];
        private final int mGap;
        private final float mInset;
        private final float mThick;

        Groups(Context c) {
            mLine.setColor(TvHomeGlass.of(c).light ? 0x1F000000 : 0x26FFFFFF);
            mMark.setColor(TvHomeLook.accent(c));
            mMarkWidth = TvHomeGlass.px(c, 6);
            mMarkHeight = TvHomeGlass.px(c, 24);
            mMarkGap = TvHomeGlass.px(c, 8);
            mTileRadius = TvHomeGlass.px(c, 16);
            mTileInset = TvHomeGlass.px(c, TvHomeRail.TILE_INSET);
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
                // In the middle between the plates: the gap and the list's spacing together.
                int spacing = parent instanceof VerticalGridView ? ((VerticalGridView) parent).getVerticalSpacing() : 0;
                float y = child.getTop() + child.getTranslationY() - (mGap + spacing) / 2f;
                float r = parent.getWidth() - parent.getPaddingRight() - mInset;
                Object seen = parent.getTag(R.id.tvhome_menu_seen);
                float l = (seen instanceof Integer ? parent.getWidth() - parent.getPaddingRight() - (Integer) seen
                        : parent.getPaddingLeft()) + mInset;
                canvas.drawRoundRect(l, y - mThick / 2, r, y + mThick / 2, mThick / 2, mThick / 2, mLine);
            }
            piece(canvas, parent);
        }

        /**
         * The shown section's mark on its way from the tile behind the symbol to the bar right of the entry, at the
         * drawer's end: one shape of the accent that shrinks and slides, under the entry, while the tile itself fades.
         */
        private void piece(Canvas canvas, RecyclerView parent) {
            float b = bar(parent);
            if (b <= 0f) {
                return;
            }
            int active = active(parent);
            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                if (parent.getChildAdapterPosition(child) != active) {
                    continue;
                }
                View icon = child.findViewById(R.id.header_icon);
                if (icon == null) {
                    return;
                }
                offset(icon, parent, mAt);
                float l0 = mAt[0] + mTileInset;
                float t0 = mAt[1] + mTileInset;
                float r0 = mAt[0] + icon.getWidth() - mTileInset;
                float b0 = mAt[1] + icon.getHeight() - mTileInset;
                float x = child.getRight() + child.getTranslationX() + mMarkGap;
                float y = (child.getTop() + child.getBottom()) / 2f + child.getTranslationY();
                float r1 = x + mMarkWidth;
                float t1 = y - mMarkHeight / 2;
                float b1 = y + mMarkHeight / 2;
                float radius = mTileRadius + (mMarkWidth / 2 - mTileRadius) * b;
                mMark.setAlpha(255);
                canvas.drawRoundRect(l0 + (x - l0) * b, t0 + (t1 - t0) * b, r0 + (r1 - r0) * b, b0 + (b1 - b0) * b,
                        radius, radius, mMark);
                return;
            }
        }

    }

    /** A drawable kept [start] and [end] in from its bounds' sides, which can change while it shows. */
    static final class Shifted extends android.graphics.drawable.Drawable {
        private final android.graphics.drawable.Drawable mInner;
        private int mTop;
        private int mBottom;
        private int mStart;
        private int mEnd;

        Shifted(android.graphics.drawable.Drawable inner) {
            this(inner, 0, 0);
        }

        Shifted(android.graphics.drawable.Drawable inner, int top, int bottom) {
            mInner = inner;
            mTop = top;
            mBottom = bottom;
            // Held here: a drawable keeps its callback only weakly. An anonymous one went with the next garbage
            // collection, and from then on the plate's fade no longer reached the row (the account row stayed dark
            // with the focus on it, seen on the Grundig and the Chromecast).
            mInner.setCallback(mForward);
        }

        private final Callback mForward = new Callback() {
                @Override
                public void invalidateDrawable(@NonNull android.graphics.drawable.Drawable who) {
                    invalidateSelf();
                }

                @Override
                public void scheduleDrawable(@NonNull android.graphics.drawable.Drawable who, @NonNull Runnable what, long when) {
                }

                @Override
                public void unscheduleDrawable(@NonNull android.graphics.drawable.Drawable who, @NonNull Runnable what) {
                }
            };

        /** Kept [top] and [bottom] in from its bounds' upper and lower sides: the rail as high as its entries. */
        void vertical(int top, int bottom) {
            if (top != mTop || bottom != mBottom) {
                mTop = top;
                mBottom = bottom;
                onBoundsChange(getBounds());
                invalidateSelf();
            }
        }

        void set(int start, int end) {
            if (start != mStart || end != mEnd) {
                mStart = start;
                mEnd = end;
                onBoundsChange(getBounds());
                invalidateSelf();
            }
        }

        @Override
        protected void onBoundsChange(Rect bounds) {
            mInner.setBounds(bounds.left + mStart, bounds.top + mTop, bounds.right - mEnd, bounds.bottom - mBottom);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            mInner.draw(canvas);
        }

        @Override
        public void setAlpha(int alpha) {
            mInner.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(@Nullable android.graphics.ColorFilter filter) {
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    /** Where [view] lies in [ancestor], moves included. */
    private static void offset(View view, View ancestor, float[] out) {
        float x = 0;
        float y = 0;
        View at = view;
        while (at != null && at != ancestor) {
            x += at.getLeft() + at.getTranslationX();
            y += at.getTop() + at.getTranslationY();
            ViewParent parent = at.getParent();
            at = parent instanceof View ? (View) parent : null;
        }
        out[0] = x;
        out[1] = y;
    }

    private static int px(Context c, int designPx) {
        return TvHomeGlass.pxi(c, designPx);
    }
}
