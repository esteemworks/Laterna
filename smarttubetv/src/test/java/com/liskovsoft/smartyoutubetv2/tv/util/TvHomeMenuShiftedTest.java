package com.liskovsoft.smartyoutubetv2.tv.util;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * The account row's plate lights up through [TvHomeMenu.Shifted]: the plate fades, Shifted passes the change on, the
 * row draws. A drawable keeps its callback only weakly, so an anonymous callback was lost with the next garbage
 * collection, and the row stayed dark with the focus on it (32.87.2 on the Grundig and the TCL). These checks keep it
 * from coming back. Plain JUnit: the project's Robolectric cannot read the classes of JDK 17.
 */
public class TvHomeMenuShiftedTest {
    @Test
    public void shiftedHoldsItsCallback() {
        boolean held = false;
        for (Field field : TvHomeMenu.Shifted.class.getDeclaredFields()) {
            if (field.getType() == android.graphics.drawable.Drawable.Callback.class
                    && Modifier.isFinal(field.getModifiers()) && !Modifier.isStatic(field.getModifiers())) {
                held = true;
            }
        }
        assertTrue("TvHomeMenu.Shifted must keep the callback it gives its plate in a final field", held);
    }

    @Test
    public void noDrawableGetsAnAnonymousCallback() throws IOException {
        File dir = new File("src/main/java/com/liskovsoft/smartyoutubetv2/tv/util");
        File[] files = dir.listFiles((d, name) -> name.startsWith("TvHome") && name.endsWith(".java"));
        assertTrue("TV Home sources not found from " + new File(".").getAbsolutePath(), files != null && files.length > 0);
        Pattern anonymous = Pattern.compile("\\.setCallback\\(\\s*new\\s+(android\\.graphics\\.drawable\\.Drawable\\.)?Callback\\s*\\(");
        List<String> found = new ArrayList<>();
        for (File file : files) {
            String[] lines = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).split("\n");
            for (int i = 0; i < lines.length; i++) {
                if (anonymous.matcher(lines[i]).find()) {
                    found.add(file.getName() + ":" + (i + 1));
                }
            }
        }
        if (!found.isEmpty()) {
            fail("A drawable keeps its callback only weakly; hold it in a field instead: " + found);
        }
    }
}
