package com.liskovsoft.smartyoutubetv2.tv.util;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The backup carries Laterna's name and Laterna's own settings. Plain JUnit, reading the sources: the classes of
 * common reach into Android as soon as they load.
 */
public class TvHomeBackupTest {
    private static final String MISC = "../common/src/main/java/com/liskovsoft/smartyoutubetv2/common/misc/";
    private static final String UTILS = "../common/src/main/java/com/liskovsoft/smartyoutubetv2/common/utils/";

    @Test
    public void laternaSettingsAreBackedUp() throws IOException {
        String utils = read(UTILS + "Utils.java");
        int start = utils.indexOf("BACKUP_PREFS = {");
        int end = utils.indexOf("};", start);
        assertTrue("BACKUP_PREFS not found", start > 0 && end > start);
        assertTrue("laterna.xml (LaternaData) must be in the backup", utils.substring(start, end).contains("\"laterna.xml\""));
    }

    @Test
    public void backupFoldersCarryLaternasName() throws IOException {
        assertTrue(read(UTILS + "LaternaFamily.java").contains("BACKUP_FOLDER = \"LaternaBackup\""));
        for (String name : new String[] {"GDriveBackupManager.java", "BackupAndRestoreHelper.java", "BackupAndRestoreManager.java"}) {
            assertFalse(name + " names a backup folder SmartTube's", read(MISC + name).contains("\"SmartTubeBackup"));
        }
    }

    private static String read(String path) throws IOException {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }
}
