package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.text.TextUtils;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import com.liskovsoft.mediaserviceinterfaces.MediaItemService;
import com.liskovsoft.sharedutils.helpers.DateHelper;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;
import io.reactivex.disposables.Disposable;

import java.util.ArrayList;
import java.util.List;

/**
 * The notch in the overview (10.12.2026): when it is switched on for the overview, it hangs from the top edge over the
 * browse screens as in the player, takes the time (and the date, if on) from the bar's clock, which goes, and beside the
 * time says what the card with the focus does not: its channel and the channel's subscribers, a video's likes and
 * dislikes, how long a live has run and how many watch it. The facts are asked for once the focus rests
 * ({@link #REST_MS}) and kept per video and per channel, so moving back and forth asks nothing again.
 */
public final class TvHomeNotchBrowse {
    /** How long the focus rests on a card before its facts are asked for. */
    static final int REST_MS = 400;
    private static final LruCache<String, TvHomeNotchFacts> sVideos = new LruCache<>(200);
    private static final LruCache<String, TvHomeNotchFacts> sChannels = new LruCache<>(200);
    private static final List<Disposable> sLoading = new ArrayList<>();
    @Nullable
    private static Runnable sPending;

    private TvHomeNotchBrowse() {
    }

    /**
     * From the browse screens' title (NavigateTitleView) whenever it sets its clock up and when a screen over it closes:
     * shows or hides the notch, and hides the bar's clock while the notch tells the time. The clock chip of the bar
     * follows the clock's visibility, so it goes with it.
     */
    public static void apply(@Nullable View clock) {
        if (clock == null || !TvHomeLook.isOn(clock.getContext())) {
            return;
        }
        Context context = clock.getContext();
        View content = clock.getRootView().findViewById(android.R.id.content);
        if (!(content instanceof FrameLayout)) {
            return;
        }
        FrameLayout root = (FrameLayout) content;
        boolean on = LaternaData.notchBrowse();
        TvHomeNotch.Notch notch = root.findViewById(R.id.tvhome_notch);
        if (on && notch == null) {
            notch = new TvHomeNotch.Notch(context);
            notch.setId(R.id.tvhome_notch);
            notch.browse(() -> tick(root));
            root.addView(notch, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        }
        if (notch != null) {
            notch.setVisibility(on ? View.VISIBLE : View.GONE);
            if (on) {
                tick(root);
            }
        }
        int clockShown = on || !GeneralData.instance(context).isGlobalClockEnabled() ? View.GONE : View.VISIBLE;
        if (clock.getVisibility() != clockShown) {
            clock.setVisibility(clockShown);
        }
        // Where the clock stands alone between its two fine lines (the bar before the clock chip), the lines go too.
        if (clock.getParent() instanceof LinearLayout && ((LinearLayout) clock.getParent()).getChildCount() <= 2) {
            View time = (View) clock.getParent();
            if (time.getVisibility() != clockShown) {
                time.setVisibility(clockShown);
            }
        }
    }

    /** Each second while the notch shows in the overview: its size, its sides, the time and the date. */
    private static void tick(View root) {
        TvHomeNotch.Notch notch = root.findViewById(R.id.tvhome_notch);
        if (notch == null) {
            return;
        }
        Context context = root.getContext();
        notch.size(LaternaData.notchSmall());
        notch.choose(LaternaData.notchBrowseLeft(), LaternaData.notchBrowseRight(), false, LaternaData.notchDate());
        notch.time(TvHomeNotch.clockText(context));
        notch.date(TvHomeNotch.dateText(context));
        notch.running(context);
    }

    /**
     * From the browse screens when a card takes the focus: what is known about it shows at once; else the notch shows
     * the time alone until the focus has rested and the facts are there.
     */
    public static void focus(@Nullable View card, @Nullable Video item) {
        if (card == null || item == null || !TvHomeLook.isOn(card.getContext())) {
            return;
        }
        View found = card.getRootView().findViewById(R.id.tvhome_notch);
        if (!(found instanceof TvHomeNotch.Notch) || found.getVisibility() != View.VISIBLE) {
            return;
        }
        TvHomeNotch.Notch notch = (TvHomeNotch.Notch) found;
        if (sPending != null) {
            notch.removeCallbacks(sPending);
            sPending = null;
        }
        RxHelper.disposeActions(sLoading);
        sLoading.clear();
        boolean channel = item.isChannel();
        String key = channel ? item.channelId : item.videoId;
        String text = cardText(card);
        String title = item.getTitle();
        String author = item.getAuthor();
        TvHomeNotchFacts known = key == null ? null : channel ? sChannels.get(key) : sVideos.get(key);
        notch.card(key, TvHomeNotchFacts.pick(known, channel, item.isLive, text, title, author));
        if (known != null || key == null || channel) {
            return; // a channel's own card has nothing to ask for: its facts come with the videos of the channel
        }
        String videoId = item.videoId;
        boolean live = item.isLive;
        sPending = () -> load(notch, videoId, live, text, title, author);
        notch.postDelayed(sPending, REST_MS);
    }

    private static void load(TvHomeNotch.Notch notch, String videoId, boolean live, String text, String title, String author) {
        sPending = null;
        MediaItemService service = YouTubeServiceManager.instance().getMediaItemService();
        Context context = notch.getContext();
        sLoading.add(RxHelper.execute(service.getMetadataObserve(videoId), metadata -> {
            TvHomeNotchFacts facts = TvHomeNotchFacts.of(metadata.getAuthor(), metadata.getSubscriberCount(),
                    metadata.getAuthorImageUrl(), metadata.getLikeCount(), metadata.getViewCount(), live);
            if (!TextUtils.isEmpty(metadata.getChannelId())) {
                sChannels.put(metadata.getChannelId(), facts.channel());
                TvHomeAvatars.remember(context, metadata.getChannelId(), metadata.getAuthor(), metadata.getAuthorImageUrl());
            }
            update(notch, videoId, facts, live, text, title, author);
            if (live) {
                sLoading.add(RxHelper.execute(service.getFormatInfoObserve(videoId), info -> {
                    long start = info.getStartTimeMs() > 0 ? info.getStartTimeMs() : DateHelper.toUnixTimeMs(info.getStartTimestamp());
                    TvHomeNotchFacts kept = sVideos.get(videoId);
                    if (kept != null && start > 0) {
                        update(notch, videoId, kept.withLiveStart(start), true, text, title, author);
                    }
                }, error -> { }));
            } else if (PlayerTweaksData.instance(context).isLikesCounterEnabled()) {
                // Real dislikes only where SmartTube's likes counter is on: they come from Return YouTube Dislike. The
                // metadata's own dislikes are an estimate from the likes and are never shown.
                sLoading.add(RxHelper.execute(service.getDislikeDataObserve(videoId), dislikes -> {
                    TvHomeNotchFacts kept = sVideos.get(videoId);
                    if (kept != null) {
                        update(notch, videoId, kept.withDislikes(dislikes.getDislikeCount()), false, text, title, author);
                    }
                }, error -> { }));
            }
        }, error -> { }));
    }

    private static void update(TvHomeNotch.Notch notch, String videoId, TvHomeNotchFacts facts, boolean live, String text,
                               String title, String author) {
        sVideos.put(videoId, facts);
        if (TextUtils.equals(videoId, notch.cardKey())) {
            notch.card(videoId, TvHomeNotchFacts.pick(facts, false, live, text, title, author));
        }
    }

    /** All the words the card shows, so the notch can leave out what they say. */
    static String cardText(View view) {
        StringBuilder words = new StringBuilder();
        collect(view, words);
        return words.toString();
    }

    private static void collect(View view, StringBuilder words) {
        if (view.getVisibility() != View.VISIBLE) {
            return;
        }
        if (view instanceof TextView) {
            CharSequence text = ((TextView) view).getText();
            if (!TextUtils.isEmpty(text)) {
                words.append(text).append('\n');
            }
        } else if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                collect(group.getChildAt(i), words);
            }
        }
    }
}
