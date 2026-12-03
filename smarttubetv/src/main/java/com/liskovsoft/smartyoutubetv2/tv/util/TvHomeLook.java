package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.os.Build.VERSION;
import android.view.View;
import androidx.core.content.ContextCompat;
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

    /** Text on a focused card stays light: the card gets a ring, not a light block. */
    public static int selectedTextColor(Context context, int fallback) {
        return isOn(context) ? ContextCompat.getColor(context, R.color.tvhome_text) : fallback;
    }

    /** A light ring around a focused card, as on the launcher's shelf. */
    public static void ringOnFocus(View card) {
        if (VERSION.SDK_INT >= 23 && isOn(card.getContext())) {
            card.setForeground(ContextCompat.getDrawable(card.getContext(), R.drawable.tvhome_card_ring));
        }
    }
}
