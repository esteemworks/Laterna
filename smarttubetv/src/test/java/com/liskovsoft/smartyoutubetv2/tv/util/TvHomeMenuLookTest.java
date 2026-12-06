package com.liskovsoft.smartyoutubetv2.tv.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** How a menu row is known by its name (design: Round 4, R3). */
public class TvHomeMenuLookTest {
    @Test
    public void aPlainNameFitsOnlyWhole() {
        assertTrue(TvHomeMenuLook.fits("Play next", "Play next"));
        assertFalse(TvHomeMenuLook.fits("Play next video", "Play next"));
        assertFalse(TvHomeMenuLook.fits("Play", "Play next"));
    }

    @Test
    public void aNameWithAPlaceholderFitsByItsBeginning() {
        assertTrue(TvHomeMenuLook.fits("Add to Evening walks", "Add to %s"));
        assertTrue(TvHomeMenuLook.fits("Remove from Evening walks", "Remove from %s"));
        assertFalse(TvHomeMenuLook.fits("Share", "Add to %s"));
        assertTrue(TvHomeMenuLook.fits("Zu Abendrunden hinzufügen", "Zu %s hinzufügen"));
        assertTrue(TvHomeMenuLook.fits("Add to Evening walks", "Add to %1$s"));
    }

    @Test
    public void theFactsPartAtANoBreakSpaceAsAtADot() {
        // Home of 06.12.2026 gave "CinemaLux     804K     2d ago"; other pages "Slow Rivers • 820K views".
        org.junit.Assert.assertEquals(java.util.Arrays.asList("CinemaLux", "804K", "2d ago"),
                TvHomeMenuHead.parts("CinemaLux     804K     2d ago"));
        org.junit.Assert.assertEquals(java.util.Arrays.asList("Slow Rivers", "820K views", "2 weeks ago"),
                TvHomeMenuHead.parts("Slow Rivers • 820K views • 2 weeks ago"));
        org.junit.Assert.assertEquals(java.util.Collections.singletonList("Fireplace 4K"), TvHomeMenuHead.parts("Fireplace 4K"));
    }

    @Test
    public void aPlaceholderAtTheStartFitsNothing() {
        // "%s" alone or a word too short would catch every row.
        assertFalse(TvHomeMenuLook.fits("Anything", "%s"));
        assertFalse(TvHomeMenuLook.fits("An item", "A %s"));
    }
}
