package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.LayerDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The head of the list of Channels: the field to search the channels and beside it the tile that sorts them (Leon,
 * 10.12.2026: "Search channels" rather than "Filter channels", and a sort button with a menu of its own: the usual
 * order, the newest upload, unseen first, alphabetical). Both lie on the glass of the page, so they are no glass of
 * their own (Leon, 11.12.2026: glass with its sheen on the glass looked dated): a quiet flat surface in the track's
 * tone, and with the focus the light plate of the rows below them, at their radius. The menu is a menu of the drawer,
 * beneath them and as wide as they are.
 */
public final class TvHomeChannelSort {
    private static final int HEIGHT = 72;
    private static final int CORNER = 16; // as the rows' plates below
    private static final int GAP = 12;
    private static final int SYMBOL = 32;
    private static final int MENU_WIDTH_MIN = 320;
    private static final int ROW = 72;
    private static final int INSET = 8;

    /** The orders, as the menu lists them; the first is the one Channels had so far. */
    private static final int[][] ORDERS = {
            {R.string.tvhome_sort_default, MainUIData.CHANNEL_SORTING_LAST_VIEWED},
            {R.string.tvhome_sort_newest, MainUIData.CHANNEL_SORTING_NEWEST_UPLOAD},
            {R.string.tvhome_sort_unseen, MainUIData.CHANNEL_SORTING_NEW_CONTENT},
            {R.string.tvhome_sort_name, MainUIData.CHANNEL_SORTING_NAME},
    };

    private TvHomeChannelSort() {
    }

