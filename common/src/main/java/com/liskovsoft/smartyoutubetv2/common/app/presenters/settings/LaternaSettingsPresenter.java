package com.liskovsoft.smartyoutubetv2.common.app.presenters.settings;

import android.content.Context;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.RowLook;
import com.liskovsoft.smartyoutubetv2.common.misc.AppDataSourceManager;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData;
import com.liskovsoft.smartyoutubetv2.common.prefs.NotchSlots;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;

import java.util.ArrayList;
import java.util.List;

/**
 * Laterna's page of the settings: the look's background, accent, glass and motion. A change shows as soon as the screen
 * behind the settings is back in front: it builds itself anew in the new look (TvHomeLook.restyle), no restart of the app.
 */
public class LaternaSettingsPresenter extends BasePresenter<Void> {
    private final LaternaData mData;

    private LaternaSettingsPresenter(Context context) {
        super(context);
        mData = LaternaData.instance(context);
    }

    public static LaternaSettingsPresenter instance(Context context) {
        return new LaternaSettingsPresenter(context);
    }

    /**
     * Everything one can set, from the gear at the top right, as the launcher's settings: Laterna at the top, a page
     * like the others, without a value; then, set apart under their own heading, SmartTube's pages as the settings grid listed
     * them, each with its icon. Each row opens its page on the same sheet, back returns here.
     */
    public void showAll() {
        AppDialogPresenter settings = AppDialogPresenter.instance(getContext());
        String laterna = getContext().getString(R.string.laterna_settings);
        settings.appendSingleButton(UiOptionItem.from(laterna, null, option -> show(), false,
                new RowLook(R.drawable.settings_laterna, null)));
        settings.appendCategory(OptionCategory.header(getContext().getString(R.string.laterna_group_smarttube)));
        for (SettingsItem item : AppDataSourceManager.instance().getSettingItems(getContext())) {
            if (laterna.contentEquals(item.title)) {
                continue;
            }
            settings.appendSingleButton(UiOptionItem.from(item.title, null, option -> item.onClick.run(), false,
                    new RowLook(item.imageResId, null)));
        }
        settings.showDialog(getContext().getString(R.string.header_settings));
    }

    /** Laterna's page: the look (background, accent and glass), then motion as a switch. */
    public void show() {
        AppDialogPresenter settings = AppDialogPresenter.instance(getContext());
        settings.appendCategory(OptionCategory.header(getContext().getString(R.string.laterna_group_look)));
        appendMode(settings);
        appendBackground(settings);
        appendAccent(settings);
        appendGlass(settings);
        // The notch shows on every screen, not only in the player (Leon, 11.12.2026): with the look, its page parted
        // into the player and the overview.
        appendNotch(settings);
        settings.appendSingleSwitch(UiOptionItem.from(getContext().getString(R.string.laterna_channel_banner), option -> {
            if (option.isSelected() != LaternaData.channelBanner()) {
                mData.setChannelBanner(option.isSelected());
            }
        }, LaternaData.channelBanner()));
        settings.appendCategory(OptionCategory.header(getContext().getString(R.string.laterna_motion)));
        appendMotion(settings);
        settings.appendCategory(OptionCategory.header(getContext().getString(R.string.laterna_group_player)));
        appendBar(settings);
        // The remote's YouTube button opens Laterna (LaternaYouTubeKey): its own page, off until switched on.
        settings.appendCategory(OptionCategory.header(getContext().getString(R.string.laterna_group_remote)));
        settings.appendSingleButton(UiOptionItem.from(getContext().getString(R.string.laterna_key), option ->
                LaternaKeySettingsPresenter.instance(getContext()).show(), false, new RowLook(0, null) {
                    @Override
                    public CharSequence value() {
                        return LaternaKeySettingsPresenter.instance(getContext()).value();
                    }
                }));
        // Without the family's manager Laterna updates itself; with it, the manager does, and this switch would say nothing.
        if (!com.liskovsoft.smartyoutubetv2.common.utils.LaternaFamily.managerInstalled(getContext())) {
            settings.appendCategory(OptionCategory.header(getContext().getString(R.string.laterna_group_updates)));
            settings.appendSingleSwitch(UiOptionItem.from(getContext().getString(R.string.laterna_update_auto), option -> {
                if (option.isSelected() != mData.autoUpdate()) {
                    mData.setAutoUpdate(option.isSelected());
                }
            }, mData.autoUpdate()));
        }
        settings.showDialog(getContext().getString(R.string.laterna_settings));
    }

