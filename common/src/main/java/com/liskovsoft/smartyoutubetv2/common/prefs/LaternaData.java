package com.liskovsoft.smartyoutubetv2.common.prefs;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import androidx.annotation.Nullable;
import com.liskovsoft.smartyoutubetv2.common.R;

/**
 * Laterna's own settings: the background, the accent, the glass and the motion. Read where the look is drawn (TvHomeLook,
 * TvHomeGlass, TvHomeScene), set on Laterna's page of the settings (LaternaSettingsPresenter).
 * <p>
 * The accent is one of Laterna's colors, or the one of Andito (TV Home before), the launcher of the same family, while
 * that is the TV's home screen. The launcher tells its color through a small provider of its own
 * (io.github.esteemworks.andito.look, as TV Home local.tvhome.look); Laterna asks it once per start of the app and keeps
 * the answer, so a color once taken stays when the launcher goes.
 */
public final class LaternaData {
    /** How milky the glass is, as on the launcher: frosted, soft or clear, from most to least. */
    public static final String GLASS_FROSTED = "frosted";
    public static final String GLASS_SOFT = "soft";
    public static final String GLASS_CLEAR = "clear";

    /**
     * The backgrounds (TvHomeScene): the lantern festoons seen from a terrace over the town, and a magic lantern show
     * in a hall; each also as an OLED cut, the same scene in black where only its core keeps the accent. The same two
     * motifs come once more in depth (TvHomeDepth): layers from far to near, the far ones soft, mist between them.
     */
    public static final String BACKGROUND_LANTERNS = "lanterns";
    public static final String BACKGROUND_LANTERNS_OLED = "lanterns_oled";
    public static final String BACKGROUND_MAGICA = "magica";
    public static final String BACKGROUND_MAGICA_OLED = "magica_oled";
    public static final String BACKGROUND_DEPTH_LANTERNS = "depth_lanterns";
    public static final String BACKGROUND_DEPTH_LANTERNS_OLED = "depth_lanterns_oled";
    public static final String BACKGROUND_DEPTH_MAGICA = "depth_magica";
    public static final String BACKGROUND_DEPTH_MAGICA_OLED = "depth_magica_oled";
    /**
     * Plain (TvHomePlain): no motif, as Andito's. A stack of large sheets of nearly the same grey with a breath of the
     * accent, almost black in the dark and almost white in the light mode; its OLED cut is the stack in black with the
     * edges as fine lines in the accent.
     */
    public static final String BACKGROUND_PLAIN = "plain";
    public static final String BACKGROUND_PLAIN_OLED = "plain_oled";
    public static final String[] BACKGROUND_IDS = {BACKGROUND_LANTERNS, BACKGROUND_LANTERNS_OLED, BACKGROUND_MAGICA,
            BACKGROUND_MAGICA_OLED, BACKGROUND_DEPTH_LANTERNS, BACKGROUND_DEPTH_LANTERNS_OLED, BACKGROUND_DEPTH_MAGICA,
            BACKGROUND_DEPTH_MAGICA_OLED, BACKGROUND_PLAIN, BACKGROUND_PLAIN_OLED};

    /** True for the OLED cuts: they stay dark in the light mode (decided 06.12.2026, option A). */
    public static boolean isOled(String background) {
        return background.endsWith("_oled");
    }

    /**
     * Light and dark (design L5): like Andito (Laterna asks Andito which mode it is in), with the sun (light from sunrise
     * to sunset), always light or always dark. Like Andito is the default while Andito answers, else with the sun.
     */
    public static final String MODE_ANDITO = "andito";
    public static final String MODE_SUN = "sun";
    public static final String MODE_LIGHT = "light";
    public static final String MODE_DARK = "dark";

    /** The accent that follows the launcher. */
    public static final String ACCENT_LAUNCHER = "launcher";

