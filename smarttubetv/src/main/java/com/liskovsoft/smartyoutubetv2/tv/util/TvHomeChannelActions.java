package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.liskovsoft.mediaserviceinterfaces.MediaItemService;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemMetadata;
import com.liskovsoft.mediaserviceinterfaces.data.NotificationState;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import io.reactivex.disposables.Disposable;

import java.util.ArrayList;
import java.util.List;

/**
 * The controls under a channel's name on its page (Leon, 11.12.2026: "auf der Kanalseite natürlich auch eine Art
 * Abonnieren-Button ... beziehungsweise den Status sehen, ob ich abonniert bin ... oder die Glocke aktivieren"):
 * Subscribe, in the accent while not subscribed and a quiet plate with the accent's check once subscribed; the bell with
 * the channel's notification choices, while subscribed; the search in the channel and the order of its videos, which
 * SmartTube kept in a row of its own above the videos (Up from the videos slid the page down onto it). All lie on the
 * page as the controls of the Channels list do: the track's flat tone, the focus plate at their radius.
 *
 * Whether the channel is subscribed and how its bell stands come with the facts of one of its videos, as YouTube gives
 * them for the video's channel; a video another channel shares (a collaboration) is passed over.
 */
public final class TvHomeChannelActions {
    private static final int HEIGHT = 64;
    private static final int CORNER = 16;
    private static final int GAP = 12;
    private static final int SYMBOL = 30;
    private static final int TRIES = 4;
    private static final int FIELD_WIDTH = 640;

    /** What the page does for the search and the order. */
    public interface Page {
        void search(String query);

        void sort();
    }

    /** What is known of the channel shown. */
    private static final class State {
        String key;
        @Nullable String channelId; // the channel's UC id, as subscribing needs it
        boolean known;
        boolean subscribed;
        final List<NotificationState> bell = new ArrayList<>();
        int bellChoice = -1;
        final java.util.Set<String> asked = new java.util.HashSet<>();
        boolean asking;
        @Nullable Disposable pending;
        @Nullable String name;
        @Nullable String subscribers;
    }

    private TvHomeChannelActions() {
    }

