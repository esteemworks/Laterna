package com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui;

import androidx.annotation.Nullable;

/**
 * How a button row of a settings page shows in Laterna's look (the design's Settings): an icon before the name and the
 * current value at its right. Given as the option's data; other looks ignore it.
 * <p>
 * A row about a color shows it, as on the launcher: a disc of its tones before the name ({@link #swatch}), or a small one
 * before the value ({@link #valueSwatch()}). A row of a choice says so with {@link #chosen()}: a check instead of the
 * chevron. The methods are asked on every bind, so a page shows what is true when it comes back.
 */
public class RowLook {
    public final int icon;
    @Nullable
    public final CharSequence value;
    /** Light, strong and deep tone of the color the row is about, shown as a disc before the name; null for none. */
    @Nullable
    public final int[] swatch;

    public RowLook(int icon, @Nullable CharSequence value) {
        this(icon, value, null);
    }

    public RowLook(int icon, @Nullable CharSequence value, @Nullable int[] swatch) {
        this.icon = icon;
        this.value = value;
        this.swatch = swatch;
    }

    /** The value at the right. */
    @Nullable
    public CharSequence value() {
        return value;
    }

    /** Words below the name, soft; null for none. */
    @Nullable
    public CharSequence words() {
        return null;
    }

    /** Tones of a small disc before the value; null for none. */
    @Nullable
    public int[] valueSwatch() {
        return null;
    }

    /** A picture before the name instead of {@link #icon}: a Drawable of the tv module (a player button's symbol). */
    @Nullable
    public Object picture() {
        return null;
    }

    /** Whether the row leads on to a page (chevron). By default every row that is not one of a choice. */
    public boolean leadsOn() {
        return chosen() == null;
    }

    /** Null: the row leads on (chevron). True or false: the row is one of a choice, checked when chosen. */
    @Nullable
    public Boolean chosen() {
        return null;
    }

    /** Width and height of the picture in the design's px when it is no symbol of 36 (a video's thumbnail); null for a symbol. */
    @Nullable
    public int[] pictureSize() {
        return null;
    }

    /** A notice instead of a row: the picture in a disc, the name and the words centred, nothing to press (an empty sheet). */
    public boolean notice() {
        return false;
    }

    /** What holding OK on the row does, its menu; null for nothing. */
    @Nullable
    public Runnable held() {
        return null;
    }
}