    /**
     * The accents: Laterna's red, then the family's worlds in the launcher's order (Look.kt, Worlds), each with its
     * light, strong and deep tone. Laterna red, Neon and the first eleven keep the tones Laterna's scene had.
     */
    public static final String[] ACCENT_IDS = {
            "laterna", "midnight", "lagoon", "ember", "sunset", "aurora", "flamingo", "cherry", "lavender", "sky", "mint",
            "forest", "lime", "sun", "mocha", "slate", "nightgold", "neon"};
    public static final String[] ACCENT_NAMES = {
            "Laterna red", "Midnight", "Lagoon", "Ember", "Sunset", "Aurora", "Flamingo", "Cherry", "Lavender", "Sky", "Mint",
            "Forest", "Lime", "Sun", "Mocha", "Slate", "Night gold", "Neon"};
    private static final int[][] ACCENT_TONES = {
            {0xFFFF8A8A, 0xFFE03438, 0xFF5C0011},
            {0xFF748FFC, 0xFF4C63D9, 0xFF364FC7},
            {0xFF99E9F2, 0xFF15AABF, 0xFF0B6F80},
            {0xFFFF8C4A, 0xFFD9530B, 0xFFA8340A},
            {0xFFFFD43B, 0xFFFF6B6B, 0xFF7048E8},
            {0xFF69DB7C, 0xFF22B8CF, 0xFF7048E8},
            {0xFFFFDEEB, 0xFFF06595, 0xFFA61E4D},
            {0xFFFF8787, 0xFFE03131, 0xFF5C0011},
            {0xFFE5DBFF, 0xFF9775FA, 0xFF5F3DC4},
            {0xFFD0EBFF, 0xFF4DABF7, 0xFF1864AB},
            {0xFFE6FCF5, 0xFF38D9A9, 0xFF087F5B},
            {0xFF8CE99A, 0xFF2F9E44, 0xFF0B3D1A},
            {0xFFF4FCE3, 0xFFA9E34B, 0xFF5C940D},
            {0xFFFFF3BF, 0xFFFCC419, 0xFFE67700},
            {0xFFF3D9B1, 0xFFA9714B, 0xFF4A2C17},
            {0xFFE9ECEF, 0xFF868E96, 0xFF212529},
            {0xFFFFD43B, 0xFF4A3B12, 0xFF0D0D0D},
            {0xFFFFB3D6, 0xFFFF3E8E, 0xFF8C0A4B}};

    /**
     * Where the family's launcher tells its color: Andito first, then TV Home, its name before, while that is still
     * installed. The first that is the home screen wins; else the first that answers, for its color alone.
     */
    private static final Uri[] LAUNCHER_LOOKS = {
            Uri.parse("content://io.github.esteemworks.andito.look/look"),
            Uri.parse("content://local.tvhome.look/look")};

    private static LaternaData sInstance;
    private final SharedPreferences mPrefs;
    /** What was chosen, or null while nothing was: then the launcher's color while it is in use, else Laterna red. */
    @Nullable
    private static String sChosen;
    private static boolean sMotion = true;
    private static boolean sChannelBanner = true;
    private static boolean sAutoUpdate = true;
    private static int sBar = -1; // set from the preferences when the data is made
    private static String sGlass = GLASS_FROSTED;
    private static String sBackground = BACKGROUND_LANTERNS;
    /** The mode chosen, or null while none was: then like Andito where Andito answers, else with the sun. */
    @Nullable
    private static String sMode;
    /** Andito's mode as it last answered (light, dark, or anything else for with the sun); null when it never did. */
    @Nullable
    private static String sLauncherMode;
    private static int sNotchLeft = 1; // NOTCH_CHANNEL, set from the preferences when the data is made
    private static int sNotchRight = 3; // NOTCH_TIME_LEFT
    private static boolean sNotchLine = true;
    private static boolean sNotchChapters = true;
    private static boolean sNotchSmall;
    private static boolean sNotchDate;
    private static boolean sNotchBrowse;
    private static int sNotchBrowseLeft = NotchSlots.CARD_CHANNEL;
    private static int sNotchBrowseRight = NotchSlots.CARD_DETAILS;
    private static int sNotchBrowseHold = NotchSlots.HOLD_FOCUS;
    /** The launcher's color as last read, kept; null until it was read once. */
    @Nullable
    private static int[] sLauncherTones;
    private static String sLauncherName = "";
    /** True while the launcher answered at this start and said it is the home screen. */
    private static boolean sLauncherInUse;

