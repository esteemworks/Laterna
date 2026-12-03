package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.os.Build.VERSION;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.leanback.app.BrandedSupportFragment;
import androidx.leanback.app.HeadersSupportFragment;
import androidx.leanback.widget.SearchBar;
import androidx.leanback.widget.SpeechOrbView;
import androidx.leanback.widget.VerticalGridView;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.vineyard.TagCardView;
import androidx.leanback.widget.SearchOrbView;
import androidx.leanback.widget.ImageCardView;
import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.RowHeaderPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The look of the TV Home launcher, laid over SmartTube's own views (Laterna).
 * Everything that differs from SmartTube goes through here, so updates from SmartTube touch few lines.
 */
public final class TvHomeLook {
    private TvHomeLook() {
    }

    /** True while the color scheme "TV Home" is chosen. */
    public static boolean isOn(Context context) {
        return MainUIData.instance(context).getColorScheme().nameResId == R.string.color_scheme_tv_home;
    }

    /** Rows without the shadow box behind a focused card: the card has its ring, and its text stands free. */
    public static void styleRows(ListRowPresenter rows, Context context) {
        if (isOn(context)) {
            rows.setShadowEnabled(false);
            // Row titles stay fully white: Leanback fades them unless their row is selected, and SmartTube's rows
            // never report a selection, so they stayed grey for good.
            rows.setHeaderPresenter(new RowHeaderPresenter() {
                @Override
                protected void onSelectLevelChanged(ViewHolder holder) {
                    holder.view.setAlpha(1f);
                }
            });
        }
    }

    /** The line below a card's title (channel, age) in the soft text color of the launcher. */
    public static int softTextColor(Context context, int fallback) {
        return isOn(context) ? ContextCompat.getColor(context, R.color.tvhome_text_soft) : fallback;
    }

    /**
     * The rows sit on a shelf of glass, as on the launcher. The shelf is drawn behind the list and stays put while the
     * rows scroll. Not blurred live: the TCL has 1.4 GB.
     */
    public static void shelf(View rows) {
        if (rows != null && isOn(rows.getContext())) {
            // The shelf's insets become the list's padding. Top keeps them (the rows start below the title), the
            // sides keep the list's own, so the cards stay where Leanback puts them.
            int start = rows.getPaddingStart();
            int end = rows.getPaddingEnd();
            rows.setBackgroundResource(R.drawable.tvhome_shelf);
            rows.setPaddingRelative(start + dp(rows.getContext(), 36), rows.getPaddingTop(), end, rows.getPaddingBottom());
        }
    }

    /** The player's title, progress and buttons on one panel of glass at the bottom, as in the design (Player). */
    public static void playerPanel(View row) {
        if (row == null || !isOn(row.getContext())) {
            return;
        }
        int start = row.getPaddingStart();
        int top = row.getPaddingTop();
        int end = row.getPaddingEnd();
        int bottom = row.getPaddingBottom();
        row.setBackgroundResource(R.drawable.tvhome_player_panel);
        row.setPaddingRelative(start, top + dp(row.getContext(), 22), end, bottom + dp(row.getContext(), 14));
    }

    /**
     * Search field as a pill of glass with white, bold text; its buttons in glass like the ones on the home screen.
     * SearchBar keeps its text colors in final fields and sets them again on every focus change, so they are replaced.
     */
    public static void styleSearchBar(SearchBar bar) {
        if (bar == null || !isOn(bar.getContext())) {
            return;
        }
        Context context = bar.getContext();
        int text = ContextCompat.getColor(context, R.color.tvhome_text);
        int soft = ContextCompat.getColor(context, R.color.tvhome_text_soft);
        View field = bar.findViewById(R.id.lb_search_bar_items);
        if (field != null) {
            field.setBackgroundResource(R.drawable.tvhome_search_field);
        }
        Helpers.setField(bar, "mTextColor", text);
        Helpers.setField(bar, "mTextColorSpeechMode", text);
        Helpers.setField(bar, "mTextHintColor", soft);
        Helpers.setField(bar, "mTextHintColorSpeechMode", soft);
        TextView editor = bar.findViewById(R.id.lb_search_text_editor);
        if (editor != null) {
            editor.setTextColor(text);
            editor.setHintTextColor(soft);
            editor.setTypeface(Typeface.create(ResourcesCompat.getFont(context, R.font.bricolage_grotesque), Typeface.BOLD));
        }
        SearchOrbView.Colors glass = orbColors(context, text);
        for (int id : new int[] {R.id.search_settings_orb, R.id.lb_search_bar_search_orb}) {
            View orb = bar.findViewById(id);
            if (orb instanceof SearchOrbView) {
                ((SearchOrbView) orb).setOrbColors(glass);
            }
        }
        View speech = bar.findViewById(R.id.lb_search_bar_speech_orb);
        if (speech instanceof SpeechOrbView) {
            ((SpeechOrbView) speech).setNotListeningOrbColors(glass);
        }
    }