    /** Lays out the head ([root] holds the [field]) as the field and the sort tile in one line, [width] wide. */
    public static void head(LinearLayout root, EditText field, int width) {
        Context c = root.getContext();
        if (root.getTag(R.id.tvhome_channel_sort) != null) {
            return;
        }
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setGravity(Gravity.CENTER_VERTICAL);
        root.setClipChildren(false);
        root.setClipToPadding(false);
        int height = TvHomeGlass.pxi(c, HEIGHT);
        int gap = TvHomeGlass.pxi(c, GAP);

        int text = ContextCompat.getColor(c, R.color.tvhome_text);
        int soft = ContextCompat.getColor(c, R.color.tvhome_text_soft);
        float corner = TvHomeGlass.px(c, CORNER);
        TvHomeGlass.FocusPlate fieldPlate = new TvHomeGlass.FocusPlate(c, corner);
        fieldPlate.setAlpha(0);
        field.setBackground(new LayerDrawable(new android.graphics.drawable.Drawable[] {surface(c, corner), fieldPlate}));
        field.setHint(R.string.tvhome_channels_search);
        field.setTextColor(text);
        field.setHintTextColor(soft);
        field.setTypeface(TvHomeGlass.text(c, 600, 28));
        field.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 28));
        field.setSingleLine(true);
        field.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        android.graphics.drawable.Drawable lens = ContextCompat.getDrawable(c, R.drawable.tvhome_ic_search);
        if (lens != null) {
            lens = lens.mutate();
            lens.setTint(soft);
            int size = TvHomeGlass.pxi(c, 28);
            lens.setBounds(0, 0, size, size);
            field.setCompoundDrawablesRelative(lens, null, null, null);
            field.setCompoundDrawablePadding(TvHomeGlass.pxi(c, 14));
        }
        field.setPaddingRelative(TvHomeGlass.pxi(c, 20), 0, TvHomeGlass.pxi(c, 20), 0);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            field.setDefaultFocusHighlightEnabled(false);
        }
        View.OnFocusChangeListener before = field.getOnFocusChangeListener();
        field.setOnFocusChangeListener((v, has) -> {
            if (before != null) {
                before.onFocusChange(v, has);
            }
            TvHomeLook.fade(field, fieldPlate, has);
        });
        LinearLayout.LayoutParams fieldParams = new LinearLayout.LayoutParams(Math.max(0, width - height - gap), height);
        field.setLayoutParams(fieldParams);
        field.setMinHeight(0);
        field.setMinimumHeight(0);

        FrameLayout tile = new FrameLayout(c);
        tile.setFocusable(true);
        tile.setClickable(true);
        tile.setContentDescription(c.getString(R.string.tvhome_channels_sort));
        TvHomeGlass.FocusPlate tilePlate = new TvHomeGlass.FocusPlate(c, corner);
        tilePlate.setAlpha(0);
        tile.setBackground(new LayerDrawable(new android.graphics.drawable.Drawable[] {surface(c, corner), tilePlate}));
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            tile.setDefaultFocusHighlightEnabled(false);
        }
        ImageView symbol = new ImageView(c);
        symbol.setImageResource(R.drawable.tvhome_menu_sort);
        symbol.setColorFilter(ContextCompat.getColor(c, R.color.tvhome_icon));
        int size = TvHomeGlass.pxi(c, SYMBOL);
        tile.addView(symbol, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        tile.setOnFocusChangeListener((v, has) -> TvHomeLook.fade(tile, tilePlate, has));
        tile.setOnClickListener(v -> menu(tile));
        LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(height, height);
        tileParams.setMarginStart(gap);
        root.addView(tile, tileParams);
        // Right from the field goes to the tile, not on to the videos.
        field.setNextFocusRightId(View.generateViewId());
        tile.setId(field.getNextFocusRightId());
        root.setTag(R.id.tvhome_channel_sort, tile);
    }

    /** The quiet surface of a control on the glass: the scroll track's tone, no edge, no sheen. */
    static android.graphics.drawable.Drawable surface(Context c, float corner) {
        android.graphics.drawable.GradientDrawable flat = new android.graphics.drawable.GradientDrawable();
        flat.setCornerRadius(corner);
        flat.setColor(TvHomeGlass.of(c).track);
        return flat;
    }

    /** The orders, beneath the tile: the one in use marked in the accent; OK takes one and the channels come anew. */
    private static void menu(View tile) {
        Context c = tile.getContext();
        MainUIData data = MainUIData.instance(c);
        int current = data.getChannelCategorySorting();
        String[] titles = new String[ORDERS.length];
        int checked = 0;
        for (int i = 0; i < ORDERS.length; i++) {
            titles[i] = c.getString(ORDERS[i][0]);
            if (current == ORDERS[i][1] || (ORDERS[i][1] == MainUIData.CHANNEL_SORTING_LAST_VIEWED
                    && current == MainUIData.CHANNEL_SORTING_DEFAULT)) {
                checked = i;
            }
        }
        // As wide as the head: from the field's left edge to the tile's right edge (Leon, 11.12.2026: it reached to the
        // glass's edge before).
        View head = tile.getParent() instanceof View ? (View) tile.getParent() : tile;
        View field = head instanceof ViewGroup && ((ViewGroup) head).getChildCount() > 0 ? ((ViewGroup) head).getChildAt(0) : tile;
        final int was = checked;
        options(tile, field, tile, false, MENU_WIDTH_MIN, titles, checked, index -> {
            if (index != was) {
                data.setChannelCategorySorting(ORDERS[index][1]);
                BrowsePresenter presenter = BrowsePresenter.instance(c);
                presenter.updateChannelSorting();
                presenter.refresh(false);
            }
        });
    }

    /** What a menu of choices does with the one taken. */
    interface Pick {
        void picked(int index);
    }

    /**
     * A menu of the drawer beneath [anchor]: [titles] as rows, the [checked] one (or none, below 0) marked in the accent
     * and taking the focus. It spans from [from]'s left edge to [to]'s right edge, at least [minWidth] wide, aligned to
     * [from]'s left edge when [alignStart], else to [to]'s right edge. OK takes a row and closes the menu.
     */
    static void options(View anchor, View from, View to, boolean alignStart, int minWidth, String[] titles, int checked, Pick pick) {
        Context c = anchor.getContext();
        FrameLayout screen = new FrameLayout(c);
        LinearLayout panel = new LinearLayout(c);
        panel.setOrientation(LinearLayout.VERTICAL);
        int inset = TvHomeGlass.pxi(c, INSET);
        panel.setPadding(inset, inset, inset, inset);
        float radius = TvHomeGlass.px(c, 24);
        panel.setBackground(TvHomeGlass.glass(panel, radius, TvHomeGlass.GLASS_MENU, true,
                TvHomeGlass.SoftShadow.floating(c, radius), 0, 0, 0, 0));
        PopupWindow popup = new PopupWindow(screen, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, true);
        View focus = null;
        for (int i = 0; i < titles.length; i++) {
            final int index = i;
            View row = row(c, titles[i], i == checked, () -> {
                popup.dismiss();
                pick.picked(index);
            }, popup);
            panel.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, TvHomeGlass.pxi(c, ROW)));
            if (focus == null || i == checked) {
                focus = i == checked || focus == null ? row : focus;
            }
        }
        int[] at = new int[2];
        to.getLocationOnScreen(at);
        int[] start = new int[2];
        from.getLocationOnScreen(start);
        int width = Math.max(at[0] + to.getWidth() - start[0], TvHomeGlass.pxi(c, minWidth));
        panel.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED);
        View root = anchor.getRootView();
        int[] below = new int[2];
        anchor.getLocationOnScreen(below);
        int edge = TvHomeGlass.pxi(c, 40);
        FrameLayout.LayoutParams place = new FrameLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        int left = alignStart ? start[0] : at[0] + to.getWidth() - width;
        place.leftMargin = Math.max(edge, Math.min(left, root.getWidth() - edge - width));
        place.topMargin = Math.max(edge, Math.min(below[1] + anchor.getHeight() + TvHomeGlass.pxi(c, GAP),
                root.getHeight() - edge - panel.getMeasuredHeight()));
        screen.addView(panel, place);
        screen.setClipChildren(false);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setAnimationStyle(0);
        popup.showAtLocation(root, Gravity.NO_GRAVITY, 0, 0);
        if (focus != null) {
            focus.requestFocus();
        }
    }

    /** One order: its name 28 in 600, 16 at the sides, the focus plate; the one in use with the accent's check. */
    private static View row(Context c, String title, boolean on, Runnable pick, PopupWindow popup) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPaddingRelative(TvHomeGlass.pxi(c, 16), 0, TvHomeGlass.pxi(c, 16), 0);
        row.setFocusable(true);
        row.setClickable(true);
        TvHomeGlass.FocusPlate plate = new TvHomeGlass.FocusPlate(c, TvHomeGlass.px(c, 16));
        plate.setAlpha(0);
        row.setBackground(plate);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            row.setDefaultFocusHighlightEnabled(false);
        }
        row.setOnFocusChangeListener((v, has) -> TvHomeLook.fade(v, plate, has));
        TextView name = new TextView(c);
        name.setText(title);
        name.setTypeface(TvHomeGlass.text(c, 600, 28));
        name.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 28));
        name.setTextColor(ContextCompat.getColor(c, R.color.tvhome_text));
        name.setIncludeFontPadding(false);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView check = new ImageView(c);
        if (on) {
            check.setImageResource(R.drawable.tvhome_check);
            check.setColorFilter(TvHomeLook.accentLight(c));
        }
        int size = TvHomeGlass.pxi(c, SYMBOL);
        row.addView(check, new LinearLayout.LayoutParams(size, size));
        row.setOnClickListener(v -> pick.run());
        row.setOnKeyListener((v, key, event) -> {
            if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (event.getAction() == KeyEvent.ACTION_DOWN && key == KeyEvent.KEYCODE_DPAD_LEFT) {
                    popup.dismiss();
                }
                return true;
            }
            return false;
        });
        return row;
    }
}
