package com.liskovsoft.smartyoutubetv2.common.app.presenters.settings;

import android.content.Context;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;

import java.util.ArrayList;
import java.util.List;

/** Laterna's page of the settings: the look's accent, background and motion. The app starts anew when one changes. */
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

    public void show() {
        AppDialogPresenter settings = AppDialogPresenter.instance(getContext());
        appendAccent(settings);
        appendBackdrop(settings);
        appendMotion(settings);
        settings.showDialog(getContext().getString(R.string.laterna_settings), mOnFinish);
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

    private void appendBackdrop(AppDialogPresenter settings) {
        List<OptionItem> options = new ArrayList<>();
        String[] ids = {LaternaData.BACKDROP_AUTO, LaternaData.BACKDROP_EVENING, LaternaData.BACKDROP_NIGHT};
        int[] names = {R.string.laterna_backdrop_auto, R.string.laterna_backdrop_evening, R.string.laterna_backdrop_night};
        for (int i = 0; i < ids.length; i++) {
            String id = ids[i];
            options.add(UiOptionItem.from(getContext().getString(names[i]), option -> {
                if (!id.equals(LaternaData.backdrop())) {
                    mData.setBackdrop(id);
                    mChanged = true;
                }
            }, id.equals(LaternaData.backdrop())));
        }
        settings.appendRadioCategory(getContext().getString(R.string.laterna_backdrop), options);
    }

    private void appendMotion(AppDialogPresenter settings) {
        List<OptionItem> options = new ArrayList<>();
        options.add(UiOptionItem.from(getContext().getString(R.string.laterna_motion_on), option -> {
            if (!LaternaData.motion()) {
                mData.setMotion(true);
                mChanged = true;
            }
        }, LaternaData.motion()));
        options.add(UiOptionItem.from(getContext().getString(R.string.laterna_motion_off), option -> {
            if (LaternaData.motion()) {
                mData.setMotion(false);
                mChanged = true;
            }
        }, !LaternaData.motion()));
        settings.appendRadioCategory(getContext().getString(R.string.laterna_motion), options);
    }
}
