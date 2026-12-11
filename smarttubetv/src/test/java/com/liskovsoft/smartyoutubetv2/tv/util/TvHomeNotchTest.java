package com.liskovsoft.smartyoutubetv2.tv.util;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import com.liskovsoft.smartyoutubetv2.common.prefs.NotchSlots;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The notch's times read like the player's, the player's buttons stand side by side and name themselves in a tooltip
 * under their group, the playback mode is a page of choices, the notch makes room for its line, and one veil lies
 * under controls and suggestions (32.87.8). The notch shows app-wide (10.12.2026): the date became its clock's switch,
 * and in the overview it never repeats what the card shows. Plain JUnit.
 */
public class TvHomeNotchTest {
    @Test
    public void timesReadLikeThePlayers() {
        assertEquals("0:00", TvHomeNotch.duration(0));
        assertEquals("0:09", TvHomeNotch.duration(9_400));
        assertEquals("4:05", TvHomeNotch.duration(245_000));
        assertEquals("1:02:09", TvHomeNotch.duration(3_729_000));
        assertEquals("0:00", TvHomeNotch.duration(-5_000));
    }

    @Test
    public void grownButtonsMoveTheirNeighbours() throws IOException {
        String bar = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/mod/leanback/playerglue/tweaks/ControlBar.java");
        int flow = bar.indexOf("TvHomeLook.flowControls(this)");
        int centres = bar.indexOf("mChildMarginFromCenter - measuredWidth / 2");
        assertTrue("The bar must lay Laterna's buttons side by side before it keeps their centres apart",
                flow > 0 && centres > flow);
    }

    @Test
    public void buttonsHaveATooltipNotANameInside() throws IOException {
        String look = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeLook.java");
        String presenter = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/mod/leanback/playerglue/tooltips/ControlButtonPresenterSelector.java");
        String fragment = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/playback/PlaybackFragment.java");
        assertTrue("No name grows inside a player button any more", !look.contains("nameOnFocus("));
        assertTrue("Every player button tells the tooltip what it is", presenter.contains("TvHomeTooltip.bind(vh.mFocusableView, action)"));
        assertTrue("Next's tooltip knows the next video", fragment.contains("TvHomeTooltip.next(getView(), nextVideo)"));
    }

    @Test
    public void thePlaybackModeLeadsToItsChoices() throws IOException {
        String buttons = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeButtons.java");
        int repeat = buttons.indexOf("action.getId() == R.id.action_repeat");
        int more = buttons.indexOf("action.getId() != R.id.tvhome_action_more");
        assertTrue("The playback mode button opens its page of choices before anything else, instead of cycling",
                repeat > 0 && more > repeat && buttons.contains("playbackModes(context, (PlaybackControlsRow.MultiAction) action)"));
        assertTrue("More ends with the settings that act on the player", buttons.contains("playerSettings(context, dialog);"));
    }

    @Test
    public void aChangedBarShowsAtOnce() throws IOException {
        String chapter = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeChapter.java");
        String buttons = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeButtons.java");
        assertTrue("Each tick of the player lays the buttons out again if the choice changed",
                chapter.contains("TvHomeButtons.refresh(view.getContext());") && buttons.contains("if (signature(tweaks).equals(sBuilt))"));
    }

    @Test
    public void theNotchKeepsItsDepthLikeARealCutout() throws IOException {
        String notch = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeNotch.java");
        assertTrue("The notch is 60 deep with the line's band, everywhere, small 46",
                notch.contains("mHeight = TvHomeGlass.pxi(context, small ? 46 : 60)")
                        && notch.contains("setMeasuredDimension(Math.round(mWidth + 2 * mShoulder), mHeight)"));
        assertTrue("Its content sits above the line's band, with or without the line",
                notch.contains("float middle = mMiddle;") && !notch.contains("mHeightLined"));
    }

    @Test
    public void nothingBehindTheNotchStartsAboveIt() throws IOException {
        String notch = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeNotch.java");
        String browse = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeNotchBrowse.java");
        assertTrue("On a screen that scales the interface up, the player's video starts one pixel lower",
                notch.contains("boolean cut = on && scaledUp(root);") && notch.contains("int top = cut ? 1 : 0;"));
        assertTrue("and the overview gets a black row along the top edge under the notch",
                notch.contains("band(root, cut);") && notch.contains("root.indexOfChild(notch)"));
        assertTrue("The overview's notch keeps it up each second", browse.contains("TvHomeNotch.edge(root, notch.getVisibility() == View.VISIBLE)"));
    }

