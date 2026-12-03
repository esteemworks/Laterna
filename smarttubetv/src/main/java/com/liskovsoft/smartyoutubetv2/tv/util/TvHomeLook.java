package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.graphics.Outline;
import android.os.Build.VERSION;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.ImageCardView;
import androidx.leanback.widget.ListRowPresenter;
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
        }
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