    /** The player's buttons that can stand in the bar, in the bar's order; play, back and next always do. */
    private static final int[][] BAR_BUTTONS = {
            {R.string.action_like, PlayerTweaksData.PLAYER_BUTTON_LIKE},
            {R.string.action_dislike, PlayerTweaksData.PLAYER_BUTTON_DISLIKE},
            {R.string.action_channel, PlayerTweaksData.PLAYER_BUTTON_OPEN_CHANNEL},
            {R.string.action_subtitles, PlayerTweaksData.PLAYER_BUTTON_SUBTITLES},
            {R.string.playback_settings, PlayerTweaksData.PLAYER_BUTTON_HIGH_QUALITY},
            {R.string.action_video_speed, PlayerTweaksData.PLAYER_BUTTON_VIDEO_SPEED},
            {R.string.action_repeat_mode, PlayerTweaksData.PLAYER_BUTTON_REPEAT_MODE},
            {R.string.action_playlist_add, PlayerTweaksData.PLAYER_BUTTON_ADD_TO_PLAYLIST},
            {R.string.action_subscribe, PlayerTweaksData.PLAYER_BUTTON_SUBSCRIBE},
            {R.string.action_search, PlayerTweaksData.PLAYER_BUTTON_SEARCH},
            {R.string.action_video_info, PlayerTweaksData.PLAYER_BUTTON_VIDEO_INFO},
            {R.string.action_playback_queue, PlayerTweaksData.PLAYER_BUTTON_PLAYBACK_QUEUE},
            {R.string.run_in_background, PlayerTweaksData.PLAYER_BUTTON_PIP},
            {R.string.screen_dimming, PlayerTweaksData.PLAYER_BUTTON_SCREEN_DIMMING},
            {R.string.share_link, PlayerTweaksData.PLAYER_BUTTON_SHARE},
            {R.string.content_block_provider, PlayerTweaksData.PLAYER_BUTTON_CONTENT_BLOCK},
            {R.string.seek_interval, PlayerTweaksData.PLAYER_BUTTON_SEEK_INTERVAL},
            {R.string.action_video_zoom, PlayerTweaksData.PLAYER_BUTTON_VIDEO_ZOOM},
            {R.string.video_rotate, PlayerTweaksData.PLAYER_BUTTON_VIDEO_ROTATE},
            {R.string.video_flip, PlayerTweaksData.PLAYER_BUTTON_VIDEO_FLIP},
            {R.string.action_sound_off, PlayerTweaksData.PLAYER_BUTTON_SOUND_OFF},
            {R.string.auto_frame_rate, PlayerTweaksData.PLAYER_BUTTON_AFR},
            {R.string.action_debug_info, PlayerTweaksData.PLAYER_BUTTON_VIDEO_STATS},
    };

    /**
     * The bar's and the notch's pages from where they act, the player's More: a setting is reachable where it changes
     * something, not only from the settings (Kit: settings where they act).
     */
    public void openBar() {
        showBar();
    }

    public void openNotch() {
        showNotch();
    }

    /** What the bar's row says: how many buttons stand in it. */
    public String barValue() {
        return getContext().getString(R.string.laterna_bar_count, barCount());
    }

    /** What the notch's row says: where it shows, the player, the overview or both, or Off. */
    public String notchValue() {
        boolean player = PlayerData.instance(getContext()).isGlobalClockEnabled();
        boolean browse = LaternaData.notchBrowse();
        return getContext().getString(player && browse ? R.string.laterna_notch_where_both : player
                ? R.string.laterna_notch_where_player : browse ? R.string.laterna_notch_where_browse : R.string.laterna_notch_off);
    }

