package com.liskovsoft.smartyoutubetv2.tv.util;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The bounds of the notch's preloading in the overview (10.12.2026), and the order in which it asks: plain Java, tested in
 * TvHomeNotchTest. The overview asks for the facts of the cards that are bound around the focus (the rows on the screen
 * and the few the lists keep ready beyond them), nearest first, a few at a time, so the notch and the cards' channel
 * pictures are there when the focus comes.
 */
final class TvHomeNotchPreload {
    /** How many cards are asked for at the same time; the card with the focus is asked for beside them. */
    static final int PARALLEL = 2;
    /** How many cards around the focus are asked for after one rest of the focus, at most. */
    static final int AHEAD = 24;
    /**
     * How many dislikes are asked for ahead in a minute. They come from Return YouTube Dislike, a server of volunteers
     * that limits how often one address may ask; the card with the focus is asked for regardless.
     */
    static final int DISLIKES_PER_MINUTE = 30;
    /** How far a row away counts against a card beside the focus: rows lie further apart than cards. */
    static final float ROW_WEIGHT = 1.5f;

    private final ArrayDeque<Long> mDislikes = new ArrayDeque<>();

    /** A card on the screen: its video and where its middle is. */
    static final class Card {
        final String videoId;
        final boolean live;
        final String author;
        final float x;
        final float y;

        Card(String videoId, boolean live, String author, float x, float y) {
            this.videoId = videoId;
            this.live = live;
            this.author = author;
            this.x = x;
            this.y = y;
        }
    }

    /** Whether a video needs no asking: known, being asked for, or failed a moment ago. */
    interface Known {
        boolean has(String videoId);
    }

    /**
     * The cards to ask for, nearest to the focus ([x], [y]) first, rows weighed by {@link #ROW_WEIGHT}, each video once,
     * none that is [known], at most {@link #AHEAD}.
     */
    static List<Card> order(List<Card> cards, float x, float y, Known known) {
        List<Card> wanted = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        for (Card card : cards) {
            if (card.videoId == null || card.videoId.isEmpty() || seen.contains(card.videoId) || known.has(card.videoId)) {
                continue;
            }
            seen.add(card.videoId);
            wanted.add(card);
        }
        Collections.sort(wanted, (a, b) -> Float.compare(distance(a, x, y), distance(b, x, y)));
        return wanted.size() > AHEAD ? new ArrayList<>(wanted.subList(0, AHEAD)) : wanted;
    }

    static float distance(Card card, float x, float y) {
        return Math.abs(card.x - x) + ROW_WEIGHT * Math.abs(card.y - y);
    }

    /** Whether one more dislike may be asked for ahead at [nowMs]; counts it if so. */
    boolean dislike(long nowMs) {
        while (!mDislikes.isEmpty() && nowMs - mDislikes.peekFirst() >= 60_000L) {
            mDislikes.pollFirst();
        }
        if (mDislikes.size() >= DISLIKES_PER_MINUTE) {
            return false;
        }
        mDislikes.addLast(nowMs);
        return true;
    }
}
