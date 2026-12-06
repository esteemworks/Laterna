package com.liskovsoft.smartyoutubetv2.tv.util;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The notch's times read like the player's, and the player's buttons that grow with their name move their neighbours
 * instead of covering them (32.87.7: SmartTube's bar keeps the buttons' centres apart, so a grown plate lay over the
 * next button, and the names kept every cell wide until the second group fell into a row of its own). Plain JUnit.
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
    public void aNameAtRestTakesNoRoom() throws IOException {
        String look = read("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/TvHomeLook.java");
        assertTrue("The name beside a player button starts 0 wide, so the cell stays a cell",
                look.contains("new FrameLayout.LayoutParams(0,") && look.contains("nameParams.width = Math.max(0, lp.width - nameStart)"));
    }

    private static String read(String path) throws IOException {
        File file = new File(path);
        assertTrue("Source not found: " + file.getAbsolutePath(), file.isFile());
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }
}