    /** A row with how many buttons stand in the bar, leading to the page that chooses them. */
    private void appendBar(AppDialogPresenter settings) {
        settings.appendSingleButton(UiOptionItem.from(getContext().getString(R.string.laterna_bar), option -> showBar(),
                false, new RowLook(0, null) {
                    @Override
                    public CharSequence value() {
                        return barValue();
                    }
                }));
    }

    private int barCount() {
        PlayerTweaksData tweaks = PlayerTweaksData.instance(getContext());
        int count = 0;
        for (int[] button : BAR_BUTTONS) {
            if (LaternaData.inBar(button[1]) && tweaks.isPlayerButtonEnabled(button[1])) {
                count++;
            }
        }
        return count;
    }

    /**
     * The bar's page: a switch for every button the player has (SmartTube's player buttons decide which it has at all).
     * On, the button stands in the bar; off, it waits under More.
     */
    private void showBar() {
        AppDialogPresenter page = AppDialogPresenter.instance(getContext());
        PlayerTweaksData tweaks = PlayerTweaksData.instance(getContext());
        for (int[] button : BAR_BUTTONS) {
            if (!tweaks.isPlayerButtonEnabled(button[1])) {
                continue;
            }
            int flag = button[1];
            page.appendSingleSwitch(UiOptionItem.from(getContext().getString(button[0]), option -> {
                if (option.isSelected() != LaternaData.inBar(flag)) {
                    mData.setInBar(flag, option.isSelected());
                }
            }, LaternaData.inBar(flag)));
        }
        page.showDialog(getContext().getString(R.string.laterna_bar));
    }

    /** The names of what the notch can show beside its time, in the player and in the overview. */
    private int notchNameId(int item) {
        switch (item) {
            case LaternaData.NOTCH_CHANNEL:
                return R.string.laterna_notch_channel;
            case LaternaData.NOTCH_RING:
                return R.string.laterna_notch_ring;
            case LaternaData.NOTCH_TIME_LEFT:
                return R.string.laterna_notch_left_time;
            case LaternaData.NOTCH_ENDS:
                return R.string.laterna_notch_ends;
            case LaternaData.NOTCH_LIKES:
                return R.string.laterna_notch_likes;
            case LaternaData.NOTCH_CHAPTER:
                return R.string.laterna_notch_chapter;
            case LaternaData.NOTCH_CARD_CHANNEL:
                return R.string.laterna_notch_card_channel;
            case LaternaData.NOTCH_CARD_DETAILS:
                return R.string.laterna_notch_card_details;
            default:
                return R.string.laterna_notch_off;
        }
    }

    /** A row that says what the notch shows, leading to its page (design N5). */
    private void appendNotch(AppDialogPresenter settings) {
        settings.appendSingleButton(UiOptionItem.from(getContext().getString(R.string.laterna_notch), option -> showNotch(),
                false, new RowLook(0, null) {
                    @Override
                    public CharSequence value() {
                        return notchValue();
                    }
                }));
    }