    /** Adds the controls under the subscribers in [words], the head's column of name and subscribers. */
    public static void attach(LinearLayout words, Page page) {
        Context c = words.getContext();
        if (words.findViewById(R.id.tvhome_channel_actions) != null) {
            return;
        }
        LinearLayout row = new Row(c);
        row.setId(R.id.tvhome_channel_actions);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        row.setTag(R.id.tvhome_channel_actions, new State());
        int height = TvHomeGlass.pxi(c, HEIGHT);
        int gap = TvHomeGlass.pxi(c, GAP);
        float corner = TvHomeGlass.px(c, CORNER);

        LinearLayout subscribe = new LinearLayout(c);
        subscribe.setId(R.id.tvhome_channel_subscribe);
        subscribe.setOrientation(LinearLayout.HORIZONTAL);
        subscribe.setGravity(Gravity.CENTER_VERTICAL);
        subscribe.setPaddingRelative(TvHomeGlass.pxi(c, 28), 0, TvHomeGlass.pxi(c, 32), 0);
        focusable(subscribe);
        ImageView check = new ImageView(c);
        check.setImageResource(R.drawable.tvhome_check);
        int checkSize = TvHomeGlass.pxi(c, 28);
        LinearLayout.LayoutParams checkParams = new LinearLayout.LayoutParams(checkSize, checkSize);
        checkParams.setMarginEnd(TvHomeGlass.pxi(c, 12));
        subscribe.addView(check, checkParams);
        TextView label = new TextView(c);
        label.setTypeface(TvHomeGlass.text(c, 700, 28));
        label.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 28));
        label.setIncludeFontPadding(false);
        label.setSingleLine(true);
        subscribe.addView(label);
        subscribe.setMinimumWidth(TvHomeGlass.pxi(c, 200));
        subscribe.setVisibility(View.INVISIBLE); // until it is known
        subscribe.setOnClickListener(v -> toggle(row));
        row.addView(subscribe, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, height));

        View bell = tile(c, R.drawable.tvhome_ic_bell, R.string.tvhome_channel_bell, corner);
        bell.setId(R.id.tvhome_channel_bell);
        bell.setVisibility(View.GONE);
        bell.setOnClickListener(v -> bellMenu(row));
        row.addView(bell, square(height, gap));

        View search = tile(c, R.drawable.tvhome_ic_search, R.string.tvhome_channel_search, corner);
        search.setOnClickListener(v -> searchField(search, page));
        row.addView(search, square(height, gap));

        View sort = tile(c, R.drawable.tvhome_menu_sort, R.string.tvhome_channel_sort, corner);
        sort.setOnClickListener(v -> page.sort());
        row.addView(sort, square(height, gap));

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, height);
        rowParams.topMargin = TvHomeGlass.pxi(c, 14);
        words.addView(row, rowParams);
        render(row);
    }

    /**
     * Learns the channel's state for [channelId] from its videos in [group], those named [name] first; the [channel]
     * item SmartTube keeps stands in where none of its videos tells.
     */
    public static void update(View head, @Nullable String channelId, @Nullable String name, @Nullable VideoGroup group,
                              @Nullable Video channel) {
        View found = head.findViewById(R.id.tvhome_channel_actions);
        if (!(found instanceof LinearLayout) || !(found.getTag(R.id.tvhome_channel_actions) instanceof State)) {
            return;
        }
        LinearLayout row = (LinearLayout) found;
        State state = (State) row.getTag(R.id.tvhome_channel_actions);
        String key = channelId != null ? channelId : channel != null ? channel.channelId : null;
        if (key == null) {
            return;
        }
        if (!key.equals(state.key)) {
            if (state.pending != null) {
                state.pending.dispose();
            }
            State fresh = new State();
            fresh.key = key;
            fresh.channelId = isUc(key) ? key : channel != null && isUc(channel.channelId) ? channel.channelId : null;
            row.setTag(R.id.tvhome_channel_actions, fresh);
            state = fresh;
            render(row);
        }
        if (state.known || state.asking) {
            return;
        }
        Video next = candidate(group, name, state.asked);
        if (state.asked.size() >= TRIES) {
            fallback(row, state, channel);
            return;
        }
        if (next != null) {
            ask(row, state, next, key, name, group, channel);
        }
    }

    private static void ask(LinearLayout row, State state, Video video, String key, @Nullable String name,
                            @Nullable VideoGroup group, @Nullable Video channel) {
        MediaItemService service = YouTubeServiceManager.instance().getMediaItemService();
        state.asking = true;
        state.asked.add(video.videoId);
        state.pending = RxHelper.execute(service.getMetadataObserve(video.videoId), metadata -> {
            state.asking = false;
            if (row.getTag(R.id.tvhome_channel_actions) != state) {
                return;
            }
            if (owns(metadata, key, name)) {
                learn(row, state, metadata);
            } else {
                update(row, key, name, group, channel);
            }
        }, error -> {
            state.asking = false;
            if (row.getTag(R.id.tvhome_channel_actions) == state) {
                update(row, key, name, group, channel);
            }
        });
    }

    private static boolean owns(MediaItemMetadata metadata, String key, @Nullable String name) {
        String owner = metadata.getChannelId();
        if (owner != null && owner.equals(key)) {
            return true;
        }
        // Opened by its handle, the page knows no UC id: the name decides.
        return !isUc(key) && name != null && TextUtils.equals(name, metadata.getAuthor());
    }

    private static void learn(LinearLayout row, State state, MediaItemMetadata metadata) {
        state.known = true;
        state.name = TextUtils.isEmpty(metadata.getAuthor()) ? null : metadata.getAuthor();
        state.subscribers = TextUtils.isEmpty(metadata.getSubscriberCount()) ? null : metadata.getSubscriberCount();
        named(row, state);
        TvHomeChannelBanner.show((ViewGroup) row.getRootView().findViewById(android.R.id.content), state.channelId);
        row.post(() -> TvHomeChannelBanner.fit(row.getRootView()));
        if (isUc(metadata.getChannelId())) {
            state.channelId = metadata.getChannelId();
        }
        state.subscribed = metadata.isSubscribed();
        state.bell.clear();
        state.bellChoice = -1;
        List<NotificationState> states = metadata.getNotificationStates();
        if (states != null) {
            for (NotificationState one : states) {
                if (one != null && !TextUtils.isEmpty(one.getTitle())) {
                    if (one.isSelected()) {
                        state.bellChoice = state.bell.size();
                    }
                    state.bell.add(one);
                }
            }
        }
        render(row);
    }

    /** The name and subscribers learned, into the head above the controls. */
    private static void named(View row, State state) {
        View head = row.getRootView().findViewById(R.id.tvhome_channel_header);
        if (head == null) {
            return;
        }
        if (state.name != null) {
            ((TextView) head.findViewById(R.id.tvhome_channel_name)).setText(state.name);
            ((TextView) head.findViewById(R.id.tvhome_channel_initials)).setText(TvHomeLook.initials(state.name));
        }
        TextView subs = head.findViewById(R.id.tvhome_channel_subs);
        if (state.subscribers != null && (subs.getText() == null || subs.getText().length() == 0)) {
            subs.setText(state.subscribers);
            subs.setVisibility(View.VISIBLE);
        }
    }

    /** The channel's name as its own video told it, or none yet. */
    @Nullable
    public static String name(View head) {
        State state = state(head);
        return state != null ? state.name : null;
    }

    /** The channel's subscribers as its own video told them, or none yet. */
    @Nullable
    public static String subscribers(View head) {
        State state = state(head);
        return state != null ? state.subscribers : null;
    }

    @Nullable
    private static State state(View head) {
        View row = head.findViewById(R.id.tvhome_channel_actions);
        Object tag = row != null ? row.getTag(R.id.tvhome_channel_actions) : null;
        return tag instanceof State ? (State) tag : null;
    }

    private static void fallback(LinearLayout row, State state, @Nullable Video channel) {
        if (state.channelId == null) {
            return;
        }
        state.known = true;
        state.subscribed = channel != null && (channel.isSubscribed || channel.belongsToSubscriptions());
        render(row);
    }

    /** The next video of the group to ask about, none [asked] before: those named [name] first, the others after them. */
    @Nullable
    static Video candidate(@Nullable VideoGroup group, @Nullable String name, java.util.Set<String> asked) {
        if (group == null || group.getVideos() == null) {
            return null;
        }
        List<Video> order = new ArrayList<>();
        List<Video> rest = new ArrayList<>();
        for (Video video : group.getVideos()) {
            if (video == null || !video.hasVideo() || asked.contains(video.videoId)) {
                continue;
            }
            (name != null && TextUtils.equals(name, video.getAuthor()) ? order : rest).add(video);
        }
        order.addAll(rest);
        return order.isEmpty() ? null : order.get(0);
    }

    private static boolean isUc(@Nullable String id) {
        return id != null && id.startsWith("UC");
    }

    private static void toggle(LinearLayout row) {
        State state = (State) row.getTag(R.id.tvhome_channel_actions);
        if (state == null || !state.known || state.channelId == null) {
            return;
        }
        MediaItemService service = YouTubeServiceManager.instance().getMediaItemService();
        boolean was = state.subscribed;
        RxHelper.execute(was ? service.unsubscribeObserve(state.channelId) : service.subscribeObserve(state.channelId),
                error -> {
                    if (row.getTag(R.id.tvhome_channel_actions) == state) {
                        state.subscribed = was;
                        render(row);
                    }
                });
        state.subscribed = !was;
        render(row);
    }

    private static void bellMenu(LinearLayout row) {
        State state = (State) row.getTag(R.id.tvhome_channel_actions);
        View bell = row.findViewById(R.id.tvhome_channel_bell);
        if (state == null || state.bell.isEmpty() || bell == null) {
            return;
        }
        String[] titles = new String[state.bell.size()];
        for (int i = 0; i < titles.length; i++) {
            titles[i] = state.bell.get(i).getTitle();
        }
        TvHomeChannelSort.options(bell, bell, bell, true, 360, titles, state.bellChoice, index -> {
            NotificationState choice = state.bell.get(index);
            state.bellChoice = index;
            state.subscribed = true; // YouTube's choice subscribes as well
            render(row);
            MediaServiceManager.instance().setNotificationState(choice, error -> { });
        });
    }

    /** The field for a search in the channel, beside the row; Enter searches, Back closes it. */
    private static void searchField(View tile, Page page) {
        Context c = tile.getContext();
        FrameLayout screen = new FrameLayout(c);
        EditText field = new EditText(c);
        float corner = TvHomeGlass.px(c, CORNER);
        TvHomeGlass.FocusPlate plate = new TvHomeGlass.FocusPlate(c, corner);
        field.setBackground(new LayerDrawable(new Drawable[] {glassField(c, corner), plate}));
        field.setHint(R.string.tvhome_channel_search);
        field.setTextColor(ContextCompat.getColor(c, R.color.tvhome_text));
        field.setHintTextColor(ContextCompat.getColor(c, R.color.tvhome_text_soft));
        field.setTypeface(TvHomeGlass.text(c, 600, 28));
        field.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, 28));
        field.setSingleLine(true);
        field.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        field.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        Drawable lens = ContextCompat.getDrawable(c, R.drawable.tvhome_ic_search);
        int soft = ContextCompat.getColor(c, R.color.tvhome_text_soft);
        if (lens != null) {
            lens = lens.mutate();
            lens.setTint(soft);
            int size = TvHomeGlass.pxi(c, 28);
            lens.setBounds(0, 0, size, size);
            field.setCompoundDrawablesRelative(lens, null, null, null);
            field.setCompoundDrawablePadding(TvHomeGlass.pxi(c, 14));
        }
        field.setPaddingRelative(TvHomeGlass.pxi(c, 20), 0, TvHomeGlass.pxi(c, 20), 0);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            field.setDefaultFocusHighlightEnabled(false);
        }
        int height = TvHomeGlass.pxi(c, 72);
        int width = TvHomeGlass.pxi(c, FIELD_WIDTH);
        View row = tile.getParent() instanceof View ? (View) tile.getParent() : tile;
        int[] at = new int[2];
        row.getLocationOnScreen(at);
        View root = tile.getRootView();
        FrameLayout.LayoutParams place = new FrameLayout.LayoutParams(width, height);
        place.leftMargin = Math.max(0, Math.min(at[0], root.getWidth() - width));
        place.topMargin = at[1] + row.getHeight() + TvHomeGlass.pxi(c, GAP);
        screen.addView(field, place);
        PopupWindow popup = new PopupWindow(screen, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, true);
        popup.setInputMethodMode(PopupWindow.INPUT_METHOD_NEEDED);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setAnimationStyle(0);
        field.setOnEditorActionListener((v, action, event) -> {
            boolean enter = action == EditorInfo.IME_ACTION_SEARCH || action == EditorInfo.IME_ACTION_DONE
                    || event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN;
            if (!enter) {
                return false;
            }
            String query = field.getText() != null ? field.getText().toString().trim() : "";
            popup.dismiss();
            if (!query.isEmpty()) {
                page.search(query);
            }
            return true;
        });
        popup.showAtLocation(root, Gravity.NO_GRAVITY, 0, 0);
        field.requestFocus();
        field.post(() -> {
            InputMethodManager keys = (InputMethodManager) c.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (keys != null) {
                keys.showSoftInput(field, InputMethodManager.SHOW_IMPLICIT);
            }
        });
    }

    /**
     * The quiet surface of a control in the head. The head lies on the scene, not on the glass: the track's tone of the
     * Channels list was lost on a bright sky, so a veil of the glass's tone with its fine edge, as the empty screen's
     * button.
     */
    private static Drawable calm(Context c, float corner) {
        GradientDrawable calm = new GradientDrawable();
        calm.setCornerRadius(corner);
        boolean light = TvHomeGlass.of(c).light;
        calm.setColor(light ? 0x8FFFFFFF : 0x8F1A1A1E);
        calm.setStroke(TvHomeGlass.pxi(c, 2), light ? 0xCCFFFFFF : 0x24FFFFFF);
        return calm;
    }

    private static Drawable glassField(Context c, float corner) {
        GradientDrawable calm = new GradientDrawable();
        calm.setCornerRadius(corner);
        boolean light = TvHomeGlass.of(c).light;
        calm.setColor(light ? 0xE6FFFFFF : 0xE61A1A1E);
        calm.setStroke(TvHomeGlass.pxi(c, 2), light ? 0xCCFFFFFF : 0x24FFFFFF);
        return calm;
    }

    /** Shows the state: Subscribe in the accent or Subscribed with the check, the bell while subscribed. */
    private static void render(LinearLayout row) {
        Context c = row.getContext();
        State state = (State) row.getTag(R.id.tvhome_channel_actions);
        LinearLayout subscribe = row.findViewById(R.id.tvhome_channel_subscribe);
        View bell = row.findViewById(R.id.tvhome_channel_bell);
        if (state == null || subscribe == null || bell == null) {
            return;
        }
        float corner = TvHomeGlass.px(c, CORNER);
        ImageView check = (ImageView) subscribe.getChildAt(0);
        TextView label = (TextView) subscribe.getChildAt(1);
        TvHomeGlass.FocusPlate plate = new TvHomeGlass.FocusPlate(c, corner);
        plate.setAlpha(subscribe.hasFocus() || subscribe.isFocused() ? 255 : 0);
        Drawable base;
        if (state.subscribed) {
            base = calm(c, corner);
            check.setVisibility(View.VISIBLE);
            check.setColorFilter(TvHomeLook.accentLight(c));
            label.setText(R.string.tvhome_channel_subscribed);
            label.setTextColor(ContextCompat.getColor(c, R.color.tvhome_text));
        } else {
            GradientDrawable fill = new GradientDrawable();
            fill.setCornerRadius(corner);
            fill.setColor(TvHomeLook.accent(c));
            base = fill;
            check.setVisibility(View.GONE);
            label.setText(R.string.tvhome_channel_subscribe);
            label.setTextColor(0xFFFFFFFF);
        }
        subscribe.setBackground(new LayerDrawable(new Drawable[] {base, plate}));
        subscribe.setTag(R.id.tvhome_tile_plate, plate);
        boolean shown = state.known && state.channelId != null;
        if (shown && subscribe.getVisibility() != View.VISIBLE) {
            subscribe.setAlpha(0f);
            subscribe.setVisibility(View.VISIBLE);
            subscribe.animate().alpha(1f).setDuration(TvHomeGlass.ms(c, TvHomeGlass.FOCUS_IN))
                    .setInterpolator(TvHomeGlass.EASE_OUT).start();
        } else if (!shown) {
            subscribe.setVisibility(View.INVISIBLE);
        }
        boolean ringing = state.known && state.subscribed && !state.bell.isEmpty();
        if (!ringing && bell.hasFocus()) {
            subscribe.requestFocus();
        }
        bell.setVisibility(ringing ? View.VISIBLE : View.GONE);
    }

    /**
     * The row offers only its first control to a focus coming from above or below: Down from the top bar landed on
     * the sort tile, the one nearest to the bar (TCL, 11.12.2026). Inside the row left and right go on as usual.
     */
    private static final class Row extends LinearLayout {
        Row(Context context) {
            super(context);
        }

        @Override
        public void addFocusables(java.util.ArrayList<View> views, int direction, int focusableMode) {
            if (!hasFocus() && (direction == View.FOCUS_DOWN || direction == View.FOCUS_UP)) {
                for (int i = 0; i < getChildCount(); i++) {
                    View child = getChildAt(i);
                    if (child.getVisibility() == View.VISIBLE && child.isFocusable()) {
                        child.addFocusables(views, direction, focusableMode);
                        return;
                    }
                }
            }
            super.addFocusables(views, direction, focusableMode);
        }
    }

    /** A control that takes the focus with the plate of light, no highlight of the system's. */
    private static void focusable(View view) {
        view.setFocusable(true);
        view.setClickable(true);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            view.setDefaultFocusHighlightEnabled(false);
        }
        // Left and right stay in the row: past its ends lay the top bar's search, which OK then opened.
        view.setOnKeyListener((v, key, event) -> {
            if (key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT || !(v.getParent() instanceof ViewGroup)) {
                return false;
            }
            int direction = key == KeyEvent.KEYCODE_DPAD_LEFT ? View.FOCUS_LEFT : View.FOCUS_RIGHT;
            return android.view.FocusFinder.getInstance().findNextFocus((ViewGroup) v.getParent(), v, direction) == null;
        });
        view.setOnFocusChangeListener((v, has) -> {
            Object plate = v.getTag(R.id.tvhome_tile_plate);
            if (plate instanceof Drawable) {
                TvHomeLook.fade(v, (Drawable) plate, has);
            }
        });
    }

    /** A square control with its symbol, on the track's flat tone. */
    private static View tile(Context c, int symbolRes, int nameRes, float corner) {
        FrameLayout tile = new FrameLayout(c);
        focusable(tile);
        tile.setContentDescription(c.getString(nameRes));
        TvHomeGlass.FocusPlate plate = new TvHomeGlass.FocusPlate(c, corner);
        plate.setAlpha(0);
        tile.setBackground(new LayerDrawable(new Drawable[] {calm(c, corner), plate}));
        tile.setTag(R.id.tvhome_tile_plate, plate);
        ImageView symbol = new ImageView(c);
        symbol.setImageResource(symbolRes);
        symbol.setColorFilter(ContextCompat.getColor(c, R.color.tvhome_icon));
        int size = TvHomeGlass.pxi(c, SYMBOL);
        tile.addView(symbol, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        return tile;
    }

    private static LinearLayout.LayoutParams square(int size, int gap) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
        params.setMarginStart(gap);
        return params;
    }
}
