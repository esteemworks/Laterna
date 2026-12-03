package com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui;

import androidx.annotation.Nullable;

/**
 * How a button row of a settings page shows in Laterna's look (the design's Settings): an icon before the name and the
 * current value at its right. Given as the option's data; other looks ignore it.
 */
public final class RowLook {
    public final int icon;
    @Nullable
    public final CharSequence value;

    public RowLook(int icon, @Nullable CharSequence value) {
        this.icon = icon;
        this.value = value;
    }
}
