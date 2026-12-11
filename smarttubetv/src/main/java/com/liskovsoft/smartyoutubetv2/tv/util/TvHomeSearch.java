package com.liskovsoft.smartyoutubetv2.tv.util;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.FocusFinder;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.leanback.app.HeadersSupportFragment;
import androidx.leanback.widget.ObjectAdapter;
import androidx.leanback.widget.PageRow;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.SearchTagsFragment;

import java.lang.ref.WeakReference;

/**
 * The search as a page of the main screen, as in the design (Search): the scene, the rail, the big title and the bar
 * at the top right stay, the search takes the page's glass. The field grows out of the search tile into its place in
 * the glass, the title turns to Search, the tile stays red while the search is shown and no section of the rail is
 * current. Left opens the rail as on every page, another section there leaves the search; Back goes from the results
 * to the field, from the field back to the page before, the field shrinking into its tile.
 * <p>
 * The search screen of its own stays for every other way into the search (a channel, the player, the voice key).
 */
public final class TvHomeSearch {
    private static final String TAG = "tvhome_search";
    /**
     * The field in the glass: 56 in from its sides and below its top, where every shelf's content starts, 72 high with
     * the corner of 16, as the other search fields (Channels, a channel's page). Until 32.87.40 it stood 36 below the
     * glass's top and was 100 high (layout pass, 11.12.2026).
     */
    static final int FIELD_IN = 56;
    static final int FIELD_TOP = 56;
    static final int FIELD_HEIGHT = 72;
    static final int FIELD_CORNER = 16;
    /** The tile in the bar it grows out of. */
    private static final int TILE_CORNER = 16;
    /** Results that scroll up end this far below the field. */
    private static final int BELOW_FIELD = 16;
    /** The way in and out, all of it, as in the design. */
    private static final int MOTION_MS = 350;

    private static WeakReference<View> sLast = new WeakReference<>(null);

    private TvHomeSearch() {
    }

    /**
     * The search's place in the page's dock, over the page: it moves aside and dims with the page when the rail
     * opens. Glass of its own below, the search on it.
     */
    public static void host(ViewGroup root, BrowseFragment browse) {
        Context context = root.getContext();
        ViewGroup dock = root.findViewById(R.id.browse_container_dock);
        if (!TvHomeLook.isOn(context) || dock == null || dock.findViewById(R.id.tvhome_search_host) != null) {
            return;
        }
        FrameLayout host = new FrameLayout(context);
        host.setId(R.id.tvhome_search_host);
        host.setVisibility(View.GONE);
        host.setClipChildren(false);
        host.setClipToPadding(false);
        View glass = new View(context);
        glass.setId(R.id.tvhome_search_glass);
        host.addView(glass, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        FrameLayout page = new FrameLayout(context);
        page.setId(R.id.tvhome_search_page);
        page.setClipChildren(false);
        page.setClipToPadding(false);
        host.addView(page, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        dock.addView(host, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        TvHomeLook.shelfGlass(glass, context.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_start));
        // A page SmartTube loads anew while the search is shown stays out of sight under it.
        dock.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
            @Override
            public void onChildViewAdded(View parent, View child) {
                if (child != host && isOpen(host)) {
                    child.setVisibility(View.INVISIBLE);
                    host.bringToFront();
                }
            }

            @Override
            public void onChildViewRemoved(View parent, View child) {
            }
        });
        TvHomeLook.globalFocus(host, (before, now) -> {
            if (now != null && isInside(now, host)) {
                sLast = new WeakReference<>(now);
            } else if (now != null && isOpen(host) && isInside(now, dock)) {
                // Leanback gives the focus back to the page when the rail closes, and the page under the search is
                // hidden but still takes it: into the search instead, where it was.
                host.post(() -> {
                    View target = refocus(host);
                    if (target != null && isOpen(host)) {
                        target.requestFocus();
                    }
                });
            }
        });
        // A search the system kept from before (the app came back under it) does not come back half: it goes.
        Fragment kept = browse.getChildFragmentManager().findFragmentByTag(TAG);
        if (kept != null) {
            root.post(() -> remove(browse, kept));
        }
    }

