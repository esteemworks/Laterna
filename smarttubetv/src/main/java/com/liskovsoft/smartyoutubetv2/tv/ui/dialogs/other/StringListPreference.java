package com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.other;

import android.content.Context;
import android.util.AttributeSet;
import androidx.annotation.NonNull;
import androidx.preference.MultiSelectListPreference;
import androidx.preference.PreferenceViewHolder;

public class StringListPreference extends MultiSelectListPreference {
    public StringListPreference(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }

    public StringListPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public StringListPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public StringListPreference(Context context) {
        super(context);
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.TvHomePreferences.leadsOn(holder); // TV Home: a chevron, it opens a list
    }
}
