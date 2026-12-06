package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;

import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.RowLook;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The symbols of a menu's rows (design: Round 4, R3 and R6): every action of a video's, a channel's or a rail entry's
 * menu shows its symbol before its name. SmartTube builds those rows from its own words, so a row is known by its name in
 * the language in use; a name with a placeholder ("Add to %s") is known by the words before it.
 */
public final class TvHomeMenuLook {
    private TvHomeMenuLook() {
    }

    /** SmartTube's word for an action and the symbol it gets. The first that fits wins, so longer names come first. */
    private static final int[][] SYMBOLS = {
            {R.string.play_next, R.drawable.tvhome_menu_play_next},
            {R.string.add_to_playback_queue, R.drawable.tvhome_menu_queue_add},
            {R.string.remove_from_playback_queue, R.drawable.tvhome_menu_queue_remove},
            {R.string.action_playback_queue, R.drawable.tvhome_ic_queue},
            {R.string.add_video_to_watch_later, R.drawable.tvhome_menu_watch_later},
            {R.string.dialog_add_to_playlist, R.drawable.tvhome_menu_playlist_add},
            {R.string.add_video_to_new_playlist, R.drawable.tvhome_menu_playlist_add},
            {R.string.dialog_add_to, R.drawable.tvhome_menu_playlist_add},
            {R.string.dialog_remove_from, R.drawable.tvhome_menu_playlist_remove},
            {R.string.open_channel_uploads, R.drawable.tvhome_menu_uploads},
            {R.string.open_channel, R.drawable.tvhome_menu_channel},
            {R.string.open_playlist, R.drawable.tvhome_menu_playlist},
            {R.string.subscribe_unsubscribe_from_channel, R.drawable.tvhome_menu_subscribe},
            {R.string.subscribe_to_channel, R.drawable.tvhome_menu_subscribe},
            {R.string.unsubscribe_from_channel, R.drawable.tvhome_menu_subscribe},
            {R.string.not_interested, R.drawable.tvhome_menu_not_interested},
            {R.string.not_recommend_channel, R.drawable.tvhome_menu_not_channel},
            {R.string.dialog_block_channel, R.drawable.tvhome_menu_block},
            {R.string.dialog_unblock_channel, R.drawable.tvhome_menu_block},
            {R.string.remove_from_history, R.drawable.tvhome_menu_history_remove},
            {R.string.remove_from_subscriptions, R.drawable.tvhome_menu_remove},
            {R.string.mark_as_watched, R.drawable.tvhome_menu_watched},
            {R.string.share_qr_link, R.drawable.tvhome_menu_qr},
            {R.string.share_embed_link, R.drawable.tvhome_menu_embed},
            {R.string.share_link, R.drawable.tvhome_menu_share},
            {R.string.action_video_info, R.drawable.tvhome_menu_info},
            {R.string.open_comments, R.drawable.tvhome_menu_comments},
            {R.string.return_to_background_video, R.drawable.tvhome_menu_pip},
            {R.string.playlist_order, R.drawable.tvhome_menu_sort},
            {R.string.play_video_incognito, R.drawable.tvhome_menu_incognito},
            {R.string.play_from_start, R.drawable.tvhome_menu_restart},
            {R.string.play_video, R.drawable.tvhome_ic_play},
            {R.string.set_stream_reminder, R.drawable.tvhome_ic_bell},
            {R.string.unset_stream_reminder, R.drawable.tvhome_ic_bell},
            {R.string.pin_channel, R.drawable.tvhome_menu_pin},
            {R.string.pin_playlist, R.drawable.tvhome_menu_pin},
            {R.string.unpin_from_sidebar, R.drawable.tvhome_menu_remove},
            {R.string.refresh_section, R.drawable.tvhome_menu_refresh},
            {R.string.move_section_up, R.drawable.tvhome_menu_up},
            {R.string.move_section_down, R.drawable.tvhome_menu_down},
            {R.string.rename_section, R.drawable.tvhome_menu_rename},
            {R.string.mark_all_channels_watched, R.drawable.tvhome_menu_watched},
    };

    /** The look of a menu row that SmartTube gave none: its symbol, or null when the name is not one of the actions. */
    @Nullable
    public static RowLook of(Context context, @Nullable CharSequence title) {
        int symbol = symbol(context, title);
        return symbol == 0 ? null : new Action(symbol);
    }

    static int symbol(Context context, @Nullable CharSequence title) {
        if (context == null || title == null || title.length() == 0) {
            return 0;
        }
        String name = title.toString();
        for (int[] pair : SYMBOLS) {
            if (fits(name, context.getString(pair[0]))) {
                return pair[1];
            }
        }
        return 0;
    }

    /** Whether a row's name is the word, or for a word with a placeholder has the words around it. */
    static boolean fits(String name, String word) {
        int hole = word.indexOf('%');
        if (hole < 0) {
            return name.equals(word);
        }
        // "Add to %s", or in German "Zu %s hinzufügen": the words around the placeholder, each where it belongs.
        int end = word.indexOf('s', hole) + 1;
        String before = word.substring(0, hole);
        String after = end > 0 ? word.substring(end) : "";
        return before.trim().length() + after.trim().length() >= 3 && name.length() > before.length() + after.length()
                && name.startsWith(before) && name.endsWith(after);
    }

    /** An action: its symbol, no chevron, since it does what it says instead of opening a page. */
    private static final class Action extends RowLook {
        Action(int symbol) {
            super(symbol, null);
        }

        @Override
        public boolean leadsOn() {
            return false;
        }
    }
}