    /** OK on the search tile. False where the look is off: then the search screen opens as before. */
    public static boolean open(BrowseFragment browse) {
        View root = browse.getView();
        FrameLayout host = root != null ? root.findViewById(R.id.tvhome_search_host) : null;
        if (host == null || !TvHomeLook.isOn(root.getContext())) {
            return false;
        }
        if (isOpen(host)) {
            focusField(host);
            return true;
        }
        FragmentManager fragments = browse.getChildFragmentManager();
        if (fragments.isStateSaved() || fragments.isDestroyed()) {
            return false;
        }
        if (host.getTag(R.id.tvhome_search_growing) != null) {
            return true; // still on its way: a second OK in a hurry opens it once
        }
        Context context = root.getContext();
        host.setTag(R.id.tvhome_search_host, Boolean.TRUE);
        TvHomeHeader.full(browse); // the search has the full head, also over a page scrolled down
        lit(root, true);
        TvHomeMenu.none(browse.getHeadersSupportFragment());
        host.setVisibility(View.VISIBLE);
        host.bringToFront();
        View glass = host.findViewById(R.id.tvhome_search_glass);
        View page = host.findViewById(R.id.tvhome_search_page);
        glassShown(glass, 0f);
        page.setAlpha(0f);
        View section = root.findViewById(R.id.tvhome_section_title);
        View tile = root.findViewById(R.id.tvhome_search_disc);
        CharSequence title = context.getString(com.liskovsoft.smartyoutubetv2.common.R.string.title_search);
        if (!TvHomeGlass.motion(context) || tile == null || section == null) {
            glassShown(glass, 1f);
            page.setAlpha(1f);
            pageShown(host, false);
            if (browse.getTitleView() != null) {
                TvHomeLook.sectionTitle(browse.getTitleView(), title);
            }
            addSearch(browse, host);
            return true;
        }
        // First the motion, with nothing else to do on the TV: the field grows out of the tile, the page goes under
        // the glass, the title turns. Only then the search is made, in one long frame while nothing moves, and its
        // content fades in over the field that has arrived.
        host.setTag(R.id.tvhome_search_growing, Boolean.TRUE);
        float[] from = box(tile, host);
        float[] to = fieldBox(host, root);
        Morph morph = new Morph(context, from, to);
        host.addView(morph, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        CharSequence titleText = TvHomeLook.sectionText(context, title);
        boolean[] swapped = {false};
        ValueAnimator grow = ValueAnimator.ofFloat(0f, 1f);
        grow.setDuration(TvHomeGlass.ms(context, MOTION_MS));
        grow.setInterpolator(new android.view.animation.PathInterpolator(0.4f, 0f, 0.2f, 1f));
        grow.addUpdateListener(a -> {
            float t = a.getAnimatedFraction();
            morph.at((float) a.getAnimatedValue());
            glassShown(glass, clamp(t / 0.5f));
            section.setAlpha(t < 0.5f ? 1f - clamp((t - 0.3f) / 0.2f) : clamp((t - 0.5f) / 0.2f));
            if (!swapped[0] && t >= 0.5f) {
                swapped[0] = true;
                ((TextView) section).setText(titleText);
            }
        });
        grow.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                glassShown(glass, 1f);
                section.setAlpha(1f);
                if (!isOpen(host)) {
                    host.removeView(morph);
                    host.setTag(R.id.tvhome_search_growing, null);
                    return;
                }
                pageShown(host, false);
                addSearch(browse, host);
                ValueAnimator show = ValueAnimator.ofFloat(0f, 1f);
                show.setDuration(TvHomeGlass.ms(context, 160));
                show.addUpdateListener(b -> page.setAlpha((float) b.getAnimatedValue()));
                show.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        page.setAlpha(1f);
                        page.setLayerType(View.LAYER_TYPE_NONE, null);
                        host.removeView(morph);
                        host.setTag(R.id.tvhome_search_growing, null);
                    }
                });
                page.setLayerType(View.LAYER_TYPE_HARDWARE, null);
                startAfterLayout(host, show);
            }
        });
        grow.start();
        return true;
    }

    /** The search itself on the page's glass, the focus in its field. */
    private static void addSearch(BrowseFragment browse, View host) {
        FragmentManager fragments = browse.getChildFragmentManager();
        if (fragments.isStateSaved() || fragments.isDestroyed() || fragments.findFragmentByTag(TAG) != null) {
            return;
        }
        SearchTagsFragment search = new SearchTagsFragment();
        fragments.beginTransaction().add(R.id.tvhome_search_page, search, TAG).commitNowAllowingStateLoss();
        if (search.getView() != null) {
            TvHomeLook.searchInPage(search.getView());
        }
        focusField(host);
    }

    /** Back while the search is shown. True when it was the search's step. */
    public static boolean back(BrowseFragment browse, @Nullable View focus) {
        View root = browse.getView();
        View host = root != null ? root.findViewById(R.id.tvhome_search_host) : null;
        if (host == null || !isOpen(host)) {
            return false;
        }
        if (browse.isShowingHeaders()) {
            // The rail open over the search: back to the search, which closes the rail.
            View target = target(host);
            if (target == null || !target.requestFocus()) {
                browse.startHeadersTransition(false);
            }
            return true;
        }
        View bar = host.findViewById(R.id.lb_search_bar);
        if (focus != null && bar != null && !isInside(focus, bar)) {
            // From the results, the suggestions or the bar at the top: to the field first.
            focusField(host);
            return true;
        }
        close(browse, true);
        return true;
    }

    /** Another section chosen in the rail leaves the search at once, the section takes the page. */
    public static void leave(BrowseFragment browse) {
        View root = browse.getView();
        View host = root != null ? root.findViewById(R.id.tvhome_search_host) : null;
        if (host != null && isOpen(host)) {
            close(browse, false);
        }
    }

    /** SmartTube closes the search (a locked app): the search in the page closes instead of the whole screen. */
    public static boolean finish(Fragment search) {
        if (!(search.getParentFragment() instanceof BrowseFragment)) {
            return false;
        }
        BrowseFragment browse = (BrowseFragment) search.getParentFragment();
        View root = browse.getView();
        if (root != null) {
            root.post(() -> {
                leave(browse);
                remove(browse, search);
            });
        }
        return true;
    }

    /**
     * After every switch of the rail: while the search is shown, the title says Search, no section is current, the
     * tile is red and the page stays hidden.
     */
    public static void update(BrowseFragment browse) {
        View root = browse.getView();
        View host = root != null ? root.findViewById(R.id.tvhome_search_host) : null;
        if (host == null || !isOpen(host)) {
            return;
        }
        if (browse.getTitleView() != null) {
            TvHomeLook.sectionTitle(browse.getTitleView(),
                    root.getContext().getString(com.liskovsoft.smartyoutubetv2.common.R.string.title_search));
        }
        TvHomeMenu.none(browse.getHeadersSupportFragment());
        lit(root, true);
        if (host.getTag(R.id.tvhome_search_growing) == null) {
            pageShown(host, false);
        }
    }

    /** The search in the page keeps its field above the results, as in the design; the search screen hides it. */
    public static boolean keepsBar(Fragment search) {
        return search.getParentFragment() instanceof BrowseFragment;
    }

    /** True while the search is shown on the screen of [any]: the search tile stays red. */
    public static boolean isOpen(@Nullable View any) {
        View host = any != null ? any.getRootView().findViewById(R.id.tvhome_search_host) : null;
        return host != null && host.getTag(R.id.tvhome_search_host) != null;
    }

    /**
     * Focus while the search is shown: inside it as the search lays it out; left from its left edge into the rail,
     * which opens; down from the bar at the top and right from the rail back into the search, where the focus was.
     */
    @Nullable
    public static View focus(BrowseFragment browse, View focused, int direction) {
        View root = browse.getView();
        View host = root != null ? root.findViewById(R.id.tvhome_search_host) : null;
        if (host == null || !isOpen(host) || focused == null) {
            return null;
        }
        if (isInside(focused, host)) {
            View rows = host.findViewById(R.id.container_list);
            if (direction == View.FOCUS_UP && rows != null && isInside(focused, rows)) {
                // Up from the first row the list has: into the field (the field lies over the rolled rows' places).
                View field = host.findViewById(R.id.lb_search_text_editor);
                return field != null && field.isShown() ? field : focused;
            }
            View next = FocusFinder.getInstance().findNextFocus((ViewGroup) host, focused, direction);
            if (next != null) {
                return next;
            }
            if (direction == View.FOCUS_LEFT) {
                HeadersSupportFragment headers = browse.getHeadersSupportFragment();
                return headers != null && headers.getVerticalGridView() != null ? headers.getVerticalGridView() : focused;
            }
            return direction == View.FOCUS_UP ? null : focused;
        }
        View title = browse.getTitleView();
        HeadersSupportFragment headers = browse.getHeadersSupportFragment();
        boolean fromTitle = title != null && isInside(focused, title) && direction == View.FOCUS_DOWN;
        boolean fromRail = headers != null && headers.getView() != null && isInside(focused, headers.getView())
                && direction == View.FOCUS_RIGHT;
        if (fromTitle || fromRail) {
            View target = target(host);
            return target != null ? target : focused;
        }
        return null;
    }

    // ----- inside -----

    /** Out: the field shrinks into the tile, the page comes back, the title names it again, the tile turns clear. */
    private static void close(BrowseFragment browse, boolean animate) {
        View root = browse.getView();
        FrameLayout host = root != null ? root.findViewById(R.id.tvhome_search_host) : null;
        if (host == null || !isOpen(host)) {
            return;
        }
        Context context = root.getContext();
        host.setTag(R.id.tvhome_search_host, null);
        Fragment search = browse.getChildFragmentManager().findFragmentByTag(TAG);
        View focus = root.findFocus();
        if (focus != null) {
            Helpers.hideKeyboard(context, focus);
        }
        pageShown(host, true);
        View tile = root.findViewById(R.id.tvhome_search_disc);
        View orb = tile != null ? tile.findViewById(R.id.title_orb) : null;
        if (animate && orb != null) {
            orb.requestFocus();
        }
        View section = root.findViewById(R.id.tvhome_section_title);
        CharSequence name = pageName(browse);
        View glass = host.findViewById(R.id.tvhome_search_glass);
        View page = host.findViewById(R.id.tvhome_search_page);
        Runnable done = () -> {
            host.setVisibility(View.GONE);
            glassShown(glass, 1f);
            page.setAlpha(1f);
            if (section != null) {
                section.setAlpha(1f);
            }
            lit(root, false);
            TvHomeMenu.shown(browse.getHeadersSupportFragment(), browse.getSelectedPosition());
            TvHomeHeader.restore(browse);
            if (search != null) {
                remove(browse, search);
            }
        };
        if (!animate || tile == null || section == null || !TvHomeGlass.motion(context)) {
            if (browse.getTitleView() != null && name != null) {
                TvHomeLook.sectionTitle(browse.getTitleView(), name);
            }
            done.run();
            return;
        }
        float[] from = fieldBox(host, root);
        float[] to = box(tile, host);
        Morph morph = new Morph(context, from, to);
        host.addView(morph, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        morph.at(0f);
        CharSequence nameText = name != null ? TvHomeLook.sectionText(context, name) : null;
        boolean[] swapped = {false};
        ValueAnimator shrink = ValueAnimator.ofFloat(0f, 1f);
        shrink.setDuration(TvHomeGlass.ms(context, MOTION_MS));
        shrink.setInterpolator(new android.view.animation.PathInterpolator(0.4f, 0f, 0.2f, 1f));
        shrink.addUpdateListener(a -> {
            float t = a.getAnimatedFraction();
            morph.at((float) a.getAnimatedValue());
            page.setAlpha(1f - clamp(t / 0.25f));
            glassShown(glass, 1f - clamp((t - 0.5f) / 0.5f));
            section.setAlpha(t < 0.5f ? 1f - clamp((t - 0.3f) / 0.2f) : clamp((t - 0.5f) / 0.2f));
            if (!swapped[0] && t >= 0.5f) {
                swapped[0] = true;
                if (nameText != null) {
                    ((TextView) section).setText(nameText);
                }
            }
        });
        shrink.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                host.removeView(morph);
                page.setLayerType(View.LAYER_TYPE_NONE, null);
                done.run();
            }
        });
        page.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        shrink.start();
    }

    private static void remove(BrowseFragment browse, Fragment search) {
        FragmentManager fragments = browse.getChildFragmentManager();
        if (search instanceof SearchTagsFragment) {
            ((SearchTagsFragment) search).onFinish();
        }
        if (!fragments.isDestroyed() && search.isAdded()) {
            fragments.beginTransaction().remove(search).commitNowAllowingStateLoss();
        }
    }

    /** The page under the search: hidden while the search is shown, so its cards take no focus. */
    private static void pageShown(View host, boolean shown) {
        if (!(host.getParent() instanceof ViewGroup)) {
            return;
        }
        ViewGroup dock = (ViewGroup) host.getParent();
        for (int i = 0; i < dock.getChildCount(); i++) {
            View child = dock.getChildAt(i);
            if (child != host) {
                child.setVisibility(shown ? View.VISIBLE : View.INVISIBLE);
            }
        }
        if (!shown) {
            host.bringToFront();
        }
    }

    @Nullable
    private static CharSequence pageName(BrowseFragment browse) {
        ObjectAdapter sections = browse.getAdapter();
        int at = browse.getSelectedPosition();
        if (sections == null || at < 0 || at >= sections.size() || !(sections.get(at) instanceof PageRow)) {
            return null;
        }
        return ((PageRow) sections.get(at)).getHeaderItem().getName();
    }

    /** The search tile marked while the search is shown: the rail's rule, the current place in the accent. */
    private static void lit(View root, boolean on) {
        View tile = root.findViewById(R.id.tvhome_search_disc);
        View orb = tile != null ? tile.findViewById(R.id.title_orb) : null;
        if (orb != null) {
            TvHomeLook.barTileLit(orb, on);
        }
    }

    private static void focusField(View host) {
        View editor = host.findViewById(R.id.lb_search_text_editor);
        if (editor != null) {
            editor.requestFocus();
        }
    }

    /** Where the focus goes back into the search: where it was, else the field. */
    @Nullable
    /**
     * Where the focus goes back to when the page took it: where it was, or, when that is gone (the suggestion just
     * chosen, whose row the search empties), into the rows. Not into the field: focus there stops a search under way.
     */
    private static View refocus(View host) {
        View last = sLast.get();
        boolean gone = last == null || !last.isAttachedToWindow() || !last.isShown();
        View rows = host.findViewById(R.id.container_list);
        if (gone && rows instanceof ViewGroup && rows.isShown() && ((ViewGroup) rows).getChildCount() > 0) {
            return rows;
        }
        return target(host);
    }

    private static View target(View host) {
        View last = sLast.get();
        if (last != null && last.isAttachedToWindow() && isInside(last, host) && last.isFocusable() && last.isShown()) {
            return last;
        }
        return host.findViewById(R.id.lb_search_text_editor);
    }

    /** The page's glass of the search shown as far as [shown], 0 to 1, by its drawable: no layer per frame. */
    private static void glassShown(View glass, float shown) {
        Drawable drawable = glass.getBackground();
        if (drawable != null) {
            drawable.setAlpha(Math.round(255 * shown));
        }
        glass.setVisibility(shown > 0f ? View.VISIBLE : View.INVISIBLE);
    }

    /** Starts [motion] on the frame after the next layout, once whatever was just added stands. */
    private static void startAfterLayout(View view, ValueAnimator motion) {
        view.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                if (view.getViewTreeObserver().isAlive()) {
                    view.getViewTreeObserver().removeOnPreDrawListener(this);
                }
                view.postOnAnimation(motion::start);
                return true;
            }
        });
        view.invalidate();
    }

    /**
     * The field on its way between the tile and its place, drawn as glass at the box of the moment: no layout per
     * frame, which the TV cannot keep up with. The corner goes from the tile's 16 to the field's 32, the symbol from the
     * tile's middle to 36 in.
     */
    private static final class Morph extends View {
        private final float[] mFrom;
        private final float[] mTo;
        private final Drawable mSmall;
        private final Drawable mLarge;
        private final Drawable mSymbol;
        private final android.graphics.Rect mBox = new android.graphics.Rect();
        private final boolean mGrowing;
        private float mAt;

        Morph(Context context, float[] from, float[] to) {
            super(context);
            mFrom = from;
            mTo = to;
            mGrowing = from[3] < to[3];
            mSmall = TvHomeGlass.glass(this, TvHomeGlass.px(context, TILE_CORNER), TvHomeGlass.GLASS_TINT, false,
                    TvHomeGlass.SoftShadow.panel(context, TvHomeGlass.px(context, TILE_CORNER)), 0, 0, 0, 0);
            mLarge = TvHomeGlass.glass(this, TvHomeGlass.px(context, FIELD_CORNER), TvHomeGlass.GLASS_TINT, false,
                    TvHomeGlass.SoftShadow.panel(context, TvHomeGlass.px(context, FIELD_CORNER)), 0, 0, 0, 0);
            mSymbol = ContextCompat.getDrawable(context, R.drawable.tvhome_ic_search);
            setWillNotDraw(false);
        }

        void at(float f) {
            mAt = f;
            invalidate();
        }

        @Override
        public boolean hasOverlappingRendering() {
            return false;
        }

        @Override
        protected void onDraw(android.graphics.Canvas canvas) {
            float f = mAt;
            int l = Math.round(mFrom[0] + (mTo[0] - mFrom[0]) * f);
            int t = Math.round(mFrom[1] + (mTo[1] - mFrom[1]) * f);
            int w = Math.round(mFrom[2] + (mTo[2] - mFrom[2]) * f);
            int h = Math.round(mFrom[3] + (mTo[3] - mFrom[3]) * f);
            mBox.set(l, t, l + w, t + h);
            // Toward the field the larger corner as soon as the box is clearly wider than a tile.
            float large = mGrowing ? f : 1f - f;
            Drawable glass = large > 0.3f ? mLarge : mSmall;
            glass.setBounds(mBox);
            glass.draw(canvas);
            if (mSymbol != null) {
                Context c = getContext();
                int size = TvHomeGlass.pxi(c, 36);
                float inTile = (mGrowing ? mFrom[2] : mTo[2]) / 2f - size / 2f;
                float inField = TvHomeGlass.px(c, 36);
                float x = mGrowing ? inTile + (inField - inTile) * f : inField + (inTile - inField) * f;
                int sx = Math.round(l + x);
                int sy = Math.round(t + (h - size) / 2f);
                mSymbol.setBounds(sx, sy, sx + size, sy + size);
                mSymbol.draw(canvas);
            }
        }
    }

    /** [view]'s box in [host]: left, top, width, height. */
    private static float[] box(View view, View host) {
        int[] at = new int[2];
        int[] in = new int[2];
        host.getLocationInWindow(in);
        view.getLocationInWindow(at);
        return new float[] {at[0] - in[0], at[1] - in[1], view.getWidth(), view.getHeight()};
    }

    /** The field's box in the host: in the page's glass, 56 in from its sides and 36 below its top, 100 high. */
    static float[] fieldBox(View host, View root) {
        Context c = host.getContext();
        float left = c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_start) + TvHomeGlass.px(c, FIELD_IN);
        float top = c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_top) + TvHomeGlass.px(c, FIELD_TOP);
        int width = host.getWidth() > 0 ? host.getWidth() : root.getWidth();
        float right = width - c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_end) - TvHomeGlass.px(c, FIELD_IN);
        return new float[] {left, top, right - left, TvHomeGlass.px(c, FIELD_HEIGHT)};
    }

    /** Where results that scroll up are cut, from the host's top: a little below the field. */
    static int cutBelowField(Context c) {
        return c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_top)
                + TvHomeGlass.pxi(c, FIELD_TOP + FIELD_HEIGHT + BELOW_FIELD);
    }

    private static float clamp(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    /** When a suggestion was last chosen, in uptime ms. */
    private static long sChose;
    /** How long after a suggestion is chosen the field may not take the focus. */
    private static final long CHOSE_MS = 1500;

    /** OK on a suggestion: its search starts at once (SmartTube's startSearch), and the field must not stop it. */
    public static void chose() {
        sChose = android.os.SystemClock.uptimeMillis();
    }

    /**
     * True when the search field got the focus only because the chosen suggestion's row was emptied for the new
     * search: SmartTube takes focus on a field with text for the wish to edit it and stops the search under way, and
     * shows the keyboard. Then neither happens, and the focus goes back into the rows as soon as there are any (Leon,
     * 08.12.2026: a suggestion, from the history too, never searched after a first search).
     */
    public static boolean fellIn(View field) {
        if (!TvHomeLook.isOn(field.getContext()) || android.os.SystemClock.uptimeMillis() - sChose > CHOSE_MS) {
            return false;
        }
        View frame = null;
        for (View v = field; v != null && frame == null; v = v.getParent() instanceof View ? (View) v.getParent() : null) {
            frame = v.findViewById(R.id.lb_results_frame);
        }
        if (frame != null) {
            toRows(field, frame, 20);
        }
        return true;
    }

    private static void toRows(View field, View rows, int tries) {
        field.postDelayed(() -> {
            if (!field.isFocused() || !field.isAttachedToWindow()) {
                return;
            }
            if (!rows.requestFocus() && tries > 0) {
                toRows(field, rows, tries - 1);
            }
        }, 100);
    }

    private static boolean isInside(View view, View ancestor) {
        for (View v = view; v != null; v = v.getParent() instanceof View ? (View) v.getParent() : null) {
            if (v == ancestor) {
                return true;
            }
        }
        return false;
    }
}
