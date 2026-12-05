package com.liskovsoft.smartyoutubetv2.common.app.presenters.service;

import android.content.Context;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.R;

/**
 * Laterna's first menu, on a fresh install: what one watches oneself first (Home, Subscriptions, History, Playlists,
 * Channels, Music), the browsing sections (Shorts, Kids, Sports, Live, Gaming, News) off until switched on under
 * Settings, Sections. A menu someone has already arranged stays as it is.
 */
final class LaternaSections {
    private static final int[] FIRST = {
            MediaGroup.TYPE_HOME,
            MediaGroup.TYPE_SUBSCRIPTIONS,
            MediaGroup.TYPE_HISTORY,
            MediaGroup.TYPE_USER_PLAYLISTS,
            MediaGroup.TYPE_CHANNEL_UPLOADS,
            MediaGroup.TYPE_MUSIC,
            MediaGroup.TYPE_SETTINGS
    };

    private LaternaSections() {
    }

    /** True if this is Laterna and its first menu is set; SmartTube's own first menu otherwise. */
    static boolean first(Context context, SidebarService sidebar) {
        if (!context.getResources().getBoolean(R.bool.laterna)) {
            return false;
        }
        for (int section : FIRST) {
            sidebar.enableSection(section, true);
        }
        return true;
    }
}
