package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.leanback.app.HeadersSupportFragment;
import androidx.leanback.widget.ItemBridgeAdapter;
import androidx.leanback.widget.ObjectAdapter;
import androidx.leanback.widget.Row;
import androidx.leanback.widget.VerticalGridView;

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.lang.ref.WeakReference;
import java.util.List;

/**
 * A menu of plain actions beside the thing it is about, as the launcher's context menus (kit stylesheet, "Menu and
 * context menu"): glass with its sheen, radius 24, 480 wide, 8 inside, the thing's name on top with the family line,
 * then the rows of 72 with their symbols. It opens 16 right of the drawer, level with the entry, never nearer than 40 to
 * the screen's edge. SmartTube still decides what the menu holds (SectionMenuPresenter); only its shape changes, instead
 * of the large sheet from the right (Leon, 10.12.2026: "dass es auch so aussieht wie ein Kontextmenü davon und nicht ein
 * großes Menü, was von rechts reinkommt"). A menu that holds more than plain actions still opens as the sheet.
 */
public final class TvHomeContextMenu implements AppDialogPresenter.Anchored {
    private static final TvHomeContextMenu HOST = new TvHomeContextMenu();
    private static final int WIDTH = 480;
    private static final int INSET = 8;
    private static final int ROW = 72;
    private static final int APART = 16;
    private static final int EDGE = 40;

    private static WeakReference<View> sAnchor = new WeakReference<>(null);
    /** Shows the same menu again beside its thing once that has moved (a section moved up or down). */
    private static Runnable sAgain;
    /** The action to hold the focus when the menu is shown again: the one just used. */
    private static CharSequence sFocus;

    private PopupWindow mShown;
    private Runnable mOnFinish;

    private TvHomeContextMenu() {
    }

    /** The menu of a drawer entry: [show] asks SmartTube for it, which then opens here beside the entry. */
    public static void section(HeadersSupportFragment headers, long sectionId, Runnable show) {
        AppDialogPresenter.sAnchored = HOST;
        View entry = entryOf(headers, sectionId);
        if (entry == null) {
            show.run();
            return;
        }
        sAnchor = new WeakReference<>(entry);
        sFocus = null;
        sAgain = () -> again(headers, sectionId, show, 6);
        AppDialogPresenter.anchorNext();
        show.run();
    }

    /** After a move the list is built anew: the focus goes to the entry where it is now, and the menu beside it. */
    private static void again(HeadersSupportFragment headers, long sectionId, Runnable show, int tries) {
        VerticalGridView list = headers.getVerticalGridView();
        int at = positionOf(headers, sectionId);
        if (list == null || at < 0) {
            sFocus = null;
            return;
        }
        if (list.getSelectedPosition() != at) {
            headers.setSelectedPosition(at);
        }
        list.post(() -> {
            View entry = entryOf(headers, sectionId);
            if (entry == null || entry.getHeight() == 0) {
                if (tries > 0) {
                    again(headers, sectionId, show, tries - 1);
                } else {
                    sFocus = null;
                }
                return;
            }
            entry.requestFocus();
            sAnchor = new WeakReference<>(entry);
            AppDialogPresenter.anchorNext();
            show.run();
        });
    }

