package com.liskovsoft.smartyoutubetv2.tv.util;

import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.Nullable;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackFragment;

import java.lang.ref.WeakReference;

/**
 * The chapter that plays, beside the channel in the player's line of facts, as in the design ("Alpine Lines,
 * The first hut"). It follows playback and seeking while the controls show; nothing runs while they are hidden but a
 * check once a second. The chapters come from the player's first suggestion row, where SmartTube puts them. The same
 * tick lets the glass of the buttons follow the picture's color (TvHomeVideoTint).
 */
public final class TvHomeChapter {
    private static final int TICK_MS = 1000;

    private TvHomeChapter() {
    }

    /** Called with every video the player takes; starts the watch once per player view. */
    public static void watch(PlaybackFragment fragment) {
        View root = fragment.getView();
        if (root == null || !TvHomeLook.isOn(root.getContext()) || root.getTag(R.id.tvhome_chapter) != null) {
            return;
        }
        WeakReference<PlaybackFragment> ref = new WeakReference<>(fragment);
        Runnable tick = new Runnable() {
            @Override
            public void run() {
                PlaybackFragment player = ref.get();
                View view = player != null ? player.getView() : null;
                if (view == null) {
                    return;
                }
                if (view.getTag(R.id.tvhome_chapter) != this) {
                    return; // a newer watch owns this view
                }
                TvHomeNotch.tick(view, player);
                TvHomeButtons.refresh(view.getContext());
                update(player, view);
                view.postDelayed(this, TICK_MS);
            }
        };
        root.setTag(R.id.tvhome_chapter, tick);
        root.post(tick);
    }

    private static void update(PlaybackFragment player, View root) {
        // Before the controls show: the thumbnail and its frost are there when they come up, not a moment later.
        TvHomeVideoTint.sample(root, player.getVideo());
        if (!player.isControlsShown()) {
            return;
        }
        Video video = player.getVideo();
        View found = root.findViewById(R.id.lb_details_description_subtitle);
        if (video == null || video.getSecondTitleFull() == null || !(found instanceof TextView)) {
            return;
        }
        TextView line = (TextView) found;
        String chapter = chapter(player.getSuggestionsByIndex(0), player.getPositionMs());
        CharSequence want = TvHomeLook.playerFacts(root.getContext(), video.getSecondTitleFull(), video.isLive, chapter);
        if (!TextUtils.equals(want.toString(), line.getText().toString())) {
            line.setText(want);
        }
    }

    /** The title of the last chapter that has begun at the position, or null without chapters. */
    @Nullable
    static String chapter(@Nullable VideoGroup group, long positionMs) {
        if (group == null || group.isEmpty() || !group.isChapters()) {
            return null;
        }
        String title = null;
        for (Video chapter : group.getVideos()) {
            if (chapter.startTimeMs > positionMs) {
                break;
            }
            title = chapter.title;
        }
        return TextUtils.isEmpty(title) ? null : title;
    }
}