    /** The search results on a shelf of glass, below the suggestions. Paddings stay as Leanback set them. */
    public static void searchShelf(View results) {
        if (results == null || !isOn(results.getContext())) {
            return;
        }
        int start = results.getPaddingStart();
        int top = results.getPaddingTop();
        int end = results.getPaddingEnd();
        int bottom = results.getPaddingBottom();
        results.setBackgroundResource(R.drawable.tvhome_shelf_wide);
        results.setPaddingRelative(start, top, end, bottom);
    }

    /** A search suggestion as a pill of glass, focused on a light plate with a ring. False while the look is off. */
    public static boolean chip(TagCardView chip, boolean selected) {
        if (!isOn(chip.getContext())) {
            return false;
        }
        chip.setBackgroundResource(R.drawable.tvhome_chip); // a selector: the focus follows the selected state
        int h = dp(chip.getContext(), 8);
        chip.setPadding(h, dp(chip.getContext(), 2), h, dp(chip.getContext(), 2));
        chip.setTextColor(ContextCompat.getColor(chip.getContext(), R.color.tvhome_text));
        return true;
    }

    /**
     * A settings dialog as a floating panel of glass: no colored title bar, the title in the launcher's font, rows with
     * a light plate and a ring on focus, as in the design (Settings).
     */
    public static void preferencePanel(@Nullable View view) {
        if (view == null || !isOn(view.getContext())) {
            return;
        }
        Context context = view.getContext();
        View frame = view.findViewById(R.id.main_frame);
        (frame != null ? frame : view).setBackgroundResource(R.drawable.tvhome_pref_panel);
        View titleBox = view.findViewById(R.id.decor_title_container);
        if (titleBox != null) {
            titleBox.setBackgroundColor(ContextCompat.getColor(context, R.color.tvhome_clear));
            titleBox.setElevation(0);
        }
        View title = view.findViewById(R.id.decor_title);
        if (title instanceof TextView) {
            ((TextView) title).setTypeface(Typeface.create(ResourcesCompat.getFont(context, R.font.bricolage_grotesque),
                    Typeface.BOLD));
            ((TextView) title).setTextColor(ContextCompat.getColor(context, R.color.tvhome_text));
        }
        for (int id : new int[] {android.R.id.list, R.id.list}) {
            View list = view.findViewById(id);
            if (list instanceof VerticalGridView) {
                Typeface font = ResourcesCompat.getFont(context, R.font.bricolage_grotesque);
                ((VerticalGridView) list).setOnChildLaidOutListener((parent, child, position, itemId) -> {
                    child.setBackgroundResource(R.drawable.tvhome_pref_item);
                    for (int textId : new int[] {android.R.id.title, android.R.id.summary}) {
                        View text = child.findViewById(textId);
                        if (text instanceof TextView) {
                            ((TextView) text).setTypeface(font);
                        }
                    }
                });
            }
        }
    }

    /** The dialog's outer container stays clear, so only the panel of glass shows, without the old slab behind it. */
    public static void preferenceContainer(@Nullable View parent) {
        View container = parent != null ? parent.findViewById(R.id.settings_preference_fragment_container) : null;
        if (container == null || !isOn(container.getContext())) {
            return;
        }
        container.setBackgroundColor(ContextCompat.getColor(container.getContext(), R.color.tvhome_clear));
        container.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        container.setElevation(0);
    }

    /** The round buttons at the top in dark glass; only the focused one lights up in the accent. */
    public static SearchOrbView.Colors orbColors(Context context, int iconColor) {
        return new SearchOrbView.Colors(ContextCompat.getColor(context, R.color.tvhome_orb),
                ContextCompat.getColor(context, R.color.tvhome_accent), iconColor);
    }

    public static void styleSearch(BrandedSupportFragment browse, Context context) {
        if (isOn(context)) {
            browse.setSearchAffordanceColors(orbColors(context, ContextCompat.getColor(context, R.color.tvhome_text)));
        }
    }

