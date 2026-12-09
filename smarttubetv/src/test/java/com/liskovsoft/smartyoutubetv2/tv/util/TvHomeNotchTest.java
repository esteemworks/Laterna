package com.liskovsoft.smartyoutubetv2.tv.util;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The notch's times read like the player's, the player's buttons stand side by side and name themselves in a tooltip
 * under their group, the playback mode is a page of choices, the notch makes room for its line, and one veil lies
 * under controls and suggestions (32.87.8). Plain JUnit.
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
    public void theNotchMakesRoomForItsLine() throws IOException {
        String notch = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeNotch.java");
        assertTrue("With the progress line the notch is 60 high, the line clear of the pictures",
                notch.contains("mHeightLined = TvHomeGlass.pxi(context, small ? 46 : 60)")
                        && notch.contains("line() ? mHeightLined : mHeight"));
    }

    @Test
    public void theSmallNotchIsFlatterAndFollowsAtOnce() throws IOException {
        String notch = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeNotch.java");
        assertTrue("Small, the notch is 40 high instead of 52 and draws at four fifths",
                notch.contains("mHeight = TvHomeGlass.pxi(context, small ? 40 : 52)") && notch.contains("float f = small ? 0.8f : 1f"));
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

    private static String read(String path) throws IOException {
        File file = new File(path);
        assertTrue("Source not found: " + file.getAbsolutePath(), file.isFile());
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }
}