    @Test
    public void theCardsFactsGoWithTheFocusAndAfterTheirTime() throws IOException {
        String notch = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeNotch.java");
        String browse = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeNotchBrowse.java");
        assertTrue("The notch hears where the focus goes, in its window and when the window loses it",
                notch.contains("tree.addOnGlobalFocusChangeListener(mFocusWatch)") && notch.contains("tree.addOnWindowFocusChangeListener(mWindowWatch)"));
        assertTrue("Off the cards the notch shows its base content",
                browse.contains("if (card == null) {") && browse.contains("notch.card(null, new TvHomeNotchFacts.Shown());"));
        assertTrue("Back on the card the lists had selected, the notch takes it again",
                browse.contains("} else if (card.getTag(R.id.tvhome_card_video) instanceof Video) {")
                        && browse.contains("if (sKey == null || !TextUtils.equals(key, sKey)) {"));
        assertTrue("The facts stay for the chosen time, then the base content until another card comes",
                notch.contains("postDelayed(mCardEnd, mHoldMs)") && notch.contains("if (mCardDone) {")
                        && browse.contains("notch.hold(LaternaData.notchBrowseHold())"));
        assertArrayEquals(new int[] {3, 5, 7, 10, NotchSlots.HOLD_FOCUS}, NotchSlots.HOLD);
        assertEquals(7, NotchSlots.hold(7));
        assertEquals("Anything else stays while the card has the focus", NotchSlots.HOLD_FOCUS, NotchSlots.hold(4));
        assertEquals(0, NotchSlots.HOLD_FOCUS);
    }

    @Test
    public void thePreloadAsksNearestFirstAndWithinItsBounds() {
        java.util.List<TvHomeNotchPreload.Card> cards = new java.util.ArrayList<>();
        cards.add(new TvHomeNotchPreload.Card("right2", false, "A", 900, 300));
        cards.add(new TvHomeNotchPreload.Card("below", false, "A", 100, 650));
        cards.add(new TvHomeNotchPreload.Card("right1", false, "A", 500, 300));
        cards.add(new TvHomeNotchPreload.Card("known", false, "A", 120, 300));
        cards.add(new TvHomeNotchPreload.Card("right1", false, "A", 500, 300));
        cards.add(new TvHomeNotchPreload.Card("", false, "A", 100, 300));
        java.util.List<TvHomeNotchPreload.Card> order = TvHomeNotchPreload.order(cards, 100, 300, id -> id.equals("known"));
        assertEquals(3, order.size());
        assertEquals("The card beside the focus first", "right1", order.get(0).videoId);
        assertEquals("A row away (350 at 1.5) before two cards away (800)", "below", order.get(1).videoId);
        assertEquals("right2", order.get(2).videoId);

        java.util.List<TvHomeNotchPreload.Card> many = new java.util.ArrayList<>();
        for (int i = 0; i < 100; i++) {
            many.add(new TvHomeNotchPreload.Card("v" + i, false, "A", i * 10, 0));
        }
        assertEquals("At most AHEAD per rest", TvHomeNotchPreload.AHEAD, TvHomeNotchPreload.order(many, 0, 0, id -> false).size());
        assertEquals(2, TvHomeNotchPreload.PARALLEL);

        TvHomeNotchPreload preload = new TvHomeNotchPreload();
        for (int i = 0; i < TvHomeNotchPreload.DISLIKES_PER_MINUTE; i++) {
            assertTrue(preload.dislike(1_000L + i));
        }
        assertFalse("No more dislikes ahead within the minute", preload.dislike(30_000L));
        assertTrue("A minute on, again", preload.dislike(61_000L));
    }

    @Test
    public void theSmallNotchIsFlatterAndFollowsAtOnce() throws IOException {
        String notch = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeNotch.java");
        assertTrue("Small, the notch is 46 deep instead of 60 and draws at four fifths",
                notch.contains("mHeight = TvHomeGlass.pxi(context, small ? 46 : 60)") && notch.contains("float f = small ? 0.8f : 1f"));
        assertTrue("Each tick of the player takes the chosen size, so a change shows without a new video",
                notch.split("notch.size\\(LaternaData.notchSmall\\(\\)\\);", -1).length == 3);
    }

    @Test
    public void upOpensTheHiddenControls() throws IOException {
        String fragment = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/playback/PlaybackFragment.java");
        String look = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeLook.java");
        assertTrue("Every key passes Laterna's Up first", fragment.contains("TvHomeLook.upOpens(this, event)"));
        assertTrue("Up opens the controls unless it skips chapters", look.contains("isQuickSkipChaptersEnabled()) {") && look.contains("player.tickle();"));
    }