    /** Account in glass, the clock on a pill of glass without the old text shadow, as in the design. */
    public static void styleTitle(SearchOrbView account, TextView clock, TextView date) {
        Context context = clock.getContext();
        if (!isOn(context)) {
            return;
        }
        account.setOrbColors(orbColors(context, account.getOrbColors().iconColor));
        for (TextView text : new TextView[] {clock, date}) {
            text.setShadowLayer(0, 0, 0, 0);
        }
        View pill = (View) clock.getParent();
        pill.setBackgroundResource(R.drawable.tvhome_pill);
        int h = context.getResources().getDimensionPixelSize(R.dimen.tvhome_pill_padding_h);
        int v = context.getResources().getDimensionPixelSize(R.dimen.tvhome_pill_padding_v);
        pill.setPadding(h, v, h, v);

        // Search and account move to the right, next to the clock; the left holds the big section title.
        ViewGroup orbs = (ViewGroup) account.getParent();
        ViewGroup logo = (ViewGroup) pill.getParent();
        if (!(orbs.getParent() instanceof FrameLayout) || !(logo instanceof LinearLayout)) {
            return; // already done
        }
        FrameLayout title = (FrameLayout) orbs.getParent();
        title.removeView(orbs);
        LinearLayout.LayoutParams orbsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        orbsParams.gravity = Gravity.CENTER_VERTICAL;
        orbsParams.setMarginEnd(dp(context, 12));
        logo.addView(orbs, 0, orbsParams);

        TextView section = new TextView(context);
        section.setId(R.id.tvhome_section_title);
        Typeface font = ResourcesCompat.getFont(context, R.font.bricolage_grotesque);
        section.setTypeface(Typeface.create(font, Typeface.BOLD));
        section.setTextSize(TypedValue.COMPLEX_UNIT_SP, 44);
        section.setLetterSpacing(-0.03f);
        section.setTextColor(ContextCompat.getColor(context, R.color.tvhome_text));
        section.setIncludeFontPadding(false);
        section.setSingleLine(true);
        FrameLayout.LayoutParams sectionParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.START | Gravity.CENTER_VERTICAL);
        sectionParams.setMarginStart(dp(context, 28));
        title.addView(section, sectionParams);
    }

    /** The big title at the top left: the section's name, the app's name small in the accent beside it. */
    public static void sectionTitle(View titleView, CharSequence name) {
        TextView section = titleView.findViewById(R.id.tvhome_section_title);
        if (section == null || name == null) {
            return;
        }
        Context context = section.getContext();
        String app = context.getApplicationInfo().loadLabel(context.getPackageManager()).toString();
        SpannableStringBuilder text = new SpannableStringBuilder(name).append("  ");
        int start = text.length();
        text.append(app);
        text.setSpan(new RelativeSizeSpan(0.42f), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new ForegroundColorSpan(ContextCompat.getColor(context, R.color.tvhome_accent_light)), start,
                text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        section.setText(text);
    }

    /** The open section list as a floating panel of glass with room around its entries, as in the design. */
    public static void headersPanel(HeadersSupportFragment headers) {
        View view = headers.getView();
        if (view == null || !isOn(view.getContext())) {
            return;
        }
        Context context = view.getContext();
        view.setBackgroundResource(R.drawable.tvhome_panel);
        VerticalGridView list = headers.getVerticalGridView();
        if (list != null) {
            list.setVerticalSpacing(dp(context, 1));
            list.setPadding(dp(context, 14), dp(context, 12), dp(context, 12), dp(context, 12));
        }
    }

    /** The section list stays put while it fits into the panel; Leanback would scroll it to a fixed line. */
    public static void headersAlignment(HeadersSupportFragment headers) {
        VerticalGridView list = headers.getVerticalGridView();
        if (list != null && isOn(list.getContext())) {
            list.setWindowAlignment(VerticalGridView.WINDOW_ALIGN_BOTH_EDGE);
        }
    }

    /** While the section list is open, the big title moves right of the panel and dims, as in the design. */
    public static void sectionTitleAside(@Nullable View titleView, boolean aside) {
        View section = titleView != null ? titleView.findViewById(R.id.tvhome_section_title) : null;
        if (section == null) {
            return;
        }
        section.animate().translationX(aside ? dp(section.getContext(), 236) : 0).alpha(aside ? 0.55f : 1f)
                .setDuration(250).start();
    }

    /** An entry of the section list: outline icon, label, focus plate. */
    public static int headerLayout(Context context, int fallback) {
        return isOn(context) ? R.layout.tvhome_header_item : fallback;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    /** Text on a focused card stays light: the card gets a ring, not a light block. */
    public static int selectedTextColor(Context context, int fallback) {
        return isOn(context) ? ContextCompat.getColor(context, R.color.tvhome_text) : fallback;
    }

    /**
     * A light ring around the picture of a focused card, as on the launcher's shelf. The picture gets round corners of
     * its own, because the text below it no longer sits on a block. The ring goes on the picture and not on the card:
     * Leanback replaces the card's foreground with its dimming color.
     */
    public static void ringOnFocus(ImageCardView card) {
        if (VERSION.SDK_INT < 23 || !isOn(card.getContext())) {
            return;
        }
        ImageView picture = card.getMainImageView();
        final float radius = card.getResources().getDimension(R.dimen.lb_rounded_rect_corner_radius);
        picture.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        picture.setClipToOutline(true);
        picture.setForeground(ContextCompat.getDrawable(card.getContext(), R.drawable.tvhome_card_ring));
    }
}
