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
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;

import java.util.ArrayList;
import java.util.List;

/** Laterna's page of the settings: the look's accent, glass and motion. The app starts anew when one changes. */
public class LaternaSettingsPresenter extends BasePresenter<Void> {
    private final LaternaData mData;
    private boolean mChanged;
    private final Runnable mOnFinish = () -> {
        if (mChanged) {
            mChanged = false;
            Utils.restartTheApp(getContext());
        }
    };

    private LaternaSettingsPresenter(Context context) {
        super(context);
        mData = LaternaData.instance(context);
    }

    public static LaternaSettingsPresenter instance(Context context) {
        return new LaternaSettingsPresenter(context);
    }

    /**
     * Everything one can set, from the gear at the top right, as the launcher's settings: Laterna at the top, its
     * accent as the value; then, set apart under their own heading, SmartTube's pages as the settings grid listed
     * them, each with its icon. Each row opens its page on the same sheet, back returns here.
     */
    public void showAll() {
        AppDialogPresenter settings = AppDialogPresenter.instance(getContext());
        String laterna = getContext().getString(R.string.laterna_settings);
        settings.appendSingleButton(UiOptionItem.from(laterna, null, option -> show(), false,
                new RowLook(R.drawable.settings_laterna, accentName())));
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

    /** Laterna's page: the look (accent and glass), then motion as a switch. */
    public void show() {
        AppDialogPresenter settings = AppDialogPresenter.instance(getContext());
        settings.appendCategory(OptionCategory.header(getContext().getString(R.string.laterna_group_look)));
        appendAccent(settings);
        appendGlass(settings);
        settings.appendCategory(OptionCategory.header(getContext().getString(R.string.laterna_motion)));
        appendMotion(settings);
        settings.showDialog(getContext().getString(R.string.laterna_settings), mOnFinish);
    }

    private static String accentName() {
        for (int i = 0; i < LaternaData.ACCENT_IDS.length; i++) {
            if (LaternaData.ACCENT_IDS[i].equals(LaternaData.accent())) {
                return LaternaData.ACCENT_NAMES[i];
            }
        }
        return null;
    }

    private void appendAccent(AppDialogPresenter settings) {
        List<OptionItem> options = new ArrayList<>();
        for (int i = 0; i < LaternaData.ACCENT_IDS.length; i++) {
            String id = LaternaData.ACCENT_IDS[i];
            options.add(UiOptionItem.from(LaternaData.ACCENT_NAMES[i], option -> {
                if (!id.equals(LaternaData.accent())) {
                    mData.setAccent(id);
                    mChanged = true;
                }
            }, id.equals(LaternaData.accent())));
        }
        settings.appendRadioCategory(getContext().getString(R.string.laterna_accent), options);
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
                    mChanged = true;
                }
            }, id.equals(LaternaData.glass())));
        }
        settings.appendRadioCategory(getContext().getString(R.string.laterna_glass), options);
    }

    private void appendMotion(AppDialogPresenter settings) {
        settings.appendSingleSwitch(UiOptionItem.from(getContext().getString(R.string.laterna_animations), option -> {
            if (option.isSelected() != LaternaData.motion()) {
                mData.setMotion(option.isSelected());
                mChanged = true;
            }
        }, LaternaData.motion()));
    }
}
