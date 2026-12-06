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
import com.liskovsoft.smartyoutubetv2.tv.R;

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
        add(adapter, actions, tweaks, PlayerTweaksData.PLAYER_BUTTON_CHAT, R.id.action_chat);
    }

    /**
     * The other group: the buttons chosen for the bar on Laterna's page of the settings (by default like, dislike,
     * channel, subtitles, quality, speed), in this order, then More if anything waits there.
     */
    public static void secondary(Context context, ArrayObjectAdapter adapter, Map<Integer, Action> actions,
                                 PlayerTweaksData tweaks) {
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
     * More: the list of the buttons left out of the bar, in the glass of the dialogs. Choosing one closes the list and
     * clicks it. False if the action is not More.
     */
    public static boolean more(@Nullable Context context, @Nullable Action action, Map<Integer, Action> actions,
                               PlayerTweaksData tweaks, Click click) {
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
            }, false, new ActionLook(rest.getIcon(), words)));
        }
        dialog.showDialog(context.getString(R.string.tvhome_more));
        return true;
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

        ActionLook(@Nullable android.graphics.drawable.Drawable picture, @Nullable CharSequence words) {
            super(0, null);
            mPicture = picture != null && picture.getConstantState() != null ? picture.getConstantState().newDrawable().mutate() : picture;
            mWords = words;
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
            return false;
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
