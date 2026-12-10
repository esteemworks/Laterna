package com.liskovsoft.smartyoutubetv2.tv.util;

import androidx.annotation.Nullable;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What the notch in the overview can say about the card with the focus, and the rule that it never repeats the card:
 * views, age and duration are not even kept (the cards show them), and anything else drops out as soon as the card's
 * own words show it. Plain Java, tested in TvHomeNotchTest.
 */
final class TvHomeNotchFacts {
    /** A number as YouTube writes it, with its short unit: 1.2K, 12,345, 3,4 Mio. */
    private static final Pattern NUMBER = Pattern.compile("\\d[\\d.,\\u00a0\\u202f]*(\\s?(k|m|b|mio\\.?|mrd\\.?|tsd\\.?)(?![a-z]))?",
            Pattern.CASE_INSENSITIVE);

    @Nullable
    final String author;
    @Nullable
    final String subscribers;
    @Nullable
    final String avatarUrl;
    @Nullable
    final String likes;
    @Nullable
    final String dislikes;
    /** Only for a live: how many watch it now. */
    @Nullable
    final String viewers;
    /** Only for a live: when it began, 0 when not known. */
    final long liveStartMs;

    TvHomeNotchFacts(@Nullable String author, @Nullable String subscribers, @Nullable String avatarUrl, @Nullable String likes,
                     @Nullable String dislikes, @Nullable String viewers, long liveStartMs) {
        this.author = empty(author);
        this.subscribers = empty(subscribers);
        this.avatarUrl = empty(avatarUrl);
        this.likes = empty(likes);
        this.dislikes = empty(dislikes);
        this.viewers = empty(viewers);
        this.liveStartMs = liveStartMs;
    }

    /**
     * From a video's metadata. The view count counts only as a live's viewers; for any other video it is dropped, as
     * are the upload date and the duration, which the card shows.
     */
    static TvHomeNotchFacts of(@Nullable String author, @Nullable String subscribers, @Nullable String avatarUrl,
                               @Nullable String likes, @Nullable String viewCount, boolean live) {
        return new TvHomeNotchFacts(author, subscribers, avatarUrl, live ? null : likes, null, live ? viewCount : null, 0);
    }

    /** Only the channel's part, kept by the channel's id for the channel's own card. */
    TvHomeNotchFacts channel() {
        return new TvHomeNotchFacts(author, subscribers, avatarUrl, null, null, null, 0);
    }

    TvHomeNotchFacts withDislikes(@Nullable String count) {
        return new TvHomeNotchFacts(author, subscribers, avatarUrl, likes, likeTheLikes(count, likes), viewers, liveStartMs);
    }

    /**
     * The dislikes written as the likes beside them: SmartTube writes them with the device's decimal mark ("7,1K"),
     * YouTube the likes in its own language ("406K", "1.2K"). A short count with a mark of its own follows the likes'
     * mark, else the mark of its unit's language (K, M, B take a point).
     */
    @Nullable
    static String likeTheLikes(@Nullable String dislikes, @Nullable String likes) {
        if (dislikes == null || !dislikes.matches("\\d+[.,]\\d+\\s?\\p{L}+\\.?")) {
            return dislikes;
        }
        char mark = likes != null && likes.matches(".*\\d,\\d.*") ? ',' : likes != null && likes.matches(".*\\d\\.\\d.*")
                ? '.' : dislikes.matches(".*\\d\\s?[KMBkmb]") ? '.' : dislikes.replaceAll("[^.,]", "").charAt(0);
        return dislikes.replaceFirst("[.,]", String.valueOf(mark));
    }

    TvHomeNotchFacts withLiveStart(long startMs) {
        return new TvHomeNotchFacts(author, subscribers, avatarUrl, likes, dislikes, viewers, startMs);
    }

    /** What the notch shows for one card: each part null (or false) when the card says it already or it is not known. */
    static final class Shown {
        @Nullable
        String avatarUrl;
        @Nullable
        String name;
        @Nullable
        String subscribers;
        @Nullable
        String likes;
        @Nullable
        String dislikes;
        long liveStartMs;
        @Nullable
        String viewers;

        boolean isEmpty() {
            return avatarUrl == null && name == null && subscribers == null && likes == null && dislikes == null
                    && liveStartMs <= 0 && viewers == null;
        }
    }

    /**
     * The parts to show for a card. [channelCard] for a channel's own card (it shows the picture and the name),
     * [live] for a live, [cardText] all the words the card shows, [title] and [author] the card's title and channel.
     */
    static Shown pick(@Nullable TvHomeNotchFacts facts, boolean channelCard, boolean live, @Nullable String cardText,
                      @Nullable String title, @Nullable String author) {
        Shown shown = new Shown();
        if (facts == null) {
            return shown;
        }
        String text = cardText != null ? cardText : "";
        shown.subscribers = shows(text, facts.subscribers) ? null : facts.subscribers;
        if (channelCard) {
            return shown;
        }
        shown.avatarUrl = facts.avatarUrl;
        shown.name = facts.author; // the channel's name may stand on the card and in the notch alike
        if (live) {
            shown.liveStartMs = facts.liveStartMs;
            // A live card that shows a number beside its title and channel shows its viewers already.
            shown.viewers = hasNumber(without(without(text, title), author)) ? null : facts.viewers;
            return shown;
        }
        shown.likes = shows(text, facts.likes) ? null : facts.likes;
        shown.dislikes = shows(text, facts.dislikes) ? null : facts.dislikes;
        return shown;
    }

    /** Hours and minutes a live has run: {hours, minutes}. */
    static int[] running(long ms) {
        long minutes = Math.max(0, ms / 60_000);
        return new int[] {(int) (minutes / 60), (int) (minutes % 60)};
    }

    /** Whether the card's words show the value: its number, or the value itself where it has none. */
    static boolean shows(String text, @Nullable String value) {
        if (value == null) {
            return false;
        }
        Matcher number = NUMBER.matcher(value);
        return contains(text, number.find() ? number.group().trim() : value);
    }

    /** The number of a count as YouTube writes it, without its word: "1.2M" of "1.2M subscribers"; null without one. */
    @Nullable
    static String count(@Nullable String value) {
        if (value == null) {
            return null;
        }
        Matcher number = NUMBER.matcher(value);
        return number.find() ? number.group().trim() : null;
    }

    static boolean hasNumber(String text) {
        return NUMBER.matcher(text).find();
    }

    private static boolean contains(String text, String part) {
        return !part.isEmpty() && text.toLowerCase(Locale.ROOT).contains(part.toLowerCase(Locale.ROOT));
    }

    private static String without(String text, @Nullable String part) {
        if (part == null || part.isEmpty()) {
            return text;
        }
        int at = text.toLowerCase(Locale.ROOT).indexOf(part.toLowerCase(Locale.ROOT));
        return at < 0 ? text : text.substring(0, at) + text.substring(at + part.length());
    }

    @Nullable
    private static String empty(@Nullable String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }
}
