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
 * Keeps the big title on the section shown. The rail itself is the section list, closed (TvHomeMenu).
 */
public final class TvHomeRail {
    private TvHomeRail() {
    }

    /** Null while the look is off. */
    @Nullable
    public static TvHomeRail attach(ViewGroup root) {
        return TvHomeLook.isOn(root.getContext()) ? new TvHomeRail() : null;
    }

    /** The big title names the chosen section and stands aside while the list is open. */
    public void update(ObjectAdapter sections, int selected, boolean showingHeaders, @Nullable View titleView) {
        int count = sections.size();
        if (titleView != null && selected >= 0 && selected < count && sections.get(selected) instanceof PageRow) {
            TvHomeLook.sectionTitle(titleView, ((PageRow) sections.get(selected)).getHeaderItem().getName());
        }
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    /** The current section's tile: the accent over its own soft glow, the launcher's lit point. */
    /** The tile stands this far in from the icon's 72 on each side: 56, the account picture's size. */
    static final int TILE_INSET = 8;

    static android.graphics.drawable.Drawable railOn(Context context) {
        // The launcher's focus glow, drawn small enough for a tile of the rail (the large one skips small shapes).
        final TvHomeGlass.SoftShadow glow = new TvHomeGlass.SoftShadow(TvHomeGlass.px(context, 12), TvHomeGlass.px(context, 18),
                TvHomeGlass.px(context, 6), 0.6f, TvHomeGlass.of(context).focusGlow | 0xFF000000);
        final android.graphics.Paint fill = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        fill.setColor(TvHomeLook.underWhite(TvHomeLook.accent(context))); // white symbol on it stays legible
        // As big as the account's picture above it (56 in the row's 72), so that it sits with the name beside it.
        final float radius = TvHomeGlass.px(context, 16);
        final float inset = TvHomeGlass.px(context, TILE_INSET);
        return new android.graphics.drawable.Drawable() {
            private int mAlpha = 255;

            @Override
            public void draw(@androidx.annotation.NonNull android.graphics.Canvas canvas) {
                if (mAlpha == 0) {
                    return;
                }
                android.graphics.Rect b = getBounds();
                glow.draw(canvas, b.left + inset, b.top + inset, b.right - inset, b.bottom - inset, mAlpha / 255f);
                canvas.drawRoundRect(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset, radius, radius, fill);
            }

            @Override
            public void setAlpha(int alpha) {
                if (alpha != mAlpha) {
                    mAlpha = alpha;
                    fill.setAlpha(alpha);
                    invalidateSelf();
                }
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
