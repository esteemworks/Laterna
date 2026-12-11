package com.liskovsoft.smartyoutubetv2.tv.util;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.Assert.assertTrue;

/**
 * The channel page in Laterna's look: its head carries Subscribe, the bell, the search and the order; SmartTube's row of
 * search and order above the videos stays out (Up from the videos slid the page down onto it); the head names the
 * channel by the author most of its videos carry, not a collaboration's double name. Plain JUnit, reading the sources.
 */
public class TvHomeChannelActionsTest {
    private static String read(String path) throws IOException {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    @Test
    public void searchRowStaysOutInLaternasLook() throws IOException {
        String fragment = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/channel/ChannelFragment.java");
        assertTrue(fragment.contains("isChannelSearchBarEnabled() && !TvHomeLook.isOn(getContext())"));
        assertTrue("The found videos' row is the first without the search row", fragment.contains("boolean found = mFound && index == 1;"));
    }

    @Test
    public void headCarriesTheActions() throws IOException {
        String look = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeLook.java");
        assertTrue(look.contains("TvHomeChannelActions.attach(words, page);"));
        assertTrue(look.contains("TvHomeChannelActions.update(head, channelId, title, group, channel);"));
        assertTrue("The name most videos carry, not the first video's", look.contains("title = channelName(group);"));
    }

    @Test
    public void bannerLivesAtTheTopAndFadesIntoItsColor() throws IOException {
        String banner = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeChannelBanner.java");
        assertTrue("Only with the switch on", banner.contains("!LaternaData.channelBanner()"));
        assertTrue("Behind the page", banner.contains("content.addView(layer, 0,"));
        assertTrue("At the screen's width, never blown up", banner.contains("replaceFirst(\"=w\" + Math.max(1280, width) + \"-\")"));
        assertTrue("The color in the theme's range", banner.contains("Math.max(0.62f, Math.min(0.80f, hsl[2]))"));
        assertTrue("Asked without an account", !banner.contains("Authorization"));
    }

    @Test
    public void stateComesFromAVideoTheChannelOwns() throws IOException {
        String actions = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeChannelActions.java");
        assertTrue(actions.contains("if (owns(metadata, key, name)) {"));
        assertTrue("Subscribe hides until the state is known", actions.contains("boolean shown = state.known && state.channelId != null;"));
        assertTrue("The bell only while subscribed", actions.contains("boolean ringing = state.known && state.subscribed && !state.bell.isEmpty();"));
    }
}