    /**
     * The notch's page: its size and whether its clock shows the date; then, in the player, whether it shows there
     * (SmartTube's clock over the video, which the notch replaces), what stands left and right of the time and the
     * progress line; in the overview, whether it shows there (it takes the time from the bar) and what stands beside
     * the time about the card with the focus and for how long; last the moments it names.
     */
    private void showNotch() {
        AppDialogPresenter page = AppDialogPresenter.instance(getContext());
        PlayerData player = PlayerData.instance(getContext());
        List<OptionItem> sizes = new ArrayList<>();
        sizes.add(UiOptionItem.from(getContext().getString(R.string.laterna_notch_normal),
                option -> mData.setNotchSmall(false), !LaternaData.notchSmall()));
        sizes.add(UiOptionItem.from(getContext().getString(R.string.laterna_notch_small),
                option -> mData.setNotchSmall(true), LaternaData.notchSmall()));
        page.appendRadioCategory(getContext().getString(R.string.laterna_notch_size), sizes);
        page.appendSingleSwitch(UiOptionItem.from(getContext().getString(R.string.laterna_notch_show_date), option -> {
            if (option.isSelected() != LaternaData.notchDate()) {
                mData.setNotchDate(option.isSelected());
            }
        }, LaternaData.notchDate()));
        page.appendCategory(OptionCategory.header(getContext().getString(R.string.laterna_notch_in_player)));
        page.appendSingleSwitch(UiOptionItem.from(getContext().getString(R.string.laterna_notch_show),
                option -> player.setGlobalClockEnabled(option.isSelected()), player.isGlobalClockEnabled()));
        page.appendRadioCategory(getContext().getString(R.string.laterna_notch_left), notchChoices(false, true));
        page.appendRadioCategory(getContext().getString(R.string.laterna_notch_right), notchChoices(false, false));
        page.appendSingleSwitch(UiOptionItem.from(getContext().getString(R.string.laterna_notch_line), option -> {
            if (option.isSelected() != LaternaData.notchLine()) {
                mData.setNotchLine(option.isSelected());
            }
        }, LaternaData.notchLine()));
        page.appendCategory(OptionCategory.header(getContext().getString(R.string.laterna_notch_in_browse)));
        page.appendSingleSwitch(UiOptionItem.from(getContext().getString(R.string.laterna_notch_show), option -> {
            if (option.isSelected() != LaternaData.notchBrowse()) {
                mData.setNotchBrowse(option.isSelected());
            }
        }, LaternaData.notchBrowse()));
        page.appendRadioCategory(getContext().getString(R.string.laterna_notch_left), notchChoices(true, true));
        page.appendRadioCategory(getContext().getString(R.string.laterna_notch_right), notchChoices(true, false));
        page.appendRadioCategory(getContext().getString(R.string.laterna_notch_hold), notchHolds());
        page.appendCategory(OptionCategory.header(getContext().getString(R.string.laterna_notch_moments)));
        page.appendSingleSwitch(UiOptionItem.from(getContext().getString(R.string.laterna_notch_chapters), option -> {
            if (option.isSelected() != LaternaData.notchChapters()) {
                mData.setNotchChapters(option.isSelected());
            }
        }, LaternaData.notchChapters()));
        page.showDialog(getContext().getString(R.string.laterna_notch));
    }

    /** How long the card's facts stay in the overview's notch: some seconds, or while the card has the focus. */
    private List<OptionItem> notchHolds() {
        List<OptionItem> options = new ArrayList<>();
        for (int seconds : NotchSlots.HOLD) {
            String name = seconds == NotchSlots.HOLD_FOCUS ? getContext().getString(R.string.laterna_notch_hold_focus)
                    : getContext().getString(R.string.laterna_notch_hold_seconds, seconds);
            options.add(UiOptionItem.from(name, option -> mData.setNotchBrowseHold(seconds),
                    seconds == LaternaData.notchBrowseHold()));
        }
        return options;
    }

    /** The choices for one side, in the player or in the overview. */
    private List<OptionItem> notchChoices(boolean browse, boolean left) {
        List<OptionItem> options = new ArrayList<>();
        int chosen = browse ? (left ? LaternaData.notchBrowseLeft() : LaternaData.notchBrowseRight())
                : (left ? LaternaData.notchLeft() : LaternaData.notchRight());
        for (int item : browse ? LaternaData.NOTCH_BROWSE_ITEMS : LaternaData.NOTCH_ITEMS) {
            options.add(UiOptionItem.from(getContext().getString(notchNameId(item)), option -> {
                if (browse && left) {
                    mData.setNotchBrowseLeft(item);
                } else if (browse) {
                    mData.setNotchBrowseRight(item);
                } else if (left) {
                    mData.setNotchLeft(item);
                } else {
                    mData.setNotchRight(item);
                }
            }, item == chosen));
        }
        return options;
    }

    /** The accent as a row that shows its color and name and leads to the accent's own page. */
    private void appendAccent(AppDialogPresenter settings) {
        settings.appendSingleButton(UiOptionItem.from(getContext().getString(R.string.laterna_accent), option -> showAccent(),
                false, new RowLook(0, null) {
                    @Override
                    public CharSequence value() {
                        return LaternaData.accentName(getContext());
                    }

                    @Override
                    public int[] valueSwatch() {
                        return LaternaData.tones(LaternaData.accent());
                    }
                }));
    }

