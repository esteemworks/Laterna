package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.Action;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.leanback.widget.PlaybackControlsRow;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.RowLook;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerConstants;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.lang.ref.WeakReference;
import java.util.Map;

/**
 * The player's buttons in Laterna (review H4, design B): the main group with play, back, next and the live chat, the
 * other with the buttons chosen for the bar (Laterna's settings, Player; by default like, dislike, channel, subtitles,
 * quality, speed) and More. Every other button switched on in SmartTube's settings waits under More, a list in the
 * glass of the dialogs.
 */
public final class TvHomeButtons {
    /** A button of SmartTube's settings and the action it stands for. */
    private static final int[][] REST = {
            {PlayerTweaksData.PLAYER_BUTTON_REPEAT_MODE, R.id.action_repeat},
            {PlayerTweaksData.PLAYER_BUTTON_ADD_TO_PLAYLIST, R.id.action_playlist_add},
            {PlayerTweaksData.PLAYER_BUTTON_SUBSCRIBE, R.id.action_subscribe},
            {PlayerTweaksData.PLAYER_BUTTON_SEARCH, R.id.action_search},
            {PlayerTweaksData.PLAYER_BUTTON_VIDEO_INFO, R.id.action_info},
            {PlayerTweaksData.PLAYER_BUTTON_PLAYBACK_QUEUE, R.id.action_playback_queue},
            {PlayerTweaksData.PLAYER_BUTTON_PIP, R.id.action_pip},
            {PlayerTweaksData.PLAYER_BUTTON_SCREEN_DIMMING, R.id.action_screen_dimming},
            {PlayerTweaksData.PLAYER_BUTTON_SHARE, R.id.action_share},
            {PlayerTweaksData.PLAYER_BUTTON_CONTENT_BLOCK, R.id.action_content_block},
            {PlayerTweaksData.PLAYER_BUTTON_SEEK_INTERVAL, R.id.action_seek_interval},
            {PlayerTweaksData.PLAYER_BUTTON_VIDEO_ZOOM, R.id.action_video_zoom},
            {PlayerTweaksData.PLAYER_BUTTON_VIDEO_ROTATE, R.id.action_rotate},
            {PlayerTweaksData.PLAYER_BUTTON_VIDEO_FLIP, R.id.action_flip},
            {PlayerTweaksData.PLAYER_BUTTON_SOUND_OFF, R.id.action_sound_off},
            {PlayerTweaksData.PLAYER_BUTTON_AFR, R.id.action_afr},
            {PlayerTweaksData.PLAYER_BUTTON_VIDEO_STATS, R.id.action_video_stats},
    };

    /** The other pill, in this order. */
    private static final int[][] SECOND = {
            {PlayerTweaksData.PLAYER_BUTTON_LIKE, R.id.action_thumbs_up},
            {PlayerTweaksData.PLAYER_BUTTON_DISLIKE, R.id.action_thumbs_down},
            {PlayerTweaksData.PLAYER_BUTTON_OPEN_CHANNEL, R.id.action_channel},
            {PlayerTweaksData.PLAYER_BUTTON_SUBTITLES, R.id.lb_control_closed_captioning},
            {PlayerTweaksData.PLAYER_BUTTON_HIGH_QUALITY, R.id.lb_control_high_quality},
            {PlayerTweaksData.PLAYER_BUTTON_VIDEO_SPEED, R.id.action_video_speed},
    };

    /** A click on an action, as the player's glue takes it. */
    public interface Click {
        void on(Action action);
    }

    private TvHomeButtons() {
    }

    public static boolean isOn(@Nullable Context context) {
        return context != null && TvHomeLook.isOn(context);
    }

    /** After play, back and next: the live chat, if switched on. The rest of the main pill goes under More. */
    public static void primary(ArrayObjectAdapter adapter, Map<Integer, Action> actions, PlayerTweaksData tweaks) {
        sPrimary = new WeakReference<>(adapter);
        add(adapter, actions, tweaks, PlayerTweaksData.PLAYER_BUTTON_CHAT, R.id.action_chat);
    }