    private static View entryOf(HeadersSupportFragment headers, long sectionId) {
        VerticalGridView list = headers != null ? headers.getVerticalGridView() : null;
        if (list == null) {
            return null;
        }
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            androidx.recyclerview.widget.RecyclerView.ViewHolder holder = list.getChildViewHolder(child);
            if (holder instanceof ItemBridgeAdapter.ViewHolder) {
                Object item = ((ItemBridgeAdapter.ViewHolder) holder).getItem();
                if (item instanceof Row && ((Row) item).getHeaderItem() != null
                        && ((Row) item).getHeaderItem().getId() == sectionId) {
                    return child;
                }
            }
        }
        return null;
    }

    private static int positionOf(HeadersSupportFragment headers, long sectionId) {
        ObjectAdapter adapter = headers.getAdapter();
        if (adapter == null) {
            return -1;
        }
        for (int i = 0; i < adapter.size(); i++) {
            Object item = adapter.get(i);
            if (item instanceof Row && ((Row) item).getHeaderItem() != null && ((Row) item).getHeaderItem().getId() == sectionId) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean show(CharSequence title, List<OptionCategory> categories, Runnable onFinish) {
        View anchor = sAnchor.get();
        if (anchor == null || !anchor.isAttachedToWindow() || categories == null || categories.isEmpty()) {
            return false;
        }
        for (OptionCategory category : categories) {
            if (category.type != OptionCategory.TYPE_SINGLE_BUTTON || category.options == null || category.options.size() != 1) {
                return false;
            }
        }
        close();
        Context c = anchor.getContext();
        FrameLayout screen = new FrameLayout(c);
        LinearLayout panel = new LinearLayout(c);
        panel.setOrientation(LinearLayout.VERTICAL);
        int inset = TvHomeGlass.pxi(c, INSET);
        panel.setPadding(inset, inset, inset, inset);
        float radius = TvHomeGlass.px(c, 24);
        panel.setBackground(TvHomeGlass.glass(panel, radius, TvHomeGlass.GLASS_MENU, true,
                TvHomeGlass.SoftShadow.floating(c, radius), 0, 0, 0, 0));
        if (title != null && title.length() > 0) {
            // The thing's name, 30 in 800, and the family line under it: 16 in, 10 above, 20 below.
            TextView head = new TextView(c);
            head.setText(title);
            head.setTypeface(TvHomeGlass.display(c, 800, 100));
            head.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 30));
            head.setTextColor(ContextCompat.getColor(c, R.color.tvhome_text));
            head.setIncludeFontPadding(false);
            head.setSingleLine(true);
            TvHomeTicker.whileShown(head);
            head.setEllipsize(android.text.TextUtils.TruncateAt.END);
            head.setGravity(Gravity.BOTTOM);
            head.setPaddingRelative(TvHomeGlass.pxi(c, 16), 0, TvHomeGlass.pxi(c, 16), 0);
            panel.addView(head, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, TvHomeGlass.pxi(c, 56) - inset));
            View line = new View(c);
            android.graphics.drawable.GradientDrawable stroke = new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[] {TvHomeLook.accentLight(c), TvHomeLook.accent(c)});
            stroke.setCornerRadius(TvHomeGlass.px(c, 2));
            line.setBackground(stroke);
            LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(TvHomeGlass.pxi(c, 48), TvHomeGlass.pxi(c, 4));
            lineParams.setMarginStart(TvHomeGlass.pxi(c, 16));
            lineParams.topMargin = TvHomeGlass.pxi(c, 10);
            lineParams.bottomMargin = TvHomeGlass.pxi(c, 20) - inset;
            panel.addView(line, lineParams);
        }
        PopupWindow popup = new PopupWindow(screen, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, true);
        View first = null;
        View focus = null;
        for (OptionCategory category : categories) {
            OptionItem option = category.options.get(0);
            View row = row(c, option, popup);
            panel.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, TvHomeGlass.pxi(c, ROW)));
            if (first == null) {
                first = row;
            }
            if (sFocus != null && android.text.TextUtils.equals(sFocus, option.getTitle())) {
                focus = row;
            }
        }
        sFocus = null;
        // Beside the drawer, level with the entry; never nearer than 40 to the screen's foot.
        int width = TvHomeGlass.pxi(c, WIDTH);
        panel.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED);
        int[] at = new int[2];
        anchor.getLocationOnScreen(at);
        int screenH = anchor.getRootView().getHeight();
        int edge = TvHomeGlass.pxi(c, EDGE);
        int top = Math.max(edge, Math.min(at[1] - inset, screenH - edge - panel.getMeasuredHeight()));
        FrameLayout.LayoutParams place = new FrameLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        place.leftMargin = TvHomeGlass.pxi(c, TvHomeMenu.OPEN + APART);
        place.topMargin = top;
        screen.addView(panel, place);
        screen.setClipChildren(false);

        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setAnimationStyle(0);
        popup.setOnDismissListener(() -> {
            if (mShown == popup) {
                mShown = null;
                Runnable finish = mOnFinish;
                mOnFinish = null;
                if (finish != null) {
                    finish.run();
                }
            }
        });
        mShown = popup;
        mOnFinish = onFinish;
        popup.showAtLocation(anchor.getRootView(), Gravity.NO_GRAVITY, 0, 0);
        View start = focus != null ? focus : first;
        if (start != null) {
            start.requestFocus();
        }
        return true;
    }

    /** One action: its symbol 32 in the soft text colour, 20 to its name 28, 16 at the sides, the focus plate. */
    private View row(Context c, OptionItem option, PopupWindow popup) {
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
        int symbol = TvHomeMenuLook.symbol(c, option.getTitle());
        ImageView icon = new ImageView(c);
        if (symbol != 0) {
            icon.setImageResource(symbol);
        }
        icon.setColorFilter(ContextCompat.getColor(c, R.color.tvhome_text_soft));
        int size = TvHomeGlass.pxi(c, 32);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(size, size);
        iconParams.setMarginEnd(TvHomeGlass.pxi(c, 20));
        row.addView(icon, iconParams);
        TextView name = new TextView(c);
        name.setText(option.getTitle());
        name.setTypeface(TvHomeGlass.text(c, 600, 28));
        name.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 28));
        name.setTextColor(ContextCompat.getColor(c, R.color.tvhome_text));
        name.setIncludeFontPadding(false);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.setOnClickListener(v -> {
            sFocus = option.getTitle();
            option.onSelect(true);
            if (mShown == popup) {
                // Still open: the action changed the thing (a move); the menu goes with it.
                Runnable again = sAgain;
                popup.dismiss();
                if (again != null) {
                    again.run();
                } else {
                    sFocus = null;
                }
            } else {
                sFocus = null;
            }
        });
        // Left goes back to the drawer; right leads nowhere.
        row.setOnKeyListener((v, key, event) -> {
            if (key == KeyEvent.KEYCODE_DPAD_LEFT) {
                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                    popup.dismiss();
                }
                return true;
            }
            return key == KeyEvent.KEYCODE_DPAD_RIGHT;
        });
        return row;
    }

    @Override
    public boolean close() {
        if (mShown == null) {
            return false;
        }
        mShown.dismiss();
        return true;
    }
}