    /**
     * The accent's page, as the launcher's: while Andito is the home screen, its color first, set apart; then Laterna's
     * colors, each shown by its tones. Without the launcher only Laterna's. The check moves at once; the new color shows
     * when the settings close and the app starts anew.
     */
    private void showAccent() {
        AppDialogPresenter page = AppDialogPresenter.instance(getContext());
        if (LaternaData.launcherInUse()) {
            page.appendSingleButton(UiOptionItem.from(getContext().getString(R.string.laterna_accent_andito), option -> choose(LaternaData.ACCENT_LAUNCHER), false,
                    new RowLook(R.drawable.settings_tv_home, null) {
                        @Override
                        public CharSequence words() {
                            return getContext().getString(R.string.laterna_accent_andito_words, LaternaData.launcherName());
                        }

                        @Override
                        public int[] valueSwatch() {
                            return LaternaData.tones(LaternaData.ACCENT_LAUNCHER);
                        }

                        @Override
                        public Boolean chosen() {
                            return LaternaData.isAccent(LaternaData.ACCENT_LAUNCHER);
                        }
                    }));
            page.appendCategory(OptionCategory.header(getContext().getString(R.string.laterna_settings)));
        }
        for (int i = 0; i < LaternaData.ACCENT_IDS.length; i++) {
            String id = LaternaData.ACCENT_IDS[i];
            page.appendSingleButton(UiOptionItem.from(LaternaData.ACCENT_NAMES[i], option -> choose(id), false,
                    new RowLook(0, null, LaternaData.tones(id)) {
                        @Override
                        public Boolean chosen() {
                            return LaternaData.isAccent(id);
                        }
                    }));
        }
        page.showDialog(getContext().getString(R.string.laterna_accent));
    }

    private void choose(String id) {
        if (!LaternaData.isAccent(id)) {
            mData.setAccent(id);
        }
    }

    /** The modes in the page's order, with their names. Like Andito only while Andito answers. */
    private static final String[] MODES = {LaternaData.MODE_ANDITO, LaternaData.MODE_SUN, LaternaData.MODE_LIGHT,
            LaternaData.MODE_DARK};
    private static final int[] MODE_NAMES = {R.string.laterna_mode_andito, R.string.laterna_mode_sun,
            R.string.laterna_mode_light, R.string.laterna_mode_dark};

    private String modeName(String mode) {
        for (int i = 0; i < MODES.length; i++) {
            if (MODES[i].equals(mode)) {
                return getContext().getString(MODE_NAMES[i]);
            }
        }
        return getContext().getString(R.string.laterna_mode_sun);
    }

    /** Light and dark as a row with the mode in effect, leading to its page (design L5). */
    private void appendMode(AppDialogPresenter settings) {
        settings.appendSingleButton(UiOptionItem.from(getContext().getString(R.string.laterna_mode), option -> showMode(),
                false, new RowLook(0, null) {
                    @Override
                    public CharSequence value() {
                        return modeName(LaternaData.mode());
                    }
                }));
    }

    /**
     * The page of light and dark: like Andito (while Andito answers), with the sun, light, dark, each with what it means
     * right now, and why the player and an OLED background stay dark. The check moves at once; the screens behind take
     * the new mode when they come back to the front.
     */
    private void showMode() {
        AppDialogPresenter page = AppDialogPresenter.instance(getContext());
        for (int i = 0; i < MODES.length; i++) {
            String mode = MODES[i];
            if (LaternaData.MODE_ANDITO.equals(mode) && !LaternaData.launcherAnswers()) {
                continue;
            }
            page.appendSingleButton(UiOptionItem.from(getContext().getString(MODE_NAMES[i]), option -> {
                if (!mode.equals(LaternaData.mode())) {
                    mData.setMode(mode);
                }
            }, false, new RowLook(0, null) {
                @Override
                public CharSequence words() {
                    return modeWords(mode);
                }

                @Override
                public Boolean chosen() {
                    return mode.equals(LaternaData.mode());
                }
            }));
        }
        page.appendCategory(OptionCategory.header(getContext().getString(R.string.laterna_mode_stays_dark)));
        page.showDialog(getContext().getString(R.string.laterna_mode));
    }