    @Nullable
    private static WeakReference<ArrayObjectAdapter> sPrimary;
    @Nullable
    private static WeakReference<ArrayObjectAdapter> sSecondary;
    @Nullable
    private static WeakReference<Map<Integer, Action>> sActions;
    @Nullable
    private static String sBuilt;

    /**
     * The player lays out its buttons once, when the video starts. A change on the page of the bar or to the buttons
     * in SmartTube's settings, made from the player's More, shows at once: the other group is laid out again and the
     * chat comes or goes. Called each tick of the player; does nothing while nothing changed.
     */
    public static void refresh(@Nullable Context context) {
        ArrayObjectAdapter secondary = sSecondary == null ? null : sSecondary.get();
        Map<Integer, Action> actions = sActions == null ? null : sActions.get();
        if (!isOn(context) || secondary == null || actions == null) {
            return;
        }
        PlayerTweaksData tweaks = PlayerTweaksData.instance(context);
        if (signature(tweaks).equals(sBuilt)) {
            return;
        }
        secondary.clear();
        secondary(context, secondary, actions, tweaks);
        ArrayObjectAdapter primary = sPrimary == null ? null : sPrimary.get();
        Action chat = actions.get(R.id.action_chat);
        if (primary != null && chat != null) {
            int at = primary.indexOf(chat);
            boolean on = tweaks.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_CHAT);
            if (on && at < 0) {
                primary.add(chat);
            } else if (!on && at >= 0) {
                primary.removeItems(at, 1);
            }
        }
    }

    /** What the buttons were laid out from: the buttons in the bar and the ones switched on in SmartTube's settings. */
    private static String signature(PlayerTweaksData tweaks) {
        StringBuilder signature = new StringBuilder().append(LaternaData.bar()).append(':');
        for (int[][] group : new int[][][] {SECOND, REST}) {
            for (int[] button : group) {
                signature.append(tweaks.isPlayerButtonEnabled(button[0]) ? '1' : '0');
            }
        }
        return signature.append(tweaks.isPlayerButtonEnabled(PlayerTweaksData.PLAYER_BUTTON_CHAT) ? '1' : '0').toString();
    }

    /**
     * The other group: the buttons chosen for the bar on Laterna's page of the settings (by default like, dislike,
     * channel, subtitles, quality, speed), in this order, then More if anything waits there.
     */
    public static void secondary(Context context, ArrayObjectAdapter adapter, Map<Integer, Action> actions,
                                 PlayerTweaksData tweaks) {
        sSecondary = new WeakReference<>(adapter);
        sActions = new WeakReference<>(actions);
        sBuilt = signature(tweaks);
        for (int[][] group : new int[][][] {SECOND, REST}) {
            for (int[] button : group) {
                if (LaternaData.inBar(button[0])) {
                    add(adapter, actions, tweaks, button[0], button[1]);
                }
            }
        }
        for (int[][] group : new int[][][] {SECOND, REST}) {
            for (int[] button : group) {
                if (!LaternaData.inBar(button[0]) && tweaks.isPlayerButtonEnabled(button[0]) && actions.get(button[1]) != null) {
                    adapter.add(new MoreAction(context));
                    return;
                }
            }
        }
    }

    /**
     * More: the list of the buttons left out of the bar, in the glass of the dialogs, and at its end the settings that act
     * on the player (design Round 3, T3). Choosing a button closes the list and clicks it. The playback mode is no
     * button that cycles through hidden states any more: it leads to its page of choices (T4), from the bar and from
     * More alike. False if the action is neither.
     */
    public static boolean more(@Nullable Context context, @Nullable Action action, Map<Integer, Action> actions,
                               PlayerTweaksData tweaks, Click click) {
        if (context != null && action instanceof PlaybackControlsRow.MultiAction && action.getId() == R.id.action_repeat
                && TvHomeLook.isOn(context)) {
            playbackModes(context, (PlaybackControlsRow.MultiAction) action);
            return true;
        }
        if (context == null || action == null || action.getId() != R.id.tvhome_action_more) {
            return false;
        }
        AppDialogPresenter dialog = AppDialogPresenter.instance(context);
        Handler main = new Handler(Looper.getMainLooper());
        java.util.List<int[]> left = new java.util.ArrayList<>();
        for (int[][] group : new int[][][] {SECOND, REST}) {
            for (int[] button : group) {
                if (!LaternaData.inBar(button[0])) {
                    left.add(button);
                }
            }
        }
        for (int[] button : left) {
            Action rest = actions.get(button[1]);
            CharSequence title = rest == null ? null : rest.getLabel1();
            if (title == null && rest instanceof PlaybackControlsRow.MultiAction) {
                PlaybackControlsRow.MultiAction multi = (PlaybackControlsRow.MultiAction) rest;
                title = multi.getLabel(multi.getIndex());
            }
            if (title == null || !tweaks.isPlayerButtonEnabled(button[0])) {
                continue;
            }
            CharSequence words = null;
            boolean leadsOn = false;
            if (button[1] == R.id.action_repeat && rest instanceof PlaybackControlsRow.MultiAction) {
                // The row names the setting, the mode that is on goes under it, and it leads on to the choices.
                words = title;
                title = context.getString(R.string.action_repeat_mode);
                leadsOn = true;
            }
            if (button[1] == R.id.action_subscribe && rest instanceof PlaybackControlsRow.MultiAction) {
                // SmartTube's labels are the state (Subscribed); the row names what it does, the state goes under it.
                boolean on = ((PlaybackControlsRow.MultiAction) rest).getIndex() == 1;
                words = on ? title : null;
                title = context.getString(on ? R.string.tvhome_unsubscribe : R.string.action_subscribe);
            }
            dialog.appendSingleButton(UiOptionItem.from(title, option -> {
                dialog.closeDialog();
                // After the list has gone: some of them open a dialog of their own.
                main.post(() -> click.on(rest));
            }, false, new ActionLook(rest.getIcon(), words, leadsOn)));
        }
        playerSettings(context, dialog);
        dialog.showDialog(context.getString(R.string.tvhome_more));
        return true;
    }

    /**
     * The settings that act on the player, at the end of More: the notch, the buttons in the bar and all of SmartTube's
     * player settings. A setting is reachable where it acts (Kit: settings where they act).
     */
    private static void playerSettings(Context context, AppDialogPresenter dialog) {
        com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.LaternaSettingsPresenter laterna =
                com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.LaternaSettingsPresenter.instance(context);
        dialog.appendCategory(com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory.header(
                context.getString(R.string.laterna_player_settings)));
        dialog.appendSingleButton(UiOptionItem.from(context.getString(R.string.laterna_notch), option -> laterna.openNotch(),
                false, new ActionLook(ContextCompat.getDrawable(context, R.drawable.tvhome_ic_notch), laterna.notchValue(), true)));
        dialog.appendSingleButton(UiOptionItem.from(context.getString(R.string.laterna_bar), option -> laterna.openBar(),
                false, new ActionLook(ContextCompat.getDrawable(context, R.drawable.tvhome_ic_bar), laterna.barValue(), true)));
        dialog.appendSingleButton(UiOptionItem.from(context.getString(R.string.laterna_all_player_settings),
                option -> com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.PlayerSettingsPresenter.instance(context).show(),
                false, new ActionLook(ContextCompat.getDrawable(context, R.drawable.tvhome_ic_gear), null, true)));
    }

    /** The modes in the order of SmartTube's own list (AppDialogUtil.createPlaybackModeCategory). */
    private static final int[] MODES = {PlayerConstants.PLAYBACK_MODE_ALL, PlayerConstants.PLAYBACK_MODE_ONE,
            PlayerConstants.PLAYBACK_MODE_SHUFFLE, PlayerConstants.PLAYBACK_MODE_LIST, PlayerConstants.PLAYBACK_MODE_REVERSE_LIST,
            PlayerConstants.PLAYBACK_MODE_PAUSE, PlayerConstants.PLAYBACK_MODE_CLOSE};

    /**
     * The playback mode as a page of choices (design T4): every mode with its symbol, the one that is on checked. A
     * choice takes at once: the mode, the button's symbol, and the check moves; Back closes the page.
     */
    private static void playbackModes(Context context, PlaybackControlsRow.MultiAction modes) {
        AppDialogPresenter page = AppDialogPresenter.instance(context);
        PlayerData player = PlayerData.instance(context);
        for (int mode : MODES) {
            if (mode >= modes.getActionCount()) {
                continue;
            }
            page.appendSingleButton(UiOptionItem.from(modes.getLabel(mode), option -> {
                player.setPlaybackMode(mode);
                com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView view =
                        com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter.instance(context).getPlayer();
                if (view != null) {
                    view.setButtonState(R.id.action_repeat, mode);
                }
            }, false, new ChoiceLook(modes.getDrawable(mode), () -> player.getPlaybackMode() == mode)));
        }
        page.showDialog(context.getString(R.string.action_repeat_mode));
    }

    private static void add(ArrayObjectAdapter adapter, Map<Integer, Action> actions, PlayerTweaksData tweaks,
                            int button, int id) {
        Action action = actions.get(id);
        if (action != null && tweaks.isPlayerButtonEnabled(button)) {
            adapter.add(action);
        }
    }

    /** A row of More: the button's own symbol before its name, a state under it, no chevron (it acts, it does not lead on). */
    private static final class ActionLook extends RowLook {
        @Nullable
        private final android.graphics.drawable.Drawable mPicture;
        @Nullable
        private final CharSequence mWords;

        private final boolean mLeadsOn;

        ActionLook(@Nullable android.graphics.drawable.Drawable picture, @Nullable CharSequence words) {
            this(picture, words, false);
        }

        ActionLook(@Nullable android.graphics.drawable.Drawable picture, @Nullable CharSequence words, boolean leadsOn) {
            super(0, null);
            mPicture = picture != null && picture.getConstantState() != null ? picture.getConstantState().newDrawable().mutate() : picture;
            mWords = words;
            mLeadsOn = leadsOn;
        }

        @Nullable
        @Override
        public Object picture() {
            return mPicture;
        }

        @Nullable
        @Override
        public CharSequence words() {
            return mWords;
        }

        @Override
        public boolean leadsOn() {
            return mLeadsOn;
        }
    }

    /** A row of a page of choices with its symbol: checked while it is the one chosen. */
    private static final class ChoiceLook extends RowLook {
        @Nullable
        private final android.graphics.drawable.Drawable mPicture;
        private final java.util.concurrent.Callable<Boolean> mChosen;

        ChoiceLook(@Nullable android.graphics.drawable.Drawable picture, java.util.concurrent.Callable<Boolean> chosen) {
            super(0, null);
            mPicture = picture != null && picture.getConstantState() != null ? picture.getConstantState().newDrawable().mutate() : picture;
            mChosen = chosen;
        }

        @Nullable
        @Override
        public Object picture() {
            return mPicture;
        }

        @Nullable
        @Override
        public Boolean chosen() {
            try {
                return mChosen.call();
            } catch (Exception e) {
                return false;
            }
        }
    }

    /** The button for More: three dots, as everywhere in Laterna. */
    private static final class MoreAction extends Action {
        MoreAction(Context context) {
            super(R.id.tvhome_action_more);
            setIcon(ContextCompat.getDrawable(context, R.drawable.lb_ic_more));
            setLabel1(context.getString(R.string.tvhome_more));
        }
    }
}
