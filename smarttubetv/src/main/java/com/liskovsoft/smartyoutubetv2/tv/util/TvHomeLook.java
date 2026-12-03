package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.graphics.Outline;
import android.os.Build.VERSION;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.leanback.app.BrandedSupportFragment;
import androidx.leanback.widget.SearchOrbView;
import androidx.leanback.widget.ImageCardView;
import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.RowHeaderPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The look of the TV Home launcher, laid over SmartTube's own views (Laterna).
 * Everything that differs from SmartTube goes through here, so updates from SmartTube touch few lines.
 */
public final class TvHomeLook {
    private TvHomeLook() {
    }

    /** True while the color scheme "TV Home" is chosen. */
    public static boolean isOn(Context context) {
        return MainUIData.instance(context).getColorScheme().nameResId == R.string.color_scheme_tv_home;
    }

    /** Rows without the shadow box behind a focused card: the card has its ring, and its text stands free. */
    public static void styleRows(ListRowPresenter rows, Context context) {
        if (isOn(context)) {
            rows.setShadowEnabled(false);
            // Row titles stay fully white: Leanback fades them unless their row is selected, and SmartTube's rows
            // never report a selection, so they stayed grey for good.
            rows.setHeaderPresenter(new RowHeaderPresenter() {
                @Override
                protected void onSelectLevelChanged(ViewHolder holder) {
                    holder.view.setAlpha(1f);
                }
            });
        }
    }

    /** The line below a card's title (channel, age) in the soft text color of the launcher. */
    public static int softTextColor(Context context, int fallback) {
        return isOn(context) ? ContextCompat.getColor(context, R.color.tvhome_text_soft) : fallback;
    }

    /**
     * The rows sit on a shelf of glass, as on the launcher. The shelf is drawn behind the list and stays put while the
     * rows scroll. Not blurred live: the TCL has 1.4 GB.
     */
    public static void shelf(View rows) {
        if (rows != null && isOn(rows.getContext())) {
            rows.setBackgroundResource(R.drawable.tvhome_shelf);
        }
    }

    /** The round buttons at the top in dark glass; only the focused one lights up in the accent. */
    public static SearchOrbView.Colors orbColors(Context context, int iconColor) {
        return new SearchOrbView.Colors(ContextCompat.getColor(context, R.color.tvhome_orb),
                ContextCompat.getColor(context, R.color.tvhome_accent), iconColor);
    }

    public static void styleSearch(BrandedSupportFragment browse, Context context) {
        if (isOn(context)) {
            browse.setSearchAffordanceColors(orbColors(context, ContextCompat.getColor(context, R.color.tvhome_text)));
        }
    }

    /** Account in glass, the clock on a pill of glass without the old text shadow, as in the design. */
    public static void styleTitle(SearchOrbView account, TextView clock, TextView date) {
        Context context = clock.getContext();
        if (!isOn(context)) {
            return;
        }
        account.setOrbColors(orbColors(context, account.getOrbColors().iconColor));
        for (TextView text : new TextView[] {clock, date}) {
            text.setShadowLayer(0, 0, 0, 0);
        }
        View pill = (View) clock.getParent();
        pill.setBackgroundResource(R.drawable.tvhome_pill);
        int h = context.getResources().getDimensionPixelSize(R.dimen.tvhome_pill_padding_h);
        int v = context.getResources().getDimensionPixelSize(R.dimen.tvhome_pill_padding_v);
        pill.setPadding(h, v, h, v);
    }

    /** Text on a focused card stays light: the card gets a ring, not a light block. */
    public static int selectedTextColor(Context context, int fallback) {
        return isOn(context) ? ContextCompat.getColor(context, R.color.tvhome_text) : fallback;
    }

    /**
     * A light ring around the picture of a focused card, as on the launcher's shelf. The picture gets round corners of
     * its own, because the text below it no longer sits on a block. The ring goes on the picture and not on the card:
     * Leanback replaces the card's foreground with its dimming color.
     */
    public static void ringOnFocus(ImageCardView card) {
        if (VERSION.SDK_INT < 23 || !isOn(card.getContext())) {
            return;
        }
        ImageView picture = card.getMainImageView();
        final float radius = card.getResources().getDimension(R.dimen.lb_rounded_rect_corner_radius);
        picture.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        picture.setClipToOutline(true);
        picture.setForeground(ContextCompat.getDrawable(card.getContext(), R.drawable.tvhome_card_ring));
    }
}
