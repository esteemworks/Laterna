package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build.VERSION;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewTreeObserver;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.ViewParent;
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
import androidx.leanback.widget.FocusHighlight;
import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.RowHeaderPresenter;
import androidx.leanback.widget.Presenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The look of the TV Home launcher, laid over SmartTube's own views (Laterna).
 * Everything that differs from SmartTube goes through here, so updates from SmartTube touch few lines.
 */
public final class TvHomeLook {
    private TvHomeLook() {
    }

    /** True in Laterna, always. */
    public static boolean isOn(Context context) {
        // Laterna's look hangs on the build, not on SmartTube's color scheme: no choice can switch it off (LaternaData).
        return com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData.isOn(context);
    }

    /** Rows without the shadow box behind a focused card: the card has its ring, and its text stands free. */
    public static void styleRows(ListRowPresenter rows, Context context) {
        if (isOn(context)) {
            rows.setShadowEnabled(false);
            // The focus does not grow the card: the ring and the light are the focus (launcher, Tile.pose).
            Helpers.setField(rows, "mFocusZoomFactor", FocusHighlight.ZOOM_FACTOR_NONE);
            // No outline clip on the card: the ring and the light lie outside it. The picture rounds itself.
            rows.enableChildRoundedCorners(false);
            // Row titles stay fully white: Leanback fades them unless their row is selected, and SmartTube's rows
            // never report a selection, so they stayed grey for good.
            rows.setHeaderPresenter(new RowHeaderPresenter() {
                @Override
                public Presenter.ViewHolder onCreateViewHolder(ViewGroup parent) {
                    Presenter.ViewHolder holder = super.onCreateViewHolder(parent);
                    // The launcher's row heading: the heavy 800 cut at 30 px.
                    TextView title = holder.view.findViewById(R.id.row_header);
                    if (title != null) {
                        title.setTypeface(TvHomeGlass.cut(parent.getContext(), 800, 100, 16));
                        title.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(parent.getContext(), 30));
                        title.setLetterSpacing(0f);
                    }
                    return holder;
                }

                @Override
                protected void onSelectLevelChanged(ViewHolder holder) {
                    holder.view.setAlpha(1f);
                }
            });
        }
    }

    /** Grids as the rows: no zoom, no shadow box, no outline clip; the card's ring is the focus. */
    public static void styleGrid(androidx.leanback.widget.VerticalGridPresenter grid, Context context) {
        if (isOn(context)) {
            Helpers.setField(grid, "mFocusZoomFactor", FocusHighlight.ZOOM_FACTOR_NONE);
            grid.setShadowEnabled(false);
            grid.enableChildRoundedCorners(false);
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
        shelf(rows, true);
    }

    /** [besideRail] false: no rail at the left (channel page), the shelf runs out to the screen edge as in the design. */
    public static void shelf(View rows, boolean besideRail) {
        if (rows != null && isOn(rows.getContext())) {
            Context c = rows.getContext();
            int start = besideRail ? c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_start) : dp(c, 20);
            shelfGlass(rows, start);
            if (rows instanceof ViewGroup) {
                glassChildren((ViewGroup) rows, rows, start, false);
            }
            paneTrack(rows);
            // Leanback keeps a margin of its own inside every row (lb_browse_padding_start, 56dp) before the heading
            // and the first card. As in the design, both stand 28dp in from the glass's edge: the list starts that much
            // further left, under the glass's edge, where the rows fade out (glassChildren).
            int inner = c.getResources().getDimensionPixelSize(R.dimen.lb_browse_padding_start);
            int lead = start + dp(c, GRID_MARGIN_DP) - inner;
            rows.setPaddingRelative(Math.max(0, lead), rows.getPaddingTop(), rows.getPaddingEnd(), rows.getPaddingBottom());
            if (lead < 0 && rows instanceof androidx.recyclerview.widget.RecyclerView) {
                // Without the rail the shelf starts so close to the screen's edge that the rest is a shift of the rows.
                final float shift = lead;
                ((androidx.recyclerview.widget.RecyclerView) rows).addOnChildAttachStateChangeListener(
                        new androidx.recyclerview.widget.RecyclerView.OnChildAttachStateChangeListener() {
                            @Override
                            public void onChildViewAttachedToWindow(@androidx.annotation.NonNull View child) {
                                child.setTranslationX(shift);
                            }

                            @Override
                            public void onChildViewDetachedFromWindow(@androidx.annotation.NonNull View child) {
                            }
                        });
            }
        }
    }

    /**
     * Room a view leaves around a child whose shadow or glow reaches past it: the panel shadow's 40 of blur reach some
     * 72 (SoftShadow), plus its drop of 10.
     */
    static final int SHADOW_ROOM = 80;

    /** Room in the channel page's head for its picture's shadow (an elevation of 14). */
    private static final int HEAD_ROOM = 48;

    /**
     * Lets a shadow or glow drawn past [view] show: every parent from [view]'s up to [stop] stops cutting its children
     * at their bounds. A parent that clips cuts a child's shadow straight, wherever the child touches its edge.
     */
    static void unclipUpTo(@Nullable View view, @Nullable View stop) {
        ViewParent parent = view != null ? view.getParent() : null;
        for (int i = 0; i < 8 && parent instanceof ViewGroup; i++, parent = parent.getParent()) {
            ((ViewGroup) parent).setClipChildren(false);
            ((ViewGroup) parent).setClipToPadding(false);
            if (parent == stop || ((View) parent).getId() == android.R.id.content) {
                return;
            }
        }
    }

    /**
     * The channel page's head, as in the design (Channel): the channel's picture as a disc (its initials on the accent
     * while there is none), its name in the big cut, the subscribers in the accent's narrow cut below it.
     */
    public static void channelHeader(@Nullable android.app.Activity activity, @Nullable com.liskovsoft.smartyoutubetv2.common.app.models.data.Video channel,
                                     @Nullable String channelId, @Nullable com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup group,
                                     TvHomeChannelActions.Page page) {
        if (activity == null || !isOn(activity)) {
            return;
        }
        ViewGroup content = activity.findViewById(android.R.id.content);
        if (content == null) {
            return;
        }
        Context c = activity;
        LinearLayout head = content.findViewById(R.id.tvhome_channel_header);
        if (head == null) {
            head = new LinearLayout(c);
            head.setId(R.id.tvhome_channel_header);
            head.setOrientation(LinearLayout.HORIZONTAL);
            // Against the glass's top, not centred in the band: the notch hangs from the screen's top and covered the
            // top of a long name (JP Performance GmbH on the TCL, 11.12.2026).
            head.setGravity(Gravity.BOTTOM);
            // The picture's shadow reaches past the picture's start and foot: the head starts that much further out, so
            // the screen's content, which cuts every child at its bounds, no longer cut the shadow straight at the left.
            head.setPaddingRelative(TvHomeGlass.pxi(c, HEAD_ROOM), 0, 0, TvHomeGlass.pxi(c, 8));
            head.setClipChildren(false);
            head.setClipToPadding(false);
            int disc = TvHomeGlass.pxi(c, 120);
            FrameLayout avatar = new FrameLayout(c);
            GradientDrawable round = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[] {
                    TvHomeGlass.mix(accent(c), 0xFFFFFFFF, 0.28f),
                    accent(c)});
            round.setShape(GradientDrawable.OVAL);
            avatar.setBackground(round);
            avatar.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setOval(0, 0, view.getWidth(), view.getHeight());
                }
            });
            avatar.setClipToOutline(true);
            avatar.setElevation(TvHomeGlass.px(c, 14));
            TextView initials = new TextView(c);
            initials.setId(R.id.tvhome_channel_initials);
            initials.setTypeface(TvHomeGlass.display(c, 800, 100));
            initials.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 52));
            initials.setLetterSpacing(-0.04f);
            initials.setTextColor(0xFFFFFFFF);
            initials.setIncludeFontPadding(false);
            initials.setGravity(Gravity.CENTER);
            avatar.addView(initials, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            android.widget.ImageView picture = new android.widget.ImageView(c);
            picture.setId(R.id.tvhome_channel_picture);
            picture.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            avatar.addView(picture, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(disc, disc);
            avatarParams.bottomMargin = TvHomeGlass.pxi(c, 32); // its middle level with the name, subscribers and controls
            head.addView(avatar, avatarParams);

            LinearLayout words = new LinearLayout(c);
            words.setOrientation(LinearLayout.VERTICAL);
            TextView name = new TextView(c);
            name.setId(R.id.tvhome_channel_name);
            name.setTypeface(TvHomeGlass.display(c, 800, 100));
            name.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 72));
            name.setLetterSpacing(-0.03f);
            name.setTextColor(ContextCompat.getColor(c, R.color.tvhome_text));
            name.setIncludeFontPadding(false);
            name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            words.addView(name);
            TextView subs = new TextView(c);
            subs.setId(R.id.tvhome_channel_subs);
            subs.setTypeface(TvHomeGlass.cut(c, 600, 75, 24));
            subs.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 28));
            subs.setTextColor(accentLight(c));
            subs.setIncludeFontPadding(false);
            subs.setSingleLine(true);
            LinearLayout.LayoutParams subsParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            subsParams.topMargin = TvHomeGlass.pxi(c, 6);
            words.addView(subs, subsParams);
            TvHomeChannelActions.attach(words, page);
            LinearLayout.LayoutParams wordsParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            wordsParams.setMarginStart(TvHomeGlass.pxi(c, 36));
            head.addView(words, wordsParams);

            FrameLayout.LayoutParams headParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_top), Gravity.TOP);
            headParams.setMarginStart(Math.max(0, dp(c, 20) + dp(c, GRID_MARGIN_DP) - TvHomeGlass.pxi(c, HEAD_ROOM)));
            headParams.setMarginEnd(dp(c, 48));
            content.addView(head, headParams);
            channelBar(content);
        }

        String title = null;
        String count = null;
        String avatarUrl = null;
        // The channel's own videos name it best: they carry it as their author. The channel item SmartTube keeps may
        // carry the name of a tab instead ("Videos"). The name most of them carry: a video shared with another channel
        // carries both names ("kyo and Need To Know", Leon, 11.12.2026).
        title = channelName(group);
        TextView shown = head.findViewById(R.id.tvhome_channel_name);
        if (title == null && shown.getText() != null && shown.getText().length() > 0) {
            title = shown.getText().toString(); // a later group without videos keeps the name found before
        }
        if (channel != null && channel.isChannel()) {
            if (title == null) {
                title = channel.getAuthor() != null ? channel.getAuthor() : channel.getTitle();
            }
            avatarUrl = channel.cardImageUrl;
        }
        if (channel != null) {
            count = channel.subscriberCount;
        }
        if (title == null && channelId != null) {
            title = channelId.startsWith("@") ? channelId.substring(1) : channelId;
        }
        // Opened from a video or a link, the channel item carries no picture: the one Laterna met on a card, in the
        // channel list or under a video stands in.
        if (avatarUrl == null) {
            avatarUrl = TvHomeAvatars.url(c, channelId != null ? channelId : channel != null ? channel.channelId : null, title);
        } else {
            TvHomeAvatars.remember(c, channelId, title, avatarUrl);
        }
        // The channel's own facts, once a video it owns told them (TvHomeChannelActions), name it surely.
        String learned = TvHomeChannelActions.name(head);
        if (learned != null) {
            title = learned;
        }
        if (count == null || count.isEmpty()) {
            count = TvHomeChannelActions.subscribers(head);
        }
        ((TextView) head.findViewById(R.id.tvhome_channel_name)).setText(title);
        TextView subs = head.findViewById(R.id.tvhome_channel_subs);
        subs.setText(count);
        subs.setVisibility(count != null && !count.isEmpty() ? View.VISIBLE : View.GONE);
        ((TextView) head.findViewById(R.id.tvhome_channel_initials)).setText(initials(title));
        android.widget.ImageView picture = head.findViewById(R.id.tvhome_channel_picture);
        if (avatarUrl != null && !avatarUrl.equals(picture.getTag())) {
            picture.setTag(avatarUrl);
            com.bumptech.glide.Glide.with(c).load(avatarUrl).into(picture);
        }
        TvHomeChannelActions.update(head, channelId, title, group, channel);
        TvHomeChannelBanner.show(content, channelId != null && channelId.startsWith("UC") ? channelId
                : channel != null ? channel.channelId : null);
        head.post(() -> TvHomeChannelBanner.fit(content));
    }

    /** The author most of the group's videos carry, the first of them on a tie; none without videos. */
    @Nullable
    static String channelName(@Nullable com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup group) {
        if (group == null || group.getVideos() == null) {
            return null;
        }
        java.util.Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        for (com.liskovsoft.smartyoutubetv2.common.app.models.data.Video video : group.getVideos()) {
            if (video != null && video.hasVideo() && video.getAuthor() != null) {
                Integer n = counts.get(video.getAuthor());
                counts.put(video.getAuthor(), n == null ? 1 : n + 1);
            }
        }
        String best = null;
        int most = 0;
        for (java.util.Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (entry.getValue() > most) {
                best = entry.getKey();
                most = entry.getValue();
            }
        }
        // A collaboration of several channels names the first and counts the others ("Need To Know and 4 more").
        java.util.regex.Matcher more = best != null ? MORE.matcher(best) : null;
        return more != null && more.matches() ? more.group(1) : best;
    }

    private static final java.util.regex.Pattern MORE = java.util.regex.Pattern.compile("^(.+?)\\s+(?:and|und)\\s+\\d+\\s+\\S+$");

    /**
     * The bar of the start page on the channel page as well (Leon, 10.12.2026): search, bell, account, gear and the
     * clock at the upper right, the same title view as Browse's, its big section title left out (the channel's head
     * stands there).
     */
    private static void channelBar(ViewGroup content) {
        Context c = content.getContext();
        if (content.findViewById(R.id.browse_title_group) != null) {
            return;
        }
        View inflated = android.view.LayoutInflater.from(c).inflate(R.layout.lb_browse_title, content, false);
        if (!(inflated instanceof androidx.leanback.widget.TitleView)) {
            return;
        }
        androidx.leanback.widget.TitleView bar = (androidx.leanback.widget.TitleView) inflated;
        bar.setOnSearchClickedListener(v -> com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter
                .instance(v.getContext()).startSearch(null));
        content.addView(bar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));
        // The title view builds its points once it is in a window. Its first call sets them up and hides the search
        // again (SmartTube's buttons setting), the second shows it, as Browse's repeated calls do.
        bar.post(() -> {
            bar.updateComponentsVisibility(androidx.leanback.widget.TitleViewAdapter.FULL_VIEW_VISIBLE);
            bar.updateComponentsVisibility(androidx.leanback.widget.TitleViewAdapter.FULL_VIEW_VISIBLE);
            View section = bar.findViewById(R.id.tvhome_section_title);
            if (section != null) {
                section.setVisibility(View.GONE);
            }
        });
    }

    /**
     * The channel's search and sorting sit in a row above its videos. The design does not show them: the row stays out
     * of sight (it peeked over the glass's edge) until the focus comes up to it, then fades in.
     */
    public static void channelSearchRow(View row) {
        if (!isOn(row.getContext())) {
            return;
        }
        View bar = row.findViewById(R.id.lb_search_bar);
        if (bar instanceof SearchBar) {
            styleSearchBar((SearchBar) bar);
        }
        row.setAlpha(0f);
        globalFocus(row, (before, now) -> {
            boolean inside = false;
            for (View v = now; v != null; v = v.getParent() instanceof View ? (View) v.getParent() : null) {
                if (v == row) {
                    inside = true;
                    break;
                }
            }
            float target = inside ? 1f : 0f;
            // Up from the row goes on to the bar: the rows then come back to the videos, else the hidden row's room
            // stays open above them.
            boolean wasInside = false;
            for (View v = before; v != null; v = v.getParent() instanceof View ? (View) v.getParent() : null) {
                if (v == row) {
                    wasInside = true;
                    break;
                }
            }
            // The row sits in a holder of the rows' list, a few levels down.
            View item = row;
            while (item.getParent() instanceof View && !(item.getParent() instanceof androidx.leanback.widget.BaseGridView)) {
                item = (View) item.getParent();
            }
            if (wasInside && !inside && item.getParent() instanceof androidx.leanback.widget.BaseGridView) {
                androidx.leanback.widget.BaseGridView rows = (androidx.leanback.widget.BaseGridView) item.getParent();
                boolean inRows = false;
                for (View v = now; v != null; v = v.getParent() instanceof View ? (View) v.getParent() : null) {
                    if (v == rows) {
                        inRows = true;
                        break;
                    }
                }
                int at = rows.getChildAdapterPosition(item);
                if (!inRows && at != androidx.recyclerview.widget.RecyclerView.NO_POSITION
                        && rows.getAdapter() != null && at + 1 < rows.getAdapter().getItemCount()) {
                    rows.setSelectedPositionSmooth(at + 1);
                }
            }
            if (row.getAlpha() != target) {
                row.animate().alpha(target).setDuration(TvHomeGlass.ms(row.getContext(), inside ? TvHomeGlass.FOCUS_IN : TvHomeGlass.FOCUS_OUT))
                        .setInterpolator(TvHomeGlass.EASE_OUT).start();
            }
        });
    }

    /** Up to two letters of a name: the first of its first two words. */
    static String initials(@Nullable String name) {
        if (name == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (String word : name.trim().split("\\s+")) {
            if (!word.isEmpty() && Character.isLetterOrDigit(word.codePointAt(0))) {
                out.appendCodePoint(Character.toUpperCase(word.codePointAt(0)));
                if (out.length() >= 2) {
                    break;
                }
            }
        }
        return out.toString();
    }

    /** The track at the inner right edge of the glass behind rows and grids (TvHomeTrack), between its top and the screen's foot. */
    private static void paneTrack(View list) {
        if (!(list instanceof androidx.recyclerview.widget.RecyclerView) || list.getTag(R.id.tvhome_pane_track) != null) {
            return;
        }
        list.setTag(R.id.tvhome_pane_track, Boolean.TRUE);
        Context c = list.getContext();
        int top = c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_top);
        int end = c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_end);
        TvHomeTrack.attach((androidx.recyclerview.widget.RecyclerView) list, new TvHomeTrack.Window() {
            @Override
            public int top(androidx.recyclerview.widget.RecyclerView view) {
                return top;
            }

            @Override
            public int bottom(androidx.recyclerview.widget.RecyclerView view) {
                return view.getHeight();
            }
        }, end + TvHomeGlass.pxi(c, 22), TvHomeGlass.pxi(c, 44), false); // no fade here: it doubled the slow frames on the TCL
    }

    /**
     * Channels: the list of channels and the videos beside it on one shelf of glass, as Home's rows (Leon, 10.12.2026:
     * the list lay on the scene). The list is the glass's left column, 20 inside; nothing rolls up past the glass's
     * top edge.
     */
    public static void multiGrid(@Nullable View frame, @Nullable ViewGroup dock, @Nullable VerticalGridView list,
                                 @Nullable VerticalGridView videos) {
        if (frame == null || dock == null || list == null || videos == null || !isOn(frame.getContext())) {
            return;
        }
        Context c = frame.getContext();
        int start = c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_start);
        int top = c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_top);
        shelfGlass(frame, start);
        // The glass's insets came along as the frame's padding: the lists keep the whole width and place themselves.
        frame.setPadding(0, 0, 0, 0);
        // The glass shows the scene behind the place it was drawn at. The head moves the page up and down by a
        // translation of an ancestor (TvHomeHeader), which does not draw the frame anew; the scene in the glass then
        // went along and jumped back at the next redraw (Leon, 10.12.2026). On the other pages the glass lies on the
        // list itself, which draws anew as it rolls.
        int[] was = {Integer.MIN_VALUE, Integer.MIN_VALUE};
        int[] now = new int[2];
        preDraw(frame, () -> {
            frame.getLocationInWindow(now);
            if (now[0] != was[0] || now[1] != was[1]) {
                was[0] = now[0];
                was[1] = now[1];
                frame.invalidate();
            }
        });
        // The lists are cut at the glass's top edge: what rolls past it is not drawn over the scene.
        dock.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int edge = top - v.getTop();
            android.graphics.Rect clip = new android.graphics.Rect(0, Math.max(0, edge), r - l, b - t);
            if (!clip.equals(v.getClipBounds())) {
                v.setClipBounds(clip);
            }
        });
        // The list 20 inside the glass's left edge; after its column the room of its own track, then the videos' own
        // margin parts them.
        // The list and the videos start where the other shelves' contents start: the inner margin in from the glass's
        // side and below its top (they stood 40 in and 76 below, 11.12.2026). The channels follow each other as the
        // rail's sections do, 8 apart (Leanback's 30 spread them).
        int inside = dp(c, GRID_MARGIN_DP);
        int below = top + dp(c, GRID_MARGIN_DP);
        list.setPaddingRelative(start + inside, below, TvHomeGlass.pxi(c, CHANNEL_TRACK_ROOM), list.getPaddingBottom());
        list.setVerticalSpacing(TvHomeGlass.pxi(c, 8));
        videos.setPadding(videos.getPaddingLeft(), below, videos.getPaddingRight(), videos.getPaddingBottom());
        TvHomeChannelMark.attach(list);
        if (list.getTag(R.id.tvhome_pane_track) == null) {
            list.setTag(R.id.tvhome_pane_track, Boolean.TRUE);
            // Both lists fade into the glass at its top (Leon, 11.12.2026), not at the screen's foot. The other shelves
            // cut hard there, for the TCL's sake; Channels has two small lists.
            TvHomeTrack.attach(list, new GlassWindow(frame, top), TvHomeGlass.pxi(c, 10), TvHomeGlass.pxi(c, 44), true, false);
        }
        // After the videos only the glass's own end: with SmartTube's wider room both lists together were wider than the
        // screen, and the dock moved them sideways with the focus.
        videos.setPaddingRelative(videos.getPaddingStart(), videos.getPaddingTop(), dp(c, 20), videos.getPaddingBottom());
        // The videos' track at the glass's inner right edge, as on the other shelves; the grid starts at the glass's top.
        int end = c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_end);
        if (videos.getTag(R.id.tvhome_pane_track) == null) {
            videos.setTag(R.id.tvhome_pane_track, Boolean.TRUE);
            int fromGlass = TvHomeGlass.pxi(c, 22);
            TvHomeTrack.attach(videos, new GlassWindow(frame, top) {
                @Override
                public int insetEnd(androidx.recyclerview.widget.RecyclerView view, int given) {
                    // 22 inside the glass's right edge, wherever the grid's own end lies (it ends short of the glass).
                    view.getLocationInWindow(mAt);
                    int glassEnd = view.getRootView().getWidth() - end;
                    return mAt[0] + view.getWidth() - (glassEnd - fromGlass);
                }
            }, end + fromGlass, TvHomeGlass.pxi(c, 44), true, false);
        }
    }

    /** Room after the channel column for the list's track, inside the list. */
    private static final int CHANNEL_TRACK_ROOM = 24;

    /**
     * What the glass shows of a list of Channels: from the glass's top (the lists start above it, at the frame's top,
     * and are cut there) to the screen's foot, in the list's coordinates. The glass's top is counted from the frame
     * that carries it: the head moves the frame up as it shrinks, and the glass with it (Leon, 11.12.2026: counted
     * from the screen, the videos' track began far down the glass).
     */
    private static class GlassWindow implements TvHomeTrack.Window {
        final int[] mAt = new int[2];
        private final int[] mFrameAt = new int[2];
        private final View mFrame;
        private final int mGlassTop;

        GlassWindow(View frame, int glassTop) {
            mFrame = frame;
            mGlassTop = glassTop;
        }

        @Override
        public int top(androidx.recyclerview.widget.RecyclerView view) {
            view.getLocationInWindow(mAt);
            mFrame.getLocationInWindow(mFrameAt);
            return Math.max(0, mGlassTop - (mAt[1] - mFrameAt[1]));
        }

        @Override
        public int bottom(androidx.recyclerview.widget.RecyclerView view) {
            view.getLocationInWindow(mAt);
            return Math.min(view.getHeight(), view.getRootView().getHeight() - mAt[1]);
        }
    }

    /**
     * The width of the channel rows on the glass of Channels: the list's column is 424 in the design, so the three
     * columns of videos beside it end as far from the glass's right edge as the list starts from its left; its last 24
     * hold the list's track.
     */
    public static int channelColumn(Context context) {
        return TvHomeGlass.pxi(context, 424 - CHANNEL_TRACK_ROOM);
    }

    /** Inner margin of a grid on its shelf, at the sides and above the first line of cards. */
    private static final int GRID_MARGIN_DP = 28;

    /** The width a grid on the shelf loses at its sides: the shelf's insets and the inner margins. */
    public static int gridSides(Context context) {
        return context.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_start)
                + context.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_end) + 2 * dp(context, GRID_MARGIN_DP);
    }

    /** A grid of cards on the shelf of glass, with the same margin all round inside the glass. */
    public static void shelfGrid(View grid) {
        if (grid == null || !isOn(grid.getContext())) {
            return;
        }
        Context c = grid.getContext();
        int start = c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_start);
        int top = c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_top);
        int end = c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_end);
        shelfGlass(grid, start);
        if (grid instanceof ViewGroup) {
            glassChildren((ViewGroup) grid, grid, start, false);
        }
        paneTrack(grid);
        int margin = dp(c, GRID_MARGIN_DP);
        grid.setPaddingRelative(start + margin, top + margin, end + margin, margin); // the last line ends whole above the edge
        if (grid instanceof VerticalGridView) {
            // The focused row's top keeps to the margin under the glass's edge, as the rows on Home do: the first row
            // no longer rolls up under the edge, and further down the grid moves a row at a time.
            VerticalGridView list = (VerticalGridView) grid;
            list.setItemAlignmentOffset(0);
            list.setItemAlignmentOffsetPercent(0f);
            list.setWindowAlignmentOffset(top + margin);
            list.setWindowAlignmentOffsetPercent(VerticalGridView.WINDOW_ALIGN_OFFSET_PERCENT_DISABLED);
            // At the end the last line sits at the bottom, the one before stays above it; the glass runs to the edge.
            list.setWindowAlignment(VerticalGridView.WINDOW_ALIGN_HIGH_EDGE);
        }
        if (grid instanceof ViewGroup) {
            ((ViewGroup) grid).setClipToPadding(false);
            // The ring and glow of a focused tile lie outside it; only the glass's top edge cuts them (glassChildren).
            ((ViewGroup) grid).setClipChildren(false);
        }
        // The shelf spans the screen on every page; a grid narrower than that keeps its columns in the middle.
        if (grid.getLayoutParams() != null) {
            grid.getLayoutParams().width = ViewGroup.LayoutParams.MATCH_PARENT;
        }
        final int baseStart = start + margin;
        final int baseEnd = end + margin;
        grid.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (!(v instanceof ViewGroup) || ((ViewGroup) v).getChildCount() == 0) {
                return;
            }
            ViewGroup g = (ViewGroup) v;
            int left = Integer.MAX_VALUE;
            int right = 0;
            for (int i = 0; i < g.getChildCount(); i++) {
                View child = g.getChildAt(i);
                if (child.getVisibility() == View.VISIBLE) {
                    left = Math.min(left, child.getLeft());
                    right = Math.max(right, child.getRight());
                }
            }
            int room = (r - l) - baseStart - baseEnd - (right - left);
            // Four columns leave a few px over: the grid then starts where Home's rows start, so the text stands where it
            // stood on the section before (it moved 14 px between Home and Subscriptions, 11.12.2026). Only a grid with
            // a column's worth of room over keeps its columns in the middle.
            int wanted = baseStart + (room > TvHomeGlass.pxi(v.getContext(), 120) ? room / 2 : 0);
            if (right > left && Math.abs(wanted - v.getPaddingStart()) > 1) {
                v.post(() -> v.setPaddingRelative(wanted, v.getPaddingTop(), baseEnd, v.getPaddingBottom()));
            }
        });
        if (grid instanceof androidx.recyclerview.widget.RecyclerView) {
            // Leanback stacks each column on its own: a card with a shorter caption pulls its column up. In the grid
            // every caption keeps its full height, so the lines of cards stay straight.
            ((androidx.recyclerview.widget.RecyclerView) grid).addOnChildAttachStateChangeListener(
                    new androidx.recyclerview.widget.RecyclerView.OnChildAttachStateChangeListener() {
                        @Override
                        public void onChildViewAttachedToWindow(@androidx.annotation.NonNull View child) {
                            for (int id : new int[] {R.id.title_text, R.id.content_text}) {
                                View text = child.findViewById(id);
                                if (text instanceof TextView) {
                                    ((TextView) text).setMinLines(((TextView) text).getMaxLines());
                                }
                            }
                        }

                        @Override
                        public void onChildViewDetachedFromWindow(@androidx.annotation.NonNull View child) {
                        }
                    });
        }
    }

    /** The player's title, progress and buttons on one panel of glass at the bottom, as in the design (Player). */
    /**
     * The player's seek bar as in the design (Player): a bar of 10px, round at both ends, the played part in the
     * accent's light to the accent, the buffered part a lighter frost; corners follow the bar, not the knob.
     */
    public static void seekBar(com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.SeekBar bar) {
        Context c = bar.getContext();
        if (!isOn(c)) {
            return;
        }
        bar.setBarHeight(TvHomeGlass.pxi(c, 10));
        bar.setActiveBarHeight(TvHomeGlass.pxi(c, 12));
        bar.setActiveRadius(TvHomeGlass.pxi(c, 6));
    }

    public static void seekPaints(View bar, android.graphics.Paint background, android.graphics.Paint buffered,
                                  android.graphics.Paint played, android.graphics.RectF track, android.graphics.RectF progress) {
        Context c = bar.getContext();
        if (!isOn(c)) {
            return;
        }
        background.setColor(0x2EFFFFFF);
        buffered.setColor(0x5CFFFFFF);
        Object made = bar.getTag(R.id.tvhome_seek_shader);
        // The played part runs from the accent's light to the full accent at the knob, as in the design.
        float width = Math.max(1f, progress.width());
        if (!(made instanceof Float) || (Float) made != width) {
            played.setShader(new android.graphics.LinearGradient(progress.left, 0, progress.left + width, 0,
                    accentLight(c), accent(c),
                    android.graphics.Shader.TileMode.CLAMP));
            bar.setTag(R.id.tvhome_seek_shader, width);
        }
    }

    private static final android.graphics.Paint SEEK_PAINT = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

    /**
     * The knob as in the design: white, a ring of the accent around it, a soft shadow below; with the focus larger
     * and with the launcher's glow of the accent around it.
     */
    public static boolean seekKnob(View bar, android.graphics.Canvas canvas, float x, float y) {
        Context c = bar.getContext();
        if (!isOn(c)) {
            return false;
        }
        boolean lit = bar.isFocused();
        float core = TvHomeGlass.px(c, lit ? 15 : 13);
        float ring = TvHomeGlass.px(c, 5);
        int accent = accent(c);
        android.graphics.Paint p = SEEK_PAINT;
        p.setStyle(android.graphics.Paint.Style.FILL);
        p.setShader(null);
        if (lit) {
            float glow = core + ring + TvHomeGlass.px(c, 18);
            p.setShader(new android.graphics.RadialGradient(x, y, glow,
                    new int[] {(accent & 0x00FFFFFF) | 0x8C000000, (accent & 0x00FFFFFF) | 0x33000000, accent & 0x00FFFFFF},
                    new float[] {(core + ring) / glow, 0.6f, 1f}, android.graphics.Shader.TileMode.CLAMP));
            canvas.drawCircle(x, y, glow, p);
            p.setShader(null);
        }
        // At rest the ring is a veil of the accent, as in the design; with the focus it is the full accent.
        p.setColor(lit ? accent : (accent & 0x00FFFFFF) | 0x80000000);
        canvas.drawCircle(x, y, core + ring, p);
        p.setColor(0xFFFFFFFF);
        canvas.drawCircle(x, y, core, p);
        return true;
    }

    /** The accent chosen in Laterna's settings, Laterna's red until then. */
    public static int accent(Context context) {
        com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData.instance(context);
        return com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData.accentColor();
    }

    /** Words SmartTube marks in red (LIVE in the player, the sign-in address): the accent's light tone while on. */
    public static int markedText(Context context) {
        return isOn(context) ? accentLight(context) : ContextCompat.getColor(context, R.color.red);
    }

    /** The radio or check button of a choice: the chosen one in the accent, the others soft white, not a fixed red. */
    public static void choiceButton(@Nullable View button) {
        if (!(button instanceof android.widget.CompoundButton) || !isOn(button.getContext())) {
            return;
        }
        int[][] states = {{android.R.attr.state_checked}, {}};
        int[] colors = {accent(button.getContext()), TvHomeGlass.of(button.getContext()).light ? 0x99282828 : 0x99FFFFFF};
        ((android.widget.CompoundButton) button).setButtonTintList(new android.content.res.ColorStateList(states, colors));
    }

    /** The accent's light tone, for words on the dark glass. */
    /**
     * A fill that carries white on it (the rail's current tile, a switch that is on): the color deepened with black just
     * as far as white on it keeps 3 : 1, the least for symbols. Laterna red stays as it is; Sun, Lime and Mint, where
     * white stood at 1.5 to 1.8 : 1, grow deeper.
     */
    public static int underWhite(int color) {
        int fill = color | 0xFF000000;
        for (float share = 1f; share > 0.3f && androidx.core.graphics.ColorUtils.calculateContrast(0xFFFFFFFF, fill) < 3.0; share -= 0.04f) {
            fill = TvHomeGlass.mix(color, 0xFF000000, share) | 0xFF000000;
        }
        return fill;
    }

    public static int accentLight(Context context) {
        if (TvHomeGlass.of(context).light) {
            // On light glass the accent is deepened instead, as Andito's (mix with black, 0.70).
            return TvHomeGlass.mix(accent(context), 0xFF000000, 0.70f) | 0xFF000000;
        }
        return TvHomeGlass.mix(accent(context), 0xFFFFFFFF, 0.52f) | 0xFF000000;
    }

    /**
     * At the app's start (SplashActivity): the scene and its blurred copy are built aside while the splash does its
     * own work, so the first screen finds them ready instead of building them before it can draw.
     */
    public static void prewarm(@Nullable Context context) {
        if (context == null || !isOn(context)) {
            return;
        }
        Context app = context.getApplicationContext();
        TvHomeGlass.accent(accent(app));
        TvHomeGlass.glass(com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData.glass());
        Thread worker = new Thread(() -> {
            try {
                TvHomeScene.prepare(app);
                TvHomeGlass.blurred(app);
            } catch (RuntimeException | OutOfMemoryError e) {
                // The first screen builds them itself then.
            }
        }, "laterna-scene");
        worker.setPriority(Thread.NORM_PRIORITY);
        worker.start();
    }

    public static void backdrop(android.app.Activity activity) {
        if (activity != null) {
            // Laterna's settings are read once at the start of every screen, before anything is drawn.
            TvHomeGlass.accent(accent(activity));
            TvHomeGlass.glass(com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData.glass());
            sLooks.put(activity, lookKey());
            fadeFrom(activity);
        }
        if (activity != null && isOn(activity) && activity.getWindow() != null) {
            // The window holds the scene still; the background manager lays the moving one over it. Neither waits for
            // the scene: until a worker has built it, the theme's picture stands, then the scene fades in.
            TvHomeScene.request(activity);
            TvHomeScene.watch(activity);
            activity.getWindow().setBackgroundDrawable(new TvHomeScene(activity, false));
        }
    }

    /** The look each open screen was built in, to see when Laterna's settings changed it since. */
    private static final java.util.Map<android.app.Activity, String> sLooks = new java.util.WeakHashMap<>();

    private static String lookKey() {
        return com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData.background() + "/"
                + com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData.accentColor() + "/"
                + com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData.glass() + "/"
                + com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData.motion() + "/"
                + com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData.light();
    }

    /** The screen in front, looked at once a minute for a change of light (sunrise, sunset, Andito switching). */
    private static java.lang.ref.WeakReference<android.app.Activity> sFront;
    private static final android.os.Handler sTicks = new android.os.Handler(android.os.Looper.getMainLooper());
    private static final Runnable sTick = new Runnable() {
        @Override
        public void run() {
            android.app.Activity front = sFront != null ? sFront.get() : null;
            if (front == null || front.isFinishing() || front.isDestroyed()) {
                return;
            }
            if (front.hasWindowFocus()) {
                // Only while nothing lies over it: a dialog or the settings in front get the new light when they close.
                com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData.refreshLauncher(front);
                restyle(front);
            }
            sTicks.postDelayed(this, 60_000);
        }
    };

    /**
     * A screen that comes back to the front after the background, the accent, the glass or motion changed builds
     * itself anew in the new look, at once and without a restart of the app. The player is left as it is, so a video
     * does not stop: it takes the new look when it is opened next. True when the screen is being built anew.
     */
    public static boolean restyle(android.app.Activity activity) {
        if (activity == null || !isOn(activity)
                || activity instanceof com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackActivity) {
            return false;
        }
        accent(activity);
        if (sFront == null || sFront.get() != activity) {
            sFront = new java.lang.ref.WeakReference<>(activity);
            // Andito may have changed its light while Laterna was away.
            com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData.refreshLauncher(activity);
            sTicks.removeCallbacks(sTick);
            sTicks.postDelayed(sTick, 60_000);
        }
        String was = sLooks.get(activity);
        if (was == null || was.equals(lookKey())) {
            return false;
        }
        sLooks.remove(activity);
        android.view.Window window = activity.getWindow();
        View decor = window != null ? window.getDecorView() : null;
        if (decor != null && decor.getWidth() > 0 && decor.getHeight() > 0 && VERSION.SDK_INT >= 28) {
            // The window's own drawing, recorded and rendered at half size; never a copy of the screen (PixelCopy):
            // that read the video's buffers too, which crashed the TCL's driver. A video in the window stays out.
            try {
                android.graphics.Picture picture = new android.graphics.Picture();
                android.graphics.Canvas canvas = picture.beginRecording(decor.getWidth() / 2, decor.getHeight() / 2);
                canvas.scale(0.5f, 0.5f);
                decor.draw(canvas);
                picture.endRecording();
                sFade = android.graphics.Bitmap.createBitmap(picture);
            } catch (RuntimeException | OutOfMemoryError e) {
                sFade = null; // built anew without the fade
            }
        }
        activity.recreate();
        return true;
    }

    /** The screen as it was before it is built anew in another look, laid over the new one and faded out. */
    @Nullable
    private static android.graphics.Bitmap sFade;

    /**
     * A screen built anew in the light or the dark (or another background, accent or glass) does not jump: the old
     * look lies over it from its first frame and fades out once the new one stands, picture and glass at once.
     */
    private static void fadeFrom(android.app.Activity activity) {
        android.graphics.Bitmap was = sFade;
        sFade = null;
        if (was == null || activity.getWindow() == null) {
            return;
        }
        View decor = activity.getWindow().getDecorView();
        android.graphics.drawable.BitmapDrawable old = new android.graphics.drawable.BitmapDrawable(activity.getResources(), was);
        android.util.DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
        old.setBounds(0, 0, Math.max(metrics.widthPixels, metrics.heightPixels), Math.min(metrics.widthPixels, metrics.heightPixels));
        old.setFilterBitmap(true);
        decor.getOverlay().add(old);
        android.animation.ValueAnimator fade = android.animation.ValueAnimator.ofInt(255, 0);
        fade.setStartDelay(150);
        fade.setDuration(550);
        fade.setInterpolator(new android.view.animation.DecelerateInterpolator());
        fade.addUpdateListener(a -> {
            old.setAlpha((Integer) a.getAnimatedValue());
            decor.invalidate();
        });
        fade.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                decor.getOverlay().remove(old);
                was.recycle();
            }
        });
        // The old look goes once the new picture and the frost of the glass made from it stand (both are built in the
        // background), at most after two seconds: picture and glass change in the same moment.
        long until = android.os.SystemClock.uptimeMillis() + 2000;
        Runnable start = new Runnable() {
            @Override
            public void run() {
                if (activity.isDestroyed()) {
                    decor.getOverlay().remove(old);
                    was.recycle();
                } else if ((TvHomeScene.current(activity) && TvHomeGlass.blurredReady())
                        || android.os.SystemClock.uptimeMillis() > until) {
                    fade.start();
                } else {
                    decor.postDelayed(this, 50);
                }
            }
        };
        decor.post(start);
    }

    /** The background manager's default picture: Laterna's scene, moving while it is shown (TvHomeScene). */
    public static android.graphics.drawable.Drawable backdrop(Context context, android.graphics.drawable.Drawable fallback) {
        if (context == null || !isOn(context)) {
            return fallback;
        }
        TvHomeScene.request(context);
        return new TvHomeScene(context, true);
    }

    public static void playerPanel(View row) {
        if (row == null || !isOn(row.getContext())) {
            return;
        }
        int start = row.getPaddingStart();
        int top = row.getPaddingTop();
        int end = row.getPaddingEnd();
        int bottom = row.getPaddingBottom();
        Context c = row.getContext();
        // No panel of glass over the picture: title and bar stand on the veil behind the whole overlay (TvHomeVeil),
        // which darkens from above the title down and goes on under the suggestions; the buttons sit in two pills of
        // glass (design: Laterna player, direction B, the floating dock).
        row.setBackground(null);
        if (row.getParent() instanceof ViewGroup) {
            ((ViewGroup) row.getParent()).setClipChildren(false);
        } else {
            row.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(View v) {
                    if (v.getParent() instanceof ViewGroup) {
                        ((ViewGroup) v.getParent()).setClipChildren(false);
                    }
                }

                @Override
                public void onViewDetachedFromWindow(View v) {
                }
            });
        }
        // Room under the pills for a button's tooltip, the next row's title starts below it.
        row.setPaddingRelative(start, top + TvHomeGlass.pxi(c, 150), end, bottom + TvHomeGlass.pxi(c, 72));
        // Text at 96 from the screen's edge, as on the browse screens: title and bar have Leanback's margin of the
        // browse rows, which is wider.
        int side = TvHomeGlass.pxi(c, 96);
        for (int id : new int[] {R.id.controls_card, R.id.transport_row}) {
            View inner = row.findViewById(id);
            if (inner != null) {
                inner.setPaddingRelative(side, inner.getPaddingTop(), side, inner.getPaddingBottom());
            }
        }
        // The knob and its glow reach past the bar's own bounds, at the ends and above and below.
        View seek = row.findViewById(R.id.playback_progress);
        if (seek != null && seek.getParent() instanceof ViewGroup) {
            ((ViewGroup) seek.getParent()).setClipChildren(false);
            ((ViewGroup) seek.getParent()).setClipToPadding(false);
        }

        // Times and stream facts in the launcher's text cut, soft, with even figures; no old text shadow.
        for (int id : new int[] {R.id.current_time, R.id.total_time, R.id.quality_info, R.id.date_time, R.id.ending_time}) {
            View view = row.findViewById(id);
            if (view instanceof TextView) {
                TextView text = (TextView) view;
                text.setTypeface(TvHomeGlass.text(c, 600, 28));
                text.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 28));
                text.setTextColor(ContextCompat.getColor(c, R.color.tvhome_text_soft));
                text.setFontFeatureSettings("tnum");
                text.setShadowLayer(0, 0, 0, 0);
            }
        }
        playerLayout(row, seek);

        // The title on one line, the line under it (channel, views, age) soft, as the launcher's sublines.
        View dock = row.findViewById(R.id.description_dock);
        if (dock instanceof ViewGroup) {
            ((ViewGroup) dock).setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
                @Override
                public void onChildViewAdded(View parent, View child) {
                    // Leanback sets its margins and line count anew with every video: set ours after it, each time.
                    if (child.getTag(R.id.tvhome_title_watch) == null) {
                        child.setTag(R.id.tvhome_title_watch, Boolean.TRUE);
                        preDraw(child, () -> playerTitle(child));
                    }
                    playerTitle(child);
                }

                @Override
                public void onChildViewRemoved(View parent, View child) {
                }
            });
        }
    }

    /**
     * The panel's order as in the design (Player): title, then the bar with the time played at its left and the
     * length at its right, then all buttons in one row, the main ones and the others, apart by a thin line. The
     * date and the stream's facts go to the right of the title. Views keep their ids, so SmartTube finds them.
     */
    private static void playerLayout(View row, @Nullable View seek) {
        Context c = row.getContext();
        View transportView = row.findViewById(R.id.transport_row);
        View primary = row.findViewById(R.id.controls_dock);
        View secondary = row.findViewById(R.id.secondary_controls_dock);
        if (!(transportView instanceof ViewGroup) || seek == null || primary == null || secondary == null
                || seek.getParent() != transportView) {
            return;
        }
        ViewGroup transport = (ViewGroup) transportView;
        View current = row.findViewById(R.id.current_time);
        View total = row.findViewById(R.id.total_time);
        View ending = row.findViewById(R.id.ending_time);
        // The "/" between the times has no place in the design; it keeps its id, without room.
        for (int id : new int[] {R.id.separate_time}) {
            View gone = row.findViewById(id);
            if (gone != null) {
                ViewGroup.LayoutParams lp = gone.getLayoutParams();
                lp.width = 0;
                lp.height = 0;
                gone.setLayoutParams(lp);
                if (gone instanceof TextView) {
                    ((TextView) gone).setTextSize(TypedValue.COMPLEX_UNIT_PX, 0);
                }
            }
        }

        // The bar between the two times.
        int at = transport.indexOfChild(seek);
        ViewGroup.LayoutParams seekParams = seek.getLayoutParams();
        transport.removeView(seek);
        LinearLayout bar = new LinearLayout(c);
        bar.setId(R.id.tvhome_player_bar);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setClipChildren(false);
        bar.setClipToPadding(false);
        bar.addView(seek, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, seekParams.height));
        LinearLayout times = new LinearLayout(c);
        times.setOrientation(LinearLayout.HORIZONTAL);
        times.setGravity(Gravity.CENTER_VERTICAL);
        if (current instanceof TextView && current.getParent() instanceof ViewGroup) {
            ((ViewGroup) current.getParent()).removeView(current);
            times.addView(current, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            ((TextView) current).setTextColor(ContextCompat.getColor(c, R.color.tvhome_text));
        }
        times.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1f));
        // "Ends at 22:41" or "Remaining: 12:34" before the length, soft, when the setting asks for it; SmartTube
        // still fills it and hides it when off.
        if (ending instanceof TextView && ending.getParent() instanceof ViewGroup) {
            ((ViewGroup) ending.getParent()).removeView(ending);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(TvHomeGlass.pxi(c, 32));
            times.addView(ending, lp);
        }
        if (total != null && total.getParent() instanceof ViewGroup) {
            ((ViewGroup) total.getParent()).removeView(total);
            times.addView(total, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        LinearLayout.LayoutParams timesParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        timesParams.topMargin = TvHomeGlass.pxi(c, 4);
        bar.addView(times, timesParams);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barParams.topMargin = TvHomeGlass.pxi(c, 36);
        transport.addView(bar, at, barParams);

        // All buttons in one row under the bar.
        ((ViewGroup) primary.getParent()).removeView(primary);
        ((ViewGroup) secondary.getParent()).removeView(secondary);
        ButtonRow buttons = new ButtonRow(c);
        buttons.setId(R.id.tvhome_player_buttons);
        buttons.setClipChildren(false);
        buttons.setClipToPadding(false);
        int pill = TvHomeGlass.pxi(c, 7);
        for (View dock : new View[] {primary, secondary}) {
            dock.setPaddingRelative(pill, pill, pill, pill);
            // Rounded corners, not a pill: at most a third of its 104 (the plates' 24 plus their 7 and the cell's 7, less
            // the air between); the family's rule for anything that takes the focus or looks as if it could.
            dock.setBackground(TvHomeGlass.glass(dock, TvHomeGlass.px(c, 32), TvHomeVideoTint.BASE, false, null, 0, 0, 0, 0));
            dock.setTag(R.id.tvhome_player_dock, Boolean.TRUE);
            buttons.addView(dock, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        LinearLayout.LayoutParams buttonsParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        buttonsParams.topMargin = TvHomeGlass.pxi(c, 24);
        // The plates sit 7 inside their cells and the cells 7 inside the pill: the pills start 14 early, the plates
        // flush with the title.
        buttonsParams.setMarginStart(-2 * pill);
        buttonsParams.setMarginEnd(-2 * pill);
        transport.addView(buttons, transport.indexOfChild(bar) + 1, buttonsParams);
        compactWhileAway(buttons, primary, secondary);
        // The groups' glass takes the video's frost in the first frame they show (TvHomeVideoTint.frostShown).
        preDraw(buttons, () -> TvHomeVideoTint.frostShown(buttons));
        preDraw(row, () -> {
            View play = firstButton(primary);
            if (play != null && play.getTag(R.id.tvhome_play_plate) == null) {
                play.setTag(R.id.tvhome_play_plate, Boolean.TRUE);
                plates(play, 0x24FFFFFF);
            }
        });
        // The holders SmartTube had for the two rows stay where they are, empty but for views SmartTube still looks
        // up by id (the "/"); without room they take no space.

        // The date and the stream's facts at the right of the title, the date first, white; the facts soft below.
        // The block moves whole: SmartTube hides it while seeking, as it hides the title.
        View card = row.findViewById(R.id.controls_card);
        View description = row.findViewById(R.id.description_dock);
        View info = row.findViewById(R.id.additional_info);
        View quality = row.findViewById(R.id.quality_info);
        View date = row.findViewById(R.id.date_time);
        if (card instanceof LinearLayout && description != null) {
            LinearLayout.LayoutParams dp = (LinearLayout.LayoutParams) description.getLayoutParams();
            dp.width = 0;
            dp.weight = 1f;
            description.setLayoutParams(dp);
            ViewGroup.MarginLayoutParams cardParams = (ViewGroup.MarginLayoutParams) card.getLayoutParams();
            cardParams.bottomMargin = 0;
            card.setLayoutParams(cardParams);
            if (info != null && date != null && quality != null) {
                // A column of its own (a RelativeLayout aligned to its end would take the whole width); it is
                // shown and hidden with SmartTube's block, which stays where it was, empty.
                LinearLayout facts = new LinearLayout(c);
                facts.setOrientation(LinearLayout.VERTICAL);
                facts.setGravity(Gravity.END);
                for (View v : new View[] {date, quality}) {
                    ((ViewGroup) v.getParent()).removeView(v);
                    facts.addView(v, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                }
                ((LinearLayout.LayoutParams) quality.getLayoutParams()).topMargin = TvHomeGlass.pxi(c, 10);
                ((LinearLayout.LayoutParams) quality.getLayoutParams()).setMarginEnd(TvHomeGlass.pxi(c, 32));
                LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                fp.gravity = Gravity.TOP;
                fp.setMarginStart(TvHomeGlass.pxi(c, 28));
                ((LinearLayout) card).addView(facts, fp);
                preDraw(row, () -> {
                    int shown = info.getVisibility() == View.VISIBLE ? View.VISIBLE : View.GONE;
                    if (facts.getVisibility() != shown) {
                        facts.setVisibility(shown);
                    }
                });
            }
            if (date instanceof TextView) {
                TextView clock = (TextView) date;
                clock.setTypeface(TvHomeGlass.text(c, 800, 36));
                clock.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 36));
                clock.setTextColor(ContextCompat.getColor(c, R.color.tvhome_text));
                clock.setIncludeFontPadding(false);
                // A readout, plain text on the veil: no glass of its own, which made it look like a button.
                clock.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
                clock.setMinHeight(TvHomeGlass.pxi(c, 80));
                clock.setPaddingRelative(0, 0, TvHomeGlass.pxi(c, 32), 0);
                clock.setBackground(null);
            }
            if (quality instanceof TextView) {
                ((TextView) quality).setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 24));
                ((TextView) quality).setIncludeFontPadding(false);
            }
            // Title and the seek previews share a frame; the previews, hidden but for seeking, no longer give it
            // their height (it stood as empty glass above the title).
            if (card.getParent() instanceof FrameLayout && card.getParent().getParent() == row) {
                FrameLayout old = (FrameLayout) card.getParent();
                VisibleFrame frame = new VisibleFrame(c);
                frame.setClipChildren(false);
                frame.setClipToPadding(false);
                while (old.getChildCount() > 0) {
                    View child = old.getChildAt(0);
                    ViewGroup.LayoutParams lp = child.getLayoutParams();
                    old.removeViewAt(0);
                    frame.addView(child, lp);
                }
                ViewGroup parent = (ViewGroup) row;
                int index = parent.indexOfChild(old);
                ViewGroup.LayoutParams lp = old.getLayoutParams();
                parent.removeView(old);
                parent.addView(frame, index, lp);
            }
            // The seek previews with the panel's rounded corners, not as hard-edged squares.
            View thumbs = row.findViewById(R.id.thumbs_row);
            if (thumbs instanceof ViewGroup) {
                ViewGroup strip = (ViewGroup) thumbs;
                float radius = TvHomeGlass.px(c, 12);
                android.view.ViewOutlineProvider rounded = new android.view.ViewOutlineProvider() {
                    @Override
                    public void getOutline(View view, android.graphics.Outline outline) {
                        outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
                    }
                };
                for (int i = 0; i < strip.getChildCount(); i++) {
                    strip.getChildAt(i).setOutlineProvider(rounded);
                    strip.getChildAt(i).setClipToOutline(true);
                }
                strip.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
                    @Override
                    public void onChildViewAdded(View parent, View child) {
                        child.setOutlineProvider(rounded);
                        child.setClipToOutline(true);
                    }

                    @Override
                    public void onChildViewRemoved(View parent, View child) {
                    }
                });
            }
        }
    }

    /** A frame as high as its visible children: the seek previews, kept INVISIBLE between seeks, take no room. */
    static final class VisibleFrame extends FrameLayout {
        VisibleFrame(Context context) {
            super(context);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            int height = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                if (child.getVisibility() == VISIBLE) {
                    ViewGroup.LayoutParams lp = child.getLayoutParams();
                    int margins = lp instanceof MarginLayoutParams
                            ? ((MarginLayoutParams) lp).topMargin + ((MarginLayoutParams) lp).bottomMargin : 0;
                    height = Math.max(height, child.getMeasuredHeight() + margins);
                }
            }
            setMeasuredDimension(getMeasuredWidth(), height + getPaddingTop() + getPaddingBottom());
        }
    }

    /** The player's title as in the design: one line, bold, tight; the line under it close and soft. */
    private static void playerTitle(View description) {
        Context c = description.getContext();
        View t = description.findViewById(R.id.lb_details_description_title);
        if (t instanceof TextView) {
            TextView title = (TextView) t;
            if (title.getMaxLines() != 1) {
                title.setMaxLines(1);
                title.setEllipsize(android.text.TextUtils.TruncateAt.END);
                title.setTypeface(TvHomeGlass.text(c, 800, 64));
                title.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 64));
                title.setLetterSpacing(-0.02f);
                title.setLineSpacing(0, 1f);
                title.setIncludeFontPadding(false);
                title.setShadowLayer(0, 0, 0, 0);
            }
            topMargin(title, 0);
            // A title longer than its line reads on while the player shows it.
            TvHomeTicker.whileShown(title);
        }
        for (int id : new int[] {R.id.lb_details_description_subtitle, R.id.lb_details_description_body}) {
            View view = description.findViewById(id);
            if (view instanceof TextView) {
                TextView text = (TextView) view;
                if (text.getTextSize() != TvHomeGlass.px(c, 26)) {
                    text.setTypeface(TvHomeGlass.text(c, 600, 26));
                    text.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 26));
                    text.setTextColor(ContextCompat.getColor(c, R.color.tvhome_text_soft));
                    text.setShadowLayer(0, 0, 0, 0);
                    text.setIncludeFontPadding(false);
                    text.setLineSpacing(0, 1f);
                }
                ownParams(text, t);
                topMargin(text, TvHomeGlass.pxi(c, 12));
                if (text.getTag(R.id.tvhome_info_line) == null) {
                    text.setTag(R.id.tvhome_info_line, Boolean.TRUE);
                    text.addTextChangedListener(new android.text.TextWatcher() {
                        @Override
                        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                        }

                        @Override
                        public void onTextChanged(CharSequence s, int start, int before, int count) {
                        }

                        @Override
                        public void afterTextChanged(android.text.Editable s) {
                            CharSequence calm = infoLine(text.getContext(), s);
                            if (calm != null) {
                                text.setText(calm);
                            }
                        }
                    });
                    CharSequence calm = infoLine(c, text.getText());
                    if (calm != null) {
                        text.setText(calm);
                    }
                }
            }
        }
    }

    /**
     * The player's line of facts (review H5): the channel in the accent, then views and date, with commas. The likes
     * stand on their buttons, the subscribers on the channel's page, so neither is here; live keeps its mark.
     */
    public static CharSequence playerFacts(Context c, @Nullable CharSequence line, boolean live) {
        return playerFacts(c, line, live, null);
    }

    /**
     * The player's line for [video]: channel, chapter, views and date as above; under it, in the softer colour, the
     * likes and dislikes behind the thin thumbs of the buttons and the channel's subscribers, as far as they are
     * known. In one line with commas between everything it read as one long list, and the counts broke at random.
     */
    public static CharSequence playerFacts(Context c, com.liskovsoft.smartyoutubetv2.common.app.models.data.Video video,
                                           @Nullable String chapter) {
        SpannableStringBuilder out = (SpannableStringBuilder) playerFacts(c, video.getSecondTitleFull(), video.isLive, chapter);
        int soft = ContextCompat.getColor(c, R.color.tvhome_text_soft);
        int size = TvHomeGlass.pxi(c, 28);
        String[][] counts = {{video.likeCount, "up"}, {video.dislikeCount, "down"}, {video.subscriberCount, null}};
        boolean first = true;
        for (String[] count : counts) {
            String value = count[0] != null ? count[0].trim() : "";
            if (value.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                // The counts on a line of their own, gaps between them, no commas.
                out.append(first ? String.valueOf((char) 10) : "      ");
            }
            first = false;
            int from = out.length();
            if (count[1] != null) {
                android.graphics.drawable.Drawable thumb = ContextCompat.getDrawable(c, "up".equals(count[1])
                        ? R.drawable.lb_ic_thumb_up_outline : R.drawable.lb_ic_thumb_down_outline);
                int at = out.length();
                out.append((char) 0xFFFC);
                if (thumb != null) {
                    thumb = thumb.mutate();
                    thumb.setTint(soft);
                    thumb.setBounds(0, 0, size, size);
                    // Centred on the digits, as the symbols under a comment; on the baseline the thumb stood above
                    // them like an exponent.
                    out.setSpan(new TvHomeComments.Mark(thumb, TvHomeComments.Mark.lift(TvHomeGlass.text(c, 600, 26),
                            TvHomeGlass.px(c, 26))), at, at + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                out.append(' ');
            }
            out.append(value.replace(' ', (char) 0x00A0));
            out.setSpan(new ForegroundColorSpan(soft), from, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return out;
    }

    /** As above, with the chapter that plays right after the channel, in full white (TvHomeChapter keeps it up). */
    public static CharSequence playerFacts(Context c, @Nullable CharSequence line, boolean live, @Nullable String chapter) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        if (line != null) {
            for (String part : line.toString().split("\\s*\u2022\\s*")) {
                String fact = part.trim();
                if (fact.isEmpty()) {
                    continue;
                }
                if (out.length() > 0) {
                    out.append(", ");
                    // "Published on ..." reads on after a comma as "published on ..."; "23M views" stays as it is.
                    if (fact.length() > 1 && Character.isUpperCase(fact.charAt(0)) && Character.isLowerCase(fact.charAt(1))) {
                        fact = Character.toLowerCase(fact.charAt(0)) + fact.substring(1);
                    }
                    out.append(fact);
                } else {
                    out.append(fact);
                    out.setSpan(new ForegroundColorSpan(accentLight(c)), 0, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    if (chapter != null) {
                        out.append(", ");
                        int at = out.length();
                        out.append(chapter);
                        out.setSpan(new ForegroundColorSpan(android.graphics.Color.WHITE), at, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    }
                }
            }
        }
        if (live) {
            if (out.length() > 0) {
                out.append(", ");
            }
            int at = out.length();
            out.append(c.getString(R.string.badge_live));
            out.setSpan(new ForegroundColorSpan(markedText(c)), at, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return out;
    }

    private static final String THUMB_UP = "👍";
    private static final String THUMB_DOWN = "👎";

    /**
     * The player's line of facts in Laterna's manner: gaps instead of the bullets, the likes with the thin thumbs of the
     * buttons instead of colored emoji. Null if there is nothing to change (also once it has changed it).
     */
    @Nullable
    private static CharSequence infoLine(Context c, @Nullable CharSequence line) {
        if (line == null) {
            return null;
        }
        String plain = line.toString();
        if (plain.indexOf('•') < 0 && !plain.contains(THUMB_UP) && !plain.contains(THUMB_DOWN)) {
            return null;
        }
        android.text.SpannableStringBuilder out = new android.text.SpannableStringBuilder();
        int size = TvHomeGlass.pxi(c, 30);
        int i = 0;
        boolean marked = false;
        while (i < plain.length()) {
            if (plain.startsWith(" • ", i)) {
                if (!marked && out.length() > 0) {
                    marked = true;
                    out.setSpan(new android.text.style.ForegroundColorSpan(accentLight(c)), 0, out.length(),
                            android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                out.append("  ");
                i += 3;
            } else if (plain.charAt(i) == '•') {
                out.append("  ");
                i += 1;
            } else if (plain.startsWith(THUMB_UP, i) || plain.startsWith(THUMB_DOWN, i)) {
                boolean up = plain.startsWith(THUMB_UP, i);
                android.graphics.drawable.Drawable thumb = ContextCompat.getDrawable(c,
                        up ? R.drawable.lb_ic_thumb_up_outline : R.drawable.lb_ic_thumb_down_outline);
                int at = out.length();
                out.append('￼');
                if (thumb != null) {
                    thumb = thumb.mutate();
                    thumb.setTint(ContextCompat.getColor(c, R.color.tvhome_text_soft));
                    thumb.setBounds(0, 0, size, size);
                    out.setSpan(new android.text.style.ImageSpan(thumb, android.text.style.DynamicDrawableSpan.ALIGN_BASELINE),
                            at, at + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                i += THUMB_UP.length();
                // The emoji's variation selector, if any.
                if (i < plain.length() && plain.charAt(i) == '️') {
                    i++;
                }
            } else {
                out.append(plain.charAt(i));
                i++;
            }
        }
        return out;
    }

    /**
     * Gives [view] layout params of its own when it shares one object with [other]. In the player the title and the
     * line under it came with one object: a margin set on one moved the other, the two set each other back before
     * every frame, and the player ran a full layout pass each frame for as long as it was open (40 ms on a Chromecast).
     */
    private static void ownParams(View view, @Nullable View other) {
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (other == null || lp == null || lp != other.getLayoutParams()) {
            return;
        }
        if (lp instanceof LinearLayout.LayoutParams) {
            view.setLayoutParams(new LinearLayout.LayoutParams((LinearLayout.LayoutParams) lp));
        } else if (lp instanceof FrameLayout.LayoutParams) {
            view.setLayoutParams(new FrameLayout.LayoutParams((FrameLayout.LayoutParams) lp));
        } else if (lp instanceof android.widget.RelativeLayout.LayoutParams) {
            view.setLayoutParams(new android.widget.RelativeLayout.LayoutParams((android.widget.RelativeLayout.LayoutParams) lp));
        } else if (lp instanceof ViewGroup.MarginLayoutParams) {
            view.setLayoutParams(new ViewGroup.MarginLayoutParams((ViewGroup.MarginLayoutParams) lp));
        }
    }

    private static void topMargin(View view, int margin) {
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp instanceof ViewGroup.MarginLayoutParams && ((ViewGroup.MarginLayoutParams) lp).topMargin != margin) {
            ((ViewGroup.MarginLayoutParams) lp).topMargin = margin;
            view.setLayoutParams(lp);
        }
    }

    /** A loading circle in Laterna's ring (tvhome_spinner) instead of the grey holo one, 64 across. */
    public static void spinner(@Nullable android.widget.ProgressBar bar) {
        if (bar == null || !isOn(bar.getContext())) {
            return;
        }
        bar.setIndeterminateDrawable(ContextCompat.getDrawable(bar.getContext(), R.drawable.tvhome_spinner));
        ViewGroup.LayoutParams lp = bar.getLayoutParams();
        int size = TvHomeGlass.pxi(bar.getContext(), 64);
        if (lp != null) {
            lp.width = size;
            lp.height = size;
            bar.setLayoutParams(lp);
        } else {
            bar.setLayoutParams(new ViewGroup.LayoutParams(size, size));
        }
    }

    /** The player buttons' pitch, center to center, in px: 76 of plate and 14 apart (design: Player). 0 while off. */
    /**
     * Laterna's player buttons stand side by side in their bar, as many as fit, each in its cell; SmartTube's bar keeps
     * the buttons' centres a fixed pitch apart, which left gaps or overlaps with Laterna's plates.
     */
    public static boolean flowControls(@Nullable ViewGroup bar) {
        if (bar == null || !isOn(bar.getContext())) {
            return false;
        }
        for (int i = 0; i < bar.getChildCount(); i++) {
            ViewGroup.LayoutParams p = bar.getChildAt(i).getLayoutParams();
            if (p instanceof ViewGroup.MarginLayoutParams) {
                ((ViewGroup.MarginLayoutParams) p).setMarginStart(0);
                ((ViewGroup.MarginLayoutParams) p).leftMargin = 0;
                ((ViewGroup.MarginLayoutParams) p).rightMargin = 0;
            }
        }
        return true;
    }

    public static int controlPitch(Context context) {
        return isOn(context) ? TvHomeGlass.pxi(context, 90) : 0;
    }

    /**
     * A player button as in the design (Player): a plate of 76 with a radius of 24 in faint white; focused, the
     * plate in the accent and a light ring of 3 around it, 4 apart. The cell is 90, so the ring has room.
     */
    public static void controlButton(@Nullable View root) {
        if (root == null || !isOn(root.getContext())) {
            return;
        }
        Context c = root.getContext();
        View button = root.findViewById(R.id.button);
        if (button == null) {
            return;
        }
        int cell = TvHomeGlass.pxi(c, 90);
        ViewGroup.LayoutParams lp = button.getLayoutParams();
        lp.width = cell;
        lp.height = cell;
        button.setLayoutParams(lp);
        plates(button, 0x00FFFFFF);
    }

    /**
     * A player button's plates: [rest] at rest (none but for play and pause), with the focus the plate of light with
     * its edge, as everywhere in Laterna; the accent stays for what is on (repeat on), so an active button keeps its
     * color under the focus.
     */
    private static void plates(View button, int rest) {
        Context c = button.getContext();
        int inset = TvHomeGlass.pxi(c, 7);
        float plateRadius = TvHomeGlass.px(c, 24);
        GradientDrawable calm = new GradientDrawable();
        calm.setCornerRadius(plateRadius);
        calm.setColor(rest);
        android.graphics.drawable.StateListDrawable states = new android.graphics.drawable.StateListDrawable();
        states.addState(new int[] {android.R.attr.state_focused}, new android.graphics.drawable.InsetDrawable(
                new TvHomeGlass.FocusPlate(c, plateRadius).strong(), inset));
        states.addState(new int[] {}, new android.graphics.drawable.InsetDrawable(calm, inset));
        button.setBackground(states);
    }

    /**
     * Up with the controls hidden opens them, as Down, Left and Right do (SmartTube before 32.87). The key itself found
     * no view to go to while the controls were hidden, so nothing showed. Left alone while Up skips to the next chapter
     * (player settings, key mapping), which then takes the key.
     */
    public static void upOpens(androidx.leanback.app.PlaybackSupportFragment player, android.view.KeyEvent event) {
        if (event == null || event.getKeyCode() != android.view.KeyEvent.KEYCODE_DPAD_UP || event.getRepeatCount() != 0) {
            return;
        }
        Context context = player.getContext();
        if (context == null || !isOn(context)
                || com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData.instance(context).isQuickSkipChaptersEnabled()) {
            return;
        }
        boolean shown = player.isControlsOverlayVisible();
        if (event.getAction() == android.view.KeyEvent.ACTION_DOWN) {
            sUpWhileHidden = !shown;
            if (!shown) {
                player.tickle();
            }
        } else if (event.getAction() == android.view.KeyEvent.ACTION_UP && sUpWhileHidden) {
            sUpWhileHidden = false;
            // Something on the way of the key hides them again at once (seen on the Chromecast, 06.12.2026): once the
            // key is through, they show.
            View view = player.getView();
            if (view != null) {
                view.post(() -> {
                    if (!player.isControlsOverlayVisible() && player.isResumed()) {
                        player.tickle();
                    }
                });
            }
        }
    }

    private static boolean sUpWhileHidden;

    /** How small the groups get while the focus is away from them: cells of 56 instead of 90 (design T5). */
    private static final float COMPACT = 56f / 90f;

    /**
     * Where the focus is, at a glance (design Round 3, T5): while the bar has the focus, for seeking, the two groups of
     * buttons step back, smaller and a little fainter, each from its outer edge; when the focus goes down into them they
     * grow back in 200 ms. A rule of the family: the group without the focus may show itself compact.
     */
    private static void compactWhileAway(ViewGroup buttons, View primary, View secondary) {
        Context c = buttons.getContext();
        ViewTreeObserver.OnGlobalFocusChangeListener focus = (oldFocus, newFocus) -> {
            if (newFocus == null) {
                return;
            }
            boolean inside = false;
            for (View v = newFocus; v != null; v = v.getParent() instanceof View ? (View) v.getParent() : null) {
                if (v == buttons) {
                    inside = true;
                    break;
                }
            }
            // Only the bar sends them back: a dialog or the suggestions leave them as they are.
            boolean bar = !inside && newFocus.getId() == androidx.leanback.R.id.playback_progress;
            if (!inside && !bar && !isSeekBar(newFocus)) {
                return;
            }
            float scale = inside ? 1f : COMPACT;
            float alpha = inside ? 1f : 0.72f;
            for (View dock : new View[] {primary, secondary}) {
                dock.setPivotX(dock == primary ^ dock.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? 0f : dock.getWidth());
                dock.setPivotY(0f);
                dock.animate().cancel();
                boolean move = TvHomeGlass.motion(c) && dock.isLaidOut();
                if (move) {
                    dock.animate().scaleX(scale).scaleY(scale).setDuration(TvHomeGlass.ms(c, 200))
                            .setInterpolator(TvHomeGlass.EASE_OUT).start();
                } else {
                    dock.setScaleX(scale);
                    dock.setScaleY(scale);
                }
                // Fainter are the buttons, not the glass: glass made see-through showed the video clear through it,
                // not frosted (Leon 07.12.2026).
                if (dock instanceof ViewGroup) {
                    for (int i = 0; i < ((ViewGroup) dock).getChildCount(); i++) {
                        View child = ((ViewGroup) dock).getChildAt(i);
                        child.animate().cancel();
                        if (move) {
                            child.animate().alpha(alpha).setDuration(TvHomeGlass.ms(c, 200))
                                    .setInterpolator(TvHomeGlass.EASE_OUT).start();
                        } else {
                            child.setAlpha(alpha);
                        }
                    }
                }
            }
        };
        for (View dock : new View[] {primary, secondary}) {
            // A group that changes its buttons while it is compact (a change of the bar from More) keeps its outer edge.
            dock.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                if (r - l != or - ol) {
                    v.setPivotX(v == primary ^ v.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? 0f : r - l);
                }
            });
        }
        buttons.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                v.getViewTreeObserver().addOnGlobalFocusChangeListener(focus);
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                v.getViewTreeObserver().removeOnGlobalFocusChangeListener(focus);
            }
        });
    }

    /** The player's bar: SmartTube's seek bar takes the focus for seeking. */
    private static boolean isSeekBar(View view) {
        return view instanceof android.widget.SeekBar || view.getClass().getSimpleName().contains("SeekBar");
    }

    /** The first player button in a dock, depth first, or null before the buttons are there. */
    @Nullable
    private static View firstButton(View dock) {
        if (dock.getId() == R.id.button) {
            return dock;
        }
        if (dock instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) dock;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = firstButton(group.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * A button's tooltip in the player: a label above the glass its button sits in, 16 from its edge, over the picture,
     * its pointer down at the button; never under the buttons, where it read as one more row of the menu. [y] is where
     * Leanback would put it, [appTop] the window's top on the screen, [height] the tooltip's own with its pointer.
     */
    public static int tooltipY(@Nullable View anchor, int y, int appTop, int height) {
        if (anchor == null || !isOn(anchor.getContext())) {
            return y;
        }
        View glass = anchor;
        while (glass != null && glass.getTag(R.id.tvhome_player_dock) == null) {
            glass = glass.getParent() instanceof View ? (View) glass.getParent() : null;
        }
        int[] at = new int[2];
        (glass != null ? glass : anchor).getLocationOnScreen(at);
        return at[1] - appTop - TvHomeGlass.pxi(anchor.getContext(), 16) - height;
    }

    /**
     * The player's row of buttons: the main ones in their pill at the start, the others in theirs at the end. Should
     * they not fit (many buttons chosen in SmartTube), the others go under the main ones, as before.
     */
    static final class ButtonRow extends LinearLayout {
        private final int mLine;
        private final android.graphics.Paint mPaint = new android.graphics.Paint();

        ButtonRow(Context context) {
            super(context);
            setOrientation(HORIZONTAL);
            setWillNotDraw(false);
            mLine = TvHomeGlass.pxi(context, 22);
            mPaint.setColor(0x2EFFFFFF);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int need = mLine;
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                if (child.getVisibility() != GONE) {
                    child.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), heightMeasureSpec);
                    need += child.getMeasuredWidth();
                }
            }
            boolean fits = MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED
                    || need <= MeasureSpec.getSize(widthMeasureSpec) - getPaddingLeft() - getPaddingRight();
            int orientation = fits ? HORIZONTAL : VERTICAL;
            if (getOrientation() != orientation) {
                setOrientation(orientation);
            }
            if (getChildCount() > 1) {
                LayoutParams lp = (LayoutParams) getChildAt(1).getLayoutParams();
                int room = MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED ? need
                        : MeasureSpec.getSize(widthMeasureSpec) - getPaddingLeft() - getPaddingRight();
                // Left, not start: a start margin set after the first measure is not resolved again.
                lp.leftMargin = fits ? Math.max(mLine, room - need + mLine) : 0;
                lp.topMargin = fits ? 0 : TvHomeGlass.pxi(getContext(), 16);
            }
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        }
    }

    /**
     * The search field as the bars: glass 100 high with the corner of 32, the search symbol at its start, white bold
     * text, the microphone (red) and the filter as tiles of the bar inside it at its end. SearchBar keeps its text
     * colors in final fields and sets them again on every focus change, so they are replaced.
     */
    public static void styleSearchBar(SearchBar bar) {
        if (bar == null || !isOn(bar.getContext())) {
            return;
        }
        Context context = bar.getContext();
        int text = ContextCompat.getColor(context, R.color.tvhome_text);
        int soft = ContextCompat.getColor(context, R.color.tvhome_text_soft);
        View field = bar.findViewById(R.id.lb_search_bar_items);
        TvHomeGlass.FocusPlate plate = new TvHomeGlass.FocusPlate(context, TvHomeGlass.px(context, TvHomeSearch.FIELD_CORNER)).calm();
        plate.setAlpha(0);
        if (field != null) {
            float radius = TvHomeGlass.px(context, TvHomeSearch.FIELD_CORNER);
            field.setBackground(new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[] {
                    TvHomeGlass.glass(field, radius, TvHomeGlass.GLASS_TINT, true, TvHomeGlass.SoftShadow.panel(context, TvHomeGlass.px(context, 56)), 0, 0, 0, 0),
                    plate}));
            if (field.getParent() instanceof ViewGroup) {
                ((ViewGroup) field.getParent()).setClipChildren(false);
                ((ViewGroup) field.getParent()).setClipToPadding(false);
            }
        }
        Helpers.setField(bar, "mTextColor", text);
        Helpers.setField(bar, "mTextColorSpeechMode", text);
        Helpers.setField(bar, "mTextHintColor", soft);
        Helpers.setField(bar, "mTextHintColorSpeechMode", soft);
        TextView editor = bar.findViewById(R.id.lb_search_text_editor);
        if (editor != null) {
            editor.setTextColor(text);
            editor.setHintTextColor(soft);
            editor.setTypeface(TvHomeGlass.text(context, 700, 32));
            editor.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(context, 32));
            editor.setLetterSpacing(-0.02f);
            if (field != null) {
                View.OnFocusChangeListener before = editor.getOnFocusChangeListener();
                editor.setOnFocusChangeListener((v, has) -> {
                    if (before != null) {
                        before.onFocusChange(v, has);
                    }
                    fade(field, plate, has);
                });
            }
        }
        // The filter a tile as in the bar at the top right, the microphone a grey disc as the account's picture in the
        // rail (red is for where one is, not for a button). Searching is the keyboard's own key: no button of its own.
        View mic = bar.findViewById(R.id.lb_search_bar_speech_orb);
        if (mic instanceof SearchOrbView) {
            glassOrb((SearchOrbView) mic, TvHomeGlass.of(context).light ? 0x99FFFFFF : 0x2EFFFFFF, FIELD_MIC, 10, TILE_CORNER); // a rounded square, not a disc
        }
        View filter = bar.findViewById(R.id.search_settings_orb);
        if (filter instanceof SearchOrbView) {
            glassOrb((SearchOrbView) filter, 0x00000000, FIELD_TILE, 14, TILE_CORNER);
            ((SearchOrbView) filter).setOrbIcon(ContextCompat.getDrawable(context, R.drawable.tvhome_ic_tune));
            SearchOrbView.Colors colors = ((SearchOrbView) filter).getOrbColors();
            ((SearchOrbView) filter).setOrbColors(new SearchOrbView.Colors(colors.color, colors.brightColor,
                    ContextCompat.getColor(context, R.color.tvhome_icon)));
        }
        View go = bar.findViewById(R.id.lb_search_bar_search_orb);
        if (go != null) {
            go.setVisibility(View.GONE);
        }
        searchBarLayout(bar, field);
        // On the search screen of its own the field lies over the scene above the glass, from the glass's edge to the
        // right edge's margin, 40 from the top.
        if (bar.getLayoutParams() instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) bar.getLayoutParams();
            params.width = ViewGroup.LayoutParams.MATCH_PARENT;
            params.leftMargin = dp(context, 20);
            params.rightMargin = context.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_end);
            params.topMargin = TvHomeGlass.pxi(context, 40);
            bar.setLayoutParams(params);
        }
        bar.setPadding(0, 0, 0, 0);
    }

    /**
     * The search as a page of the main screen (TvHomeSearch): the field in the page's glass, 56 in from its sides and
     * 36 below its top; the suggestions and results below it on the same glass, cut below the field when they scroll.
     */
    public static void searchInPage(View root) {
        Context c = root.getContext();
        View bar = root.findViewById(R.id.lb_search_bar);
        if (bar != null && bar.getLayoutParams() instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) bar.getLayoutParams();
            params.width = ViewGroup.LayoutParams.MATCH_PARENT;
            params.leftMargin = c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_start) + TvHomeGlass.pxi(c, TvHomeSearch.FIELD_IN);
            params.rightMargin = c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_end) + TvHomeGlass.pxi(c, TvHomeSearch.FIELD_IN);
            params.topMargin = c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_top) + TvHomeGlass.pxi(c, TvHomeSearch.FIELD_TOP);
            bar.setLayoutParams(params);
        }
        View results = root.findViewById(R.id.lb_results_frame);
        if (results != null) {
            // The page's glass lies under the whole search (TvHomeSearch): none of its own.
            results.setBackground(null);
            if (VERSION.SDK_INT >= 23) {
                results.setForeground(null);
            }
            results.setTag(R.id.tvhome_shelf_veil, null);
            results.setTag(R.id.tvhome_search_host, Boolean.TRUE);
            results.setTag(R.id.tvhome_glass_top, TvHomeSearch.cutBelowField(c));
        }
    }

    /**
     * The bar as in the design (Search): the field spans the bar, 100 high; the search symbol 36 in at its start, the
     * text after it; the filter 14 in from its end and the red microphone 16 before it, both inside it.
     */
    private static void searchBarLayout(SearchBar bar, @Nullable View field) {
        Context c = bar.getContext();
        View mic = bar.findViewById(R.id.lb_search_bar_speech_orb);
        View filter = bar.findViewById(R.id.search_settings_orb);
        if (field == null || mic == null || filter == null
                || !(field.getLayoutParams() instanceof android.widget.RelativeLayout.LayoutParams)
                || !(mic.getLayoutParams() instanceof android.widget.RelativeLayout.LayoutParams)
                || !(filter.getLayoutParams() instanceof android.widget.RelativeLayout.LayoutParams)) {
            return;
        }
        android.widget.RelativeLayout.LayoutParams fp = (android.widget.RelativeLayout.LayoutParams) field.getLayoutParams();
        fp.removeRule(android.widget.RelativeLayout.END_OF);
        fp.removeRule(android.widget.RelativeLayout.START_OF);
        fp.addRule(android.widget.RelativeLayout.ALIGN_PARENT_START);
        fp.addRule(android.widget.RelativeLayout.ALIGN_PARENT_END);
        fp.width = ViewGroup.LayoutParams.MATCH_PARENT;
        fp.height = TvHomeGlass.pxi(c, TvHomeSearch.FIELD_HEIGHT);
        fp.setMargins(0, 0, 0, 0);
        fp.setMarginStart(0);
        fp.setMarginEnd(0);
        field.setLayoutParams(fp);

        int tile = TvHomeGlass.pxi(c, FIELD_TILE);
        int pad = TvHomeGlass.pxi(c, FIELD_PAD);
        int gap = TvHomeGlass.pxi(c, FIELD_GAP);
        android.widget.RelativeLayout.LayoutParams lp = (android.widget.RelativeLayout.LayoutParams) filter.getLayoutParams();
        lp.removeRule(android.widget.RelativeLayout.START_OF);
        lp.removeRule(android.widget.RelativeLayout.ALIGN_PARENT_END);
        lp.addRule(android.widget.RelativeLayout.ALIGN_END, R.id.lb_search_bar_items);
        lp.setMarginStart(0);
        lp.setMarginEnd(pad);
        filter.setLayoutParams(lp);
        android.widget.RelativeLayout.LayoutParams mp = (android.widget.RelativeLayout.LayoutParams) mic.getLayoutParams();
        mp.addRule(android.widget.RelativeLayout.ALIGN_END, R.id.lb_search_bar_items);
        mp.setMarginStart(0);
        mp.setMarginEnd(pad + tile + gap + (tile - TvHomeGlass.pxi(c, FIELD_MIC)) / 2); // centred in a tile's place
        mic.setLayoutParams(mp);
        mic.bringToFront(); // over the field's glass
        filter.bringToFront();

        // The symbol at the field's start, 36 in; the text 23 after it; clear of the two tiles at the end.
        ImageView badge = bar.findViewById(R.id.lb_search_bar_badge);
        if (badge != null && badge.getLayoutParams() instanceof android.widget.RelativeLayout.LayoutParams) {
            android.widget.RelativeLayout.LayoutParams bp = (android.widget.RelativeLayout.LayoutParams) badge.getLayoutParams();
            bp.width = TvHomeGlass.pxi(c, 32);
            bp.height = TvHomeGlass.pxi(c, 32);
            bp.setMarginStart(TvHomeGlass.pxi(c, 24));
            badge.setLayoutParams(bp);
            badge.setImageDrawable(ContextCompat.getDrawable(c, R.drawable.tvhome_ic_search));
            badge.setVisibility(View.VISIBLE);
        }
        View editor = bar.findViewById(R.id.lb_search_text_editor);
        if (editor != null && editor.getLayoutParams() instanceof android.widget.RelativeLayout.LayoutParams) {
            android.widget.RelativeLayout.LayoutParams ep = (android.widget.RelativeLayout.LayoutParams) editor.getLayoutParams();
            ep.setMarginStart(TvHomeGlass.pxi(c, 16));
            editor.setLayoutParams(ep);
        }
        field.setPaddingRelative(0, 0, pad + 2 * tile + gap + TvHomeGlass.pxi(c, 24), 0);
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
        shelfGlass(results, dp(results.getContext(), 20));
        results.setPaddingRelative(start, top, end, bottom);
        // A row without a name (the suggestions) keeps no empty heading above it: the chips stand close under the
        // glass's top edge. Leanback shows the heading again on every bind, so this runs after every layout.
        globalLayout(results, () -> hideEmptyHeaders(results));
        preDraw(results, () -> clipSearch(results));
    }

    /**
     * Results stay inside the glass, as on every shelf: what scrolls past its top or its sides is cut at its edge.
     * Only the suggestions may stand above it, as in the design, while they are the one row up there. Cards and
     * headings start 28dp in from the glass's edge.
     */
    private static void clipSearch(View results) {
        if (!(results instanceof ViewGroup) || results.getWidth() == 0) {
            return;
        }
        Context c = results.getContext();
        View list = results.findViewById(R.id.container_list);
        if (!(list instanceof ViewGroup)) {
            return;
        }
        boolean inPage = results.getTag(R.id.tvhome_search_host) != null;
        int start = inPage ? c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_start) : dp(c, 20);
        float lead = start + dp(c, GRID_MARGIN_DP) - c.getResources().getDimensionPixelSize(R.dimen.lb_browse_padding_start);
        if (list.getTranslationX() != lead) {
            list.setTranslationX(lead);
        }
        int alignTop = TvHomeGlass.pxi(c, SEARCH_ROW_TOP);
        if (inPage && list instanceof VerticalGridView && ((VerticalGridView) list).getWindowAlignmentOffset() != alignTop) {
            // The focused row's top stands a step below the field, as the rows on Home stand below the glass's edge:
            // the suggestions first, then each row of results in their place, what is above rolls away under the field.
            ((VerticalGridView) list).setWindowAlignmentOffset(alignTop);
        }
        if (inPage && list instanceof VerticalGridView && ((VerticalGridView) list).getItemAlignmentViewId() != View.NO_ID) {
            // A row aligns by its own top, not its cards': the focused row keeps its heading in sight.
            ((VerticalGridView) list).setItemAlignmentViewId(View.NO_ID);
        }
        ViewGroup rows = (ViewGroup) list;
        // On the search screen the suggestions keep a gap above the glass's edge; in the page they stand 24 below the
        // field, the results' heading 62 below them, as in the design.
        float lift = inPage ? 0 : -dp(c, 18);
        float drop = inPage ? TvHomeGlass.px(c, SEARCH_RESULTS_DOWN) : TvHomeGlass.px(c, 22);
        for (int i = 0; i < rows.getChildCount(); i++) {
            View row = rows.getChildAt(i);
            if (row.findViewById(R.id.text_tag_name) != null) {
                if (row.getTranslationY() != lift) {
                    row.setTranslationY(lift);
                }
            } else if (row.getTranslationY() != drop) {
                row.setTranslationY(drop); // results: the heading as far from the glass's edge as on Home
            }
        }
        fitToGlass(rows, results, start, !inPage);
    }

    /** How far the suggestions and the results move down in the page's search (TvHomeSearch), in design px. */
    private static final int SEARCH_ROW_TOP = 414;
    private static final int SEARCH_RESULTS_DOWN = 0;

    private static void hideEmptyHeaders(View view) {
        if (view.getVisibility() == View.GONE) {
            return;
        }
        int id = view.getId();
        if ((id == R.id.row_header || id == R.id.row_header_description) && view instanceof TextView) {
            CharSequence text = ((TextView) view).getText();
            if (text == null || text.toString().trim().isEmpty()) {
                view.setVisibility(View.GONE);
            }
            return;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                hideEmptyHeaders(group.getChildAt(i));
            }
        }
    }

    /** A search suggestion as a tile of glass, focused on a light plate with a ring. False while the look is off. */
    public static boolean chip(TagCardView chip, boolean selected) {
        if (!isOn(chip.getContext())) {
            return false;
        }
        Context c = chip.getContext();
        // Not a selector: BaseCardView filters focused and selected out of its drawable state, so a selector never
        // showed which suggestion had the focus (07.12.2026). The plate follows the selected state Leanback sets.
        GradientDrawable plate = new GradientDrawable();
        plate.setCornerRadius(TvHomeGlass.px(c, 16));
        boolean light = TvHomeGlass.of(c).light;
        plate.setColor(selected ? (light ? 0xF2FFFFFF : 0x40FFFFFF) : (light ? 0x8FFFFFFF : 0x8F1A1A1E));
        plate.setStroke(TvHomeGlass.pxi(c, selected ? 3 : 2), selected ? (light ? 0xEB1E1E1E : 0xEBFFFFFF) : (light ? 0xCCFFFFFF : 0x24FFFFFF));
        chip.setBackground(plate);
        // Leanback's card ripple has no edge: it grew past the chip and the next chip cut it off.
        chip.setForeground(TvHomeGlass.pressLight(c, TvHomeGlass.px(c, 16)));
        // A tile 64 high with the rail's corner of 16, the words 30 bold, 26 in from its sides.
        chip.setPadding(TvHomeGlass.pxi(c, 16), 0, TvHomeGlass.pxi(c, 16), 0);
        chip.setMinimumHeight(TvHomeGlass.pxi(c, 64));
        chip.setTextColor(ContextCompat.getColor(c, R.color.tvhome_text));
        TextView words = chip.findViewById(R.id.text_tag_name);
        if (words != null && words.getTag(R.id.tvhome_search_host) == null) {
            words.setTag(R.id.tvhome_search_host, Boolean.TRUE);
            words.setTypeface(TvHomeGlass.text(c, 700, 30));
            words.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 30));
            words.setLetterSpacing(-0.01f);
            words.setPadding(TvHomeGlass.pxi(c, 10), TvHomeGlass.pxi(c, 16), TvHomeGlass.pxi(c, 10), TvHomeGlass.pxi(c, 16));
            words.setIncludeFontPadding(false);
        }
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
        View sheet = frame != null ? frame : view;
        float radius = TvHomeGlass.px(context, 40);
        // A sheet over the screen: the strong glass of the launcher's settings, with the deepest shadow.
        sheet.setBackground(TvHomeGlass.glass(sheet, radius, TvHomeGlass.GLASS_STRONG, true,
                TvHomeGlass.SoftShadow.floating(context, radius), 0, dp(context, 20), dp(context, 20), dp(context, 20)));
        // The glass starts at the sheet's start, its shadow left of it: the views up to the page let it out, and the
        // container leaves room for it (preferenceContainer). Before, it ended in a straight line along the left.
        if (sheet != view) {
            unclipUpTo(sheet, view);
        }
        View titleBox = view.findViewById(R.id.decor_title_container);
        if (titleBox != null) {
            titleBox.setBackgroundColor(ContextCompat.getColor(context, R.color.tvhome_clear));
            titleBox.setElevation(0);
        }
        View title = view.findViewById(R.id.decor_title);
        if (title instanceof TextView) {
            // The heading in the launcher's big cut, as the sheet's title in the design (Settings).
            ((TextView) title).setTypeface(TvHomeGlass.display(context, 800, 100));
            ((TextView) title).setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(context, 44));
            ((TextView) title).setLetterSpacing(-0.02f);
            ((TextView) title).setTextColor(ContextCompat.getColor(context, R.color.tvhome_text));
            // The short bar in the accent under the title, as in the design (Settings).
            TextView heading = (TextView) title;
            android.graphics.Paint bar = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            bar.setColor(accent(context));
            float barWidth = TvHomeGlass.px(context, 96);
            float barHeight = TvHomeGlass.px(context, 6);
            heading.setBackground(new android.graphics.drawable.Drawable() {
                @Override
                public void draw(@androidx.annotation.NonNull android.graphics.Canvas canvas) {
                    android.graphics.Rect b = getBounds();
                    float x = b.left + heading.getPaddingStart();
                    canvas.drawRoundRect(x, b.bottom - barHeight, x + barWidth, b.bottom, barHeight / 2, barHeight / 2, bar);
                }

                @Override
                public void setAlpha(int alpha) {
                }

                @Override
                public void setColorFilter(@Nullable android.graphics.ColorFilter filter) {
                }

                @Override
                public int getOpacity() {
                    return android.graphics.PixelFormat.TRANSLUCENT;
                }
            });
            // The launcher's head: 40 into the glass, the title in a head of 72, the line 8 below it.
            heading.setPadding(0, 0, 0, TvHomeGlass.pxi(context, 8) + Math.round(barHeight));
            heading.setMaxLines(1);
            // A long title (a video's, a channel's) reads on instead of ending in dots.
            TvHomeTicker.whileShown(heading);
            if (heading.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) heading.getLayoutParams();
                // The sheet's padding already keeps it to the glass.
                lp.topMargin = TvHomeGlass.pxi(context, 40);
                lp.setMarginStart(TvHomeGlass.pxi(context, 40));
                lp.setMarginEnd(TvHomeGlass.pxi(context, 40));
                lp.height = TvHomeGlass.pxi(context, 72 + 8) + Math.round(barHeight);
                heading.setLayoutParams(lp);
            }
            if (titleBox != null) {
                // The first card 24 below the line.
                titleBox.setPadding(0, 0, 0, TvHomeGlass.pxi(context, 24));
            }
        }
        for (int id : new int[] {android.R.id.list, R.id.list}) {
            View list = view.findViewById(id);
            if (list instanceof VerticalGridView) {
                VerticalGridView grid = (VerticalGridView) list;
                grid.setOnChildLaidOutListener((parent, child, position, itemId) -> menuRow(child));
                if (grid.getTag(R.id.tvhome_sheet_rows) == null) {
                    grid.setTag(R.id.tvhome_sheet_rows, Boolean.TRUE);
                    // Rows that scroll in are styled before they are measured; styled only after their layout they kept
                    // Leanback's room and the old cut's widths (Searc, Abou).
                    grid.addOnChildAttachStateChangeListener(new androidx.recyclerview.widget.RecyclerView.OnChildAttachStateChangeListener() {
                        @Override
                        public void onChildViewAttachedToWindow(@androidx.annotation.NonNull View child) {
                            menuRow(child);
                        }

                        @Override
                        public void onChildViewDetachedFromWindow(@androidx.annotation.NonNull View child) {
                        }
                    });
                }
                // The rows sit in cards 40 from the glass's edges.
                int side = TvHomeGlass.pxi(context, 40 + Cards.OUT);
                grid.setPaddingRelative(side, 0, side, TvHomeGlass.pxi(context, 32));
                if (grid.getTag(R.id.tvhome_sheet_cards) == null) {
                    grid.setTag(R.id.tvhome_sheet_cards, Boolean.TRUE);
                    grid.addItemDecoration(new Cards(context));
                    // Rows fade into the glass at the sheet's top and bottom while more lies past them, and a track shows
                    // where one is. Android's own fading edge stayed at nothing here: Leanback's layout manager tells no
                    // scroll range, so the settings were cut hard at the bottom (Leon, 07.12.2026).
                    TvHomeTrack.attach(grid, new TvHomeTrack.Window() {
                        @Override
                        public int top(androidx.recyclerview.widget.RecyclerView view) {
                            return view.getClipToPadding() ? view.getPaddingTop() : 0;
                        }

                        @Override
                        public int bottom(androidx.recyclerview.widget.RecyclerView view) {
                            return view.getClipToPadding() ? view.getHeight() - view.getPaddingBottom() : view.getHeight();
                        }
                    // Its ends stay clear of the fades and of the glass's round corners (40): before, it ran to the very
                    // foot and stood out of the lower right corner (Leon, 10.12.2026).
                    }, TvHomeGlass.pxi(context, 16), TvHomeGlass.pxi(context, 56), true);
                }
            }
        }
    }

    /**
     * Laterna's About page: its head between the title and the list. The app's symbol, name and version, the line that
     * it is built on SmartTube and whose derivative it is, and the family it belongs to with EsteemWorks' wordmark.
     */
    public static void aboutHead(@Nullable View view) {
        View frame = view != null ? view.findViewById(R.id.main_frame) : null;
        if (!(frame instanceof LinearLayout) || frame.findViewById(R.id.tvhome_about_head) != null) {
            return;
        }
        Context c = frame.getContext();
        LinearLayout head = new LinearLayout(c);
        head.setId(R.id.tvhome_about_head);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPaddingRelative(TvHomeGlass.pxi(c, 40), 0, TvHomeGlass.pxi(c, 40), TvHomeGlass.pxi(c, 32));

        LinearLayout app = new LinearLayout(c);
        app.setOrientation(LinearLayout.HORIZONTAL);
        app.setGravity(Gravity.CENTER_VERTICAL);
        android.widget.ImageView icon = new android.widget.ImageView(c);
        String version = "";
        try {
            icon.setImageDrawable(c.getPackageManager().getApplicationIcon(c.getPackageName()));
            version = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            // Our own package: always there.
        }
        float iconRadius = TvHomeGlass.px(c, 24);
        icon.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), iconRadius);
            }
        });
        icon.setClipToOutline(true);
        icon.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        app.addView(icon, new LinearLayout.LayoutParams(TvHomeGlass.pxi(c, 96), TvHomeGlass.pxi(c, 96)));
        LinearLayout names = new LinearLayout(c);
        names.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(c);
        name.setText(c.getApplicationInfo().loadLabel(c.getPackageManager()));
        name.setTypeface(TvHomeGlass.display(c, 800, 100));
        name.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 44));
        name.setLetterSpacing(-0.02f);
        name.setIncludeFontPadding(false);
        name.setTextColor(ContextCompat.getColor(c, R.color.tvhome_text));
        names.addView(name);
        TextView number = new TextView(c);
        number.setText(c.getString(R.string.laterna_about_version, version));
        number.setTypeface(TvHomeGlass.text(c, 500, 24));
        number.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 24));
        number.setTextColor(ContextCompat.getColor(c, R.color.tvhome_text_soft));
        number.setIncludeFontPadding(false);
        LinearLayout.LayoutParams numberParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        numberParams.topMargin = TvHomeGlass.pxi(c, 10);
        names.addView(number, numberParams);
        LinearLayout.LayoutParams namesParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        namesParams.setMarginStart(TvHomeGlass.pxi(c, 24));
        app.addView(names, namesParams);
        head.addView(app);

        TextView text = new TextView(c);
        text.setText(R.string.laterna_about_text);
        text.setTypeface(TvHomeGlass.text(c, 500, 26));
        text.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 26));
        text.setTextColor(TvHomeGlass.alpha(TvHomeGlass.of(c).text, 0.9f));
        text.setLineSpacing(TvHomeGlass.px(c, 8), 1f);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        textParams.topMargin = TvHomeGlass.pxi(c, 28);
        head.addView(text, textParams);

        TextView privacy = new TextView(c);
        privacy.setText(R.string.laterna_about_privacy);
        privacy.setTypeface(TvHomeGlass.text(c, 500, 24));
        privacy.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 24));
        privacy.setTextColor(ContextCompat.getColor(c, R.color.tvhome_text_soft));
        LinearLayout.LayoutParams privacyParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        privacyParams.topMargin = TvHomeGlass.pxi(c, 16);
        head.addView(privacy, privacyParams);

        int wordmark = c.getResources().getIdentifier("esteemworks_wordmark", "drawable", c.getPackageName());
        if (wordmark != 0) {
            LinearLayout family = new LinearLayout(c);
            family.setOrientation(LinearLayout.HORIZONTAL);
            family.setGravity(Gravity.CENTER_VERTICAL);
            TextView by = new TextView(c);
            by.setText(R.string.laterna_about_project);
            by.setTypeface(TvHomeGlass.text(c, 500, 24));
            by.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 24));
            by.setTextColor(ContextCompat.getColor(c, R.color.tvhome_text_soft));
            by.setIncludeFontPadding(false);
            family.addView(by);
            android.widget.ImageView mark = new android.widget.ImageView(c);
            mark.setImageResource(wordmark);
            mark.setAdjustViewBounds(true);
            mark.setContentDescription("EsteemWorks");
            LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, TvHomeGlass.pxi(c, 40));
            markParams.setMarginStart(TvHomeGlass.pxi(c, 16));
            family.addView(mark, markParams);
            LinearLayout.LayoutParams familyParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            familyParams.topMargin = TvHomeGlass.pxi(c, 28);
            head.addView(family, familyParams);
        }
        ((LinearLayout) frame).addView(head, 1, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    /**
     * A row of a menu or settings sheet as on the launcher: the lit plate with its edge of light fades in with the
     * focus, the name in the text cut, a second line soft below it.
     */
    /**
     * A channel in the list beside its videos (Subscriptions by channel) as a row of the launcher's menus, not
     * SmartTube's grey bar: the channel's picture round 48, its name 28 beside it, the lit plate of radius 16 with the
     * focus, a soft light on a press, and a dot in the accent at the end while the channel has something new instead
     * of a red bar. False while the look is off.
     */
    public static boolean channelRow(View container) {
        Context c = container.getContext();
        if (!isOn(c)) {
            return false;
        }
        TvHomeGlass.FocusPlate plate = new TvHomeGlass.FocusPlate(c, TvHomeGlass.px(c, 16));
        plate.setAlpha(0);
        container.setTag(R.id.tvhome_menu_row, plate);
        container.setBackground(plate);
        container.setForeground(TvHomeGlass.pressLight(c, TvHomeGlass.px(c, 16)));
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            container.setDefaultFocusHighlightEnabled(false);
        }
        View wrapper = container.findViewById(R.id.channel_card_wrapper);
        if (wrapper instanceof LinearLayout) {
            ((LinearLayout) wrapper).setGravity(Gravity.CENTER_VERTICAL);
            wrapper.setMinimumHeight(TvHomeGlass.pxi(c, 72));
            wrapper.setPaddingRelative(TvHomeGlass.pxi(c, 12), 0, TvHomeGlass.pxi(c, 12), 0);
        }
        View image = container.findViewById(R.id.channel_image);
        if (image instanceof ImageView) {
            int size = TvHomeGlass.pxi(c, 48);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            params.gravity = Gravity.CENTER_VERTICAL;
            image.setLayoutParams(params);
            ((ImageView) image).setScaleType(ImageView.ScaleType.CENTER_CROP);
            ((ImageView) image).setAdjustViewBounds(false);
            image.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setOval(0, 0, view.getWidth(), view.getHeight());
                }
            });
            image.setClipToOutline(true);
        }
        View name = container.findViewById(R.id.channel_title);
        if (name instanceof TextView) {
            TextView text = (TextView) name;
            text.setTypeface(TvHomeGlass.text(c, 500, 28));
            text.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 28));
            text.setIncludeFontPadding(false);
            text.setBackground(null);
            text.setPaddingRelative(TvHomeGlass.pxi(c, 16), 0, 0, 0);
            text.setCompoundDrawablePadding(TvHomeGlass.pxi(c, 12));
        }
        return true;
    }

    /** A channel row's light: the plate with the focus, the name in full colour then, soft else, the dot while new. */
    public static void channelRowLit(View container, boolean focused, boolean fresh) {
        Object plate = container.getTag(R.id.tvhome_menu_row);
        if (!(plate instanceof TvHomeGlass.FocusPlate)) {
            return;
        }
        Context c = container.getContext();
        fade(container, (TvHomeGlass.FocusPlate) plate, focused);
        View name = container.findViewById(R.id.channel_title);
        if (name instanceof TextView) {
            TextView text = (TextView) name;
            text.setBackground(null);
            text.setTextColor(ContextCompat.getColor(c, focused ? R.color.tvhome_text : R.color.tvhome_text_soft));
            android.graphics.drawable.Drawable dot = null;
            if (fresh) {
                GradientDrawable round = new GradientDrawable();
                round.setShape(GradientDrawable.OVAL);
                round.setColor(accent(c));
                int size = TvHomeGlass.pxi(c, 12);
                round.setBounds(0, 0, size, size);
                dot = round;
            }
            text.setCompoundDrawablesRelative(null, null, dot, null);
        }
    }

    static void menuRow(View row) {
        Context context = row.getContext();
        if (row.getTag(R.id.tvhome_notice) != null) {
            return; // a notice styles itself (TvHomePreferences.Notice)
        }
        if (!row.isFocusable()) {
            // A group's heading (SmartTube, Player): soft and small over its card, never lit.
            View heading = row.findViewById(android.R.id.title);
            if (heading instanceof TextView && ((TextView) heading).getTypeface() != TvHomeGlass.text(context, 600, 24)) {
                TextView text = (TextView) heading;
                text.setTypeface(TvHomeGlass.text(context, 600, 24));
                text.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(context, 24));
                text.setTextColor(ContextCompat.getColor(context, R.color.tvhome_text_soft));
                text.setAllCaps(false);
                row.setPaddingRelative(0, TvHomeGlass.pxi(context, 12), 0, TvHomeGlass.pxi(context, 8));
            }
            return;
        }
        if (row.getTag(R.id.tvhome_menu_row) == null) {
            // The launcher's settings row: 88 high, the lit plate fills it, the symbol in a slot of 48 at 16 from its
            // start, the text from 88 on.
            TvHomeGlass.FocusPlate plate = new TvHomeGlass.FocusPlate(context, TvHomeGlass.px(context, 16));
            plate.setAlpha(row.hasFocus() ? 255 : 0);
            row.setTag(R.id.tvhome_menu_row, plate);
            row.setBackground(plate);
            row.setMinimumHeight(TvHomeGlass.pxi(context, 88));
            if (row instanceof LinearLayout) {
                ((LinearLayout) row).setGravity(Gravity.CENTER_VERTICAL);
            }
            int side = TvHomeGlass.pxi(context, 16);
            row.setPaddingRelative(side, row.getPaddingTop(), side, row.getPaddingBottom());
            // Leanback's room above and below the text would make the row higher than 88.
            noSpace(row);
            View.OnFocusChangeListener before = row.getOnFocusChangeListener();
            row.setOnFocusChangeListener((v, has) -> {
                if (before != null) {
                    before.onFocusChange(v, has);
                }
                fade(v, plate, has);
            });
        }
        View title = row.findViewById(android.R.id.title);
        if (title instanceof TextView && ((TextView) title).getTypeface() != TvHomeGlass.text(context, 500, 28)) {
            ((TextView) title).setTypeface(TvHomeGlass.text(context, 500, 28));
            ((TextView) title).setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(context, 28));
            ((TextView) title).setTextColor(ContextCompat.getColor(context, R.color.tvhome_text));
        }
        View summary = row.findViewById(android.R.id.summary);
        if (summary instanceof TextView && ((TextView) summary).getTypeface() != TvHomeGlass.text(context, 500, 24)) {
            ((TextView) summary).setTypeface(TvHomeGlass.text(context, 500, 24));
            ((TextView) summary).setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(context, 24));
            ((TextView) summary).setTextColor(ContextCompat.getColor(context, R.color.tvhome_text_soft));
        }
    }

    private static void noSpace(View view) {
        if (view instanceof android.widget.Space && view.getLayoutParams() != null) {
            view.getLayoutParams().height = 0;
            view.requestLayout();
        } else if (view instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                noSpace(((ViewGroup) view).getChildAt(i));
            }
        }
    }

    /**
     * The sheet's back button on a page below the first (kit stylesheet, Settings, Head): 72 on the calm surface,
     * radius 20, the symbol 32, 16 before the title, its middle level with the title's. OK goes back a page, as Back.
     * Until 32.87.40 a sub page showed only its title where the first page's stood (layout pass, 11.12.2026).
     */
    public static void preferenceBack(@Nullable View view, @Nullable android.app.Fragment parent) {
        if (view == null || parent == null || !isOn(view.getContext())) {
            return;
        }
        View box = view.findViewById(R.id.decor_title_container);
        View title = view.findViewById(R.id.decor_title);
        if (!(box instanceof FrameLayout) || title == null || box.findViewById(R.id.tvhome_pref_back) != null) {
            return;
        }
        // The page's transaction is on the back stack only once it runs: looked at after the view is laid out.
        box.post(() -> {
            if (!parent.isAdded() || parent.getChildFragmentManager().getBackStackEntryCount() == 0
                    || box.findViewById(R.id.tvhome_pref_back) != null) {
                return;
            }
            Context c = box.getContext();
            int size = TvHomeGlass.pxi(c, 72);
            float corner = TvHomeGlass.px(c, 20);
            FrameLayout back = new FrameLayout(c);
            back.setId(R.id.tvhome_pref_back);
            back.setFocusable(true);
            back.setClickable(true);
            if (VERSION.SDK_INT >= 26) {
                back.setDefaultFocusHighlightEnabled(false);
            }
            back.setContentDescription(c.getString(R.string.tvhome_back));
            GradientDrawable surface = new GradientDrawable();
            surface.setColor(ContextCompat.getColor(c, R.color.tvhome_calm));
            surface.setCornerRadius(corner);
            TvHomeGlass.FocusPlate plate = new TvHomeGlass.FocusPlate(c, corner);
            plate.setAlpha(0);
            back.setBackground(new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[] {surface, plate}));
            back.setOnFocusChangeListener((v, has) -> fade(v, plate, has));
            back.setOnClickListener(v -> {
                if (parent.isAdded()) {
                    parent.getChildFragmentManager().popBackStack();
                }
            });
            android.widget.ImageView symbol = new android.widget.ImageView(c);
            symbol.setImageResource(R.drawable.tvhome_ic_back);
            int symbolSize = TvHomeGlass.pxi(c, 32);
            back.addView(symbol, new FrameLayout.LayoutParams(symbolSize, symbolSize, Gravity.CENTER));
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(size, size, Gravity.TOP | Gravity.START);
            params.setMarginStart(title.getLeft());
            params.topMargin = title.getTop() + (title.getHeight() - size) / 2;
            ((FrameLayout) box).addView(back, params);
            // Up from the first row reaches it: Leanback's list keeps the focus at its front unless let out.
            View list = view.findViewById(R.id.list);
            if (list instanceof androidx.recyclerview.widget.RecyclerView
                    && ((androidx.recyclerview.widget.RecyclerView) list).getLayoutManager() != null) {
                Object manager = ((androidx.recyclerview.widget.RecyclerView) list).getLayoutManager();
                try { // GridLayoutManager is the package's own class: its public method is reached by reflection
                    java.lang.reflect.Method out = manager.getClass().getMethod("setFocusOutAllowed", boolean.class, boolean.class);
                    out.setAccessible(true);
                    out.invoke(manager, true, false);
                } catch (Exception ignored) {
                    // Up then stays in the list; Back still goes back
                }
            }
            if (title.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) title.getLayoutParams();
                lp.setMarginStart(lp.getMarginStart() + size + TvHomeGlass.pxi(c, 16));
                title.setLayoutParams(lp);
            }
        });
    }

    /** The dialog's outer container stays clear, so only the panel of glass shows, without the old slab behind it. */
    public static void preferenceContainer(@Nullable View parent) {
        View container = parent != null ? parent.findViewById(R.id.settings_preference_fragment_container) : null;
        if (container == null || !isOn(container.getContext())) {
            return;
        }
        Context c = container.getContext();
        container.setBackgroundColor(ContextCompat.getColor(c, R.color.tvhome_clear));
        container.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        container.setElevation(0);
        // The launcher's sheet: 880 of glass, which ends 20 dp before the container's end. At the right the container
        // leaves room at its start for the sheet's shadow; it still cuts what slides out of it between pages.
        ViewGroup.LayoutParams lp = container.getLayoutParams();
        boolean atEnd = !(lp instanceof FrameLayout.LayoutParams)
                || (((FrameLayout.LayoutParams) lp).gravity & Gravity.HORIZONTAL_GRAVITY_MASK) != Gravity.START;
        int room = atEnd ? TvHomeGlass.pxi(c, SHADOW_ROOM) : 0;
        container.setPaddingRelative(room, 0, 0, 0);
        if (container instanceof ViewGroup) {
            ((ViewGroup) container).setClipChildren(false);
            ((ViewGroup) container).setClipToPadding(false);
        }
        int width = TvHomeGlass.pxi(c, 880) + dp(c, 20) + room;
        if (lp != null && lp.width != width) {
            lp.width = width;
            container.setLayoutParams(lp);
        }
        // The shade over the page behind the sheet, as on the launcher.
        if (container != parent) {
            // In the light look a fifth of a warm dark: the black shade turned the light picture grey-beige.
            parent.setBackgroundColor(TvHomeGlass.of(c).light ? 0x33201820 : 0x52000000);
        }
    }

    /**
     * The launcher's cards in a sheet: the rows between two headings share a card of glass (radius 24, 8 around the
     * rows, an edge of 2), a hairline between two rows from where their text starts.
     */
    static final class Cards extends androidx.recyclerview.widget.RecyclerView.ItemDecoration {
        /** The card's room around its rows: 8 and the edge of 2, in px on the TV's 1080 lines. */
        static final int OUT = 10;
        private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mHair = new Paint();
        private final int mOut;
        private final int mLine;
        private final float mRadius;
        private final int mHairStart;
        private final int mHairEnd;

        Cards(Context c) {
            mOut = TvHomeGlass.pxi(c, OUT);
            mLine = TvHomeGlass.pxi(c, 2);
            mRadius = TvHomeGlass.px(c, 24);
            mHairStart = TvHomeGlass.pxi(c, 88);
            mHairEnd = TvHomeGlass.pxi(c, 16);
            boolean light = TvHomeGlass.of(c).light;
            mFill.setColor(light ? 0x59FFFFFF : 0x0DFFFFFF);
            mEdge.setStyle(Paint.Style.STROKE);
            mEdge.setStrokeWidth(mLine);
            mEdge.setColor(light ? 0x14000000 : 0x17FFFFFF);
            mHair.setColor(light ? 0x14000000 : 0x17FFFFFF);
        }

        private static boolean inCard(androidx.recyclerview.widget.RecyclerView parent, int position) {
            androidx.recyclerview.widget.RecyclerView.Adapter<?> adapter = parent.getAdapter();
            if (adapter == null || position < 0 || position >= adapter.getItemCount()) {
                return false;
            }
            if (adapter instanceof androidx.preference.PreferenceGroupAdapter) {
                return !(((androidx.preference.PreferenceGroupAdapter) adapter).getItem(position)
                        instanceof androidx.preference.PreferenceCategory);
            }
            return true;
        }

        @Override
        public void getItemOffsets(@androidx.annotation.NonNull android.graphics.Rect out, @androidx.annotation.NonNull View view,
                @androidx.annotation.NonNull androidx.recyclerview.widget.RecyclerView parent,
                @androidx.annotation.NonNull androidx.recyclerview.widget.RecyclerView.State state) {
            int position = parent.getChildAdapterPosition(view);
            if (!inCard(parent, position)) {
                return;
            }
            out.top = inCard(parent, position - 1) ? mLine : mOut;
            out.bottom = inCard(parent, position + 1) ? 0 : mOut;
        }

        @Override
        public void onDraw(@androidx.annotation.NonNull Canvas canvas, @androidx.annotation.NonNull androidx.recyclerview.widget.RecyclerView parent,
                @androidx.annotation.NonNull androidx.recyclerview.widget.RecyclerView.State state) {
            java.util.List<View> rows = new java.util.ArrayList<>();
            for (int i = 0; i < parent.getChildCount(); i++) {
                rows.add(parent.getChildAt(i));
            }
            java.util.Collections.sort(rows, (a, b) -> Integer.compare(parent.getChildAdapterPosition(a), parent.getChildAdapterPosition(b)));
            float top = 0;
            float bottom = 0;
            float left = 0;
            float right = 0;
            boolean open = false;
            int far = parent.getHeight();
            for (View row : rows) {
                int position = parent.getChildAdapterPosition(row);
                if (position == androidx.recyclerview.widget.RecyclerView.NO_POSITION || !inCard(parent, position)) {
                    if (open) {
                        card(canvas, left, top, right, bottom);
                        open = false;
                    }
                    continue;
                }
                float y = row.getTranslationY();
                boolean above = inCard(parent, position - 1);
                if (!open) {
                    open = true;
                    left = row.getLeft() - mOut;
                    right = row.getRight() + mOut;
                    top = above ? row.getTop() + y - far : row.getTop() + y - mOut;
                }
                if (above) {
                    // From where the text starts: after the symbol's slot, or at the row's edge without one.
                    View icon = row.findViewById(android.R.id.icon);
                    int start = icon != null && icon.isShown() ? mHairStart : mHairEnd;
                    canvas.drawRect(row.getLeft() + start, row.getTop() + y - mLine, row.getRight() - mHairEnd, row.getTop() + y, mHair);
                }
                bottom = inCard(parent, position + 1) ? row.getBottom() + y + far : row.getBottom() + y + mOut;
            }
            if (open) {
                card(canvas, left, top, right, bottom);
            }
        }

        private void card(Canvas canvas, float left, float top, float right, float bottom) {
            canvas.drawRoundRect(left, top, right, bottom, mRadius, mRadius, mFill);
            float h = mLine / 2f;
            canvas.drawRoundRect(left + h, top + h, right - h, bottom - h, mRadius - h, mRadius - h, mEdge);
        }
    }

    /** The round buttons at the top in dark glass; only the focused one lights up in the accent. */
    public static SearchOrbView.Colors orbColors(Context context, int iconColor) {
        return new SearchOrbView.Colors(ContextCompat.getColor(context, R.color.tvhome_orb),
                accent(context), iconColor);
    }

    public static void styleSearch(BrandedSupportFragment browse, Context context) {
        if (isOn(context)) {
            browse.setSearchAffordanceColors(orbColors(context, ContextCompat.getColor(context, R.color.tvhome_text)));
        }
    }

    /**
     * Top right, the family's top bar (kit stylesheet, "Top bar"): one bar of glass with search, the bell, the account
     * and the gear, measured as the launcher's (88 high, points of 72 with 4 between, 8 inside, corner 28), and right of it,
     * 16 apart, the clock in a glass of its own as the launcher's clock chip and its Now playing: the time, a fine
     * line and the date. The point with the focus says what it is as the launcher's does: its name comes out beside
     * the symbol under one plate and goes in again when the focus moves on (Leon, 10.12.2026), no tooltip.
     */
    public static void styleTitle(SearchOrbView account, TextView clock, TextView date) {
        Context context = clock.getContext();
        if (!isOn(context)) {
            return;
        }
        clock.setShadowLayer(0, 0, 0, 0);
        clock.setTextColor(ContextCompat.getColor(context, R.color.tvhome_text));
        // As the launcher's clock chip: the time 40 in 700.
        clock.setTypeface(TvHomeGlass.text(context, 700, 40));
        clock.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(context, 40));
        clock.setLetterSpacing(0f);
        clock.setFontFeatureSettings("tnum");
        clock.setIncludeFontPadding(false);
        // SmartTube's date says day and month in numbers: out of sight whatever its settings later say. The chip
        // writes the date as the launcher does.
        date.setLayoutParams(new LinearLayout.LayoutParams(0, 0));
        date.setTextSize(TypedValue.COMPLEX_UNIT_PX, 0);

        View time = (View) clock.getParent();
        if (time instanceof LinearLayout && time.getTag(R.id.tvhome_clock_chip) == null) {
            time.setTag(R.id.tvhome_clock_chip, Boolean.TRUE);
            LinearLayout line = (LinearLayout) time;
            // One line as the launcher's chip: 32 at the sides, the time, 20, a line 2 x 28, 20, the date 28 in 500.
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(TvHomeGlass.pxi(context, 32), 0, TvHomeGlass.pxi(context, 32), 0);
            View divider = new View(context);
            divider.setBackgroundColor(androidx.core.graphics.ColorUtils.setAlphaComponent(
                    ContextCompat.getColor(context, R.color.tvhome_text), 56)); // 22 percent
            LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                    TvHomeGlass.pxi(context, 2), TvHomeGlass.pxi(context, 28));
            dividerParams.setMarginStart(TvHomeGlass.pxi(context, 20));
            dividerParams.setMarginEnd(TvHomeGlass.pxi(context, 20));
            line.addView(divider, dividerParams);
            android.widget.TextClock day = new android.widget.TextClock(context);
            day.setFormat24Hour(context.getString(R.string.tvhome_date_short));
            day.setFormat12Hour(context.getString(R.string.tvhome_date_short));
            day.setTypeface(TvHomeGlass.text(context, 500, 28));
            day.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(context, 28));
            day.setTextColor(ContextCompat.getColor(context, R.color.tvhome_text_soft));
            day.setIncludeFontPadding(false);
            day.setSingleLine(true);
            line.addView(day, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            // The chip shows while SmartTube's clock does (its setting "Clock"); the line and the date follow it.
            clock.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
                int shown = clock.getVisibility() == View.VISIBLE ? View.VISIBLE : View.GONE;
                View chip = line;
                while (chip != null && chip.getId() != R.id.tvhome_clock_chip) {
                    chip = chip.getParent() instanceof View ? (View) chip.getParent() : null;
                }
                if (chip != null && chip.getVisibility() != shown) {
                    chip.setVisibility(shown);
                }
            });
        }

        ViewGroup orbs = (ViewGroup) account.getParent();
        ViewGroup logo = (ViewGroup) time.getParent();
        if (!(orbs.getParent() instanceof FrameLayout) || !(logo instanceof LinearLayout)) {
            return; // already done
        }
        FrameLayout title = (FrameLayout) orbs.getParent();
        title.removeView(orbs);
        // The account goes into the bar between the bell and the gear (Leon, 10.12.2026), the search to a disc of
        // its own.
        orbs.removeView(account);
        // The pill holds the time and the gear for the settings.
        SearchOrbView gear = new SearchOrbView(context);
        gear.setId(R.id.tvhome_settings_orb);
        gear.setOrbIcon(ContextCompat.getDrawable(context, R.drawable.icon_settings));
        gear.setNextFocusLeftId(R.id.account_orb);
        // The end of the bar: right goes nowhere, neither round to the search nor to a card behind.
        gear.setOnKeyListener((v, key, event) -> key == android.view.KeyEvent.KEYCODE_DPAD_RIGHT);
        gear.setOnOrbClickedListener(v -> com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.LaternaSettingsPresenter
                .instance(v.getContext()).showAll());
        // Leanback's title text and badge have no place here.
        for (int i = 0; i < logo.getChildCount(); i++) {
            View child = logo.getChildAt(i);
            if (child != time) {
                child.setVisibility(View.GONE);
            }
        }
        logo.setPadding(0, 0, 0, 0);
        logo.setBackground(null);
        // The pill 40 px from the top and the right edge, where the glass ends; the title starts where the glass starts.
        // Room below the pills for their shadow (40 blur, 10 drop): the title ended at the pills' foot, and its parent
        // cut the shadow flat there.
        title.setPaddingRelative(0, TvHomeGlass.pxi(context, 40), TvHomeGlass.pxi(context, 40), TvHomeGlass.pxi(context, SHADOW_ROOM));
        // Left of the pill, a disc of its own for the notifications: they are no section of the rail.
        LinearLayout topRight = new LinearLayout(context);
        topRight.setId(R.id.tvhome_top_right);
        topRight.setOrientation(LinearLayout.HORIZONTAL);
        topRight.setGravity(Gravity.CENTER_VERTICAL);
        topRight.setClipChildren(false);
        topRight.setClipToPadding(false);
        ViewGroup host = (ViewGroup) logo.getParent();
        int pillAt = host.indexOfChild(logo);
        host.removeView(logo);
        FrameLayout searchDisc = new FrameLayout(context);
        searchDisc.setId(R.id.tvhome_search_disc);
        searchDisc.setClipChildren(false);
        // The search alone in its disc, as the bell; SmartTube's rarely shown buttons (language, back to the video)
        // keep their row in front of it.
        View searchOrb = orbs.findViewById(R.id.title_orb);
        if (searchOrb != null) {
            orbs.removeView(searchOrb);
            searchDisc.addView(searchOrb, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        }
        LinearLayout.LayoutParams orbsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        orbsParams.setMarginEnd(TvHomeGlass.pxi(context, 16));
        topRight.addView(orbs, orbsParams);
        // One bar of glass for search, bell, account and gear, as the launcher's.
        LinearLayout bar = new LinearLayout(context);
        bar.setId(R.id.tvhome_title_bar);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setClipChildren(false);
        bar.setClipToPadding(false);
        // As the launcher's bar: 88 high, the points of 72 with 8 around them and 4 between them, corner 28.
        int around = TvHomeGlass.pxi(context, TOP_PAD);
        bar.setPadding(around, around, around, around);
        // A fixed place for the search: SmartTube hides and shows it now and then, and a place that wrapped it kept
        // the size of the hidden one.
        barPoint(bar, searchDisc, () -> context.getString(R.string.title_search));
        barPoint(bar, notificationsOrb(context), () -> context.getString(R.string.header_notifications));
        // The account as a point of the bar: its picture as big as the symbols (34 in the tile of 72); OK opens the
        // account's settings, where the account is changed, added or signed out. Its name is the account's.
        barPoint(bar, account, () -> TvHomeMenu.accountName(context));
        account.setNextFocusLeftId(R.id.tvhome_notifications_orb);
        account.setNextFocusRightId(R.id.tvhome_settings_orb);
        barPoint(bar, gear, () -> context.getString(R.string.header_settings));
        // The points' names come and go with the focus, as the launcher's syncBar.
        bar.getViewTreeObserver().addOnGlobalFocusChangeListener((was, now) -> barWords(bar));
        topRight.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        floatingGlass(bar, TOP_RADIUS);
        // Moved along when a name comes out, the glass shows what lies behind its new place.
        bar.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            if (l != oldL || r != oldR) {
                v.invalidate();
            }
        });
        // Small while a page scrolls (TvHomeHeader), the row keeps its upper right corner when a name widens it.
        topRight.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            if (v.getScaleX() != 1f) {
                v.setPivotX(v.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? 0f : v.getWidth());
            }
        });
        // The clock in a glass of its own, right of the bar as the launcher's Now playing: as high, 16 apart.
        FrameLayout chip = new FrameLayout(context);
        chip.setId(R.id.tvhome_clock_chip);
        logo.setPadding(0, 0, 0, 0);
        chip.addView(logo, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, TvHomeGlass.pxi(context, TOP_HEIGHT));
        chipParams.setMarginStart(TvHomeGlass.pxi(context, TOP_APART));
        topRight.addView(chip, chipParams);
        floatingGlass(chip, TOP_RADIUS);
        chip.setVisibility(clock.getVisibility() == View.VISIBLE ? View.VISIBLE : View.GONE);
        host.addView(topRight, Math.max(0, pillAt), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END));
        if (searchOrb instanceof SearchOrbView) {
            searchOrb.setNextFocusRightId(R.id.tvhome_notifications_orb);
            barOrb((SearchOrbView) searchOrb);
        }
        for (int i = 0; i < orbs.getChildCount(); i++) {
            if (orbs.getChildAt(i) instanceof SearchOrbView) {
                barOrb((SearchOrbView) orbs.getChildAt(i));
            }
        }
        barOrb(gear);
        // The account a clear tile as the other points; its picture 34 across, as big as their symbols.
        glassOrb(account, 0x00000000, BAR_TILE, 20, TOP_PLATE);
        account.setTag(R.id.tvhome_orb_picture_pad, (BAR_TILE - ACCOUNT_PICTURE) / 2);
        SearchOrbView.Colors accountColors = account.getOrbColors();
        if (accountColors.iconColor != android.graphics.Color.TRANSPARENT) {
            // The symbol without a picture in the look's colour (a picture keeps no tint: TRANSPARENT).
            account.setOrbColors(new SearchOrbView.Colors(accountColors.color, accountColors.brightColor,
                    ContextCompat.getColor(account.getContext(), R.color.tvhome_icon)));
        }

        TextView section = new TextView(context);
        section.setId(R.id.tvhome_section_title);
        section.setTypeface(TvHomeGlass.display(context, 800, 100));
        section.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(context, 120));
        section.setLetterSpacing(-0.03f);
        section.setTextColor(ContextCompat.getColor(context, R.color.tvhome_text));
        section.setIncludeFontPadding(false);
        section.setSingleLine(true);
        if (VERSION.SDK_INT >= 28) {
            section.setFirstBaselineToTopHeight(TvHomeGlass.pxi(context, 146 - 40));
        }
        FrameLayout.LayoutParams sectionParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.START | Gravity.TOP);
        sectionParams.setMarginStart(context.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_start));
        title.addView(section, sectionParams);
    }

    /** The bell in the bar: the symbol on a clear tile that takes the rail's focus. */
    private static View notificationsOrb(Context context) {
        FrameLayout disc = new FrameLayout(context);
        disc.setClipChildren(false);
        SearchOrbView bell = new SearchOrbView(context);
        bell.setId(R.id.tvhome_notifications_orb);
        bell.setNextFocusRightId(R.id.account_orb);
        bell.setNextFocusLeftId(R.id.title_orb);
        bell.setOrbIcon(ContextCompat.getDrawable(context, R.drawable.icon_notification));
        bell.setOnOrbClickedListener(TvHomeNotifications::open);
        disc.addView(bell, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        barOrb(bell);
        // A found update or new notifications wait here: a point in the accent at the bell's upper right, not a
        // section in the rail.
        View point = new View(context);
        android.graphics.drawable.GradientDrawable dot = new android.graphics.drawable.GradientDrawable();
        dot.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        dot.setColor(accentLight(context));
        point.setBackground(dot);
        int size = TvHomeGlass.pxi(context, 14);
        FrameLayout.LayoutParams pointParams = new FrameLayout.LayoutParams(size, size, Gravity.TOP | Gravity.END);
        pointParams.topMargin = TvHomeGlass.pxi(context, 12);
        pointParams.setMarginEnd(TvHomeGlass.pxi(context, 12));
        disc.addView(point, pointParams);
        TvHomeNotifications.watch(context, () -> point.setVisibility(TvHomeNotifications.pointed(context) ? View.VISIBLE : View.GONE));
        return disc;
    }

    /** The name of a point of the bar: 26 in 450, as the launcher's bar words. */
    private static final int BAR_WORDS = 26;
    /** The curve of a name's room, the launcher's bar curve. */
    private static final android.view.animation.PathInterpolator BAR_CURVE =
            new android.view.animation.PathInterpolator(0.4f, 0f, 0.2f, 1f);

    /**
     * A point of the bar as the launcher's: the symbol in its tile of 72, its name beside it, closed at rest, and one
     * plate under both. The symbol's own round plate stays off (glassOrb), so there is one frame, not two.
     */
    private static void barPoint(LinearLayout bar, View symbol, java.util.function.Supplier<CharSequence> name) {
        Context context = bar.getContext();
        LinearLayout point = new LinearLayout(context);
        point.setOrientation(LinearLayout.HORIZONTAL);
        point.setGravity(Gravity.CENTER_VERTICAL);
        point.setClipChildren(false);
        TvHomeGlass.FocusPlate plate = new TvHomeGlass.FocusPlate(context, TvHomeGlass.px(context, TOP_PLATE));
        plate.setAlpha(0);
        point.setBackground(plate);
        point.setTag(R.id.tvhome_bar_point, plate);
        markBarSymbol(symbol);
        int tile = TvHomeGlass.pxi(context, BAR_TILE);
        if (symbol.getParent() instanceof ViewGroup) {
            ((ViewGroup) symbol.getParent()).removeView(symbol);
        }
        FrameLayout slot = new FrameLayout(context);
        slot.setClipChildren(false);
        slot.addView(symbol, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        point.addView(slot, new LinearLayout.LayoutParams(tile, tile));
        TextView words = new TextView(context);
        words.setTypeface(TvHomeGlass.text(context, 450, BAR_WORDS));
        words.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(context, BAR_WORDS));
        words.setTextColor(ContextCompat.getColor(context, R.color.tvhome_text));
        words.setIncludeFontPadding(false);
        // One line whatever room there is: while the room opens, the words must not break.
        words.setSingleLine(true);
        words.setGravity(Gravity.CENTER_VERTICAL);
        words.setPaddingRelative(0, 0, TvHomeGlass.pxi(context, 26), 0);
        words.setAlpha(0f);
        words.setTag(name);
        point.addView(words, new LinearLayout.LayoutParams(0, tile));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, tile);
        if (bar.getChildCount() > 0) {
            params.setMarginStart(TvHomeGlass.pxi(context, TOP_GAP));
        }
        bar.addView(point, params);
    }

    /** The orbs of a point keep their own round plate off: the point's plate is the focus. */
    private static void markBarSymbol(View symbol) {
        if (symbol instanceof SearchOrbView) {
            symbol.setTag(R.id.tvhome_bar_symbol, Boolean.TRUE);
            View disc = symbol.findViewById(R.id.search_orb);
            if (disc != null && disc.getBackground() instanceof android.graphics.drawable.LayerDrawable
                    && ((android.graphics.drawable.LayerDrawable) disc.getBackground()).getNumberOfLayers() > 1) {
                ((android.graphics.drawable.LayerDrawable) disc.getBackground()).getDrawable(1).setAlpha(0);
            }
        } else if (symbol instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) symbol).getChildCount(); i++) {
                markBarSymbol(((ViewGroup) symbol).getChildAt(i));
            }
        }
    }

    /**
     * Every point shows its name while it holds the focus. The point that closes and the one that opens move as one,
     * 280 ms on the bar's curve, so the bar goes from one width to the other in one movement; the words leave before
     * the room closes and come once it is nearly open (launcher, syncBar).
     */
    private static void barWords(LinearLayout bar) {
        for (int i = 0; i < bar.getChildCount(); i++) {
            View child = bar.getChildAt(i);
            if (!(child instanceof LinearLayout) || !(child.getTag(R.id.tvhome_bar_point) instanceof TvHomeGlass.FocusPlate)
                    || ((LinearLayout) child).getChildCount() < 2 || !(((LinearLayout) child).getChildAt(1) instanceof TextView)) {
                continue;
            }
            LinearLayout point = (LinearLayout) child;
            TvHomeGlass.FocusPlate plate = (TvHomeGlass.FocusPlate) point.getTag(R.id.tvhome_bar_point);
            TextView words = (TextView) point.getChildAt(1);
            boolean out = point.hasFocus();
            if (Boolean.valueOf(out).equals(point.getTag(R.id.tvhome_bar_out))) {
                continue;
            }
            point.setTag(R.id.tvhome_bar_out, out);
            fade(point, plate, out);
            Object running = words.getTag(R.id.tvhome_bar_slide);
            if (running instanceof android.animation.Animator) {
                ((android.animation.Animator) running).cancel();
            }
            if (out && words.getTag() instanceof java.util.function.Supplier) {
                // Asked anew each time: the account may change, or someone signs in.
                CharSequence text = (CharSequence) ((java.util.function.Supplier<?>) words.getTag()).get();
                if (!android.text.TextUtils.equals(text, words.getText())) {
                    words.setText(text);
                }
            }
            words.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
            ViewGroup.LayoutParams params = words.getLayoutParams();
            int from = params.width;
            int to = out ? words.getMeasuredWidth() : 0;
            float fromAlpha = words.getAlpha();
            Context context = bar.getContext();
            if (!TvHomeGlass.motion(context) || !bar.isLaidOut()) {
                params.width = to;
                words.setLayoutParams(params);
                words.setAlpha(out ? 1f : 0f);
                continue;
            }
            android.animation.ValueAnimator slide = android.animation.ValueAnimator.ofFloat(0f, 1f);
            slide.setDuration(TvHomeGlass.ms(context, 280));
            slide.setInterpolator(new android.view.animation.LinearInterpolator());
            slide.addUpdateListener(a -> {
                float t = (float) a.getAnimatedValue();
                params.width = Math.round(from + (to - from) * BAR_CURVE.getInterpolation(t));
                words.setLayoutParams(params);
                words.setAlpha(out ? Math.max(0f, Math.min(1f, (t - 0.6f) / 0.4f))
                        : fromAlpha * Math.max(0f, Math.min(1f, 1f - t / 0.2f)));
                // The glass shows what lies behind its new place in every step (Leon, 10.12.2026: behind the search it
                // kept the darker picture of where the bar had reached before).
                bar.invalidate();
            });
            slide.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator animation) {
                    bar.post(bar::invalidate);
                }
            });
            words.setTag(R.id.tvhome_bar_slide, slide);
            slide.start();
        }
    }

    /**
     * A round button at the top as a point of the launcher's bar: a disc of [base] (clear for search, the accent for
     * the account), and on focus the lit plate with an edge of light, faded in. No zoom, no raised shadow.
     */
    public static void glassOrb(SearchOrbView orb, int base) {
        glassOrb(orb, base, 72, 20, ROUND);
    }

    public static void glassOrb(SearchOrbView orb, int base, int sizePx, int padPx) {
        glassOrb(orb, base, sizePx, padPx, ROUND);
    }

    /**
     * The family's top bar (kit stylesheet, "Top bar"): 88 high, 8 inside, points of 72 with 4 between, corner 28,
     * the focus plate 20; what stands right of it (the clock) as high, 16 apart.
     */
    private static final int TOP_HEIGHT = 88;
    private static final int TOP_PAD = 8;
    private static final int TOP_GAP = 4;
    private static final int TOP_APART = 16;
    private static final int TOP_RADIUS = 28;
    private static final int TOP_PLATE = 20;
    /** The account's picture in the bar: as big as the symbols beside it. */
    private static final int ACCOUNT_PICTURE = 34;
    /** The search field's tiles: 72 with 14 to the field's end and 16 between. */
    private static final int BAR_TILE = 72;
    /** Inside the search field of 72: the filter a tile of 56, the microphone 44, 8 from the field's end, 12 apart. */
    private static final int FIELD_TILE = 56;
    private static final int FIELD_MIC = 44;
    private static final int FIELD_PAD = 8;
    private static final int FIELD_GAP = 12;
    private static final int BAR_PAD = 14;
    private static final int BAR_GAP = 16;
    private static final int BAR_RADIUS = 32;
    /** A tile in the bar takes the rail's corner of 16; a corner this big makes a disc. */
    private static final int TILE_CORNER = 16;
    /** The microphone in the search field: a plate as big as the account's picture, with the rail's corner. */
    private static final int ROUND = 999;

    /** A point of the bar at the top right: a clear tile with the bar's plate corner of 20, its symbol at 32. */
    private static void barOrb(SearchOrbView orb) {
        glassOrb(orb, 0x00000000, BAR_TILE, 20, TOP_PLATE);
        // The symbol in the look's colour: dark on the light glass, white on the dark.
        SearchOrbView.Colors colors = orb.getOrbColors();
        orb.setOrbColors(new SearchOrbView.Colors(colors.color, colors.brightColor,
                ContextCompat.getColor(orb.getContext(), R.color.tvhome_icon)));
        if (orb.getId() == R.id.title_orb && TvHomeSearch.isOpen(orb)) {
            barTileLit(orb, true);
        }
    }

    /**
     * A tile of the bar marked as where one is (the search while it is shown), as the rail marks its current section:
     * a tile of 56 in the accent with its soft glow; the focus plate stays over it.
     */
    static void barTileLit(View orb, boolean lit) {
        View disc = orb.findViewById(R.id.search_orb);
        if (disc == null || !(disc.getBackground() instanceof android.graphics.drawable.LayerDrawable)) {
            return;
        }
        android.graphics.drawable.LayerDrawable layers = (android.graphics.drawable.LayerDrawable) disc.getBackground();
        if (layers.getNumberOfLayers() < 2) {
            return;
        }
        android.graphics.drawable.Drawable under;
        if (lit) {
            under = TvHomeRail.railOn(orb.getContext());
        } else {
            android.graphics.drawable.GradientDrawable clear = new android.graphics.drawable.GradientDrawable();
            clear.setColor(0x00000000);
            under = clear;
        }
        disc.setBackground(new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[] {under, layers.getDrawable(1)}));
        disc.setOutlineProvider(null);
        if (orb instanceof SearchOrbView && TvHomeGlass.of(orb.getContext()).light) {
            // In the light look the symbol is dark, but white on the lit accent tile.
            SearchOrbView.Colors colors = ((SearchOrbView) orb).getOrbColors();
            ((SearchOrbView) orb).setOrbColors(new SearchOrbView.Colors(colors.color, colors.brightColor,
                    lit ? 0xFFFFFFFF : ContextCompat.getColor(orb.getContext(), R.color.tvhome_icon)));
        }
    }

    /** [sizePx] the disc, [padPx] the room around the symbol, [cornerPx] its corner, all in design px. */
    public static void glassOrb(SearchOrbView orb, int base, int sizePx, int padPx, int cornerPx) {
        Context context = orb.getContext();
        View disc = orb.findViewById(R.id.search_orb);
        if (disc == null) {
            return;
        }
        // The disc as the launcher's plate of 72, the symbol in it at 32; a picture (avatar, flag) fills the disc.
        int size = TvHomeGlass.pxi(context, sizePx);
        disc.setLayoutParams(new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        orb.setTag(R.id.tvhome_orb_pad, padPx);
        View icon = orb.findViewById(R.id.icon);
        if (icon instanceof ImageView) {
            icon.setLayoutParams(new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
            ((ImageView) icon).setScaleType(ImageView.ScaleType.FIT_CENTER);
            int pad = TvHomeGlass.pxi(context, padPx);
            icon.setPadding(pad, pad, pad, pad);
        }
        if (orb.getId() == R.id.title_orb) {
            orb.setOrbIcon(ContextCompat.getDrawable(context, R.drawable.tvhome_ic_search));
        }
        Helpers.setField(orb, "mFocusedZoom", 1f);
        Helpers.setField(orb, "mFocusedZ", 0f);
        Helpers.setField(orb, "mUnfocusedZ", 0f);
        disc.setElevation(0);
        disc.setTranslationZ(0);
        android.graphics.drawable.GradientDrawable plain = new android.graphics.drawable.GradientDrawable();
        boolean round = cornerPx >= ROUND;
        if (round) {
            plain.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        } else {
            plain.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
            plain.setCornerRadius(TvHomeGlass.px(context, cornerPx));
        }
        plain.setColor(base);
        // Round buttons over the scene keep the stronger plate; a tile takes the plate of the rail's rows.
        TvHomeGlass.FocusPlate plate = new TvHomeGlass.FocusPlate(context, round ? 999 : TvHomeGlass.px(context, cornerPx));
        if (round) {
            plate.strong();
        }
        // An orb that holds the focus already (the search at the start) shows its plate at once; a point of the bar
        // never, its point's plate is the focus (barPoint).
        boolean inBar = orb.getTag(R.id.tvhome_bar_symbol) != null;
        plate.setAlpha(orb.hasFocus() && !inBar ? 255 : 0);
        if (VERSION.SDK_INT >= 26) {
            // The lit plate is the focus; Android's own grey square over it goes.
            orb.setDefaultFocusHighlightEnabled(false);
        }
        // Not a GradientDrawable: SearchOrbView then leaves the color alone when the focus moves.
        disc.setBackground(new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[] {plain, plate}));
        disc.setOutlineProvider(null);
        // Set up again (SmartTube renews its orbs now and then), the orb keeps its own listener, not a chain of ours.
        Object kept = orb.getTag(R.id.tvhome_orb_focus);
        View.OnFocusChangeListener before = kept instanceof View.OnFocusChangeListener
                ? (View.OnFocusChangeListener) kept : orb.getOnFocusChangeListener();
        if (before != null) {
            orb.setTag(R.id.tvhome_orb_focus, before);
        }
        orb.setOnFocusChangeListener((v, has) -> {
            if (before != null) {
                before.onFocusChange(v, has);
            }
            if (v.getTag(R.id.tvhome_bar_symbol) == null) {
                fade(disc, plate, has);
            }
        });
    }

    /** A symbol sits in its disc with room around it; a picture such as the account's avatar fills the disc. */
    public static void orbPicture(SearchOrbView orb, boolean picture) {
        View icon = orb.findViewById(R.id.icon);
        if (icon == null || !isOn(orb.getContext())) {
            return;
        }
        Object symbol = orb.getTag(R.id.tvhome_orb_pad);
        Object around = orb.getTag(R.id.tvhome_orb_picture_pad);
        // A picture fills its disc, unless it stands in a tile of the bar as big as the symbols (the account).
        int pad = picture ? TvHomeGlass.pxi(orb.getContext(), around instanceof Integer ? (Integer) around : 0)
                : TvHomeGlass.pxi(orb.getContext(), symbol instanceof Integer ? (Integer) symbol : 20);
        icon.setPadding(pad, pad, pad, pad);
    }

    /** The launcher's outline symbol instead of SmartTube's filled one while the look is on. */
    public static int icon(Context context, int fallback, int outline) {
        return isOn(context) ? outline : fallback;
    }

    /** Buttons hidden at the top give up their room in the pill instead of leaving a hole in it. */
    public static void tidyTitle(@Nullable View searchOrb) {
        if (searchOrb == null || !isOn(searchOrb.getContext()) || !(searchOrb.getParent() instanceof ViewGroup)) {
            return;
        }
        // The row of SmartTube's other buttons; the search itself sits in its own disc (styleTitle).
        View language = searchOrb.getRootView().findViewById(R.id.language_orb);
        ViewGroup orbs = language != null && language.getParent() instanceof ViewGroup
                ? (ViewGroup) language.getParent() : (ViewGroup) searchOrb.getParent();
        if (orbs.getTag(R.id.tvhome_tile_focus) == null) {
            // SmartTube hides buttons now and then as INVISIBLE, which keeps their room: tidy after every layout.
            orbs.setTag(R.id.tvhome_tile_focus, Boolean.TRUE);
            globalLayout(orbs, () -> tidyTitle(searchOrb));
        }
        // The search in its disc keeps the design's size: SmartTube sets its title's orb up anew now and then.
        if (searchOrb instanceof SearchOrbView && searchOrb.getParent() instanceof View
                && ((View) searchOrb.getParent()).getId() == R.id.tvhome_search_disc) {
            View inner = searchOrb.findViewById(R.id.search_orb);
            if (inner != null && inner.getLayoutParams() != null
                    && inner.getLayoutParams().width != TvHomeGlass.pxi(searchOrb.getContext(), 72)) {
                barOrb((SearchOrbView) searchOrb);
            } else if (inner != null && inner.getLayoutParams() != null && inner.getWidth() > 0
                    && inner.getWidth() != inner.getLayoutParams().width) {
                // The orb keeps a request for layout that never reached its disc (SmartTube shows and hides it while
                // a layout runs), so every request from inside stops at it and the old size stays. Ask the disc.
                View disc = (View) searchOrb.getParent();
                disc.post(() -> {
                    inner.forceLayout();
                    searchOrb.forceLayout();
                    disc.requestLayout();
                });
            }
        }
        for (int i = 0; i < orbs.getChildCount(); i++) {
            if (orbs.getChildAt(i) != searchOrb && orbs.getChildAt(i).getVisibility() == View.INVISIBLE) {
                orbs.getChildAt(i).setVisibility(View.GONE);
            }
        }
        // The account sits in the pill beside the time, outside the orbs' own row.
        if (orbs.getParent() instanceof ViewGroup) {
            ViewGroup pill = (ViewGroup) orbs.getParent();
            for (int i = 0; i < pill.getChildCount(); i++) {
                if (pill.getChildAt(i) instanceof SearchOrbView && pill.getChildAt(i).getVisibility() == View.INVISIBLE) {
                    pill.getChildAt(i).setVisibility(View.GONE);
                }
            }
        }
    }

    /** Fades a focus plate in or out; it arrives a little slower than it leaves (launcher, fadeRing). */
    /** The player's buttons have Laterna's own tooltip under their group (TvHomeTooltip). */
    public static boolean noTooltip(View view) {
        int id = view.getId();
        // The points of the top bar name themselves beside their symbol (barPoint).
        return (id == R.id.button || id == R.id.title_orb || id == R.id.account_orb || id == R.id.tvhome_notifications_orb
                || id == R.id.tvhome_settings_orb) && isOn(view.getContext());
    }

    public static void fade(View host, android.graphics.drawable.Drawable plate, boolean show) {
        Object running = host.getTag(R.id.tvhome_tile_focus);
        if (running instanceof android.animation.Animator) {
            ((android.animation.Animator) running).cancel();
        }
        int target = show ? 255 : 0;
        Context context = host.getContext();
        if (!TvHomeGlass.motion(context) || !host.isLaidOut()) {
            plate.setAlpha(target);
            host.invalidate();
            return;
        }
        android.animation.ObjectAnimator fade = android.animation.ObjectAnimator.ofInt(plate, "alpha", plate.getAlpha(), target);
        fade.setDuration(TvHomeGlass.ms(context, show ? TvHomeGlass.FOCUS_IN : TvHomeGlass.FOCUS_OUT));
        fade.setInterpolator(TvHomeGlass.EASE_OUT);
        // The host draws each step itself, so the fade never hangs on the plate's callback reaching it.
        fade.addUpdateListener(a -> host.invalidate());
        host.setTag(R.id.tvhome_tile_focus, fade);
        fade.start();
    }

    /** The big title at the top left: the section's name, the app's name small in the accent beside it. */
    public static void sectionTitle(View titleView, CharSequence name) {
        TextView section = titleView.findViewById(R.id.tvhome_section_title);
        if (section == null || name == null) {
            return;
        }
        if (TvHomeHeader.isSmall(section)) {
            // The head is small (TvHomeHeader): the name alone now, the whole title once it is full again.
            section.setTag(R.id.tvhome_header_small, sectionText(section.getContext(), name));
            section.setText(name.toString());
            return;
        }
        section.setText(sectionText(section.getContext(), name));
    }

    /** The big title's text, made ahead where it changes during a motion (making its cut takes a moment). */
    static CharSequence sectionText(Context context, CharSequence name) {
        String app = context.getApplicationInfo().loadLabel(context.getPackageManager()).toString();
        SpannableStringBuilder text = new SpannableStringBuilder(name).append(" ");
        text.setSpan(new RelativeSizeSpan(0.8f), text.length() - 1, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        int start = text.length();
        text.append(app);
        text.setSpan(new RelativeSizeSpan(44f / 120f), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (VERSION.SDK_INT >= 28) {
            // The app's name in the narrower, lighter cut of the family's wordmark, as the launcher names a row's app.
            text.setSpan(new android.text.style.TypefaceSpan(TvHomeGlass.cut(context, 600, 75, 24)), start, text.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        text.setSpan(new AppName(accentLight(context)), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return text;
    }

    /** The app's colour beside the title, with a strength of its own so the name can fade in (TvHomeHeader). */
    public static final class AppName extends android.text.style.CharacterStyle implements android.text.style.UpdateAppearance {
        private final int mColor;
        private float mAlpha = 1f;

        AppName(int color) {
            mColor = color;
        }

        public void setAlpha(float alpha) {
            mAlpha = Math.max(0f, Math.min(1f, alpha));
        }

        @Override
        public void updateDrawState(android.text.TextPaint paint) {
            paint.setColor(mColor);
            paint.setAlpha(Math.round(android.graphics.Color.alpha(mColor) * mAlpha));
        }
    }

    /** The open section list as a floating panel of glass with room around its entries, as in the design. */
    public static void headersPanel(HeadersSupportFragment headers) {
        View view = headers.getView();
        if (view == null || !isOn(view.getContext())) {
            return;
        }
        // The list is the rail and grows into the menu (TvHomeMenu).
        TvHomeMenu.panel(headers);
    }

    /**
     * An entry of the section list takes the launcher's focus: a lit plate with an edge of light across the whole
     * panel, faded in with the selection. Leanback wraps the entry in a frame of its own size; that frame is widened.
     */
    public static void headerItem(View view) {
        Context context = view.getContext();
        if (!isOn(context)) {
            return;
        }
        TvHomeGlass.FocusPlate plate = new TvHomeGlass.FocusPlate(context, TvHomeGlass.px(context, 16));
        plate.setAlpha(0);
        view.setBackground(plate);
        // The drawer (TvHomeMenu): the symbol at the entry's end, the name from the drawer's left. The order is
        // turned, not the direction: Leanback reads a right-to-left entry as a list on the right and swaps the keys.
        View symbol = view.findViewById(R.id.header_icon);
        if (view instanceof ViewGroup && symbol != null && symbol.getParent() == view
                && ((ViewGroup) view).indexOfChild(symbol) != ((ViewGroup) view).getChildCount() - 1) {
            ((ViewGroup) view).removeView(symbol);
            ((ViewGroup) view).addView(symbol);
        }
        TextView label = view.findViewById(R.id.header_label);
        if (label != null) {
            label.setTypeface(TvHomeGlass.text(context, 600, 28));
            label.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(context, 28));
            label.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
            label.setTextAlignment(View.TEXT_ALIGNMENT_GRAVITY);
            label.setMaxWidth(Integer.MAX_VALUE);
            // 24 from the plate's start to the name, as from a plate to its symbol.
            label.setPadding(TvHomeGlass.pxi(context, 16), 0, 0, 0);
            if (label.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) label.getLayoutParams();
                params.width = 0;
                params.weight = 1f;
                label.setLayoutParams(params);
            }
        }
        if (label != null) {
            // A name longer than the open drawer reads on while its entry has the focus, as a card's title does.
            View.OnFocusChangeListener had = view.getOnFocusChangeListener();
            view.setOnFocusChangeListener((v, focused) -> {
                if (had != null) {
                    had.onFocusChange(v, focused);
                }
                TvHomeTicker.follow(label, focused);
            });
        }
        TvHomeMenu.headerItem(view);
        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                ViewParent frame = v.getParent();
                if (frame instanceof View && ((View) frame).getLayoutParams() != null
                        && ((View) frame).getLayoutParams().width != ViewGroup.LayoutParams.MATCH_PARENT) {
                    ((View) frame).getLayoutParams().width = ViewGroup.LayoutParams.MATCH_PARENT;
                    ((View) frame).requestLayout();
                }
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
            }
        });
    }

    public static void headerLevel(View view, float level) {
        if (view.getBackground() instanceof TvHomeGlass.FocusPlate) {
            view.getBackground().setAlpha(Math.round(255 * level));
        }
        if (TvHomeMenu.isCurrent(view)) {
            view.setAlpha(1f);
        }
    }

    /**
     * The rows of a page: the focused row stands at Leanback's line below the glass's edge, but at the end of the page
     * the list rolls only so far that the last row stands whole at the bottom, the row before it still above it,
     * instead of rolling it up to the line over empty glass (design "Listenende" A, 04.12.2026).
     */
    public static void rowsAlignment(@Nullable VerticalGridView list) {
        if (list == null || !isOn(list.getContext())) {
            return;
        }
        if (list.getWindowAlignment() != VerticalGridView.WINDOW_ALIGN_HIGH_EDGE) {
            list.setWindowAlignment(VerticalGridView.WINDOW_ALIGN_HIGH_EDGE);
        }
        // Below the last row the inner margin of the glass's sides, so its cards' last line stands whole.
        int bottom = dp(list.getContext(), GRID_MARGIN_DP);
        if (list.getPaddingBottom() != bottom) {
            list.setPadding(list.getPaddingLeft(), list.getPaddingTop(), list.getPaddingRight(), bottom);
            list.setClipToPadding(false);
        }
    }

    /** The section list stays put while it fits into the panel; Leanback would scroll it to a fixed line. */
    public static void headersAlignment(HeadersSupportFragment headers) {
        VerticalGridView list = headers.getVerticalGridView();
        if (list != null && isOn(list.getContext())) {
            list.setWindowAlignment(VerticalGridView.WINDOW_ALIGN_BOTH_EDGE);
            // Leanback keeps the focused entry at a line near the top, so the list rolls at once; this line lies low,
            // and the list rolls only once the focus nears its end.
            list.setItemAlignmentOffset(0);
            list.setItemAlignmentOffsetPercent(50f);
            list.setWindowAlignmentOffset(0);
            list.setWindowAlignmentOffsetPercent(80f);
        }
    }

    /** An entry of the section list: outline icon, label, focus plate. */
    public static int headerLayout(Context context, int fallback) {
        return isOn(context) ? R.layout.tvhome_header_item : fallback;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    /** The title of a focused card turns from soft to full white, as the launcher's captions do. */
    public static int selectedTextColor(Context context, int fallback) {
        return isOn(context) ? ContextCompat.getColor(context, R.color.tvhome_text) : fallback;
    }

    /**
     * The words under a card as under the launcher's tiles: the title in the 600 cut at 26 px, soft until the card
     * has the focus, the line below at 24 px, soft. 12 px under the picture, 4 px in from its edges.
     */
    public static void cardText(ImageCardView card) {
        Context context = card.getContext();
        if (!isOn(context)) {
            return;
        }
        View info = card.findViewById(R.id.info_field);
        if (info != null) {
            info.setPaddingRelative(TvHomeGlass.pxi(context, 4), TvHomeGlass.pxi(context, 6), TvHomeGlass.pxi(context, 4),
                    TvHomeGlass.pxi(context, 4));
        }
        TextView title = card.findViewById(R.id.title_text);
        if (title != null) {
            title.setTypeface(TvHomeGlass.text(context, 700, 28));
            title.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(context, 28));
            title.setIncludeFontPadding(false);
            if (VERSION.SDK_INT >= 28) {
                title.setFallbackLineSpacing(false);
            }
            ViewGroup.LayoutParams params = title.getLayoutParams();
            if (params instanceof ViewGroup.MarginLayoutParams) {
                // The face's line box is tall (Bricolage, 1.8 of the size here); pulled up, the channel line stands
                // 4 px under the title's words as on the launcher and in the design.
                ((ViewGroup.MarginLayoutParams) params).bottomMargin = -TvHomeGlass.pxi(context, 13);
            }
        }
        TextView content = card.findViewById(R.id.content_text);
        if (content != null) {
            content.setTypeface(TvHomeGlass.text(context, 450, 24));
            content.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(context, 24));
            content.setIncludeFontPadding(false);
            if (VERSION.SDK_INT >= 28) {
                content.setFallbackLineSpacing(false);
            }
            // The channel on a line of its own, the facts on the next.
            content.setLineSpacing(TvHomeGlass.px(context, 6), 1f);
        }
    }

    /** Lines of a card's text: up to the given count, but no empty line reserved, so the next line sits right below. */
    public static boolean cardLines(@Nullable TextView text, int lines) {
        if (text == null || !isOn(text.getContext())) {
            return false;
        }
        // Below the title: the channel and the facts, a line each (cardMeta).
        text.setMaxLines(text.getId() == R.id.content_text ? Math.max(lines, 2) : lines);
        // Every caption keeps its full height, in rows as in grids: a short title's channel and facts moved up, and the
        // lines of a row stood at different heights (layout pass, 11.12.2026; before, a row followed the launcher).
        text.setMinLines(text.getMaxLines());
        return true;
    }

    /**
     * The line YouTube gives below a card's title ("Channel \u2022 215k views \u2022 2 months ago") in two steps, as the author
     * asked: the channel on a line of its own in the accent, below it the rest in the soft color, joined by commas as
     * in the design ("Alpine Lines, 3 days ago"), without the dots between.
     */
    /** What parts the facts below a card's title: YouTube's dot, a middle dot, a bar, or a no-break space. */
    static final String META_PARTS = "\\s*[\u2022\u00B7|\u00A0]\\s*";

    /**
     * The line below a card's title as {@link #cardMeta(Context, CharSequence)}, with the channel's picture before its
     * name at the height of the name (design: Round 4, R4) when Laterna has met the channel. A picture that is still on
     * its way comes into the card when it is there, if the card still shows the same video.
     */
    public static CharSequence cardMeta(com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageCardView card,
                                        com.liskovsoft.smartyoutubetv2.common.app.models.data.Video video) {
        Context context = card.getContext();
        CharSequence second = video.isChapter && isOn(context) ? video.badge : video.getSecondTitle();
        card.setTag(R.id.tvhome_card_video, video);
        if (!isOn(context)) {
            return second;
        }
        if (video.isChannel() && !video.isPlaylistAsChannel()) { // a playlist kept as a channel shows its own picture
            TvHomeAvatars.remember(context, video.channelId, video.getTitle(), video.cardImageUrl);
        }
        String author = video.getAuthor();
        String url = video.isChapter ? null : TvHomeAvatars.url(context, video.channelId, author);
        int size = TvHomeGlass.pxi(context, 26);
        android.widget.TextView content = card.findViewById(R.id.content_text);
        android.view.ViewGroup.LayoutParams image = card.getMainImageView() != null ? card.getMainImageView().getLayoutParams() : null;
        float width = image != null && image.width > 0 ? image.width - TvHomeGlass.px(context, 8) : 0f;
        if (width <= 0 && card.getTag(R.id.tvhome_card_width) != video) {
            // The picture gets its size only after the text (VideoCardPresenter): once it has it, the text again.
            card.setTag(R.id.tvhome_card_width, video);
            card.post(() -> {
                if (card.getTag(R.id.tvhome_card_video) == video) {
                    card.setContentText(cardMeta(card, video));
                }
            });
        }
        if (url != null) {
            width -= size + TvHomeGlass.px(context, 10);
        }
        CharSequence text = cardMeta(context, second, width, content != null ? content.getPaint() : null, author);
        if (video.isChapter || !(text instanceof SpannableStringBuilder) || author == null || author.trim().isEmpty()
                || !sameStart(text.toString(), author.trim())) {
            return text; // no channel named on this card (the channel's own page): nothing to put a picture before
        }
        android.graphics.Bitmap picture = TvHomeAvatars.picture(context, url, size, () -> {
            if (card.getTag(R.id.tvhome_card_video) == video) {
                card.setContentText(cardMeta(card, video));
            }
        });
        if (picture == null) {
            return text;
        }
        SpannableStringBuilder withPicture = new SpannableStringBuilder("\uFFFC").append(text);
        withPicture.setSpan(new AvatarSpan(picture, TvHomeGlass.pxi(context, 10)), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return withPicture;
    }

    /**
     * Whether the first part of a card's line is a channel: the video's author or a line with it (a video of two
     * channels), or, with no author known, anything that is not a count or a time.
     */
    static boolean namesChannel(String first, @Nullable String author) {
        if (author != null && !author.trim().isEmpty()) {
            String lower = first.toLowerCase(java.util.Locale.ROOT);
            String name = author.trim().toLowerCase(java.util.Locale.ROOT);
            if (lower.contains(name) || name.contains(lower)) {
                return true;
            }
        }
        return !first.matches(".*[0-9].*");
    }

    /** Whether a card's line begins with the channel's name, which may end there in an ellipsis. */
    static boolean sameStart(String line, String name) {
        String first = line.split("\n", 2)[0].toLowerCase(java.util.Locale.ROOT);
        String lower = name.toLowerCase(java.util.Locale.ROOT);
        if (first.endsWith("\u2026")) {
            String kept = first.substring(0, first.length() - 1);
            return !kept.isEmpty() && lower.startsWith(kept);
        }
        return first.equals(lower);
    }

    /** A channel's round picture in a line of text, centred on the line's letters, with a gap after it. */
    static final class AvatarSpan extends android.text.style.ReplacementSpan {
        private final android.graphics.Bitmap mPicture;
        private final int mGap;
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        AvatarSpan(android.graphics.Bitmap picture, int gap) {
            mPicture = picture;
            mGap = gap;
        }

        @Override
        public int getSize(@androidx.annotation.NonNull Paint paint, CharSequence text, int start, int end,
                           @Nullable Paint.FontMetricsInt fm) {
            return mPicture.getWidth() + mGap;
        }

        @Override
        public void draw(@androidx.annotation.NonNull Canvas canvas, CharSequence text, int start, int end, float x, int top,
                         int y, int bottom, @androidx.annotation.NonNull Paint paint) {
            Paint.FontMetrics metrics = paint.getFontMetrics();
            float middle = y + (metrics.ascent + metrics.descent) / 2f;
            canvas.drawBitmap(mPicture, x, middle - mPicture.getHeight() / 2f, mPaint);
        }
    }

    public static CharSequence cardMeta(Context context, @Nullable CharSequence second) {
        return cardMeta(context, second, 0f, null, null);
    }

    /** As above; a channel name wider than {@code width} in {@code paint} ends in an ellipsis on its own line. */
    static CharSequence cardMeta(Context context, @Nullable CharSequence second, float width,
                                 @Nullable android.text.TextPaint paint, @Nullable String author) {
        if (second == null || !isOn(context)) {
            return second;
        }
        // YouTube parts them with a dot, on Home lately with a no-break space between spaces.
        String[] parts = second.toString().split(META_PARTS);
        java.util.List<String> kept = new java.util.ArrayList<>();
        for (String part : parts) {
            if (!part.trim().isEmpty()) {
                kept.add(part.trim());
            }
        }
        if (kept.isEmpty()) {
            return second;
        }
        if (!namesChannel(kept.get(0), author)) {
            // A channel's own page leaves its name out: the facts then stand alone, not the views in the accent.
            return android.text.TextUtils.join(", ", kept);
        }
        CharSequence channel = kept.get(0);
        if (paint != null && width > 0) {
            android.text.TextPaint cut = new android.text.TextPaint(paint);
            cut.setTypeface(TvHomeGlass.text(context, 600, 22));
            // A long name would break onto the facts' line and push them out of the card.
            channel = android.text.TextUtils.ellipsize(channel, cut, width, android.text.TextUtils.TruncateAt.END);
        }
        SpannableStringBuilder text = new SpannableStringBuilder(channel);
        text.setSpan(new ForegroundColorSpan(accentLight(context)), 0, text.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (VERSION.SDK_INT >= 28) {
            text.setSpan(new android.text.style.TypefaceSpan(TvHomeGlass.text(context, 600, 22)), 0, text.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        if (kept.size() > 1) {
            text.append('\n').append(android.text.TextUtils.join(", ", kept.subList(1, kept.size())));
        }
        return text;
    }

    /**
     * The duration on the picture as a small rounded pill of dark glass in bold, as in the design, instead of a black
     * box. The progress line runs below it, inset and round.
     */
    public static void badge(@Nullable TextView badge, @Nullable View info, @Nullable View progress) {
        if (badge == null || !isOn(badge.getContext())) {
            return;
        }
        Context context = badge.getContext();
        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(dp(context, 5));
        pill.setColor(ContextCompat.getColor(context, R.color.tvhome_badge));
        badge.setBackground(pill);
        badge.setTypeface(Typeface.create(ResourcesCompat.getFont(context, R.font.bricolage_grotesque), Typeface.BOLD));
        badge.setTextColor(0xFFFFFFFF); // on the picture: white in the light look too, as the picture stays as it is
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
        badge.setFontFeatureSettings("tnum");
        badge.setPaddingRelative(dp(context, 5), dp(context, 2), dp(context, 5), dp(context, 2));
        ViewGroup.LayoutParams badgeParams = badge.getLayoutParams();
        if (badgeParams instanceof ViewGroup.MarginLayoutParams) {
            ((ViewGroup.MarginLayoutParams) badgeParams).setMarginEnd(0);
            ((ViewGroup.MarginLayoutParams) badgeParams).bottomMargin = dp(context, 3);
        }
        if (info != null) {
            info.setPaddingRelative(dp(context, 6), 0, dp(context, 6), dp(context, 5));
        }
        if (progress != null) {
            ViewGroup.LayoutParams params = progress.getLayoutParams();
            params.height = dp(context, 3);
            progress.setLayoutParams(params);
            progress.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), view.getHeight() / 2f);
                }
            });
            progress.setClipToOutline(true);
            if (progress instanceof android.widget.ProgressBar) {
                // The watched part in Laterna's accent, not SmartTube's fixed red.
                ((android.widget.ProgressBar) progress).setProgressTintList(android.content.res.ColorStateList.valueOf(accent(context)));
            }
        }
    }

    /** Live, new and upcoming keep their red, now on the pill; everything else stays dark glass. False while off. */
    public static boolean badgeColor(@Nullable TextView badge, int color) {
        if (badge == null || !isOn(badge.getContext()) || !(badge.getBackground() instanceof GradientDrawable)) {
            return false;
        }
        Context context = badge.getContext();
        boolean plain = color == ContextCompat.getColor(context, R.color.black);
        ((GradientDrawable) badge.getBackground()).setColor(plain ? ContextCompat.getColor(context, R.color.tvhome_badge)
                : accent(context));
        return true;
    }

    /** A paragraph of a long text on a sheet (Privacy and notices): Laterna's text face, not Roboto. */
    public static void longText(@Nullable TextView text) {
        if (text == null || !isOn(text.getContext())) {
            return;
        }
        textFace(text);
        linkCode(text);
        readingPane(text);
    }

    /**
     * The text and its code row go into the kit's ReadingPane, which takes the room left in the sheet: a text longer
     * than the sheet is read to its end with Down and Up (Leon, 08.12.2026: a description, Privacy and notices were
     * cut and nothing moved). The text no longer takes the focus itself; the pane chooses its links and time codes one
     * after the other with Down and Up, OK opens the chosen one (kit ReadingPane version 2).
     */
    private static void readingPane(TextView text) {
        if (!(text.getParent() instanceof LinearLayout) || text.getParent() instanceof io.github.esteemworks.tv.ReadingPane) {
            return;
        }
        LinearLayout sheet = (LinearLayout) text.getParent();
        Context context = text.getContext();
        int at = sheet.indexOfChild(text);
        View code = sheet.findViewById(R.id.tvhome_link_code);
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        sheet.removeView(text);
        column.addView(text, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (code != null && code.getParent() == sheet) {
            sheet.removeView(code);
            column.addView(code, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        text.setFocusable(false);
        io.github.esteemworks.tv.ReadingPane pane = new io.github.esteemworks.tv.ReadingPane(context).scale(TvHomeGlass.px(context, 1))
                .ink(TvHomeGlass.of(context).text); // the link plate and the track in the look's text colour
        pane.addView(column, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        // A text to read takes the focus when the sheet opens, so the first Down already reads on. The pane decides
        // after its layout whether it can be reached; this runs after that.
        pane.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                pane.removeOnLayoutChangeListener(this);
                pane.post(() -> {
                    if (pane.isFocusable() && pane.isAttachedToWindow() && !pane.hasFocus()) {
                        pane.requestFocus();
                    }
                });
            }
        });
        sheet.addView(pane, Math.min(at, sheet.getChildCount()), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    }

    private static void textFace(TextView text) {
        Context context = text.getContext();
        text.setTypeface(TvHomeGlass.text(context, 400, 26));
        text.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(context, 26));
        text.setLineSpacing(TvHomeGlass.px(context, 4), 1f);
        text.setTextColor(ContextCompat.getColor(context, R.color.tvhome_text));
    }

    /**
     * A link in a long text gets a code to scan: not every TV can open a link, every phone can read the code. The
     * paragraph with the link moves into a row of its own below the text, wrapping on the left, the code on its
     * right. Made on the TV, no service asked.
     */
    private static void linkCode(TextView text) {
        CharSequence body = text.getText();
        java.util.regex.Matcher link = body != null ? android.util.Patterns.WEB_URL.matcher(body) : null;
        if (link == null || !link.find() || !(text.getParent() instanceof LinearLayout)) {
            return;
        }
        LinearLayout sheet = (LinearLayout) text.getParent();
        if (sheet.findViewById(R.id.tvhome_link_code) != null) {
            return;
        }
        String url = link.group();
        if (!url.startsWith("http")) {
            url = "https://" + url;
        }
        String plain = body.toString();
        int from = plain.lastIndexOf("\n\n", link.start());
        from = from < 0 ? 0 : from + 2;
        int to = plain.indexOf("\n\n", link.end());
        to = to < 0 ? plain.length() : to;
        CharSequence paragraph = body.subSequence(from, to);
        CharSequence rest = new android.text.SpannableStringBuilder(body.subSequence(0, Math.max(0, from - 2)))
                .append(to < plain.length() ? body.subSequence(to, plain.length()) : "");
        Context context = text.getContext();
        // Dark modules on white with a quiet zone of two, whole pixels per module so the edges stay sharp.
        io.nayuki.qrcodegen.QrCode code = io.nayuki.qrcodegen.QrCode.encodeText(url, io.nayuki.qrcodegen.QrCode.Ecc.MEDIUM);
        int quiet = 2;
        int modules = code.size + 2 * quiet;
        int scale = Math.max(1, TvHomeGlass.pxi(context, 140) / modules);
        android.graphics.Bitmap picture = android.graphics.Bitmap.createBitmap(modules * scale, modules * scale,
                android.graphics.Bitmap.Config.ARGB_8888);
        picture.eraseColor(0xFFFFFFFF);
        Canvas canvas = new Canvas(picture);
        android.graphics.Paint dark = new android.graphics.Paint();
        dark.setColor(0xFF1A1018);
        for (int y = 0; y < code.size; y++) {
            for (int x = 0; x < code.size; x++) {
                if (code.getModule(x, y)) {
                    canvas.drawRect((x + quiet) * scale, (y + quiet) * scale, (x + quiet + 1) * scale, (y + quiet + 1) * scale, dark);
                }
            }
        }
        androidx.core.graphics.drawable.RoundedBitmapDrawable drawable =
                androidx.core.graphics.drawable.RoundedBitmapDrawableFactory.create(context.getResources(), picture);
        drawable.setCornerRadius(TvHomeGlass.px(context, 12));
        drawable.setFilterBitmap(false);
        drawable.setAntiAlias(true);

        // The row: the paragraph on the left in the text's face, wrapping beside the code; the code as far right as
        // the sheet's text goes, both from the same top.
        LinearLayout row = new LinearLayout(context);
        row.setId(R.id.tvhome_link_code);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPaddingRelative(text.getPaddingStart(), 0, dp(context, 20) + TvHomeGlass.pxi(context, 40), text.getPaddingBottom());
        TextView words = new TextView(context);
        textFace(words);
        words.setText(paragraph);
        words.setLinkTextColor(text.getLinkTextColors());
        row.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView qr = new ImageView(context);
        qr.setImageDrawable(drawable);
        qr.setContentDescription(url);
        LinearLayout.LayoutParams qrParams = new LinearLayout.LayoutParams(picture.getWidth(), picture.getHeight());
        qrParams.setMarginStart(TvHomeGlass.pxi(context, 32));
        qrParams.topMargin = TvHomeGlass.pxi(context, 4);
        row.addView(qr, qrParams);
        text.setText(rest);
        // The paragraph's blank line before it becomes the text's own room below.
        text.setPadding(text.getPaddingLeft(), text.getPaddingTop(), text.getPaddingRight(), TvHomeGlass.pxi(context, 26));
        sheet.addView(row, sheet.indexOfChild(text) + 1, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    /**
     * The preview that plays in a focused card keeps the picture's rounded corners: its container is clipped like the
     * picture ({@link #ringOnFocus}), so no square corner shows inside the ring.
     */
    public static void roundPreview(@Nullable View container) {
        if (container == null || !isOn(container.getContext())) {
            return;
        }
        final float radius = TvHomeGlass.px(container.getContext(), 24);
        container.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        container.setClipToOutline(true);
    }

    /**
     * The player of a card's preview. A SurfaceView, the player's default, ignores the rounded clip of
     * {@link #roundPreview}; with the look on it plays on a TextureView, which follows it.
     */
    public static com.liskovsoft.smartyoutubetv2.tv.ui.widgets.embedplayer.EmbedPlayerView previewPlayer(Context context) {
        if (!isOn(context)) {
            return new com.liskovsoft.smartyoutubetv2.tv.ui.widgets.embedplayer.EmbedPlayerView(context);
        }
        return (com.liskovsoft.smartyoutubetv2.tv.ui.widgets.embedplayer.EmbedPlayerView)
                android.view.LayoutInflater.from(context).inflate(R.layout.tvhome_preview_player, null, false);
    }

    /**
     * The focus of a card as on the launcher's shelf (Tile): a ring of light outside the picture, the light the
     * picture throws on the glass, the shadow it casts, a shade on every picture without the focus. The picture keeps
     * its size: Leanback's zoom is off ({@link #styleRows}). Ring and glow lie outside the card, so nothing clips it.
     */
    public static void ringOnFocus(ImageCardView card) {
        if (VERSION.SDK_INT < 23 || !isOn(card.getContext())) {
            return;
        }
        Context context = card.getContext();
        final float radius = TvHomeGlass.px(context, 24);
        ImageView picture = card.getMainImageView();
        picture.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        picture.setClipToOutline(true);
        View wrapper = card.findViewById(R.id.main_image_wrapper);
        View tile = wrapper != null ? wrapper : picture;
        TvHomeGlass.TileFocus focus = new TvHomeGlass.TileFocus(tile, radius);
        tile.setBackground(focus.under);
        // Leanback's card ripple has no edge of its own: it grew past the card and the next card cut it off.
        card.setForeground(null);
        tile.setForeground(new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[] {focus.over, TvHomeGlass.pressLight(context, radius)}));
        tile.setTag(R.id.tvhome_tile_focus, focus);
        card.setClipChildren(false);
        card.setClipToPadding(false);
        card.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                // The row and the list around it let ring and glow show past the card.
                // Up to the row's own frame, which cut the top of the glow under the row's heading; the list of rows
                // keeps cutting, it holds the rows at the glass (glassChildren).
                ViewParent parent = v.getParent();
                for (int i = 0; i < 4 && parent instanceof ViewGroup
                        && (i < 2 || !(parent instanceof androidx.leanback.widget.VerticalGridView)); i++, parent = parent.getParent()) {
                    ((ViewGroup) parent).setClipChildren(false);
                    ((ViewGroup) parent).setClipToPadding(false);
                }
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
            }
        });
    }

    /** The card's focus fades in and out, see {@link #ringOnFocus(ImageCardView)}. */
    /**
     * A settings entry as a tile of the launcher: a solid plate with the symbol small in its middle, the launcher's
     * ring and glow on focus, the name below it as a caption, soft until focused.
     */
    public static void settingsTile(View container) {
        Context c = container.getContext();
        container.setBackground(null);
        if (container instanceof ViewGroup) {
            ((ViewGroup) container).setClipChildren(false);
            ((ViewGroup) container).setClipToPadding(false);
        }
        ImageView image = container.findViewById(R.id.settings_image);
        if (image != null) {
            int width = c.getResources().getDimensionPixelSize(R.dimen.settings_card_width);
            int height = Math.round(width * 0.625f);
            int glyph = TvHomeGlass.pxi(c, 64);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, height);
            params.gravity = Gravity.CENTER_HORIZONTAL;
            image.setLayoutParams(params);
            image.setPadding((width - glyph) / 2, (height - glyph) / 2, (width - glyph) / 2, (height - glyph) / 2);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            float radius = TvHomeGlass.px(c, 24);
            GradientDrawable plate = new GradientDrawable();
            plate.setCornerRadius(radius);
            boolean light = TvHomeGlass.of(c).light;
            plate.setColor(light ? 0xFFE4E4E4 : 0xFF2B2B2B);
            plate.setStroke(TvHomeGlass.pxi(c, 2), light ? 0x0F000000 : 0x1AFFFFFF);
            TvHomeGlass.TileFocus focus = new TvHomeGlass.TileFocus(image, radius);
            image.setBackground(new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[] {focus.under, plate}));
            image.setForeground(new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[] {focus.over, TvHomeGlass.pressLight(c, radius)}));
            container.setTag(R.id.tvhome_tile_focus, focus);
        }
        TextView title = container.findViewById(R.id.settings_title);
        if (title != null) {
            title.setTypeface(TvHomeGlass.text(c, 600, 26));
            title.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 26));
            title.setPadding(TvHomeGlass.pxi(c, 4), TvHomeGlass.pxi(c, 12), TvHomeGlass.pxi(c, 4), 0);
            title.setIncludeFontPadding(false);
        }
    }

    public static void settingsLit(View container, boolean lit) {
        Object focus = container.getTag(R.id.tvhome_tile_focus);
        if (focus instanceof TvHomeGlass.TileFocus) {
            ((TvHomeGlass.TileFocus) focus).light(lit);
        }
    }

    public static void tileLit(View card, boolean lit) {
        View tile = card.findViewById(R.id.main_image_wrapper);
        Object focus = tile != null ? tile.getTag(R.id.tvhome_tile_focus) : null;
        if (focus instanceof TvHomeGlass.TileFocus) {
            ((TvHomeGlass.TileFocus) focus).light(lit);
        }
    }

    /**
     * An empty or failed section on the shelf of glass, not on a dark veil over the scene: icon on a disc of glass,
     * message in the launcher's font, the action as a pill. False while the look is off.
     */
    public static boolean errorBackground(@Nullable View frame) {
        if (frame == null || !isOn(frame.getContext())) {
            return false;
        }
        shelfGlass(frame, frame.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_start));
        return true;
    }

    /** Message and button of an empty screen, see {@link #errorBackground(View)}. */
    /** SmartTube's strings shout ("SIGN IN"); the launcher writes buttons in sentence case. */
    public static void sentenceCase(@Nullable TextView button) {
        if (button == null || !isOn(button.getContext())) {
            return;
        }
        CharSequence label = button.getText();
        if (label != null && label.length() > 1 && label.toString().equals(label.toString().toUpperCase())) {
            String text = label.toString().toLowerCase(java.util.Locale.getDefault());
            button.setText(Character.toUpperCase(text.charAt(0)) + text.substring(1));
        }
    }

    /**
     * The empty screen's action: a plate of glass 72 high with a corner of 20, not a pill; with the focus the plate of
     * light every control in Laterna has, not a fill of its own.
     */
    private static android.graphics.drawable.Drawable errorButton(Context context) {
        float radius = TvHomeGlass.px(context, 20);
        GradientDrawable calm = new GradientDrawable();
        calm.setCornerRadius(radius);
        boolean light = TvHomeGlass.of(context).light;
        calm.setColor(light ? 0x8FFFFFFF : 0x8F1A1A1E);
        calm.setStroke(TvHomeGlass.pxi(context, 2), light ? 0xCCFFFFFF : 0x24FFFFFF);
        android.graphics.drawable.StateListDrawable states = new android.graphics.drawable.StateListDrawable();
        states.addState(new int[] {android.R.attr.state_focused}, new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[] {calm, new TvHomeGlass.FocusPlate(context, radius).strong()}));
        states.addState(new int[] {}, calm);
        return states;
    }

    public static void errorScreen(@Nullable TextView message, @Nullable TextView button) {
        Context context = message != null ? message.getContext() : null;
        if (context == null || !isOn(context)) {
            return;
        }
        message.setTypeface(TvHomeGlass.text(context, 700, 30));
        message.setTextColor(ContextCompat.getColor(context, R.color.tvhome_text));
        message.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(context, 30));
        message.setLetterSpacing(-0.01f);
        message.setShadowLayer(0, 0, 0, 0);
        if (button != null) {
            button.setBackground(errorButton(context));
            button.setStateListAnimator(null);
            button.setElevation(0);
            button.setAllCaps(false);
            sentenceCase(button);
            // The launcher's button: as high as its plates (72), the text 28, at least 240 wide.
            button.setTypeface(TvHomeGlass.text(context, 600, 28));
            button.setTextColor(ContextCompat.getColor(context, R.color.tvhome_text));
            button.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(context, 28));
            button.setIncludeFontPadding(false);
            button.setGravity(Gravity.CENTER);
            button.setMinHeight(TvHomeGlass.pxi(context, 72));
            button.setMinimumHeight(TvHomeGlass.pxi(context, 72));
            button.setMinWidth(TvHomeGlass.pxi(context, 240));
            button.setMinimumWidth(TvHomeGlass.pxi(context, 240));
            button.setPadding(TvHomeGlass.pxi(context, 40), 0, TvHomeGlass.pxi(context, 40), 0);
            button.postDelayed(() -> startFocus(button, 12), 250);
        }
    }

    /**
     * A page that is only its message (signed out) opens with the focus on its button, the one thing to do there,
     * not in the bar at the top. Only while the focus is in the bar or nowhere and no key was pressed a moment ago:
     * SmartTube shows the page again every half minute and must not take the focus from someone moving about.
     */
    private static void startFocus(TextView button, int tries) {
        if (button.hasFocus() || !button.isAttachedToWindow() && tries < 12) {
            return;
        }
        if (!button.isShown() || !button.isLaidOut() || TvHomeScene.held()) {
            // Not on the screen yet (the page is put in place a moment later), or someone is moving about.
            if (tries > 0) {
                button.postDelayed(() -> startFocus(button, tries - 1), 250);
            }
            return;
        }
        View root = button.getRootView();
        View focus = root.findFocus();
        boolean inTitle = false;
        for (View v = focus; v != null; v = v.getParent() instanceof View ? (View) v.getParent() : null) {
            if (v instanceof androidx.leanback.widget.TitleViewAdapter.Provider) {
                inTitle = true;
                break;
            }
        }
        if (focus == null || inTitle) {
            button.requestFocus();
        }
    }

    /** The picture of an empty screen: a person to sign in, a tray for an empty section. */
    public static int errorImage(Context context, boolean signIn, int fallback) {
        return isOn(context) ? (signIn ? R.drawable.tvhome_error_account : R.drawable.tvhome_error_empty) : fallback;
    }

    // ----- glass, see TvHomeGlass -----

    /**
     * Rows end at the edge of their glass: a card scrolled out to the left goes under the edge, not on over the rail
     * and the bare scene. Rows and cards let ring and light out past each card, so this list is what holds them in.
     */
    /**
     * What lies on a shelf ends at its glass, as on the launcher, while the glass itself, its rounded corners and its
     * shadow stay whole: each child is cut at the glass's top edge, and a row that runs past the glass at either side
     * sinks into it over the strip between the text edge and the glass's edge (launcher, Edges). Cutting the whole
     * view to a rectangle cut the glass's shadow too, and its corners showed square.
     */
    static void glassChildren(final ViewGroup list, final View glassHost, final int startInset, final boolean chipsFree) {
        preDraw(list, () -> fitToGlass(list, glassHost, startInset, chipsFree));
    }

    /**
     * A guided step (Sign in, Add device) in Laterna's manner: the scene shows through instead of Leanback's grey, the
     * code stands large in the display cut, the actions lie on a sheet of strong glass at the right with the lit plate
     * of the settings rows.
     */
    public static void guidedStep(@Nullable View root) {
        if (root == null || !isOn(root.getContext())) {
            return;
        }
        Context c = root.getContext();
        for (int id : new int[] {R.id.guidedstep_background, R.id.guidedstep_root}) {
            View back = root.findViewById(id);
            if (back != null) {
                back.setBackground(null);
            }
        }
        root.setBackground(null);
        int edge = TvHomeGlass.pxi(c, 40);
        View sheet = root.findViewById(R.id.action_fragment_background);
        if (sheet != null) {
            float radius = TvHomeGlass.px(c, 40);
            sheet.setElevation(0);
            sheet.setOutlineProvider(null);
            sheet.setBackground(TvHomeGlass.glass(sheet, radius, TvHomeGlass.GLASS_STRONG, true,
                    TvHomeGlass.SoftShadow.floating(c, radius), 0, edge, edge, edge));
            unclipUpTo(sheet, root);
        }
        View guidance = root.findViewById(R.id.content_fragment);
        if (guidance != null) {
            // The code and its words on the shelf's glass, so the town behind does not run through the text.
            float radius = TvHomeGlass.px(c, 40);
            guidance.setBackground(TvHomeGlass.glass(guidance, radius, TvHomeGlass.GLASS_TINT, true,
                    TvHomeGlass.SoftShadow.panel(c, radius), edge, edge, TvHomeGlass.pxi(c, 16), edge));
            // Its shadow needs more than the 16 at its end and the 40 below: the frame around cut it straight.
            unclipUpTo(guidance, root);
        }
        View actions = root.findViewById(R.id.action_fragment);
        if (actions != null) {
            actions.setElevation(0);
            actions.setPaddingRelative(TvHomeGlass.pxi(c, 24), edge + TvHomeGlass.pxi(c, 24), edge + TvHomeGlass.pxi(c, 24),
                    edge + TvHomeGlass.pxi(c, 24));
        }
        View listBack = root.findViewById(R.id.guidedactions_list_background);
        if (listBack != null) {
            listBack.setBackground(null);
        }
        View list = root.findViewById(R.id.guidedactions_list);
        if (list instanceof ViewGroup && list.getTag(R.id.tvhome_sheet_rows) == null) {
            list.setTag(R.id.tvhome_sheet_rows, Boolean.TRUE);
            ViewGroup rows = (ViewGroup) list;
            for (int i = 0; i < rows.getChildCount(); i++) {
                guidedRow(rows.getChildAt(i));
            }
            ((ViewGroup) list).setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
                @Override
                public void onChildViewAdded(View parent, View child) {
                    guidedRow(child);
                }

                @Override
                public void onChildViewRemoved(View parent, View child) {
                }
            });
        }
        TextView title = root.findViewById(R.id.guidance_title);
        if (title != null) {
            title.setTypeface(TvHomeGlass.display(c, 800, 100));
            title.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 88));
            title.setLetterSpacing(0.02f);
            title.setTextColor(ContextCompat.getColor(c, R.color.tvhome_text));
            title.setIncludeFontPadding(false);
        }
        TextView description = root.findViewById(R.id.guidance_description);
        if (description != null) {
            description.setTypeface(TvHomeGlass.text(c, 500, 28));
            description.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 28));
            description.setLineSpacing(TvHomeGlass.px(c, 8), 1f);
            description.setTextColor(ContextCompat.getColor(c, R.color.tvhome_text_soft));
        }
        View breadcrumb = root.findViewById(R.id.guidance_breadcrumb);
        if (breadcrumb instanceof TextView) {
            ((TextView) breadcrumb).setTypeface(TvHomeGlass.text(c, 600, 24));
            ((TextView) breadcrumb).setTextColor(ContextCompat.getColor(c, R.color.tvhome_text_soft));
        }
        View icon = root.findViewById(R.id.guidance_icon);
        if (icon != null) {
            // The code to scan on a white card with round corners, as a card of the launcher.
            int pad = TvHomeGlass.pxi(c, 16);
            android.graphics.drawable.GradientDrawable card = new android.graphics.drawable.GradientDrawable();
            card.setColor(0xFFFFFFFF);
            card.setCornerRadius(TvHomeGlass.px(c, 24));
            icon.setBackground(card);
            icon.setPadding(pad, pad, pad, pad);
            icon.setClipToOutline(true);
            if (icon instanceof ImageView) {
                // The card as square as the code: without this the picture kept its own height at the card's width,
                // and the card stood upright, twice as tall as wide.
                ((ImageView) icon).setAdjustViewBounds(true);
            }
            View container = root.findViewById(R.id.guidance_container);
            if (container != null) {
                container.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> centerGuidanceIcon(v));
            }
        }
    }

    /**
     * The code to scan stands centred on the words beside it, the code and the lines below it, as one block. Leanback
     * centres it on the title's baseline, so it stood higher than the text at its side.
     */
    static void centerGuidanceIcon(View container) {
        View icon = container.findViewById(R.id.guidance_icon);
        View title = container.findViewById(R.id.guidance_title);
        if (icon == null || title == null || icon.getVisibility() != View.VISIBLE || icon.getHeight() == 0) {
            return;
        }
        int top = title.getTop();
        View breadcrumb = container.findViewById(R.id.guidance_breadcrumb);
        if (shows(breadcrumb)) {
            top = Math.min(top, breadcrumb.getTop());
        }
        int bottom = title.getBottom() - title.getPaddingBottom();
        View description = container.findViewById(R.id.guidance_description);
        if (shows(description)) {
            bottom = Math.max(bottom, description.getBottom());
        }
        int want = guidanceIconTop(top, bottom, icon.getHeight());
        if (want != icon.getTop()) {
            icon.offsetTopAndBottom(want - icon.getTop());
        }
    }

    /** The top of a picture of [height] centred on the text from [textTop] to [textBottom]. */
    static int guidanceIconTop(int textTop, int textBottom, int height) {
        return (textTop + textBottom - height) / 2;
    }

    private static boolean shows(@Nullable View view) {
        return view instanceof TextView && view.getVisibility() == View.VISIBLE && ((TextView) view).length() > 0;
    }

    /** A row of a guided step: the settings row's lit plate and text. */
    private static void guidedRow(View row) {
        Context c = row.getContext();
        if (row.getTag(R.id.tvhome_menu_row) == null) {
            TvHomeGlass.FocusPlate plate = new TvHomeGlass.FocusPlate(c, TvHomeGlass.px(c, 16));
            plate.setAlpha(row.hasFocus() ? 255 : 0);
            row.setTag(R.id.tvhome_menu_row, plate);
            row.setBackground(plate);
            // Leanback's selector lay square over the round plate on a press.
            row.setForeground(TvHomeGlass.pressLight(c, TvHomeGlass.px(c, 16)));
            row.setMinimumHeight(TvHomeGlass.pxi(c, 88));
            int side = TvHomeGlass.pxi(c, 24);
            row.setPaddingRelative(side, row.getPaddingTop(), side, row.getPaddingBottom());
            View.OnFocusChangeListener before = row.getOnFocusChangeListener();
            row.setOnFocusChangeListener((v, has) -> {
                if (before != null) {
                    before.onFocusChange(v, has);
                }
                fade(v, plate, has);
            });
        }
        View title = row.findViewById(R.id.guidedactions_item_title);
        if (title instanceof TextView) {
            ((TextView) title).setTypeface(TvHomeGlass.text(c, 500, 28));
            ((TextView) title).setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 28));
            ((TextView) title).setTextColor(ContextCompat.getColor(c, R.color.tvhome_text));
        }
        View description = row.findViewById(R.id.guidedactions_item_description);
        if (description instanceof TextView) {
            ((TextView) description).setTypeface(TvHomeGlass.text(c, 500, 24));
            ((TextView) description).setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 24));
            ((TextView) description).setTextColor(ContextCompat.getColor(c, R.color.tvhome_text_soft));
        }
    }

    /** Adds or removes a listener on a window's view tree. */
    private interface TreeHook {
        void hook(android.view.ViewTreeObserver tree, boolean add);
    }

    /**
     * Hooks a listener on the window's view tree only while [view] is attached. A section's fragment is built anew on
     * every change of section; its views, hooked for good, stayed on the activity's window with all their cards and
     * kept working on every frame.
     */
    private static void whileAttached(View view, TreeHook hook) {
        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                hook.hook(v.getViewTreeObserver(), true);
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                hook.hook(v.getViewTreeObserver(), false);
            }
        });
        if (view.isAttachedToWindow()) {
            hook.hook(view.getViewTreeObserver(), true);
        }
    }

    /** [work] before every frame, while [view] is attached. */
    static void preDraw(View view, Runnable work) {
        android.view.ViewTreeObserver.OnPreDrawListener listener = () -> {
            work.run();
            return true;
        };
        whileAttached(view, (tree, add) -> {
            if (add) {
                tree.addOnPreDrawListener(listener);
            } else {
                tree.removeOnPreDrawListener(listener);
            }
        });
    }

    /** [work] after every layout, while [view] is attached. */
    static void globalLayout(View view, Runnable work) {
        android.view.ViewTreeObserver.OnGlobalLayoutListener listener = work::run;
        whileAttached(view, (tree, add) -> {
            if (add) {
                tree.addOnGlobalLayoutListener(listener);
            } else {
                tree.removeOnGlobalLayoutListener(listener);
            }
        });
    }

    /** [listener] on every move of the focus in the window, while [view] is attached. */
    static void globalFocus(View view, android.view.ViewTreeObserver.OnGlobalFocusChangeListener listener) {
        whileAttached(view, (tree, add) -> {
            if (add) {
                tree.addOnGlobalFocusChangeListener(listener);
            } else {
                tree.removeOnGlobalFocusChangeListener(listener);
            }
        });
    }

    /**
     * The sides of a row sink into the glass (launcher, Edges): left of [lowEdge] and right of [highEdge] nothing shows,
     * between there and the text edge the cards fade in. Drawn over the row in its own layer, so it erases what lies
     * beneath and the cards keep their rounded corners.
     */
    static final class GlassFade extends androidx.recyclerview.widget.RecyclerView.ItemDecoration {
        private final android.graphics.Paint mPaint = new android.graphics.Paint();
        private int mLowEdge, mLowEnd, mHighStart, mHighEdge;
        private android.graphics.LinearGradient mLow, mHigh;
        /** The glass's upper corners in the row: what lies outside their curve goes (Leon, 10.12.2026). */
        private final android.graphics.Path mCorners = new android.graphics.Path();
        private int mCornerTop = Integer.MIN_VALUE, mCornerLeft, mCornerRight, mCornerRadius;

        GlassFade() {
            mPaint.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_OUT));
        }

        boolean set(int lowEdge, int lowEnd, int highStart, int highEdge) {
            if (lowEdge == mLowEdge && lowEnd == mLowEnd && highStart == mHighStart && highEdge == mHighEdge && mLow != null) {
                return false;
            }
            mLowEdge = lowEdge;
            mLowEnd = lowEnd;
            mHighStart = highStart;
            mHighEdge = highEdge;
            // Eased, as the launcher's mask: most of the fade lies near the glass's edge.
            int[] out = {0xFF000000, 0x9C000000, 0x3D000000, 0x00000000};
            float[] at = {0f, 0.3f, 0.62f, 1f};
            mLow = new android.graphics.LinearGradient(lowEdge, 0, Math.max(lowEnd, lowEdge + 1), 0, out, at,
                    android.graphics.Shader.TileMode.CLAMP);
            mHigh = new android.graphics.LinearGradient(highEdge, 0, Math.min(highStart, highEdge - 1), 0, out, at,
                    android.graphics.Shader.TileMode.CLAMP);
            return true;
        }

        /**
         * The glass's upper corners at [top] in the row, its sides at [left] and [right], round by [radius]: a row
         * that scrolls up past the glass's top showed its cards beyond the curve, outside the glass, as the launcher's
         * rows did before (06.12.2026). True if they moved.
         */
        boolean corners(int top, int left, int right, int radius) {
            if (top == mCornerTop && left == mCornerLeft && right == mCornerRight && radius == mCornerRadius) {
                return false;
            }
            mCornerTop = top;
            mCornerLeft = left;
            mCornerRight = right;
            mCornerRadius = radius;
            mCorners.reset();
            if (radius > 0 && right - left > 2 * radius) {
                android.graphics.Path square = new android.graphics.Path();
                square.addRect(left, top - radius, left + radius, top + radius, android.graphics.Path.Direction.CW);
                square.addRect(right - radius, top - radius, right, top + radius, android.graphics.Path.Direction.CW);
                android.graphics.Path round = new android.graphics.Path();
                round.addRoundRect(left, top, right, top + 4f * radius, radius, radius, android.graphics.Path.Direction.CW);
                // Above the glass's top the rows are cut already (their clip bounds); the squares only reach the curve.
                android.graphics.Path below = new android.graphics.Path();
                below.addRect(left, top, right, top + radius, android.graphics.Path.Direction.CW);
                square.op(below, android.graphics.Path.Op.INTERSECT);
                square.op(round, android.graphics.Path.Op.DIFFERENCE);
                mCorners.set(square);
            }
            return true;
        }

        @Override
        public void onDrawOver(@androidx.annotation.NonNull android.graphics.Canvas canvas,
                               @androidx.annotation.NonNull androidx.recyclerview.widget.RecyclerView parent,
                               @androidx.annotation.NonNull androidx.recyclerview.widget.RecyclerView.State state) {
            if (mLow == null) {
                return;
            }
            int h = parent.getHeight();
            if (mLowEnd > 0) {
                mPaint.setShader(mLow);
                canvas.drawRect(0, 0, mLowEnd, h, mPaint);
            }
            if (mHighStart < parent.getWidth()) {
                mPaint.setShader(mHigh);
                canvas.drawRect(mHighStart, 0, parent.getWidth(), h, mPaint);
            }
            if (!mCorners.isEmpty() && mCornerTop + mCornerRadius > 0 && mCornerTop < h) {
                mPaint.setShader(null);
                mPaint.setColor(0xFF000000);
                canvas.drawPath(mCorners, mPaint);
            }
        }
    }

    private static final int[] sAt = new int[2];

    /** [chipsFree]: the suggestions of the search may stand above the glass, as in the design. */
    static void fitToGlass(ViewGroup list, View host, int startInset, boolean chipsFree) {
        if (!list.isAttachedToWindow() || host.getWidth() == 0) {
            return;
        }
        Context c = list.getContext();
        host.getLocationInWindow(sAt);
        int edge = TvHomeGlass.pxi(c, 2);
        int glassLeft = sAt[0] + startInset + edge;
        Object cutAt = host.getTag(R.id.tvhome_glass_top); // the page's search: below its field
        int glassTop = sAt[1] + (cutAt instanceof Integer ? (Integer) cutAt
                : c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_top)) + edge;
        int glassRight = sAt[0] + host.getWidth() - c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_end) - edge;
        int keep = TvHomeGlass.pxi(c, 10); // the focus ring of the first card stays whole
        int fade = dp(c, GRID_MARGIN_DP);
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            boolean free = chipsFree && child.findViewById(R.id.text_tag_name) != null;
            if (list.getTag(R.id.tvhome_shelf_veil) != null) {
                // A row that came while the drawer is open fades as the others (TvHomeMenu.recede).
                float faded = TvHomeMenu.pageAlpha();
                if (child.getAlpha() != faded) {
                    child.setAlpha(faded);
                }
            }
            child.getLocationInWindow(sAt);
            int cut = glassTop - sAt[1];
            android.graphics.Rect want = free || cut <= 0 ? null
                    : new android.graphics.Rect(-child.getWidth(), cut, child.getWidth() * 2, child.getHeight() * 2);
            android.graphics.Rect has = child.getClipBounds();
            if (want == null ? has != null : !want.equals(has)) {
                child.setClipBounds(want);
            }
            View content = child.findViewById(R.id.row_content);
            if (content instanceof androidx.leanback.widget.HorizontalGridView && content.getWidth() > 0) {
                androidx.leanback.widget.HorizontalGridView row = (androidx.leanback.widget.HorizontalGridView) content;
                GlassFade fadeOut = (GlassFade) row.getTag(R.id.tvhome_glass_fade);
                if (fadeOut == null) {
                    // Leanback's own fading edge draws the row into a bitmap in software, where the cards lose their
                    // rounded outline: a hard, square strip. This one erases over the row as it is drawn.
                    row.setFadingLeftEdge(false);
                    row.setFadingRightEdge(false);
                    fadeOut = new GlassFade();
                    row.setTag(R.id.tvhome_glass_fade, fadeOut);
                    row.addItemDecoration(fadeOut);
                    row.setLayerType(View.LAYER_TYPE_HARDWARE, null);
                }
                row.getLocationInWindow(sAt);
                int lowEdge = Math.max(0, glassLeft - sAt[0]);
                int lowEnd = Math.max(lowEdge, row.getPaddingLeft() - keep);
                int highEdge = Math.min(row.getWidth(), glassRight - sAt[0]);
                int highStart = Math.max(0, Math.min(highEdge - fade, row.getWidth() - row.getPaddingRight() + keep));
                boolean moved = fadeOut.set(lowEdge, lowEnd, highStart, highEdge);
                int radius = TvHomeGlass.pxi(c, 44) - edge;
                if (fadeOut.corners(glassTop - sAt[1], glassLeft - sAt[0], glassRight - sAt[0], radius) || moved) {
                    row.invalidate();
                }
            }
        }
    }

    /** The shelf of glass behind rows and grids: from right of the rail to the right edge, past the bottom. */
    static void shelfGlass(View view, int startInset) {
        Context c = view.getContext();
        float radius = TvHomeGlass.px(c, 44);
        int top = c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_top);
        int end = c.getResources().getDimensionPixelSize(R.dimen.tvhome_shelf_inset_end);
        view.setBackground(TvHomeGlass.glass(view, radius, TvHomeGlass.GLASS_TINT, false,
                TvHomeGlass.SoftShadow.panel(c, radius), startInset, top, end, -dp(c, 40)));
        if (VERSION.SDK_INT >= 23) {
            // Over the glass and its rows, in its shape: how the page steps back behind the open rail (TvHomeMenu).
            view.setForeground(new android.graphics.drawable.InsetDrawable(new TvHomeGlass.Veil(radius, TvHomeGlass.veilColor(c)), startInset, top, end, -dp(c, 40)));
            view.getForeground().setAlpha(TvHomeMenu.veilNow());
            view.setTag(R.id.tvhome_shelf_veil, Boolean.TRUE);
        }
    }

    /** A pill or bar of glass that floats over the scene (clock, rail): wide faint shadow, no inset. */
    public static void floatingGlass(View view, float radiusPx) {
        Context c = view.getContext();
        float radius = TvHomeGlass.px(c, radiusPx);
        view.setBackground(TvHomeGlass.glass(view, radius, TvHomeGlass.GLASS_TINT, false,
                TvHomeGlass.SoftShadow.panel(c, radius), 0, 0, 0, 0));
        if (view.getParent() instanceof ViewGroup) {
            ((ViewGroup) view.getParent()).setClipChildren(false);
            ((ViewGroup) view.getParent()).setClipToPadding(false);
        }
    }
}