    private LaternaData(Context context) {
        mPrefs = context.getApplicationContext().getSharedPreferences("laterna", Context.MODE_PRIVATE);
        sChosen = mPrefs.getString("accent", null);
        sMotion = mPrefs.getBoolean("motion", true);
        sChannelBanner = mPrefs.getBoolean("channelBanner", true);
        sAutoUpdate = mPrefs.getBoolean("autoUpdate", true);
        sBar = mPrefs.getInt("bar", BAR_DEFAULT);
        sGlass = mPrefs.getString("glass", GLASS_FROSTED);
        sBackground = mPrefs.getString("background", BACKGROUND_LANTERNS);
        sMode = mPrefs.getString("mode", null);
        sNotchLeft = mPrefs.getInt("notchLeft", NOTCH_CHANNEL);
        sNotchRight = mPrefs.getInt("notchRight", NOTCH_TIME_LEFT);
        sNotchLine = mPrefs.getBoolean("notchLine", true);
        sNotchChapters = mPrefs.getBoolean("notchChapters", true);
        sNotchSmall = mPrefs.getBoolean("notchSmall", false);
        sNotchDate = mPrefs.getBoolean("notchDate", false);
        sNotchBrowse = mPrefs.getBoolean("notchBrowse", false);
        sNotchBrowseLeft = NotchSlots.valid(mPrefs.getInt("notchBrowseLeft", NotchSlots.CARD_CHANNEL), NotchSlots.BROWSE);
        sNotchBrowseRight = NotchSlots.valid(mPrefs.getInt("notchBrowseRight", NotchSlots.CARD_DETAILS), NotchSlots.BROWSE);
        sNotchBrowseHold = NotchSlots.hold(mPrefs.getInt("notchBrowseHold", NotchSlots.HOLD_FOCUS));
        if (mPrefs.getInt("notchVersion", 1) < NotchSlots.VERSION) {
            // The date became the switch of the notch's clock: a side that showed it shows nothing, the switch turns on.
            int[] moved = NotchSlots.migrate(sNotchLeft, sNotchRight, sNotchDate);
            sNotchLeft = moved[0];
            sNotchRight = moved[1];
            sNotchDate = moved[2] == 1;
            mPrefs.edit().putInt("notchLeft", sNotchLeft).putInt("notchRight", sNotchRight).putBoolean("notchDate", sNotchDate)
                    .putInt("notchVersion", NotchSlots.VERSION).apply();
        }
        String tones = mPrefs.getString("launcherTones", null);
        sLauncherTones = parseTones(tones);
        sLauncherName = mPrefs.getString("launcherName", "");
        readLauncher(context.getApplicationContext());
        if (!mPrefs.getBoolean("upOpensControls", false)) {
            // Up with the controls hidden opens them, as in SmartTube before 32.87. SmartTube's Next chapter with Up button
            // (its German label said next episode) took Up over on the TVs without anyone choosing it knowingly: off once,
            // it stays a choice under the key mapping.
            PlayerTweaksData tweaks = PlayerTweaksData.instance(context);
            if (tweaks.isQuickSkipChaptersEnabled()) {
                tweaks.setQuickSkipChaptersEnabled(false);
            }
            mPrefs.edit().putBoolean("upOpensControls", true).apply();
        }
    }

    public static LaternaData instance(Context context) {
        if (sInstance == null) {
            sInstance = new LaternaData(context);
        }
        return sInstance;
    }

    /**
     * True in Laterna: the look of TV Home is on, always. It hangs on the build, not on a setting, so that no choice
     * (SmartTube's color schemes, a backup of SmartTube played back) can switch it off by mistake.
     */
    public static boolean isOn(@Nullable Context context) {
        return context != null && context.getResources().getBoolean(R.bool.laterna);
    }

    /** True while Andito is the TV's home screen and tells its color: only then is "Like Andito" offered. */
    public static boolean launcherInUse() {
        return sLauncherInUse && sLauncherTones != null;
    }

    /** The launcher's color as last read (its name, such as Midnight), empty until it was read once. */
    public static String launcherName() {
        return sLauncherName;
    }