    @Test
    public void notificationWordsLoseTheirDots() {
        assertEquals("A channel, 2 hours ago", String.valueOf(TvHomeNotifications.words("A channel \u2022 2 hours ago")));
        assertEquals("A channel", String.valueOf(TvHomeNotifications.words("A channel")));
        assertEquals("null", String.valueOf(TvHomeNotifications.words(null)));
    }

    @Test
    public void theVeilGoesOnUnderTheSuggestions() throws IOException {
        String surface = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/playback/mod/surface/SurfacePlaybackFragment.java");
        String look = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeLook.java");
        assertTrue("One veil stands in for SmartTube's two backgrounds", surface.contains("TvHomeVeil.take(backgroundView, Helpers.getField(this, \"mBgAlpha\"))"));
        assertTrue("The controls' row has no veil of its own that ends in an edge", look.contains("row.setBackground(null);"));
    }

    @Test
    public void aSideThatShowedTheDateTurnsTheDateOn() {
        // The setup before 10.12.2026 on the TVs: channel picture left, date right.
        assertArrayEquals(new int[] {NotchSlots.CHANNEL, NotchSlots.OFF, 1},
                NotchSlots.migrate(NotchSlots.CHANNEL, NotchSlots.DATE, false));
        assertArrayEquals(new int[] {NotchSlots.OFF, NotchSlots.TIME_LEFT, 1},
                NotchSlots.migrate(NotchSlots.DATE, NotchSlots.TIME_LEFT, false));
        assertArrayEquals(new int[] {NotchSlots.CHANNEL, NotchSlots.TIME_LEFT, 0},
                NotchSlots.migrate(NotchSlots.CHANNEL, NotchSlots.TIME_LEFT, false));
        assertArrayEquals(new int[] {NotchSlots.RING, NotchSlots.LIKES, 1},
                NotchSlots.migrate(NotchSlots.RING, NotchSlots.LIKES, true));
        assertEquals("A card's item is no choice in the player", NotchSlots.OFF,
                NotchSlots.migrate(NotchSlots.CARD_DETAILS, NotchSlots.OFF, false)[0]);
        for (int item : NotchSlots.PLAYER) {
            assertTrue("The date is no side any more", item != NotchSlots.DATE);
        }
        for (int item : NotchSlots.BROWSE) {
            assertTrue("The date is no side any more", item != NotchSlots.DATE);
        }
    }

    @Test
    public void theNotchNeverSaysViewsAgeOrDuration() {
        TvHomeNotchFacts facts = TvHomeNotchFacts.of("A channel", "1.2M subscribers", "https://x/a.jpg", "12K",
                "345K views", false);
        TvHomeNotchFacts.Shown shown = TvHomeNotchFacts.pick(facts, false, false, "A title\nOther words", "A title", "Someone");
        assertNull("A video's views are the card's", shown.viewers);
        assertEquals("12K", shown.likes);
        assertEquals("A channel", shown.name);
        assertEquals("1.2M subscribers", shown.subscribers);
        assertNull("The metadata's dislikes are an estimate and never kept", shown.dislikes);
        assertEquals("Real dislikes show", "1K", TvHomeNotchFacts.pick(facts.withDislikes("1K"), false, false, "",
                null, null).dislikes);
    }

    @Test
    public void theNotchNeverRepeatsTheCard() {
        TvHomeNotchFacts facts = TvHomeNotchFacts.of("A channel", "1.2M subscribers", "https://x/a.jpg", "12K", null, false);
        TvHomeNotchFacts.Shown shown = TvHomeNotchFacts.pick(facts, false, false, "A title\nA Channel, 3 days ago",
                "A title", "A channel");
        assertEquals("The channel's name may stand on the card and in the notch", "A channel", shown.name);
        assertEquals("https://x/a.jpg", shown.avatarUrl);
        assertNull("A card that shows the subscribers keeps them", TvHomeNotchFacts.pick(facts, false, false,
                "A title\n1.2M subscribers", null, null).subscribers);
        TvHomeNotchFacts.Shown channel = TvHomeNotchFacts.pick(facts.channel(), true, false, "A channel", "A channel", null);
        assertNull("A channel's card shows its picture", channel.avatarUrl);
        assertNull("A channel's card shows its name", channel.name);
        assertEquals("1.2M subscribers", channel.subscribers);
        assertNull(channel.likes);
    }

