package com.liskovsoft.smartyoutubetv2.common.prefs;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Laterna's own settings: the accent, the background and the motion. Read where the look is drawn (TvHomeLook,
 * TvHomeGlass), set on Laterna's page of the settings (LaternaSettingsPresenter).
 */
public final class LaternaData {
    public static final String BACKDROP_AUTO = "auto";
    public static final String BACKDROP_EVENING = "evening";
    public static final String BACKDROP_NIGHT = "night";

    /** The accents: the family's worlds (EsteemWorks, as in TV Home), each by its strongest tone. The first is Laterna's red. */
    public static final String[] ACCENT_IDS = {
            "laterna", "ember", "sunset", "flamingo", "neon", "lavender", "sky", "lagoon", "mint", "forest", "lime", "sun"};
    public static final String[] ACCENT_NAMES = {
            "Laterna red", "Ember", "Sunset", "Flamingo", "Neon", "Lavender", "Sky", "Lagoon", "Mint", "Forest", "Lime", "Sun"};
    public static final int[] ACCENT_COLORS = {
            0xFFE03438, 0xFFD9530B, 0xFFFF6B6B, 0xFFF06595, 0xFFFF3E8E, 0xFF9775FA, 0xFF4DABF7, 0xFF15AABF, 0xFF38D9A9,
            0xFF2F9E44, 0xFFA9E34B, 0xFFFCC419};

    private static LaternaData sInstance;
    private final SharedPreferences mPrefs;
    private static String sAccent = ACCENT_IDS[0];
    private static String sBackdrop = BACKDROP_AUTO;
    private static boolean sMotion = true;

    private LaternaData(Context context) {
        mPrefs = context.getApplicationContext().getSharedPreferences("laterna", Context.MODE_PRIVATE);
        sAccent = mPrefs.getString("accent", ACCENT_IDS[0]);
        sBackdrop = mPrefs.getString("backdrop", BACKDROP_AUTO);
        sMotion = mPrefs.getBoolean("motion", true);
    }

    public static LaternaData instance(Context context) {
        if (sInstance == null) {
            sInstance = new LaternaData(context);
        }
        return sInstance;
    }

    /** The chosen accent's color; Laterna's red until one is chosen. */
    public static int accentColor() {
        for (int i = 0; i < ACCENT_IDS.length; i++) {
            if (ACCENT_IDS[i].equals(sAccent)) {
                return ACCENT_COLORS[i];
            }
        }
        return ACCENT_COLORS[0];
    }

    public static String accent() {
        return sAccent;
    }

    public void setAccent(String id) {
        sAccent = id;
        mPrefs.edit().putString("accent", id).apply();
    }

    /** {@link #BACKDROP_AUTO} follows the sun: the evening picture around sunrise and sunset, the night picture else. */
    public static String backdrop() {
        return sBackdrop;
    }

    public void setBackdrop(String backdrop) {
        sBackdrop = backdrop;
        mPrefs.edit().putString("backdrop", backdrop).apply();
    }

    public static boolean motion() {
        return sMotion;
    }

    public void setMotion(boolean motion) {
        sMotion = motion;
        mPrefs.edit().putBoolean("motion", motion).apply();
    }
}
