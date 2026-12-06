package com.liskovsoft.smartyoutubetv2.tv.util;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Two things seen on a start and kept from coming back. The window showed an older picture of the town until the
 * scene was drawn, ten seconds after an update; now it shows the scene as it was last built, or the night of the start
 * window. And the code to scan in Sign in stood higher than the words beside it; now it is centred on them. Plain JUnit,
 * reading the sources: the project's Robolectric cannot read the classes of JDK 17.
 */
public class TvHomeStartAndSignInTest {
    private static final String UTIL = "src/main/java/com/liskovsoft/smartyoutubetv2/tv/util/";

    @Test
    public void noOlderPictureStandsBeforeTheScene() throws IOException {
        File res = new File("src/main/res");
        File[] folders = res.listFiles((d, name) -> name.startsWith("drawable"));
        assertTrue("Resources not found from " + new File(".").getAbsolutePath(), folders != null && folders.length > 0);
        for (File folder : folders) {
            File[] old = folder.listFiles((d, name) -> name.startsWith("tvhome_backdrop"));
            assertFalse("An older picture of the scene is back in " + folder.getName(), old != null && old.length > 0);
        }
        String styles = read("src/main/res/values/tvhome_styles.xml");
        assertTrue("The window starts with the night of the start window",
                styles.contains("<item name=\"android:windowBackground\">@color/tvhome_night</item>"));
        assertTrue("The background manager starts with the night as well",
                styles.contains("<item name=\"shelfBackground\">@color/tvhome_night</item>"));
        String scene = read(UTIL + "TvHomeScene.java");
        assertTrue("Until it stands, the scene shows itself as last built", scene.contains("standIn(context)"));
        assertFalse("No picture from the resources stands in for the scene", scene.contains("R.drawable."));
    }

    @Test
    public void signInCodeIsCentredOnItsWords() throws IOException {
        String look = read(UTIL + "TvHomeLook.java");
        int start = look.indexOf("public static void guidedStep(");
        int end = look.indexOf("private static void guidedRow(", start);
        assertTrue("guidedStep not found", start > 0 && end > start);
        assertTrue("The code to scan must be centred on the text beside it",
                look.substring(start, end).contains("centerGuidanceIcon(v)"));
        assertTrue(look.contains("return (textTop + textBottom - height) / 2;"));
        assertTrue("The card around the code must be as square as the code",
                look.substring(start, end).contains("setAdjustViewBounds(true)"));
    }

    /** Signed out on a first start, SmartTube jumps to Music; Laterna stays on Home, where the sign-in hint stands. */
    @Test
    public void signedOutStartStaysOnHome() throws IOException {
        String browse = read("../common/src/main/java/com/liskovsoft/smartyoutubetv2/common/app/presenters/BrowsePresenter.java");
        int at = browse.indexOf("bootSectionId = MediaGroup.TYPE_MUSIC;");
        assertTrue("SmartTube's jump to Music not found", at > 0);
        String condition = browse.substring(browse.lastIndexOf("if (", at), at);
        assertTrue("Laterna must not jump to Music when signed out", condition.contains("LaternaData.isOn(getContext())"));
    }

    private static String read(String path) throws IOException {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }
}