    /** What a mode means right now: Andito's state, or today's times of the sun. */
    private CharSequence modeWords(String mode) {
        if (LaternaData.MODE_ANDITO.equals(mode)) {
            String andito = LaternaData.launcherMode();
            if ("light".equals(andito)) {
                return getContext().getString(R.string.laterna_mode_andito_light);
            }
            if ("dark".equals(andito)) {
                return getContext().getString(R.string.laterna_mode_andito_dark);
            }
            return getContext().getString(LaternaData.daylight() ? R.string.laterna_mode_andito_light_sun
                    : R.string.laterna_mode_andito_dark_sun);
        }
        if (LaternaData.MODE_SUN.equals(mode)) {
            int[] turns = LaternaData.sunTurns(java.util.Calendar.getInstance());
            return getContext().getString(R.string.laterna_mode_sun_words, clock(turns[0]), clock(turns[1]));
        }
        return null;
    }

    /** Minutes after midnight as the TV writes a time. */
    private String clock(int minutes) {
        java.util.Calendar at = java.util.Calendar.getInstance();
        at.set(java.util.Calendar.HOUR_OF_DAY, minutes / 60);
        at.set(java.util.Calendar.MINUTE, minutes % 60);
        // As the clock in the bar writes the time (SmartTube's 24 hour setting).
        return com.liskovsoft.sharedutils.helpers.DateHelper.toShortTime(at.getTimeInMillis());
    }

    /** The background: the lanterns or the magic lantern, each also in depth, and each of those as its OLED cut. */
    private void appendBackground(AppDialogPresenter settings) {
        List<OptionItem> options = new ArrayList<>();
        int[] names = {R.string.laterna_background_lanterns, R.string.laterna_background_lanterns_oled,
                R.string.laterna_background_magica, R.string.laterna_background_magica_oled,
                R.string.laterna_background_depth_lanterns, R.string.laterna_background_depth_lanterns_oled,
                R.string.laterna_background_depth_magica, R.string.laterna_background_depth_magica_oled,
                R.string.laterna_background_plain, R.string.laterna_background_plain_oled};
        for (int i = 0; i < LaternaData.BACKGROUND_IDS.length; i++) {
            String id = LaternaData.BACKGROUND_IDS[i];
            options.add(UiOptionItem.from(getContext().getString(names[i]), option -> {
                if (!id.equals(LaternaData.background())) {
                    mData.setBackground(id);
                }
            }, id.equals(LaternaData.background())));
        }
        settings.appendRadioCategory(getContext().getString(R.string.laterna_background), options);
    }

    private void appendGlass(AppDialogPresenter settings) {
        List<OptionItem> options = new ArrayList<>();
        String[] ids = {LaternaData.GLASS_FROSTED, LaternaData.GLASS_SOFT, LaternaData.GLASS_CLEAR};
        int[] names = {R.string.laterna_glass_frosted, R.string.laterna_glass_soft, R.string.laterna_glass_clear};
        for (int i = 0; i < ids.length; i++) {
            String id = ids[i];
            options.add(UiOptionItem.from(getContext().getString(names[i]), option -> {
                if (!id.equals(LaternaData.glass())) {
                    mData.setGlass(id);
                }
            }, id.equals(LaternaData.glass())));
        }
        settings.appendRadioCategory(getContext().getString(R.string.laterna_glass), options);
    }

    private void appendMotion(AppDialogPresenter settings) {
        settings.appendSingleSwitch(UiOptionItem.from(getContext().getString(R.string.laterna_animations), option -> {
            if (option.isSelected() != LaternaData.motion()) {
                mData.setMotion(option.isSelected());
            }
        }, LaternaData.motion()));
    }
}
