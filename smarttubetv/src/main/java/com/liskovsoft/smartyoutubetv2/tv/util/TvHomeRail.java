package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.annotation.Nullable;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ObjectAdapter;
import androidx.leanback.widget.PageRow;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.SectionHeaderItem;

/**
 * The slim rail of section icons at the left edge while the section list is closed, as in the design (Home).
 * It only shows where you are: it takes no focus, and pressing left opens the real section list over it.
 */
public final class TvHomeRail {
    private static final float SOFT_ALPHA = 0.72f;
    private final LinearLayout mRail;

    private TvHomeRail(LinearLayout rail) {
        mRail = rail;
    }

    /** Adds the rail to the browse screen. Null while the look is off. */
    @Nullable
    public static TvHomeRail attach(ViewGroup root) {
        Context context = root.getContext();
        if (!TvHomeLook.isOn(context)) {
            return null;
        }
        LinearLayout rail = new LinearLayout(context);
        rail.setId(R.id.tvhome_rail);
        rail.setOrientation(LinearLayout.VERTICAL);
        rail.setGravity(Gravity.CENTER_HORIZONTAL);
        rail.setFocusable(false);
        rail.setVisibility(View.INVISIBLE);
        // Above the cards: focused cards and settings tiles carry an elevation of their own.
        rail.setElevation(dp(context, 16));
        int edge = dp(context, 20);
        rail.setPadding(0, dp(context, 12), 0, dp(context, 12));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                context.getResources().getDimensionPixelSize(R.dimen.tvhome_rail_width), ViewGroup.LayoutParams.MATCH_PARENT);
        params.setMargins(context.getResources().getDimensionPixelSize(R.dimen.tvhome_rail_margin), edge, 0, edge);
        root.addView(rail, params);
        TvHomeLook.floatingGlass(rail, 48);
        return new TvHomeRail(rail);
    }

    /** The list opens over the rail. */
    public void hide(@Nullable View titleView) {
        mRail.setVisibility(View.INVISIBLE);
        TvHomeLook.sectionTitleAside(titleView, true);
    }

    /**
     * Draws the rail for the current sections, the chosen one as a tile in the accent, Settings at the bottom.
     * Also puts the section's name into the big title.
     */
    public void update(ObjectAdapter sections, int selected, boolean showingHeaders, @Nullable View titleView) {
        Context context = mRail.getContext();
        mRail.removeAllViews();
        int count = sections.size();
        if (count == 0) {
            return;
        }
        int available = context.getResources().getDisplayMetrics().heightPixels - dp(context, 40) - mRail.getPaddingTop()
                - mRail.getPaddingBottom();
        int pitch = Math.min(dp(context, 37), available / count);
        int tile = Math.min(dp(context, 30), pitch - dp(context, 2));
        int inset = Math.max(0, (tile - dp(context, 16)) / 2);

        for (int i = 0; i < count; i++) {
            Object item = sections.get(i);
            if (!(item instanceof PageRow)) {
                continue;
            }
            HeaderItem header = ((PageRow) item).getHeaderItem();
            int icon = header instanceof SectionHeaderItem ? ((SectionHeaderItem) header).getResId() : 0;
            if (icon <= 0) {
                icon = R.drawable.icon_pin;
            }
            if (icon == R.drawable.icon_settings && i == count - 1) {
                mRail.addView(new View(context), new LinearLayout.LayoutParams(1, 0, 1f));
            }
            ImageView view = new ImageView(context);
            view.setImageResource(icon);
            view.setScaleType(ImageView.ScaleType.FIT_CENTER);
            view.setPadding(inset, inset, inset, inset);
            if (i == selected) {
                // The current section as the launcher's lit point: a tile in the accent over its own soft glow.
                view.setBackground(railOn(context));
                mRail.setClipChildren(false);
                mRail.setClipToPadding(false);
            } else {
                view.setAlpha(SOFT_ALPHA);
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(tile, tile);
            params.topMargin = pitch - tile;
            mRail.addView(view, params);
        }
        TvHomeLook.currentSection(selected);
        mRail.setVisibility(showingHeaders ? View.INVISIBLE : View.VISIBLE);
        TvHomeLook.sectionTitleAside(titleView, showingHeaders);

        if (titleView != null && selected >= 0 && selected < count && sections.get(selected) instanceof PageRow) {
            TvHomeLook.sectionTitle(titleView, ((PageRow) sections.get(selected)).getHeaderItem().getName());
        }
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static android.graphics.drawable.Drawable railOn(Context context) {
        // The launcher's focus glow, drawn small enough for a tile of the rail (the large one skips small shapes).
        final TvHomeGlass.SoftShadow glow = new TvHomeGlass.SoftShadow(TvHomeGlass.px(context, 12), TvHomeGlass.px(context, 18),
                TvHomeGlass.px(context, 3), 0.7f, TvHomeGlass.FOCUS_GLOW | 0xFF000000);
        final android.graphics.Paint fill = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        fill.setColor(androidx.core.content.ContextCompat.getColor(context, R.color.tvhome_accent));
        final float radius = TvHomeGlass.px(context, 20);
        return new android.graphics.drawable.Drawable() {
            @Override
            public void draw(@androidx.annotation.NonNull android.graphics.Canvas canvas) {
                android.graphics.Rect b = getBounds();
                glow.draw(canvas, b.left, b.top, b.right, b.bottom, 1f);
                canvas.drawRoundRect(b.left, b.top, b.right, b.bottom, radius, radius, fill);
            }

            @Override
            public void setAlpha(int alpha) {
                fill.setAlpha(alpha);
            }

            @Override
            public void setColorFilter(@androidx.annotation.Nullable android.graphics.ColorFilter filter) {
                fill.setColorFilter(filter);
            }

            @Override
            public int getOpacity() {
                return android.graphics.PixelFormat.TRANSLUCENT;
            }
        };
    }
}
