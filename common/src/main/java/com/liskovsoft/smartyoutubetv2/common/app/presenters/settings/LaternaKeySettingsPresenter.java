package com.liskovsoft.smartyoutubetv2.common.app.presenters.settings;

import android.content.Context;
import androidx.annotation.Nullable;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.RowLook;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter;
import com.liskovsoft.smartyoutubetv2.common.utils.LaternaYouTubeKey;

/**
 * Laterna's page for the YouTube button of the remote (LaternaYouTubeKey): the switch, the accessibility service that
 * does the work, the button it takes, and the measurement of how late keys come with it. Off until switched on.
 */
public class LaternaKeySettingsPresenter extends BasePresenter<Void> {
    private LaternaKeySettingsPresenter(Context context) {
        super(context);
    }

    public static LaternaKeySettingsPresenter instance(Context context) {
        return new LaternaKeySettingsPresenter(context);
    }

    /** What the row on Laterna's page says: on or off. */
    public String value() {
        Context context = getContext();
        if (LaternaYouTubeKey.isOn(context) && LaternaYouTubeKey.serviceBlocked(context)) {
            return context.getString(R.string.laterna_key_blocked);
        }
        return context.getString(LaternaYouTubeKey.isOn(context) && !LaternaYouTubeKey.tripped(context)
                && LaternaYouTubeKey.serviceRunning(context) ? R.string.laterna_key_on : R.string.laterna_key_off);
    }

    public void show() {
        Context context = getContext();
        LaternaYouTubeKey.heal(context);
        AppDialogPresenter page = AppDialogPresenter.instance(context);
        page.appendSingleSwitch(UiOptionItem.from(context.getString(R.string.laterna_key_open), option -> {
            if (option.isSelected() != LaternaYouTubeKey.isOn(context)) {
                switchOn(option.isSelected());
            }
        }, LaternaYouTubeKey.isOn(context)));
        page.appendSingleButton(UiOptionItem.from(context.getString(R.string.laterna_key_service), null, option -> openService(),
                false, new RowLook(0, null) {
                    @Override
                    public CharSequence value() {
                        if (LaternaYouTubeKey.serviceRunning(context)) {
                            return context.getString(R.string.laterna_key_running);
                        }
                        return context.getString(LaternaYouTubeKey.serviceOn(context) ? R.string.laterna_key_blocked : R.string.laterna_key_off);
                    }

                    @Nullable
                    @Override
                    public CharSequence words() {
                        return context.getString(LaternaYouTubeKey.serviceBlocked(context)
                                ? R.string.laterna_key_blocked_words : R.string.laterna_key_service_words);
                    }
                }));
        page.appendSingleButton(UiOptionItem.from(context.getString(R.string.laterna_key_button), null, option -> learn(),
                false, new RowLook(0, null) {
                    @Override
                    public CharSequence value() {
                        String words = LaternaYouTubeKey.buttonWords(context);
                        return words != null ? words : context.getString(R.string.laterna_key_button_none);
                    }
                }));
        page.appendSingleButton(UiOptionItem.from(context.getString(R.string.laterna_key_measure), null, option -> measure(),
                false, new RowLook(0, null) {
                    @Nullable
                    @Override
                    public CharSequence words() {
                        String words = LaternaYouTubeKey.measuredWords(context);
                        return words != null ? words : context.getString(R.string.laterna_key_measure_none);
                    }
                }));
        String tripped = LaternaYouTubeKey.trippedWords(context);
        if (tripped != null) {
            page.appendSingleButton(UiOptionItem.from(tripped, null, option -> { }, false, new RowLook(0, null) {
                @Override
                public boolean leadsOn() {
                    return false;
                }
            }));
        }
        page.showDialog(context.getString(R.string.laterna_key));
    }

    private void switchOn(boolean on) {
        Context context = getContext();
        LaternaYouTubeKey.setOn(context, on);
        if (!on) {
            return;
        }
        if (!LaternaYouTubeKey.serviceOn(context) && !LaternaYouTubeKey.switchService(context, true)) {
            MessageHelpers.showLongMessage(context, R.string.laterna_key_service_first);
            LaternaYouTubeKey.openServiceSettings(context);
            return;
        }
        if (LaternaYouTubeKey.buttonWords(context) == null) {
            learn();
        }
    }

    private void openService() {
        Context context = getContext();
        if (LaternaYouTubeKey.maySwitchService(context)) {
            boolean on = !LaternaYouTubeKey.serviceOn(context);
            LaternaYouTubeKey.switchService(context, on);
            MessageHelpers.showMessage(context, on ? R.string.laterna_key_on : R.string.laterna_key_off);
            return;
        }
        LaternaYouTubeKey.openServiceSettings(context);
    }

    private boolean serviceReady() {
        Context context = getContext();
        if (LaternaYouTubeKey.serviceRunning(context)) {
            return true;
        }
        if (LaternaYouTubeKey.serviceOn(context)) {
            LaternaYouTubeKey.heal(context);
            MessageHelpers.showLongMessage(context, R.string.laterna_key_blocked_words);
            return false;
        }
        MessageHelpers.showLongMessage(context, R.string.laterna_key_service_first);
        return false;
    }

    private void learn() {
        if (!serviceReady()) {
            return;
        }
        Context context = getContext();
        MessageHelpers.showLongMessage(context, R.string.laterna_key_learn_now);
        LaternaYouTubeKey.learn(context, words -> MessageHelpers.showLongMessage(context, words != null
                ? context.getString(R.string.laterna_key_learned, words) : context.getString(R.string.laterna_key_learn_none)));
    }

    private void measure() {
        if (!serviceReady()) {
            return;
        }
        Context context = getContext();
        LaternaYouTubeKey.measure(context, new LaternaYouTubeKey.Measured() {
            @Override
            public void onStep(String words) {
                MessageHelpers.showLongMessage(context, words);
            }

            @Override
            public void onDone(String words) {
                MessageHelpers.showLongMessage(context, words);
            }
        });
    }
}
