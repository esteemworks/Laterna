package com.liskovsoft.smartyoutubetv2.common.app.presenters.settings;

import android.content.Context;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.RowLook;
import com.liskovsoft.smartyoutubetv2.common.misc.AppDataSourceManager;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData;

import java.util.ArrayList;
import java.util.List;

/**
 * Laterna's page of the settings: the look's background, accent, glass and motion. A change shows as soon as the screen
 * behind the settings is back in front: it builds itself anew in the new look (TvHomeLook.restyle), no restart of the app.
 */
public class LaternaSettingsPresenter extends BasePresenter<Void> {
    private final LaternaData mData;

    private LaternaSettingsPresenter(Context context) {
        super(context);
        mData = LaternaData.instance(context);
    }

    public static LaternaSettingsPresenter instance(Context context) {
        return new LaternaSettingsPresenter(context);
    }

    /**
     * Everything one can set, from the gear at the top right, as the launcher's settings: Laterna at the top, a page
     * like the others, without a value; then, set apart under their own heading, SmartTube's pages as the settings grid listed
     * them, each with its icon. Each row opens its page on the same sheet, back returns here.
     */
    public void showAll() {
        AppDialogPresenter settings = AppDialogPresenter.instance(getContext());
        String laterna = getContext().getString(R.string.laterna_settings);
        settings.appendSingleButton(UiOptionItem.from(laterna, null, option -> show(), false,
                new RowLook(R.drawable.settings_laterna, null)));
        settings.appendCategory(OptionCategory.header(getContext().getString(R.string.laterna_group_smarttube)));
        for (SettingsItem item : AppDataSourceManager.instance().getSettingItems(getContext())) {
            if (laterna.contentEquals(item.title)) {
                continue;
            }
            settings.appendSingleButton(UiOptionItem.from(item.title, null, option -> item.onClick.run(), false,
                    new RowLook(item.imageResId, null)));
        }
        settings.showDialog(getContext().getString(R.string.header_settings));
    }

    /** Laterna's page: the look (background, accent and glass), then motion as a switch. */
    public void show() {
        AppDialogPresenter settings = AppDialogPresenter.instance(getContext());
        settings.appendCategory(OptionCategory.header(getContext().getString(R.string.laterna_group_look)));
        appendBackground(settings);
        appendAccent(settings);
        appendGlass(settings);
        settings.appendCategory(OptionCategory.header(getContext().getString(R.string.laterna_motion)));
        appendMotion(settings);
        settings.showDialog(getContext().getString(R.string.laterna_settings));
    }

    /** The accent as a row that shows its color and name and leads to the accent's own page. */
    private void appendAccent(AppDialogPresenter settings) {
        settings.appendSingleButton(UiOptionItem.from(getContext().getString(R.string.laterna_accent), option -> showAccent(),
                false, new RowLook(0, null) {
                    @Override
                    public CharSequence value() {
                        return LaternaData.accentName();
                    }

                    @Override
                    public int[] valueSwatch() {
                        return LaternaData.tones(LaternaData.accent());
                    }
                }));
    }

    /**
     * The accent's page, as the launcher's: while TV Home is the home screen, its color first, set apart; then Laterna's
     * colors, each shown by its tones. Without the launcher only Laterna's. The check moves at once; the new color shows
     * when the settings close and the app starts anew.
     */
    private void showAccent() {
        AppDialogPresenter page = AppDialogPresenter.instance(getContext());
        if (LaternaData.launcherInUse()) {
            page.appendSingleButton(UiOptionItem.from("Like TV Home", option -> choose(LaternaData.ACCENT_LAUNCHER), false,
                    new RowLook(R.drawable.settings_tv_home, null) {
                        @Override
                        public CharSequence words() {
                            return LaternaData.launcherName() + ", as on the home screen right now";
                        }

                        @Override
                        public int[] valueSwatch() {
                            return LaternaData.tones(LaternaData.ACCENT_LAUNCHER);
                        }

                        @Override
                        public Boolean chosen() {
                            return LaternaData.isAccent(LaternaData.ACCENT_LAUNCHER);
                        }
                    }));
            page.appendCategory(OptionCategory.header(getContext().getString(R.string.laterna_settings)));
        }
        for (int i = 0; i < LaternaData.ACCENT_IDS.length; i++) {
            String id = LaternaData.ACCENT_IDS[i];
            page.appendSingleButton(UiOptionItem.from(LaternaData.ACCENT_NAMES[i], option -> choose(id), false,
                    new RowLook(0, null, LaternaData.tones(id)) {
                        @Override
                        public Boolean chosen() {
                            return LaternaData.isAccent(id);
                        }
                    }));
        }
        page.showDialog(getContext().getString(R.string.laterna_accent));
    }

    private void choose(String id) {
        if (!LaternaData.isAccent(id)) {
            mData.setAccent(id);
        }
    }

    /** The background: the lanterns or the magic lantern, each also as its OLED cut. */
    private void appendBackground(AppDialogPresenter settings) {
        List<OptionItem> options = new ArrayList<>();
        int[] names = {R.string.laterna_background_lanterns, R.string.laterna_background_lanterns_oled,
                R.string.laterna_background_magica, R.string.laterna_background_magica_oled};
        for (int i = 0; i < LaternaData.BACKGROUND_IDS.length; i++) {
            String id = LaternaData.BACKGROUND_IDS[i];
            options.add(UiOptionItem.from(getContext().getString(names[i]), option -> {
                if (!id.equals(LaternaData.background())) {
                    mData.setBackground(id);
                }
            }, id.equals(LaternaData.background())));
        }
        settings.appendRadioCategory(getContext().getString(R.string.laterna_background), options);
    }

    private void appendGlass(AppDialogPresenter settings) {
        List<OptionItem> options = new ArrayList<>();
        String[] ids = {LaternaData.GLASS_FROSTED, LaternaData.GLASS_SOFT, LaternaData.GLASS_CLEAR};
        int[] names = {R.string.laterna_glass_frosted, R.string.laterna_glass_soft, R.string.laterna_glass_clear};
        for (int i = 0; i < ids.length; i++) {
            String id = ids[i];
            options.add(UiOptionItem.from(getContext().getString(names[i]), option -> {
                if (!id.equals(LaternaData.glass())) {
                    mData.setGlass(id);
                }
            }, id.equals(LaternaData.glass())));
        }
        settings.appendRadioCategory(getContext().getString(R.string.laterna_glass), options);
    }

    private void appendMotion(AppDialogPresenter settings) {
        settings.appendSingleSwitch(UiOptionItem.from(getContext().getString(R.string.laterna_animations), option -> {
            if (option.isSelected() != LaternaData.motion()) {
                mData.setMotion(option.isSelected());
            }
        }, LaternaData.motion()));
    }
}