    /** The accent in effect: one of {@link #ACCENT_IDS}, or {@link #ACCENT_LAUNCHER}. */
    public static String accent() {
        String chosen = sChosen != null ? sChosen : (launcherInUse() ? ACCENT_LAUNCHER : ACCENT_IDS[0]);
        if (ACCENT_LAUNCHER.equals(chosen)) {
            return sLauncherTones != null ? ACCENT_LAUNCHER : ACCENT_IDS[0];
        }
        return indexOf(chosen) >= 0 ? chosen : ACCENT_IDS[0];
    }

    /** A key that changes whenever the accent's tones do, also while it follows the launcher (TvHomeScene). */
    public static String accentKey() {
        String accent = accent();
        if (ACCENT_LAUNCHER.equals(accent) && sLauncherTones != null) {
            return accent + Integer.toHexString(sLauncherTones[0]) + Integer.toHexString(sLauncherTones[1])
                    + Integer.toHexString(sLauncherTones[2]);
        }
        return accent;
    }

    /** The name of the accent in effect, as the settings show it. */
    public static String accentName(Context context) {
        String accent = accent();
        if (ACCENT_LAUNCHER.equals(accent)) {
            return context.getString(R.string.laterna_accent_andito);
        }
        return ACCENT_NAMES[Math.max(0, indexOf(accent))];
    }

    /** Light, strong and deep tone of an accent, by its id; Laterna red for one not known. */
    public static int[] tones(String accent) {
        if (ACCENT_LAUNCHER.equals(accent) && sLauncherTones != null) {
            return sLauncherTones.clone();
        }
        return ACCENT_TONES[Math.max(0, indexOf(accent))].clone();
    }

    /**
     * The color of the accent in effect: its strong tone. A strong tone so dark that it would vanish on the dark glass
     * (Night gold's olive) gives way to the light one, as the launcher lightens its accent in the dark.
     */
    public static int accentColor() {
        int[] tones = tones(accent());
        return luminance(tones[1]) < 0.06 ? tones[0] : tones[1];
    }

    public void setAccent(String id) {
        sChosen = id;
        mPrefs.edit().putString("accent", id).apply();
    }

    /** True for the accent the settings show as chosen (the one in effect). */
    public static boolean isAccent(String id) {
        return id.equals(accent());
    }

    public static boolean motion() {
        return sMotion;
    }

    /**
     * Whether a channel's page shows the channel's banner at its top, fading into a color of the banner, in place of
     * the scene (Leon, 11.12.2026).
     */
    public static boolean channelBanner() {
        return sChannelBanner;
    }

    public void setChannelBanner(boolean banner) {
        sChannelBanner = banner;
        mPrefs.edit().putBoolean("channelBanner", banner).apply();
    }

    /** The background in effect: one of {@link #BACKGROUND_IDS}, the lanterns for one not known. */
    public static String background() {
        for (String id : BACKGROUND_IDS) {
            if (id.equals(sBackground)) {
                return id;
            }
        }
        return BACKGROUND_LANTERNS;
    }

    public void setBackground(String background) {
        sBackground = background;
        mPrefs.edit().putString("background", background).apply();
    }

    /** The light and dark mode in effect: one of the MODE_ values. Like Andito only while Andito answers. */
    public static String mode() {
        String mode = sMode;
        if (MODE_ANDITO.equals(mode) || mode == null) {
            return sLauncherMode != null ? MODE_ANDITO : MODE_SUN;
        }
        return MODE_SUN.equals(mode) || MODE_LIGHT.equals(mode) || MODE_DARK.equals(mode) ? mode : MODE_SUN;
    }

    public void setMode(String mode) {
        sMode = mode;
        mPrefs.edit().putString("mode", mode).apply();
    }

    /** Andito's mode as it last answered: light, dark, or anything else for with the sun; null when it never did. */
    @Nullable
    public static String launcherMode() {
        return sLauncherMode;
    }

    /** Whether Andito answered, so that "Like Andito" can be offered. */
    public static boolean launcherAnswers() {
        return sLauncherMode != null;
    }

