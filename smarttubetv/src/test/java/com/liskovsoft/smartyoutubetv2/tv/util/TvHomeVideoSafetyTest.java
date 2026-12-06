package com.liskovsoft.smartyoutubetv2.tv.util;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Nothing in the app copies pixels out of the playing video. The TCL's Realtek driver crashed in PixelCopy on the
 * video surface (RenderThread, rtk_video_decompress_plane, four times on 06.12.2026); TextureView.getBitmap reads the
 * same buffers. Plain JUnit, reading the sources.
 */
public class TvHomeVideoSafetyTest {
    @Test
    public void noFrameIsCopiedFromTheVideo() throws IOException {
        List<String> found = new ArrayList<>();
        for (String dir : new String[] {"src/main/java", "../common/src/main/java"}) {
            File root = new File(dir);
            assertTrue("Sources not found: " + root.getAbsolutePath(), root.isDirectory());
            scan(root, found);
        }
        if (!found.isEmpty()) {
            fail("Copying pixels from the video crashes the TCL's driver: " + found);
        }
    }

    private static void scan(File dir, List<String> found) throws IOException {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (file.isDirectory()) {
                scan(file, found);
            } else if (file.getName().endsWith(".java")) {
                String[] lines = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).split("\n");
                for (int i = 0; i < lines.length; i++) {
                    String line = lines[i].trim();
                    if (line.startsWith("*") || line.startsWith("//")) {
                        continue;
                    }
                    if (line.contains("PixelCopy.request(") || (line.contains("TextureView") && line.contains(".getBitmap("))) {
                        found.add(file.getName() + ":" + (i + 1));
                    }
                }
            }
        }
    }
}