    @Test
    public void aLiveSaysHowLongItRunsAndItsViewersOnlyWhereTheCardDoesNot() {
        TvHomeNotchFacts live = TvHomeNotchFacts.of("A channel", null, null, "500", "1,234 watching", true)
                .withLiveStart(1_000L);
        TvHomeNotchFacts.Shown quiet = TvHomeNotchFacts.pick(live, false, true, "Top 10 news\nA channel", "Top 10 news", "A channel");
        assertEquals("1,234 watching", quiet.viewers);
        assertEquals(1_000L, quiet.liveStartMs);
        assertNull("A live says its time and viewers, not its likes", quiet.likes);
        assertNull("The card shows how many watch", TvHomeNotchFacts.pick(live, false, true,
                "Top 10 news\nA channel\n1.2K watching", "Top 10 news", "A channel").viewers);
        assertArrayEquals(new int[] {2, 14}, TvHomeNotchFacts.running(8_040_000L));
        assertArrayEquals(new int[] {0, 0}, TvHomeNotchFacts.running(-5L));
        assertTrue(TvHomeNotchFacts.pick(null, false, false, "", null, null).isEmpty());
        assertFalse(quiet.isEmpty());
    }

    @Test
    public void theNotchKeepsItsOwnColoursInTheLightLook() throws IOException {
        String notch = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeNotch.java");
        assertFalse("The black notch takes no theme text colour", notch.contains("R.color.tvhome_text"));
        assertEquals(0xFFC8C8C8, TvHomeNotch.Notch.SOFT);
    }

    @Test
    public void dislikesAreWrittenAsTheLikes() {
        assertEquals("7.1K", TvHomeNotchFacts.likeTheLikes("7,1K", "406K"));
        assertEquals("7.1K", TvHomeNotchFacts.likeTheLikes("7,1K", "1.2K"));
        assertEquals("7,1 Tsd.", TvHomeNotchFacts.likeTheLikes("7.1 Tsd.", "1,2 Tsd."));
        assertEquals("7,1 Tsd.", TvHomeNotchFacts.likeTheLikes("7,1 Tsd.", "406"));
        assertEquals("18", TvHomeNotchFacts.likeTheLikes("18", "1.8K"));
        assertEquals("7,1K", TvHomeNotchFacts.likeTheLikes("7,1K", "1,8K"));
    }

    @Test
    public void subscribersAreCountedShort() {
        assertEquals("1.2M", TvHomeNotchFacts.count("1.2M subscribers"));
        assertEquals("195", TvHomeNotchFacts.count("195 subscribers"));
        assertEquals("1,2 Mio.", TvHomeNotchFacts.count("1,2 Mio. Abonnenten"));
        assertEquals("3", TvHomeNotchFacts.count("3 million"));
        assertNull(TvHomeNotchFacts.count("No subscribers"));
        assertNull(TvHomeNotchFacts.count(null));
    }

    @Test
    public void theOverviewHandsItsFocusToTheNotch() throws IOException {
        String title = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/widgets/browse/NavigateTitleView.java");
        assertEquals("The title sets the notch up with its clock, again after a dialog and when the title's branding changes", 4,
                title.split("TvHomeNotchBrowse.apply\\(mGlobalClock\\)", -1).length);
        for (String grid : new String[] {"MultipleRowsFragment", "MultiVideoGridFragment", "VideoGridFragment"}) {
            String source = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/browse/video/" + grid + ".java");
            assertTrue(grid + " tells the notch which card has the focus",
                    source.contains(grid.equals("MultiVideoGridFragment") ? "TvHomeNotchBrowse.selected(itemViewHolder.view, (Video) item)"
                            : "TvHomeNotchBrowse.focus(itemViewHolder.view, (Video) item)"));
        }
        String search = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/search/tags/SearchTagsFragment.java");
        assertTrue("The search results tell the notch too", search.contains("TvHomeNotchBrowse.focus(mSelectedView, (Video) item)"));
        String browse = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeNotchBrowse.java");
        assertEquals("The facts are asked for once the focus rests", 400, TvHomeNotchBrowse.REST_MS);
        assertTrue("Asked for once per video, kept after", browse.contains("sVideos.get(key)") && browse.contains("sVideos.put(videoId, facts)"));
        assertTrue("The cards around the focus are asked for ahead, after the rest",
                browse.contains("ahead(notch, card);") && browse.contains("TvHomeNotchPreload.order(cards, x, y,"));
        assertTrue("Not through MediaServiceManager, whose one metadata request the player shares",
                !browse.contains("MediaServiceManager"));
    }

    private static String read(String path) throws IOException {
        File file = new File(path);
        assertTrue("Source not found: " + file.getAbsolutePath(), file.isFile());
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }
}