    /**
     * Whether Laterna is light right now: by the mode, Andito's or the sun's. Never with an OLED background, whose point
     * is black (decided 06.12.2026, option A). The player over a video stays dark whatever this says (TvHomeGlass).
     */
    public static boolean light() {
        if (isOled(background())) {
            return false;
        }
        String mode = mode();
        if (MODE_ANDITO.equals(mode)) {
            mode = "light".equals(sLauncherMode) ? MODE_LIGHT : "dark".equals(sLauncherMode) ? MODE_DARK : MODE_SUN;
        }
        if (MODE_LIGHT.equals(mode)) {
            return true;
        }
        if (MODE_DARK.equals(mode)) {
            return false;
        }
        return daylight();
    }

    /**
     * The base context of a screen in the light or the dark: Android's night mode set from Laterna's, so the screen's
     * resources (the tvhome colors under values-notnight) and everything that asks the screen's configuration
     * (TvHomeGlass.of) take the light or the dark look. A screen over a video stays dark: the player, and a dialog that
     * opens over it. For MotherActivity.attachBaseContext; outside Laterna the context is returned as it is.
     */
    @Nullable
    public static Context look(android.app.Activity activity, @Nullable Context base) {
        if (base == null || !isOn(base)) {
            return base;
        }
        instance(base);
        boolean overVideo = activity.getClass().getSimpleName().contains("Playback")
                || (activity.getClass().getSimpleName().contains("Dialog")
                && com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager.instance(base).getTopView()
                == com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView.class);
        boolean light = light() && !overVideo;
        android.content.res.Configuration config = new android.content.res.Configuration(base.getResources().getConfiguration());
        config.uiMode = (config.uiMode & ~android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                | (light ? android.content.res.Configuration.UI_MODE_NIGHT_NO : android.content.res.Configuration.UI_MODE_NIGHT_YES);
        return base.createConfigurationContext(config);
    }

    /** True for a context of a screen in the light look (look()), false for one in the dark or outside Laterna. */
    public static boolean light(@Nullable Context context) {
        return context != null && isOn(context) && light() && (context.getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_NO;
    }

    /** True between sunrise and sunset, as Andito counts them (Look.kt, Sun: the middle of Germany). */
    public static boolean daylight() {
        int[] turns = sunTurns(java.util.Calendar.getInstance());
        java.util.Calendar now = java.util.Calendar.getInstance();
        int minute = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE);
        return minute >= turns[0] && minute < turns[1];
    }

    /** Sunrise and sunset in minutes after local midnight, as Andito's Sun.riseAndSet (51.2 N, 10.4 E). */
    public static int[] sunTurns(java.util.Calendar now) {
        int day = now.get(java.util.Calendar.DAY_OF_YEAR);
        double offset = now.getTimeZone().getOffset(now.getTimeInMillis()) / 60000.0;
        double b = 2 * Math.PI * (day - 81) / 364.0;
        double equationOfTime = 9.87 * Math.sin(2 * b) - 7.53 * Math.cos(b) - 1.5 * Math.sin(b);
        double declination = Math.toRadians(-23.44) * Math.cos(2 * Math.PI / 365.0 * (day + 10));
        double latitude = Math.toRadians(51.2);
        double cosHour = (Math.sin(Math.toRadians(-0.833)) - Math.sin(latitude) * Math.sin(declination))
                / (Math.cos(latitude) * Math.cos(declination));
        double halfDay = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, cosHour)))) * 4;
        double noon = 720 - 4 * 10.4 - equationOfTime + offset;
        return new int[] {(int) Math.round(noon - halfDay), (int) Math.round(noon + halfDay)};
    }

    /** Asks Andito again for its mode and color, for a screen that comes back to the front. Cheap, quiet on failure. */
    public static void refreshLauncher(Context context) {
        if (sInstance != null) {
            sInstance.readLauncher(context.getApplicationContext());
        }
    }

    public static String glass() {
        return sGlass;
    }

    public void setGlass(String glass) {
        sGlass = glass;
        mPrefs.edit().putString("glass", glass).apply();
    }

    /**
     * The player's buttons that stand in the bar, as flags of PlayerTweaksData; every other button switched on in
     * SmartTube's settings waits under More. By default the six one reaches for while watching.
     */
    public static final int BAR_DEFAULT = PlayerTweaksData.PLAYER_BUTTON_LIKE | PlayerTweaksData.PLAYER_BUTTON_DISLIKE
            | PlayerTweaksData.PLAYER_BUTTON_OPEN_CHANNEL | PlayerTweaksData.PLAYER_BUTTON_SUBTITLES
            | PlayerTweaksData.PLAYER_BUTTON_HIGH_QUALITY | PlayerTweaksData.PLAYER_BUTTON_VIDEO_SPEED;

    public static int bar() {
        return sBar == -1 ? BAR_DEFAULT : sBar;
    }

    public static boolean inBar(int button) {
        return (bar() & button) != 0;
    }

    public void setInBar(int button, boolean inBar) {
        sBar = inBar ? bar() | button : bar() & ~button;
        mPrefs.edit().putInt("bar", sBar).apply();
    }

    /**
     * What the notch in the player shows beside the time, left and right of it (design N5): nothing, the channel's
     * picture, a ring of how far the video is, the time left, when it ends, its likes or the chapter's number. By default
     * the channel's picture and the time left, as the design shows it. The values are NotchSlots'; the date is no longer
     * one of them but the switch {@link #notchDate()}.
     */
    public static final int NOTCH_OFF = NotchSlots.OFF;
    public static final int NOTCH_CHANNEL = NotchSlots.CHANNEL;
    public static final int NOTCH_RING = NotchSlots.RING;
    public static final int NOTCH_TIME_LEFT = NotchSlots.TIME_LEFT;
    public static final int NOTCH_ENDS = NotchSlots.ENDS;
    public static final int NOTCH_LIKES = NotchSlots.LIKES;
    public static final int NOTCH_CHAPTER = NotchSlots.CHAPTER;
    public static final int NOTCH_CARD_CHANNEL = NotchSlots.CARD_CHANNEL;
    public static final int NOTCH_CARD_DETAILS = NotchSlots.CARD_DETAILS;
    public static final int[] NOTCH_ITEMS = NotchSlots.PLAYER;
    public static final int[] NOTCH_BROWSE_ITEMS = NotchSlots.BROWSE;

    /** Whether the notch's clock shows the date beside the time, in the player and in the overview. */
    public static boolean notchDate() {
        return sNotchDate;
    }

    public void setNotchDate(boolean date) {
        sNotchDate = date;
        mPrefs.edit().putBoolean("notchDate", date).apply();
    }

    /** Whether the notch also shows in the overview, where it takes the time from the bar's clock. */
    public static boolean notchBrowse() {
        return sNotchBrowse;
    }

    public void setNotchBrowse(boolean browse) {
        sNotchBrowse = browse;
        mPrefs.edit().putBoolean("notchBrowse", browse).apply();
    }

    public static int notchBrowseLeft() {
        return sNotchBrowseLeft;
    }

    public static int notchBrowseRight() {
        return sNotchBrowseRight;
    }

    public void setNotchBrowseLeft(int item) {
        sNotchBrowseLeft = item;
        mPrefs.edit().putInt("notchBrowseLeft", item).apply();
    }

    public void setNotchBrowseRight(int item) {
        sNotchBrowseRight = item;
        mPrefs.edit().putInt("notchBrowseRight", item).apply();
    }

    /**
     * How long the facts of the card with the focus stay in the overview's notch, in seconds, before its base content
     * returns: 3, 5, 7 or 10, or {@link NotchSlots#HOLD_FOCUS} for as long as the card has the focus.
     */
    public static int notchBrowseHold() {
        return sNotchBrowseHold;
    }

    public void setNotchBrowseHold(int seconds) {
        sNotchBrowseHold = NotchSlots.hold(seconds);
        mPrefs.edit().putInt("notchBrowseHold", sNotchBrowseHold).apply();
    }

    public static int notchLeft() {
        return sNotchLeft;
    }

    public static int notchRight() {
        return sNotchRight;
    }

    /** The line along the notch's lower edge that shows how far the video is. */
    public static boolean notchLine() {
        return sNotchLine;
    }

    /** Whether the notch names a chapter that begins. */
    public static boolean notchChapters() {
        return sNotchChapters;
    }

    /** Whether the notch is drawn small: flatter, with smaller type. */
    public static boolean notchSmall() {
        return sNotchSmall;
    }

    public void setNotchSmall(boolean small) {
        sNotchSmall = small;
        mPrefs.edit().putBoolean("notchSmall", small).apply();
    }

    public void setNotchLeft(int item) {
        sNotchLeft = item;
        mPrefs.edit().putInt("notchLeft", item).apply();
    }

    public void setNotchRight(int item) {
        sNotchRight = item;
        mPrefs.edit().putInt("notchRight", item).apply();
    }

    public void setNotchLine(boolean line) {
        sNotchLine = line;
        mPrefs.edit().putBoolean("notchLine", line).apply();
    }

    public void setNotchChapters(boolean chapters) {
        sNotchChapters = chapters;
        mPrefs.edit().putBoolean("notchChapters", chapters).apply();
    }

    /** Whether Laterna updates itself in the background where the family's manager is missing (LaternaSelfUpdate). */
    public boolean autoUpdate() {
        return sAutoUpdate;
    }

    public void setAutoUpdate(boolean auto) {
        sAutoUpdate = auto;
        mPrefs.edit().putBoolean("autoUpdate", auto).apply();
    }

    public void setMotion(boolean motion) {
        sMotion = motion;
        mPrefs.edit().putBoolean("motion", motion).apply();
    }

    /** Asks the launcher for its color. Quiet when it is not there, too old to answer, or not the home screen. */
    private void readLauncher(Context context) {
        if (!isOn(context)) {
            return;
        }
        boolean inUse = false;
        int[] tones = null;
        String name = null;
        String mode = null;
        for (Uri uri : LAUNCHER_LOOKS) {
            try (Cursor look = context.getContentResolver().query(uri, null, null, null, null)) {
                if (look == null || !look.moveToFirst()) {
                    continue;
                }
                boolean home = look.getInt(look.getColumnIndexOrThrow("in_use")) == 1;
                if (tones == null || home) {
                    tones = new int[] {
                            look.getInt(look.getColumnIndexOrThrow("tone_light")) | 0xFF000000,
                            look.getInt(look.getColumnIndexOrThrow("tone_strong")) | 0xFF000000,
                            look.getInt(look.getColumnIndexOrThrow("tone_deep")) | 0xFF000000};
                    name = look.getString(look.getColumnIndexOrThrow("name"));
                    inUse = home;
                    int modeAt = look.getColumnIndex("mode");
                    // Andito's mode: light, dark, or with the sun. TV Home before it did not tell one.
                    mode = modeAt >= 0 ? look.getString(modeAt) : null;
                }
                if (home) {
                    break;
                }
            } catch (RuntimeException e) {
                // No such launcher, or one that does not answer this way: ask the next.
            }
        }
        sLauncherInUse = inUse;
        sLauncherMode = tones != null && mode != null ? mode : null;
        if (tones == null) {
            return; // Laterna's own colors only
        }
        sLauncherTones = tones;
        sLauncherName = name != null ? name : "";
        mPrefs.edit().putString("launcherTones", tones[0] + "," + tones[1] + "," + tones[2])
                .putString("launcherName", sLauncherName).apply();
    }

    @Nullable
    private static int[] parseTones(@Nullable String tones) {
        if (tones == null) {
            return null;
        }
        String[] parts = tones.split(",");
        if (parts.length != 3) {
            return null;
        }
        try {
            return new int[] {Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2])};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int indexOf(@Nullable String id) {
        for (int i = 0; i < ACCENT_IDS.length; i++) {
            if (ACCENT_IDS[i].equals(id)) {
                return i;
            }
        }
        return -1;
    }

    /** Relative luminance, 0 for black to 1 for white (WCAG). */
    private static double luminance(int color) {
        double[] c = {((color >> 16) & 255) / 255.0, ((color >> 8) & 255) / 255.0, (color & 255) / 255.0};
        for (int i = 0; i < 3; i++) {
            c[i] = c[i] <= 0.03928 ? c[i] / 12.92 : Math.pow((c[i] + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
    }
}
