package com.liskovsoft.smartyoutubetv2.common.prefs;

/**
 * What the notch can show beside its time, in the player and in the overview, and how older choices are carried over.
 * Plain Java without Android, so the rules can be tested on their own (TvHomeNotchTest).
 * <p>
 * Since the notch shows app-wide (10.12.2026), the date is no longer a thing beside the time but a switch of the clock in
 * the notch's middle: a side that showed the date shows nothing and the switch turns on.
 */
public final class NotchSlots {
    public static final int OFF = 0;
    public static final int CHANNEL = 1;
    public static final int RING = 2;
    public static final int TIME_LEFT = 3;
    public static final int ENDS = 4;
    public static final int LIKES = 5;
    public static final int CHAPTER = 6;
    /** Only in choices made before 10.12.2026: the date now stands beside the time in the middle. */
    public static final int DATE = 7;
    /** In the overview: the focused card's channel, its picture, name and subscribers. */
    public static final int CARD_CHANNEL = 8;
    /** In the overview: what the focused card does not say about its video: likes and dislikes, a live's time and viewers. */
    public static final int CARD_DETAILS = 9;

    /** The choices in the player, in the order of the settings. */
    public static final int[] PLAYER = {OFF, CHANNEL, RING, TIME_LEFT, ENDS, LIKES, CHAPTER};
    /** The choices in the overview. */
    public static final int[] BROWSE = {OFF, CARD_CHANNEL, CARD_DETAILS};

    /** How long a card's facts stay in the overview's notch: for as long as the card has the focus. */
    public static final int HOLD_FOCUS = 0;
    /** The choices for how long a card's facts stay, in seconds, in the order of the settings; last the focus. */
    public static final int[] HOLD = {3, 5, 7, 10, HOLD_FOCUS};

    /** The version of the notch's settings; 2 since the date became the clock's switch. */
    public static final int VERSION = 2;

    private NotchSlots() {
    }

    /**
     * The player's sides and the date switch as they are after the move: {left, right, date (1 on, 0 off)}. A side that
     * showed the date shows nothing, and the date shows in the middle instead.
     */
    public static int[] migrate(int left, int right, boolean date) {
        boolean dateOn = date || left == DATE || right == DATE;
        return new int[] {valid(left == DATE ? OFF : left, PLAYER), valid(right == DATE ? OFF : right, PLAYER), dateOn ? 1 : 0};
    }

    /** How long a card's facts stay, as chosen, when it is one of the choices; else for as long as the card has the focus. */
    public static int hold(int seconds) {
        for (int choice : HOLD) {
            if (choice == seconds) {
                return seconds;
            }
        }
        return HOLD_FOCUS;
    }

    /** The item when it is one of the choices, else off. */
    public static int valid(int item, int[] choices) {
        for (int choice : choices) {
            if (choice == item) {
                return item;
            }
        }
        return OFF;
    }
}
