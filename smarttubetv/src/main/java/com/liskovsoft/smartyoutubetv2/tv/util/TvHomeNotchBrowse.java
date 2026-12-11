package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.text.TextUtils;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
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
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageCardView;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;
import io.reactivex.disposables.Disposable;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The notch in the overview (10.12.2026): when it is switched on for the overview, it hangs from the top edge over the
 * browse screens as in the player, takes the time (and the date, if on) from the bar's clock, which goes, and beside the
 * time says what the card with the focus does not: its channel and the channel's subscribers, a video's likes and
 * dislikes, how long a live has run and how many watch it. The facts stay for the chosen time (LaternaData
 * .notchBrowseHold) and go as soon as no card has the focus (the bar, the section drawer, a menu): then the notch shows
 * its base content, the time and the date if on.
 * <p>
 * The facts are kept per video and per channel. Once the focus rests ({@link #REST_MS}), the card with the focus is asked
 * for, and with it, a few at a time and nearest first, the cards bound around it (TvHomeNotchPreload), so the notch and
 * the cards' channel pictures are there when the focus comes; lists that load more as they scroll bring their new cards
 * in with the next rest.
 */
public final class TvHomeNotchBrowse {
    /** How long the focus rests on a card before its facts and its neighbours' are asked for. */
    static final int REST_MS = 400;
    private static final LruCache<String, TvHomeNotchFacts> sVideos = new LruCache<>(200);
    private static final LruCache<String, TvHomeNotchFacts> sChannels = new LruCache<>(200);
    /** Videos whose facts did not come a moment ago: not asked for ahead again, only when they take the focus. */
    private static final LruCache<String, Boolean> sFailed = new LruCache<>(100);
    /** Videos whose dislikes were asked for, so they are asked for once. */
    private static final LruCache<String, Boolean> sDislikesAsked = new LruCache<>(200);
    /** The videos whose facts are being asked for, with their request (null for a moment while it starts). */
    private static final Map<String, Disposable> sAsking = new HashMap<>();
    /** The dislikes and live starts being asked for. */
    private static final List<Disposable> sExtras = new ArrayList<>();
    /** The cards still to ask for ahead, nearest to the focus first. */
    private static final ArrayDeque<TvHomeNotchPreload.Card> sAhead = new ArrayDeque<>();
    private static final TvHomeNotchPreload sPreload = new TvHomeNotchPreload();
    @Nullable
    private static Runnable sPending;
    /** Counts the cards that took the focus, so a rest that was overtaken by another card does nothing. */
    private static int sRest;
    /** The card with the focus and what it shows, while a card has it. */
    @Nullable
    private static String sKey;
    private static WeakReference<View> sCard = new WeakReference<>(null);
    @Nullable
    private static String sText;
    @Nullable
    private static String sTitle;
    @Nullable
    private static String sAuthor;
    private static boolean sLive;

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
        boolean on = LaternaData.notchBrowse();
        TvHomeNotch.Notch notch = notch(clock, on);
        if (notch != null) {
            notch.setVisibility(on ? View.VISIBLE : View.GONE);
        }
        // While the notch tells the time the clock is gone; once it no longer does, the clock comes back only if the
        // notch took it, and SmartTube's own choice (its setting, a title hidden while a page scrolls) stays otherwise.
        boolean took = clock.getTag(R.id.tvhome_notch) != null;
        int clockShown = on ? View.GONE : took && GeneralData.instance(context).isGlobalClockEnabled() ? View.VISIBLE
                : clock.getVisibility();
        clock.setTag(R.id.tvhome_notch, on ? Boolean.TRUE : null);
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

    /**
     * The overview's notch of the screen that holds [view]: made the first time it is needed (by the title or by the
     * first card that takes the focus, whichever comes first, also on screens without the title such as the search),
     * else the one there. Null where there is none and [make] is false, or the screen has no frame to hang it in.
     */
    @Nullable
    private static TvHomeNotch.Notch notch(View view, boolean make) {
        View content = view.getRootView().findViewById(android.R.id.content);
        if (!(content instanceof FrameLayout)) {
            return null;
        }
        FrameLayout root = (FrameLayout) content;
        View found = root.findViewById(R.id.tvhome_notch);
        if (found instanceof TvHomeNotch.Notch || !make) {
            return found instanceof TvHomeNotch.Notch ? (TvHomeNotch.Notch) found : null;
        }
        TvHomeNotch.Notch notch = new TvHomeNotch.Notch(view.getContext());
        notch.setId(R.id.tvhome_notch);
        ViewTreeObserver.OnGlobalFocusChangeListener focus = (before, now) -> {
            View card = now != null ? card(now) : null;
            if (card == null) {
                leave(notch); // the focus left the cards (the bar, the section drawer, a suggestion): the base content
            } else if (card.getTag(R.id.tvhome_card_video) instanceof Video) {
                // Back on a card from elsewhere: the lists tell no new selection when it is the one they had (on
                // Channels from the videos back to the chosen channel, whose row stays selected).
                Video video = (Video) card.getTag(R.id.tvhome_card_video);
                String key = isChannel(card, video) ? channelKey(video) : video.videoId;
                if (sKey == null || !TextUtils.equals(key, sKey)) {
                    focus(card, video);
                }
            }
        };
        ViewTreeObserver.OnWindowFocusChangeListener window = has -> {
            if (!has) {
                leave(notch); // a menu, a dialog or the player over the screen: nothing more is asked for ahead
                sAhead.clear();
                return;
            }
            View card = card(root.findFocus());
            if (card != null && card.getTag(R.id.tvhome_card_video) instanceof Video) {
                focus(card, (Video) card.getTag(R.id.tvhome_card_video));
            }
        };
        notch.browse(() -> tick(root), focus, window, TvHomeNotchBrowse::stop);
        root.addView(notch, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        tick(root);
        return notch;
    }

    /** Each second while the notch shows in the overview: its size, its sides, the time and the date. */
    private static void tick(FrameLayout root) {
        TvHomeNotch.Notch notch = root.findViewById(R.id.tvhome_notch);
        if (notch == null) {
            return;
        }
        Context context = root.getContext();
        notch.size(LaternaData.notchSmall());
        notch.hold(LaternaData.notchBrowseHold());
        notch.choose(LaternaData.notchBrowseLeft(), LaternaData.notchBrowseRight(), false, LaternaData.notchDate());
        notch.time(TvHomeNotch.clockText(context));
        notch.date(TvHomeNotch.dateText(context));
        notch.running(context);
        TvHomeNotch.edge(root, notch.getVisibility() == View.VISIBLE); // nothing behind it above its height
    }

    /** The video card that holds [view] (a card with the focus), else null. */
    @Nullable
    private static View card(@Nullable View view) {
        View focused = sCard.get();
        for (View at = view; at != null; at = at.getParent() instanceof View ? (View) at.getParent() : null) {
            if (at instanceof ComplexImageCardView || at == focused || at.getTag(R.id.tvhome_card_video) instanceof Video) {
                return at;
            }
        }
        return null;
    }

    /**
     * From the lists of Channels when an item is selected: only while its list has the focus. A list selects its first
     * item anew when it loads, the videos beside the channels each time another channel is chosen, and that is no card
     * the viewer has come to (Leon, 10.12.2026: the channel's row showed the facts of its first video).
     */
    public static void selected(@Nullable View card, @Nullable Video item) {
        if (card == null || item == null) {
            return;
        }
        card.post(() -> {
            if (card.hasFocus() || card.isFocused()) {
                focus(card, item);
            }
        });
    }

    /**
     * A channel's own item: a channel card, or a row of the list of Channels, which names no channel id at all (its
     * videos come by a page key), so it is known by the mark its presenter leaves on it.
     */
    private static boolean isChannel(View card, Video item) {
        return item.videoId == null && (item.channelId != null || Boolean.TRUE.equals(card.getTag(R.id.tvhome_channel_row)));
    }

    /** The key of a channel's item: its id, else (a row of the list of Channels) its name. */
    @Nullable
    private static String channelKey(Video item) {
        if (item.channelId != null) {
            return item.channelId;
        }
        String title = item.getTitle();
        return title != null ? "row:" + title : null;
    }

    /**
     * From the browse screens when a card takes the focus: what is known about it shows at once; else the notch shows
     * its base content until the focus has rested and the facts are there.
     */
    public static void focus(@Nullable View card, @Nullable Video item) {
        if (card == null || item == null || !TvHomeLook.isOn(card.getContext())) {
            return;
        }
        TvHomeNotch.Notch notch = notch(card, LaternaData.notchBrowse());
        if (notch == null) {
            return;
        }
        notch.setVisibility(LaternaData.notchBrowse() ? View.VISIBLE : View.GONE);
        if (!LaternaData.notchBrowse()) {
            return;
        }
        boolean channel = isChannel(card, item);
        String key = channel ? channelKey(item) : item.videoId;
        sCard = new WeakReference<>(card);
        if (key != null && TextUtils.equals(key, sKey) && TextUtils.equals(key, notch.cardKey())) {
            return; // the same card again (its row was bound anew): it keeps what it shows and its time
        }
        if (sPending != null) {
            notch.removeCallbacks(sPending);
            sPending = null;
        }
        sKey = key;
        sText = cardText(card);
        sTitle = item.getTitle();
        sAuthor = item.getAuthor();
        sLive = item.isLive;
        TvHomeNotchFacts known = key == null ? null : channel ? sChannels.get(key) : sVideos.get(key);
        notch.card(key, TvHomeNotchFacts.pick(known, channel, item.isLive, sText, sTitle, sAuthor));
        String videoId = channel ? null : item.videoId; // a channel's own card has nothing to ask for: its facts come with its videos
        boolean live = item.isLive;
        String author = item.getAuthor();
        int rest = ++sRest;
        sPending = () -> {
            if (rest == sRest) {
                rest(notch, card, videoId, live, author);
                if (channel && key != null && sChannels.get(key) == null) {
                    channelFacts(notch, key, item.getTitle(), rest, 0);
                }
            }
        };
        notch.postDelayed(sPending, REST_MS);
    }

    /**
     * The focus is on no card of [notch]'s screen any more: the notch shows its base content. What is being asked for
     * comes on into the store. A card on another screen (one that opened over this) keeps the focus it has.
     */
    private static void leave(TvHomeNotch.Notch notch) {
        View focused = sCard.get();
        if (focused == null || focused.getRootView() == notch.getRootView()) {
            if (sPending != null) {
                notch.removeCallbacks(sPending);
                sPending = null;
            }
            sRest++;
            sKey = null;
            sCard = new WeakReference<>(null);
        }
        if (notch.cardKey() != null) {
            notch.card(null, new TvHomeNotchFacts.Shown());
        }
    }

    /** The screen with the notch closed: nothing is asked for any more. */
    private static void stop() {
        sPending = null;
        sRest++;
        sKey = null;
        sCard = new WeakReference<>(null);
        sAhead.clear();
        for (Disposable asking : sAsking.values()) {
            if (asking != null) {
                asking.dispose();
            }
        }
        sAsking.clear();
        RxHelper.disposeActions(sExtras);
        sExtras.clear();
    }

    /** The focus rested on a card: its facts are asked for unless known, then the cards around it. */
    private static void rest(TvHomeNotch.Notch notch, View card, @Nullable String videoId, boolean live, String author) {
        sPending = null;
        if (videoId != null) {
            if (sVideos.get(videoId) == null) {
                if (!sAsking.containsKey(videoId)) {
                    ask(notch, videoId, live, author, true);
                }
            } else {
                extras(notch, videoId, live, true);
            }
        }
        ahead(notch, card);
    }

    /**
     * A channel in the list of Channels (Leon, 10.12.2026: the channel with its subscribers, as on its videos): its facts
     * come with one of its videos, the ones beside the list once they are loaded. Looked for a few times, while the focus
     * stays on the channel.
     */
    private static void channelFacts(TvHomeNotch.Notch notch, String channelId, @Nullable String name, int rest, int tries) {
        if (rest != sRest || sChannels.get(channelId) != null || !notch.isAttachedToWindow()) {
            return;
        }
        Video video = ofChannel(notch.getRootView(), channelId, name);
        if (video == null) {
            // On Channels the videos beside the list are the chosen channel's but name no channel: the first of them,
            // once its metadata says it is this channel's (until the new videos have come, the last channel's stand).
            View beside = notch.getRootView().findViewById(R.id.browse_grid2);
            Video first = beside != null ? firstVideo(beside) : null;
            String owner = first != null ? sOwners.get(first.videoId) : null;
            String ownerName = first != null ? sOwnerNames.get(first.videoId) : null;
            if (first != null && (TextUtils.equals(owner, channelId) || (name != null && TextUtils.equals(ownerName, name)))) {
                video = first;
            } else if (first != null && owner == null && sVideos.get(first.videoId) == null && !sAsking.containsKey(first.videoId)) {
                ask(notch, first.videoId, first.isLive, first.getAuthor(), true); // whose it is, the metadata tells
            }
        }
        if (video == null) {
            if (tries < 16) {
                notch.postDelayed(() -> channelFacts(notch, channelId, name, rest, tries + 1), 500);
            }
            return;
        }
        TvHomeNotchFacts facts = sVideos.get(video.videoId);
        if (facts != null) {
            // Also under the list's key for the channel, which need not be the id the metadata names.
            sChannels.put(channelId, facts.channel());
            channelShown(notch, channelId);
            return;
        }
        if (!sAsking.containsKey(video.videoId)) {
            ask(notch, video.videoId, video.isLive, video.getAuthor(), true);
        }
        if (tries < 16) {
            notch.postDelayed(() -> channelFacts(notch, channelId, name, rest, tries + 1), 500);
        }
    }

    /** The channel of each video asked for, by the metadata: which channel the videos beside the list belong to. */
    private static final java.util.Map<String, String> sOwners = new java.util.HashMap<>();
    private static final java.util.Map<String, String> sOwnerNames = new java.util.HashMap<>();

    /** The first video card in [view], in drawing order. */
    @Nullable
    private static Video firstVideo(View view) {
        if (view.getVisibility() != View.VISIBLE) {
            return null;
        }
        if (view instanceof ComplexImageCardView) {
            Object shown = view.getTag(R.id.tvhome_card_video);
            return shown instanceof Video && !((Video) shown).isChannel() && ((Video) shown).videoId != null ? (Video) shown : null;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                Video found = firstVideo(group.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /** A video of the channel on a card on the screen, by the channel's id or its name. */
    @Nullable
    private static Video ofChannel(View view, String channelId, @Nullable String name) {
        if (view.getVisibility() != View.VISIBLE) {
            return null;
        }
        if (view instanceof ComplexImageCardView) {
            Object shown = view.getTag(R.id.tvhome_card_video);
            if (shown instanceof Video && !((Video) shown).isChannel() && ((Video) shown).videoId != null
                    && (TextUtils.equals(((Video) shown).channelId, channelId)
                    || (name != null && TextUtils.equals(((Video) shown).getAuthor(), name)))) {
                return (Video) shown;
            }
            return null;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                Video found = ofChannel(group.getChildAt(i), channelId, name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /** The channel with the focus has its facts now: the notch shows them. */
    private static void channelShown(TvHomeNotch.Notch notch, String channelId) {
        if (TextUtils.equals(channelId, sKey) && TextUtils.equals(channelId, notch.cardKey())) {
            notch.card(channelId, TvHomeNotchFacts.pick(sChannels.get(channelId), true, false, sText, sTitle, sAuthor));
        }
    }

    /**
     * The cards bound around the focus (those on the screen and the few the lists keep ready beyond its edge) that are
     * not known yet, nearest first, in place of those still waiting from the last rest.
     */
    private static void ahead(TvHomeNotch.Notch notch, View focused) {
        if (!notch.isAttachedToWindow()) {
            return;
        }
        List<TvHomeNotchPreload.Card> cards = new ArrayList<>();
        bound(notch.getRootView(), cards, new int[2]);
        int[] at = new int[2];
        focused.getLocationOnScreen(at);
        float x = at[0] + focused.getWidth() / 2f;
        float y = at[1] + focused.getHeight() / 2f;
        sAhead.clear();
        sAhead.addAll(TvHomeNotchPreload.order(cards, x, y,
                id -> sVideos.get(id) != null || sAsking.containsKey(id) || sFailed.get(id) != null));
        next(notch);
    }

    private static void bound(View view, List<TvHomeNotchPreload.Card> cards, int[] at) {
        if (view.getVisibility() != View.VISIBLE) {
            return;
        }
        if (view instanceof ComplexImageCardView) {
            Object shown = view.getTag(R.id.tvhome_card_video);
            if (shown instanceof Video && !((Video) shown).isChannel() && view.isAttachedToWindow()) {
                Video video = (Video) shown;
                view.getLocationOnScreen(at);
                cards.add(new TvHomeNotchPreload.Card(video.videoId, video.isLive, video.getAuthor(),
                        at[0] + view.getWidth() / 2f, at[1] + view.getHeight() / 2f));
            }
            return;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                bound(group.getChildAt(i), cards, at);
            }
        }
    }

    /** Asks for the next cards ahead while fewer than {@link TvHomeNotchPreload#PARALLEL} are on their way. */
    private static void next(TvHomeNotch.Notch notch) {
        while (sAsking.size() < TvHomeNotchPreload.PARALLEL && !sAhead.isEmpty() && notch.isAttachedToWindow()) {
            TvHomeNotchPreload.Card card = sAhead.pollFirst();
            if (sVideos.get(card.videoId) == null && !sAsking.containsKey(card.videoId)) {
                ask(notch, card.videoId, card.live, card.author, false);
            }
        }
    }

    /** Asks for a video's facts: for the card with the focus ([focused]) or ahead. */
    private static void ask(TvHomeNotch.Notch notch, String videoId, boolean live, @Nullable String author, boolean focused) {
        MediaItemService service = YouTubeServiceManager.instance().getMediaItemService();
        Context context = notch.getContext();
        sAsking.put(videoId, null);
        Disposable asking = RxHelper.execute(service.getMetadataObserve(videoId), metadata -> {
            TvHomeNotchFacts facts = TvHomeNotchFacts.of(metadata.getAuthor(), metadata.getSubscriberCount(),
                    metadata.getAuthorImageUrl(), metadata.getLikeCount(), metadata.getViewCount(), live);
            if (!TextUtils.isEmpty(metadata.getChannelId())) {
                sOwners.put(videoId, metadata.getChannelId());
                sOwnerNames.put(videoId, metadata.getAuthor());
                sChannels.put(metadata.getChannelId(), facts.channel());
                channelShown(notch, metadata.getChannelId());
                boolean met = TvHomeAvatars.url(context, metadata.getChannelId(), author) != null;
                TvHomeAvatars.remember(context, metadata.getChannelId(), metadata.getAuthor(), metadata.getAuthorImageUrl());
                // Also under the card's own name for it, which may not be the metadata's (TvHomeLook.cardMeta looks by both).
                TvHomeAvatars.remember(context, null, author, metadata.getAuthorImageUrl());
                if (!met && !TextUtils.isEmpty(metadata.getAuthorImageUrl())) {
                    cards(notch.getRootView(), metadata.getChannelId(), metadata.getAuthor(), videoId);
                }
            }
            sVideos.put(videoId, facts);
            done(notch, videoId);
            shown(notch, videoId);
            extras(notch, videoId, live, focused || TextUtils.equals(videoId, sKey));
        }, error -> {
            sFailed.put(videoId, Boolean.TRUE);
            done(notch, videoId);
        });
        if (sAsking.containsKey(videoId)) {
            sAsking.put(videoId, asking);
        }
    }

    private static void done(TvHomeNotch.Notch notch, String videoId) {
        sAsking.remove(videoId);
        next(notch);
    }

    /**
     * What comes from elsewhere: a live's start, only for the card with the focus; real dislikes, where SmartTube's likes
     * counter is on (they come from Return YouTube Dislike), for the card with the focus and ahead within
     * {@link TvHomeNotchPreload#DISLIKES_PER_MINUTE}. The metadata's own dislikes are an estimate from the likes and are
     * never shown.
     */
    private static void extras(TvHomeNotch.Notch notch, String videoId, boolean live, boolean focused) {
        MediaItemService service = YouTubeServiceManager.instance().getMediaItemService();
        TvHomeNotchFacts facts = sVideos.get(videoId);
        if (facts == null) {
            return;
        }
        if (live) {
            if (focused && facts.liveStartMs <= 0) {
                sExtras.add(RxHelper.execute(service.getFormatInfoObserve(videoId), info -> {
                    long start = info.getStartTimeMs() > 0 ? info.getStartTimeMs() : DateHelper.toUnixTimeMs(info.getStartTimestamp());
                    TvHomeNotchFacts kept = sVideos.get(videoId);
                    if (kept != null && start > 0) {
                        sVideos.put(videoId, kept.withLiveStart(start));
                        shown(notch, videoId);
                    }
                }, error -> { }));
            }
            return;
        }
        if (sDislikesAsked.get(videoId) != null || !PlayerTweaksData.instance(notch.getContext()).isLikesCounterEnabled()
                || !(focused || sPreload.dislike(System.currentTimeMillis()))) {
            return;
        }
        sDislikesAsked.put(videoId, Boolean.TRUE);
        sExtras.add(RxHelper.execute(service.getDislikeDataObserve(videoId), dislikes -> {
            TvHomeNotchFacts kept = sVideos.get(videoId);
            if (kept != null) {
                sVideos.put(videoId, kept.withDislikes(dislikes.getDislikeCount()));
                shown(notch, videoId);
            }
        }, error -> sDislikesAsked.remove(videoId)));
    }

    /** The notch takes what is known of the video when its card has the focus. */
    private static void shown(TvHomeNotch.Notch notch, String videoId) {
        if (TextUtils.equals(videoId, sKey) && TextUtils.equals(videoId, notch.cardKey())) {
            notch.card(videoId, TvHomeNotchFacts.pick(sVideos.get(videoId), false, sLive, sText, sTitle, sAuthor));
        }
    }

    /**
     * A channel Laterna had not met: the cards of it on the screen take its picture before the name now, not only when
     * they are bound again (TvHomeLook.cardMeta, TvHomeAvatars).
     */
    private static int cards(View view, String channelId, @Nullable String author, String videoId) {
        if (view instanceof ComplexImageCardView) {
            Object shown = view.getTag(R.id.tvhome_card_video);
            if (shown instanceof Video && (TextUtils.equals(((Video) shown).videoId, videoId)
                    || TextUtils.equals(((Video) shown).channelId, channelId)
                    || (author != null && TextUtils.equals(((Video) shown).getAuthor(), author)))) {
                ComplexImageCardView card = (ComplexImageCardView) view;
                card.setContentText(TvHomeLook.cardMeta(card, (Video) shown));
                return 1;
            }
            return 0;
        }
        int done = 0;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                done += cards(group.getChildAt(i), channelId, author, videoId);
            }
        }
        return done;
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
