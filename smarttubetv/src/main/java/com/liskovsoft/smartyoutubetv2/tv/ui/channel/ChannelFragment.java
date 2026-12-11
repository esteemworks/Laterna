package com.liskovsoft.smartyoutubetv2.tv.ui.channel;

import com.liskovsoft.smartyoutubetv2.tv.util.TvHomeChannelActions;
import com.liskovsoft.smartyoutubetv2.tv.util.TvHomeLook;

import android.os.Bundle;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelView;
import com.liskovsoft.smartyoutubetv2.common.misc.CrashRestorer;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.presenter.ChannelHeaderPresenter.ChannelHeaderCallback;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.MultipleRowsFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager;
import com.liskovsoft.googlecommon.common.helpers.YouTubeHelper;

public class ChannelFragment extends MultipleRowsFragment implements ChannelView {
    private static final String TAG = ChannelFragment.class.getSimpleName();
    private ChannelPresenter mChannelPresenter;
    private ProgressBarManager mProgressBarManager;
    private boolean mIsFragmentCreated;
    private CrashRestorer mCrashRestorer;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(null); // Real restore takes place in the presenter

        if (getContext() == null) {
            return;
        }

        mCrashRestorer = new CrashRestorer(getContext(), savedInstanceState);
        mIsFragmentCreated = true;
        mChannelPresenter = ChannelPresenter.instance(getContext());
        mChannelPresenter.setView(this);

        mProgressBarManager = new ProgressBarManager();
        // Laterna's head carries the search and the order itself (TvHomeChannelActions): SmartTube's row of them above the
        // videos stays out, Up from the videos slid the page down onto it (Leon, 11.12.2026).
        if (MainUIData.instance(getContext()).isChannelSearchBarEnabled() && !TvHomeLook.isOn(getContext())) {
            addHeader(new ChannelHeaderCallback() {
                @Override
                public void onSearchSettingsClicked() {
                    mChannelPresenter.onSearchSettingsClicked();
                }

                @Override
                public boolean onSearchSubmit(String query) {
                    return mChannelPresenter.onSearchSubmit(query);
                }

                @Override
                public String getChannelTitle() {
                    if (mChannelPresenter.getChannel() == null) {
                        return Helpers.startsWith(mChannelPresenter.getChannelId(), "@") ? mChannelPresenter.getChannelId() : null;
                    }

                    String author = mChannelPresenter.getChannel().getAuthor();
                    String title = mChannelPresenter.getChannel().getTitle();
                    String subs = mChannelPresenter.getChannel().subscriberCount;

                    return Helpers.toString(YouTubeHelper.createInfo(Helpers.firstNonNull(author, title), subs));
                }
            });
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        // Called when the activity is paused
        mCrashRestorer.persistHeaderIndex(outState, getPosition());
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        if (getActivity() == null) {
            return;
        }

        // Don't move to onCreateView
        mProgressBarManager.setRootView((ViewGroup) getActivity().findViewById(android.R.id.content).getRootView());

        mChannelPresenter.onViewInitialized();
        
        // Restore state after crash
        mCrashRestorer.restoreHeader((idx, video) -> {
            setPosition(idx);
        });
        mCrashRestorer.restorePlayback();
    }

    @Override
    protected boolean shelfBesideRail() {
        return false;
    }

    @Override
    public void onViewCreated(@androidx.annotation.NonNull android.view.View view, @androidx.annotation.Nullable android.os.Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (TvHomeLook.isOn(getContext())) {
            // The rows as Browse aligns Home's: without it Leanback's own alignment put the first heading 20 px nearer
            // the glass's edge than on Home (Leon, 11.12.2026).
            setAlignment(getResources().getDimensionPixelSize(com.liskovsoft.smartyoutubetv2.tv.R.dimen.lb_browse_rows_margin_top));
        }
    }

    @Override
    public void update(com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup group) {
        super.update(group);
        // The presenter's found videos (its group 112) come next to the focus, see setPosition.
        mFound = group != null && group.getId() == 112 && TvHomeLook.isOn(getContext());
        TvHomeLook.channelHeader(getActivity(), mChannelPresenter.getChannel(), mChannelPresenter.getChannelId(), group, mPage);
    }

    private final TvHomeChannelActions.Page mPage = new TvHomeChannelActions.Page() {
        @Override
        public void search(String query) {
            mChannelPresenter.onSearchSubmit(query);
        }

        @Override
        public void sort() {
            mChannelPresenter.onSearchSettingsClicked();
        }
    };

    private boolean mFound;

    /**
     * The presenter puts the focus on the found videos' row as the second, the first being SmartTube's search row. In
     * Laterna's look there is none: the found row is the first.
     */
    @Override
    public void setPosition(int index) {
        boolean found = mFound && index == 1;
        if (found) {
            index = 0;
        }
        mFound = false;
        super.setPosition(index);
        // The search was started in the head: the focus follows to what it found, once its row is laid out (asked at
        // once, the list gave it to the row the focus had last held).
        if (found && getVerticalGridView() != null) {
            androidx.leanback.widget.VerticalGridView grid = getVerticalGridView();
            grid.postDelayed(() -> {
                grid.setSelectedPosition(0);
                grid.post(() -> {
                    android.view.View first = grid.getLayoutManager() != null ? grid.getLayoutManager().findViewByPosition(0) : null;
                    if (first != null) {
                        first.requestFocus();
                    } else {
                        grid.requestFocus();
                    }
                });
            }, 120);
        }
    }

    @Override
    protected VideoGroupPresenter getMainPresenter() {
        return ChannelPresenter.instance(getContext());
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mChannelPresenter.onViewDestroyed();
    }

    public void onFinish() {
        mChannelPresenter.onFinish();
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsFragmentCreated) {
            mChannelPresenter.onViewResumed();
        }

        mIsFragmentCreated = false;
    }

    @Override
    public void showProgressBar(boolean show) {
        if (show) {
            mProgressBarManager.show();
        } else {
            mProgressBarManager.hide();
        }
    }
}
