package com.liskovsoft.smartyoutubetv2.tv.util;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.Display;
import android.view.Gravity;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.SimpleTarget;
import com.bumptech.glide.request.transition.Transition;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackFragment;

import java.util.Date;

/**
 * The notch (design: Laterna player redesign, N1 to N5): when SmartTube's clock over the video is on, Laterna shows the
 * time in a black tab that hangs from the top edge, centred, in the colour of the TV's frame, instead of SmartTube's
 * corner clock, where subtitles, logos and scores live. Its type is the size of the player times. Left and right of the
 * time it shows what was chosen in Laterna's settings (the channel's picture, a progress ring, the time left, when the
 * video ends, its likes, the chapter's number), and a thin line along its lower edge shows how far the video is. When a
 * new chapter begins, the tab widens for a few seconds and names it, then falls back. Nothing of the video's picture is
 * read. In Laterna's settings it can be made small: flatter, with smaller type.
 */
public final class TvHomeNotch {
    /** How long a moment (a new chapter) holds the notch. */
    static final int MOMENT_MS = 4000;

    private TvHomeNotch() {
    }

    /**
     * Called when the player has set up its clock: the notch takes the clock's place while the clock is switched on.
     * SmartTube's clock stays where it is, unseen, so its setting and its updates keep working.
     */
    public static void attach(@Nullable View clock) {
        if (clock == null || !TvHomeLook.isOn(clock.getContext())) {
            return;
        }
        ViewGroup root = ancestor(clock, R.id.surface_root);
        if (root == null) {
            return;
        }
        TvHomeTooltip.attach(root);
        Notch notch = root.findViewById(R.id.tvhome_notch);
        if (notch == null) {
            notch = new Notch(root.getContext());
            notch.setId(R.id.tvhome_notch);
            root.addView(notch, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        }
        boolean on = clock.getVisibility() == View.VISIBLE;
        notch.setVisibility(on ? View.VISIBLE : View.GONE);
        clock.setAlpha(on ? 0f : 1f);
        edge(root, on);
        notch.size(LaternaData.notchSmall());
        notch.choose(LaternaData.notchLeft(), LaternaData.notchRight(), LaternaData.notchLine(), LaternaData.notchDate());
        notch.time(clockText(clock.getContext()));
        notch.date(dateText(clock.getContext()));
    }

    /**
     * Whether the notch shows the time, so the clock in the player's controls stays away: SmartTube shows it again each
     * time the controls come up, and hiding it on the next tick let it flash for a moment.
     */
    public static boolean showing(@Nullable View view) {
        if (view == null || !TvHomeLook.isOn(view.getContext())) {
            return false;
        }
        View notch = view.getRootView().findViewById(R.id.tvhome_notch);
        return notch != null && notch.getVisibility() == View.VISIBLE;
    }

    /** The channel's picture, when the player has it (SmartTube's real channel icon); null takes it away. */
    public static void channel(@Nullable View view, @Nullable String url) {
        if (view == null || !TvHomeLook.isOn(view.getContext())) {
            return;
        }
        Notch notch = view.getRootView().findViewById(R.id.tvhome_notch);
        if (notch == null) {
            return;
        }
        // The player knows the channel's picture; cards and menus that meet the channel later show it too.
        com.liskovsoft.smartyoutubetv2.common.app.models.data.Video playing =
                com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter.instance(view.getContext()).getVideo();
        if (playing != null) {
            TvHomeAvatars.remember(view.getContext(), playing.channelId, playing.getAuthor(), url);
        }
        notch.mAvatarUrl = url;
        if (url == null) {
            notch.avatar(null);
            return;
        }
        int size = TvHomeGlass.pxi(view.getContext(), 34);
        Glide.with(view.getContext()).load(url).circleCrop().into(new SimpleTarget<Drawable>(size, size) {
            @Override
            public void onResourceReady(@NonNull Drawable resource, @Nullable Transition<? super Drawable> transition) {
                if (TextUtils.equals(url, notch.mAvatarUrl)) {
                    notch.avatar(resource);
                }
            }
        });
    }

    /** Once a second from the player's tick: the time, how far the video is, what stands beside the time, a new chapter. */
    static void tick(View root, PlaybackFragment player) {
        Notch notch = root.findViewById(R.id.tvhome_notch);
        if (notch == null || notch.getVisibility() != View.VISIBLE) {
            return;
        }
        Context context = root.getContext();
        notch.size(LaternaData.notchSmall());
        notch.choose(LaternaData.notchLeft(), LaternaData.notchRight(), LaternaData.notchLine(), LaternaData.notchDate());
        notch.time(clockText(context));
        notch.date(dateText(context));
        long length = player.getDurationMs();
        long at = player.getPositionMs();
        notch.progress(length > 0 ? Math.max(0f, Math.min(1f, at / (float) length)) : -1f);
        // The date in the controls says what the notch says.
        View date = root.findViewById(R.id.date_time);
        if (date != null && date.getVisibility() == View.VISIBLE) {
            date.setVisibility(View.GONE);
        }
        Video video = player.getVideo();
        VideoGroup chapters = player.getSuggestionsByIndex(0);
        int index = chapterIndex(chapters, at);
        String left = null;
        String ends = null;
        if (length > 0 && at <= length) {
            float speed = player.getSpeed() > 0 ? player.getSpeed() : 1f;
            long rest = (long) ((length - at) / speed);
            left = duration(rest);
            ends = context.getString(R.string.tvhome_notch_ends,
                    android.text.format.DateFormat.getTimeFormat(context).format(new Date(System.currentTimeMillis() + rest)));
        }
        String chapter = index >= 0 ? context.getString(R.string.tvhome_notch_chapter, index + 1, chapters.getVideos().size()) : null;
        notch.facts(left, ends, video != null ? video.likeCount : null, chapter);

        String key = video != null ? video.videoId : null;
        if (!TextUtils.equals(key, notch.mVideo)) {
            // A new video: its first chapter is no news.
            notch.mVideo = key;
            notch.mChapter = index;
            return;
        }
        if (index >= 0 && index != notch.mChapter) {
            boolean forward = index == notch.mChapter + 1;
            notch.mChapter = index;
            // Only a chapter that begins as it plays; a jump by seeking was chosen and needs no news.
            if (forward && player.isPlaying() && LaternaData.notchChapters()) {
                String title = chapters.getVideos().get(index).title;
                if (!TextUtils.isEmpty(title)) {
                    notch.moment(context.getString(R.string.tvhome_chapter, index + 1), title);
                }
            }
        }
    }

    /** The index of the chapter that plays at the position, or -1 without chapters. */
    static int chapterIndex(@Nullable VideoGroup group, long positionMs) {
        if (group == null || group.isEmpty() || !group.isChapters()) {
            return -1;
        }
        int index = -1;
        for (int i = 0; i < group.getVideos().size(); i++) {
            if (group.getVideos().get(i).startTimeMs > positionMs) {
                break;
            }
            index = i;
        }
        return index;
    }

    /** A length as the player's times write it: 4:05, 1:02:09. */
    static String duration(long ms) {
        long s = Math.max(0, ms / 1000);
        long h = s / 3600;
        long m = (s % 3600) / 60;
        long sec = s % 60;
        return h > 0 ? String.format(java.util.Locale.ROOT, "%d:%02d:%02d", h, m, sec)
                : String.format(java.util.Locale.ROOT, "%d:%02d", m, sec);
    }

    /** The day, short and in the device's language: "Sun, 6 Dec", "So., 6. Dez.". */
    static String dateText(Context context) {
        java.util.Locale locale = context.getResources().getConfiguration().locale;
        String pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEdMMM");
        return new java.text.SimpleDateFormat(pattern, locale).format(new Date());
    }

    static String clockText(Context context) {
        return android.text.format.DateFormat.getTimeFormat(context).format(new Date());
    }

    /**
     * Where the interface is drawn smaller than the screen and scaled up (the TCL draws it at 1920 x 1080 and its chip
     * scales it to 4K), the scaler blends the top row of pixels with the nothing above it, and what lies behind shines
     * through right above the notch. So while the notch shows on such a screen, nothing behind it starts above its
     * height: in the player the video (a layer of its own) starts one pixel lower; in the overview, where the
     * background, the glass and the content are drawn into the interface itself, a black row of one pixel runs along
     * the top edge under the notch. Elsewhere nothing changes.
     */
    static void edge(ViewGroup root, boolean on) {
        boolean cut = on && scaledUp(root);
        ViewGroup frame = root.findViewById(R.id.surface_root);
        if (frame == null) {
            band(root, cut);
            return;
        }
        View surface = frame.getChildCount() > 0 ? frame.getChildAt(0) : null;
        if (!(surface instanceof SurfaceView) || !(surface.getLayoutParams() instanceof ViewGroup.MarginLayoutParams)) {
            return;
        }
        int top = cut ? 1 : 0;
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) surface.getLayoutParams();
        if (params.topMargin != top) {
            params.topMargin = top;
            surface.setLayoutParams(params);
        }
    }

    /** The overview's black row along the top edge, just under the notch and over everything else; made when needed. */
    private static void band(ViewGroup root, boolean on) {
        View band = root.findViewById(R.id.tvhome_notch_edge);
        if (band == null) {
            View notch = root.findViewById(R.id.tvhome_notch);
            if (!on || notch == null || notch.getParent() != root) {
                return;
            }
            band = new View(root.getContext());
            band.setId(R.id.tvhome_notch_edge);
            band.setBackgroundColor(0xFF000000);
            band.setFocusable(false);
            band.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            root.addView(band, root.indexOfChild(notch), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1,
                    Gravity.TOP));
        }
        int shown = on ? View.VISIBLE : View.GONE;
        if (band.getVisibility() != shown) {
            band.setVisibility(shown);
        }
    }

    /** Whether the screen has more rows than the interface, so the interface is scaled up to it. */
    private static boolean scaledUp(View view) {
        Display display = view.getDisplay() != null ? view.getDisplay()
                : ((android.view.WindowManager) view.getContext().getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay();
        if (display == null || android.os.Build.VERSION.SDK_INT < 23) {
            return false;
        }
        android.graphics.Point size = new android.graphics.Point();
        display.getRealSize(size);
        Display.Mode mode = display.getMode();
        return Math.max(mode.getPhysicalWidth(), mode.getPhysicalHeight()) > Math.max(size.x, size.y);
    }

    /** The player's root: the first frame up from the view that holds [child] (the video's frame) itself. */
    @Nullable
    private static ViewGroup ancestor(View view, int child) {
        View at = view;
        while (at != null) {
            if (at instanceof FrameLayout && ((FrameLayout) at).findViewById(child) != null
                    && ((FrameLayout) at).findViewById(child).getParent() == at) {
                return (ViewGroup) at;
            }
            at = at.getParent() instanceof View ? (View) at.getParent() : null;
        }
        return null;
    }

    /**
     * The black tab: the time with what stands left and right of it, or for a moment a symbol, a soft word and a
     * title; the progress line at its foot.
     */
    static final class Notch extends View {
        /** The soft text on the black notch, as the dark look's soft text, in the player and the light overview alike. */
        static final int SOFT = 0xFFC8C8C8;
        private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mTrack = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mDone = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mDivider = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mRingTrack = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mRingDone = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mText = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint mSoft = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Path mShape = new Path();
        private final RectF mArc = new RectF();
        /** Whether the measures below are the small notch's; null before the first size. */
        @Nullable
        private Boolean mSmall;
        /**
         * The notch's depth, as a real cutout's fixed: it keeps the band of the player's progress line under the content
         * everywhere, also where no line shows (the overview, the line switched off), so the notch never grows downwards
         * when the player opens. Only the size (normal, small) changes it; the notch grows in width alone.
         */
        private int mHeight;
        /** Where the content's middle sits, above the line's band. */
        private float mMiddle;
        /** How far the progress line's lower edge stays above the notch's. */
        private float mLineFoot;
        private float mShoulder;
        private float mCorner;
        private float mPad;
        private float mGap;
        private float mLine;
        private float mMaxTitle;
        private float mRing;
        private float mSmallGap;
        private float mDividerWidth;
        private float mDividerHalf;
        private int mAvatarSize;
        @Nullable
        private Drawable mSymbol;
        @Nullable
        private Drawable mSmallChapters;
        @Nullable
        private Drawable mThumb;
        private String mTime = "";
        @Nullable
        private String mWord;
        @Nullable
        private String mTitle;
        private float mProgress = -1f;
        /** 0 the time, 1 the moment; between, both fade. */
        private float mShown;
        private float mWidth;
        @Nullable
        private ValueAnimator mRun;
        @Nullable
        String mVideo;
        int mChapter = -1;
        @Nullable
        String mAvatarUrl;
        private int mLeft = LaternaData.NOTCH_OFF;
        private int mRight = LaternaData.NOTCH_OFF;
        private boolean mShowLine = true;
        /** Whether the date stands beside the time in the middle (Show the date). */
        private boolean mShowDate;
        /** In the overview: what is said of the card with the focus, and whose card that is. */
        @Nullable
        private Runnable mBrowseTick;
        @Nullable
        private String mCardKey;
        private TvHomeNotchFacts.Shown mCard = new TvHomeNotchFacts.Shown();
        /** How long a card's facts stay before the base content returns, in ms; 0 for as long as the card has the focus. */
        private int mHoldMs;
        /** Whether the facts of the card with the focus have had their time: they stay away until another card comes. */
        private boolean mCardDone;
        /** Whether the facts of the card with the focus are counting down their time. */
        private boolean mCardHeld;
        private final Runnable mCardEnd = () -> {
            mCardDone = true;
            mCardHeld = false;
            show(mCardKey, new TvHomeNotchFacts.Shown());
        };
        /** In the overview: what follows the focus as it leaves the cards or the window, set up while attached. */
        @Nullable
        private android.view.ViewTreeObserver.OnGlobalFocusChangeListener mFocusWatch;
        @Nullable
        private android.view.ViewTreeObserver.OnWindowFocusChangeListener mWindowWatch;
        @Nullable
        private Runnable mBrowseGone;
        @Nullable
        private android.graphics.Bitmap mCardAvatar;
        @Nullable
        private String mRunning;
        /** The card's channel's subscribers, short: "1.2M subs", "1,2 Mio. Abos". */
        @Nullable
        private String mSubs;
        @Nullable
        private ValueAnimator mGlide;
        private final Paint mPicture = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final TextPaint mName = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private float mMaxName;
        private final Runnable mEverySecond = new Runnable() {
            @Override
            public void run() {
                if (mBrowseTick != null) {
                    mBrowseTick.run();
                    postDelayed(this, 1000);
                }
            }
        };
        @Nullable
        private Drawable mAvatar;
        @Nullable
        private String mTimeLeft;
        @Nullable
        private String mEnds;
        @Nullable
        private String mDate;
        @Nullable
        private String mLikes;
        @Nullable
        private String mChapterText;
        private final Runnable mBack = () -> show(false);

        Notch(Context context) {
            super(context);
            mFill.setColor(0xFF000000);
            mTrack.setColor(0x29FFFFFF);
            mDone.setColor(TvHomeLook.accent(context));
            mDivider.setColor(0x2EFFFFFF);
            mRingTrack.setColor(0x38FFFFFF);
            mRingTrack.setStyle(Paint.Style.STROKE);
            mRingDone.setColor(TvHomeLook.accent(context));
            mRingDone.setStyle(Paint.Style.STROKE);
            mRingDone.setStrokeCap(Paint.Cap.ROUND);
            mText.setColor(0xF0FFFFFF);
            mName.setColor(0xF0FFFFFF);
            mName.setFontFeatureSettings("tnum");
            mText.setFontFeatureSettings("tnum");
            mSoft.setColor(SOFT); // the notch is black in the light look too: not the theme's soft text
            mSoft.setFontFeatureSettings("tnum");
            size(LaternaData.notchSmall());
            setFocusable(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        /**
         * The notch's measures, normal or small. The notch is 60 deep, its content centred 25 down with the progress
         * line's band beneath; the small notch is flatter (46, content 19 down) and draws everything at four fifths. A
         * change takes effect at once, also while a video plays.
         */
        void size(boolean small) {
            if (mSmall != null && mSmall == small) {
                return;
            }
            mSmall = small;
            Context context = getContext();
            float f = small ? 0.8f : 1f;
            mHeight = TvHomeGlass.pxi(context, small ? 46 : 60);
            mMiddle = TvHomeGlass.px(context, small ? 19 : 25);
            mLineFoot = TvHomeGlass.px(context, small ? 5.5f : 7);
            mShoulder = TvHomeGlass.px(context, 18 * f);
            mCorner = TvHomeGlass.px(context, 26 * f);
            mPad = TvHomeGlass.px(context, 30 * f);
            mGap = TvHomeGlass.px(context, 14 * f);
            mSmallGap = TvHomeGlass.px(context, 6 * f);
            mLine = TvHomeGlass.px(context, small ? 2.5f : 3);
            mMaxTitle = TvHomeGlass.px(context, 820);
            mRing = TvHomeGlass.px(context, 30 * f);
            mDividerWidth = TvHomeGlass.px(context, 2);
            mDividerHalf = TvHomeGlass.px(context, 12 * f);
            mAvatarSize = TvHomeGlass.pxi(context, 34 * f);
            mRingTrack.setStrokeWidth(TvHomeGlass.px(context, 4 * f));
            mRingDone.setStrokeWidth(TvHomeGlass.px(context, 4 * f));
            int text = Math.round(28 * f);
            int soft = Math.round(24 * f);
            mText.setTypeface(TvHomeGlass.text(context, 700, text));
            mText.setTextSize(TvHomeGlass.px(context, text));
            mSoft.setTypeface(TvHomeGlass.text(context, 600, soft));
            mSoft.setTextSize(TvHomeGlass.px(context, soft));
            mName.setTypeface(TvHomeGlass.text(context, 700, soft));
            mName.setTextSize(TvHomeGlass.px(context, soft));
            mMaxName = TvHomeGlass.px(context, 360 * f);
            mCardAvatar = null; // taken again at the new size
            if (mCard != null) {
                avatarPicture();
            }
            mSymbol = symbol(context, R.drawable.tvhome_ic_chapters, TvHomeLook.accentLight(context), text);
            mSmallChapters = symbol(context, R.drawable.tvhome_ic_chapters, TvHomeLook.accentLight(context), soft);
            mThumb = symbol(context, R.drawable.tvhome_ic_thumb, SOFT, soft);
            if (mAvatar != null) {
                mAvatar.setBounds(0, 0, mAvatarSize, mAvatarSize);
            }
            mWidth = 0f;
            requestLayout();
            invalidate();
        }

        @Nullable
        private static Drawable symbol(Context context, int id, int color, int size) {
            Drawable symbol = ContextCompat.getDrawable(context, id);
            if (symbol != null) {
                symbol = symbol.mutate();
                symbol.setTint(color);
                int s = TvHomeGlass.pxi(context, size);
                symbol.setBounds(0, 0, s, s);
            }
            return symbol;
        }

        void time(String time) {
            if (!TextUtils.equals(time, mTime)) {
                mTime = time;
                changed();
            }
        }

        void date(@Nullable String date) {
            if (!TextUtils.equals(date, mDate)) {
                mDate = date;
                changed();
            }
        }

        void choose(int left, int right, boolean line, boolean date) {
            if (left != mLeft || right != mRight || line != mShowLine || date != mShowDate) {
                mLeft = left;
                mRight = right;
                mShowLine = line;
                mShowDate = date;
                changed();
                requestLayout();
            }
        }

        void avatar(@Nullable Drawable avatar) {
            mAvatar = avatar;
            if (avatar != null) {
                avatar.setBounds(0, 0, mAvatarSize, mAvatarSize);
            }
            changed();
        }

        void facts(@Nullable String timeLeft, @Nullable String ends, @Nullable String likes, @Nullable String chapter) {
            boolean same = TextUtils.equals(timeLeft, mTimeLeft) && TextUtils.equals(ends, mEnds)
                    && TextUtils.equals(likes, mLikes) && TextUtils.equals(chapter, mChapterText);
            if (!same) {
                mTimeLeft = timeLeft;
                mEnds = ends;
                mLikes = TextUtils.isEmpty(likes) ? null : likes;
                mChapterText = chapter;
                changed();
            }
        }

        /** What is shown changed: measured anew while the time shows, drawn anew always. */
        private void changed() {
            if (mShown == 0f) {
                float width = restWidth();
                if (Math.abs(width - mWidth) >= 1f) {
                    if (mBrowseTick != null && mWidth > 0f && isLaidOut() && TvHomeGlass.motion(getContext())) {
                        glide(width);
                    } else {
                        mWidth = 0f;
                        requestLayout();
                    }
                }
            }
            invalidate();
        }

        void progress(float progress) {
            if (Math.abs(progress - mProgress) > 0.0005f) {
                mProgress = progress;
                invalidate();
            }
        }

        void moment(String word, String title) {
            mWord = word;
            mTitle = title;
            removeCallbacks(mBack);
            show(true);
            postDelayed(mBack, MOMENT_MS);
        }

        /**
         * Makes this the overview's notch: [tick] runs once a second while it is on the screen, [focus] and [window] hear
         * where the focus goes, so the card's facts go when no card has it, and [gone] runs when its screen closes.
         */
        void browse(Runnable tick, android.view.ViewTreeObserver.OnGlobalFocusChangeListener focus,
                    android.view.ViewTreeObserver.OnWindowFocusChangeListener window, Runnable gone) {
            mBrowseTick = tick;
            mBrowseGone = gone;
            mFocusWatch = focus;
            mWindowWatch = window;
            if (isAttachedToWindow()) {
                removeCallbacks(mEverySecond);
                post(mEverySecond);
                watch(true);
            }
        }

        private void watch(boolean on) {
            android.view.ViewTreeObserver tree = getViewTreeObserver();
            if (!tree.isAlive()) {
                return;
            }
            if (mFocusWatch != null) {
                tree.removeOnGlobalFocusChangeListener(mFocusWatch);
                if (on) {
                    tree.addOnGlobalFocusChangeListener(mFocusWatch);
                }
            }
            if (mWindowWatch != null) {
                tree.removeOnWindowFocusChangeListener(mWindowWatch);
                if (on) {
                    tree.addOnWindowFocusChangeListener(mWindowWatch);
                }
            }
        }

        /** How long a card's facts stay, in seconds; 0 for as long as the card has the focus. Counts from the next card. */
        void hold(int seconds) {
            mHoldMs = Math.max(0, seconds) * 1000;
        }

        @Nullable
        String cardKey() {
            return mCardKey;
        }

        /**
         * What is said of the card with the focus ([key] its video's or channel's id); empty shows the base content, the
         * time (and the date). Once the facts show, they stay for the chosen time ({@link #hold}), then the base content
         * returns and stays until another card takes the focus.
         */
        void card(@Nullable String key, TvHomeNotchFacts.Shown shown) {
            if (!TextUtils.equals(key, mCardKey)) {
                removeCallbacks(mCardEnd);
                mCardDone = false;
                mCardHeld = false;
            }
            if (mCardDone) {
                return;
            }
            if (!shown.isEmpty() && !mCardHeld && mHoldMs > 0) {
                mCardHeld = true;
                postDelayed(mCardEnd, mHoldMs);
            }
            show(key, shown);
        }

        private void show(@Nullable String key, TvHomeNotchFacts.Shown shown) {
            mCardKey = key;
            mCard = shown;
            String subs = TvHomeNotchFacts.count(shown.subscribers);
            mSubs = subs != null ? getContext().getString(R.string.tvhome_notch_subs, subs) : shown.subscribers;
            mCardAvatar = null;
            avatarPicture();
            running(getContext());
            changed();
        }

        /** The channel's picture of the card, small and round, once it is loaded (TvHomeAvatars keeps it). */
        private void avatarPicture() {
            String url = mCard.avatarUrl;
            if (url == null) {
                return;
            }
            mCardAvatar = TvHomeAvatars.picture(getContext(), url, mAvatarSize, () -> {
                if (TextUtils.equals(url, mCard.avatarUrl)) {
                    mCardAvatar = TvHomeAvatars.picture(getContext(), url, mAvatarSize, null);
                    changed();
                }
            });
        }

        /** How long the live with the focus has run, in hours and minutes; checked each second, changes each minute. */
        void running(Context context) {
            String running = null;
            if (mCard.liveStartMs > 0) {
                int[] hm = TvHomeNotchFacts.running(System.currentTimeMillis() - mCard.liveStartMs);
                running = hm[0] > 0 ? context.getString(R.string.tvhome_notch_live_hours, hm[0], hm[1])
                        : context.getString(R.string.tvhome_notch_live_minutes, hm[1]);
            }
            if (!TextUtils.equals(running, mRunning)) {
                mRunning = running;
                changed();
            }
        }

        /** The width glides to the new one, so the notch does not jump as the focus moves over the cards. */
        private void glide(float to) {
            if (mGlide != null) {
                mGlide.cancel();
            }
            float from = mWidth;
            ValueAnimator glide = ValueAnimator.ofFloat(0f, 1f);
            glide.setDuration(TvHomeGlass.ms(getContext(), 240));
            glide.setInterpolator(TvHomeGlass.EASE_OUT);
            glide.addUpdateListener(a -> {
                mWidth = from + (to - from) * (float) a.getAnimatedValue();
                requestLayout();
                invalidate();
            });
            mGlide = glide;
            glide.start();
        }

        /**
         * The card's channel: its picture, its name and its subscribers, each where known and not on the card. Drawn
         * from [x] when [canvas] is given; returns the width either way, 0 when there is nothing.
         */
        private float cardChannel(@Nullable Canvas canvas, float x, float middle, float softBase, int alpha) {
            float start = x;
            if (mCardAvatar != null) {
                if (canvas != null) {
                    mPicture.setAlpha(alpha);
                    canvas.drawBitmap(mCardAvatar, x, middle - mCardAvatar.getHeight() / 2f, mPicture);
                }
                x += mCardAvatar.getWidth() + mGap;
            }
            if (mCard.name != null) {
                CharSequence name = TextUtils.ellipsize(mCard.name, mName, mMaxName, TextUtils.TruncateAt.END);
                if (canvas != null) {
                    mName.setAlpha(Math.round(240 * alpha / 255f));
                    canvas.drawText(name, 0, name.length(), x, softBase, mName);
                }
                x += mName.measureText(name, 0, name.length()) + mGap;
            }
            if (mSubs != null) {
                if (canvas != null) {
                    mSoft.setAlpha(alpha);
                    canvas.drawText(mSubs, x, softBase, mSoft);
                }
                x += mSoft.measureText(mSubs) + mGap;
            }
            return x > start ? x - start - mGap : 0f;
        }

        /** What the card does not say about its video: likes and dislikes, or a live's time and viewers. */
        private float cardDetails(@Nullable Canvas canvas, float x, float middle, float softBase, int alpha) {
            float start = x;
            if (mCard.likes != null && mThumb != null) {
                if (canvas != null) {
                    drawSymbol(canvas, mThumb, x, middle, alpha);
                    mSoft.setAlpha(alpha);
                    canvas.drawText(mCard.likes, x + mThumb.getBounds().width() + mSmallGap, softBase, mSoft);
                }
                x += mThumb.getBounds().width() + mSmallGap + mSoft.measureText(mCard.likes) + 2 * mGap;
            }
            if (mCard.dislikes != null && mThumb != null) {
                if (canvas != null) {
                    // The thumb turned over, as YouTube's dislike.
                    float half = mThumb.getBounds().width() / 2f;
                    canvas.save();
                    canvas.rotate(180, x + half, middle);
                    drawSymbol(canvas, mThumb, x, middle, alpha);
                    canvas.restore();
                    mSoft.setAlpha(alpha);
                    canvas.drawText(mCard.dislikes, x + mThumb.getBounds().width() + mSmallGap, softBase, mSoft);
                }
                x += mThumb.getBounds().width() + mSmallGap + mSoft.measureText(mCard.dislikes) + 2 * mGap;
            }
            if (mRunning != null) {
                if (canvas != null) {
                    mSoft.setAlpha(alpha);
                    canvas.drawText(mRunning, x, softBase, mSoft);
                }
                x += mSoft.measureText(mRunning) + 2 * mGap;
            }
            if (mCard.viewers != null) {
                if (canvas != null) {
                    mSoft.setAlpha(alpha);
                    canvas.drawText(mCard.viewers, x, softBase, mSoft);
                }
                x += mSoft.measureText(mCard.viewers) + 2 * mGap;
            }
            return x > start ? x - start - 2 * mGap : 0f;
        }

        /** How wide one of the things beside the time is; 0 when it has nothing to show. */
        private float partWidth(int item) {
            switch (item) {
                case LaternaData.NOTCH_CHANNEL:
                    return mAvatar != null ? mAvatar.getBounds().width() : 0f;
                case LaternaData.NOTCH_RING:
                    return mProgress >= 0f ? mRing : 0f;
                case LaternaData.NOTCH_TIME_LEFT:
                    return mTimeLeft != null ? mSoft.measureText(mTimeLeft) : 0f;
                case LaternaData.NOTCH_ENDS:
                    return mEnds != null ? mSoft.measureText(mEnds) : 0f;
                case LaternaData.NOTCH_CARD_CHANNEL:
                    return cardChannel(null, 0f, 0f, 0f, 0);
                case LaternaData.NOTCH_CARD_DETAILS:
                    return cardDetails(null, 0f, 0f, 0f, 0);
                case LaternaData.NOTCH_LIKES:
                    return mLikes != null && mThumb != null ? mThumb.getBounds().width() + mSmallGap + mSoft.measureText(mLikes) : 0f;
                case LaternaData.NOTCH_CHAPTER:
                    return mChapterText != null && mSmallChapters != null
                            ? mSmallChapters.getBounds().width() + mSmallGap + mSoft.measureText(mChapterText) : 0f;
                default:
                    return 0f;
            }
        }

        /** The width of the resting notch: the time and what stands beside it, each with a divider between. */
        private float restWidth() {
            float w = centreWidth() + 2 * mPad;
            float divider = 2 * mGap + mDividerWidth;
            float left = partWidth(mLeft);
            float right = partWidth(mRight);
            if (left > 0f) {
                w += left + divider;
            }
            if (right > 0f) {
                w += right + divider;
            }
            return w;
        }

        /** The time, and the date beside it when it is on. */
        private float centreWidth() {
            float w = mText.measureText(mTime);
            if (mShowDate && mDate != null) {
                w += mGap + mSoft.measureText(mDate);
            }
            return w;
        }

        private float momentWidth() {
            float w = 2 * mPad;
            if (mSymbol != null) {
                w += mSymbol.getBounds().width() + mGap;
            }
            if (mWord != null) {
                w += mSoft.measureText(mWord) + mGap;
            }
            if (mTitle != null) {
                w += Math.min(mMaxTitle, mText.measureText(mTitle));
            }
            return w;
        }

        private void show(boolean moment) {
            if (mRun != null) {
                mRun.cancel();
            }
            float fromShown = mShown;
            float toShown = moment ? 1f : 0f;
            float fromWidth = mWidth > 0 ? mWidth : restWidth();
            float toWidth = moment ? momentWidth() : restWidth();
            if (!TvHomeGlass.motion(getContext()) || !isLaidOut()) {
                mShown = toShown;
                mWidth = toWidth;
                requestLayout();
                invalidate();
                return;
            }
            ValueAnimator run = ValueAnimator.ofFloat(0f, 1f);
            run.setDuration(TvHomeGlass.ms(getContext(), 420));
            run.setInterpolator(TvHomeGlass.EASE_OUT);
            run.addUpdateListener(a -> {
                float f = (float) a.getAnimatedValue();
                mShown = fromShown + (toShown - fromShown) * f;
                mWidth = fromWidth + (toWidth - fromWidth) * f;
                requestLayout();
                invalidate();
            });
            mRun = run;
            run.start();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            if (mWidth <= 0f) {
                mWidth = mShown >= 1f ? momentWidth() : restWidth();
            }
            setMeasuredDimension(Math.round(mWidth + 2 * mShoulder), mHeight);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (mBrowseTick != null) {
                removeCallbacks(mEverySecond);
                post(mEverySecond);
                watch(true);
            }
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            removeCallbacks(mEverySecond);
            removeCallbacks(mCardEnd);
            watch(false);
            if (mBrowseGone != null) {
                mBrowseGone.run();
            }
            if (mGlide != null) {
                mGlide.cancel();
            }
            removeCallbacks(mBack);
            if (mRun != null) {
                mRun.cancel();
            }
            mShown = 0f;
            mWidth = 0f;
        }

        private boolean line() {
            return mShowLine && mProgress >= 0f;
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            float left = mShoulder;
            float right = w - mShoulder;
            // The tab with soft shoulders where it meets the edge, and round lower corners.
            mShape.reset();
            mShape.moveTo(0, 0);
            mShape.lineTo(w, 0);
            mArc.set(right, 0, right + 2 * mShoulder, 2 * mShoulder);
            mShape.arcTo(mArc, 270, -90, false);
            mShape.lineTo(right, h - mCorner);
            mArc.set(right - 2 * mCorner, h - 2 * mCorner, right, h);
            mShape.arcTo(mArc, 0, 90, false);
            mShape.lineTo(left + mCorner, h);
            mArc.set(left, h - 2 * mCorner, left + 2 * mCorner, h);
            mShape.arcTo(mArc, 90, 90, false);
            mShape.lineTo(left, mShoulder);
            mArc.set(left - 2 * mShoulder, 0, left, 2 * mShoulder);
            mShape.arcTo(mArc, 0, -90, false);
            mShape.close();
            canvas.drawPath(mShape, mFill);

            canvas.save();
            canvas.clipRect(left, 0, right, h);
            // The notch is 60 deep and the content centred 25 down: 8 between the picture (34) and the line's band, with
            // or without the line. Small, it is 46 deep and the content centred 19 down: 5 between the picture (27) and the band.
            float middle = mMiddle;
            float base = middle - (mText.descent() + mText.ascent()) / 2;
            float softBase = middle - (mSoft.descent() + mSoft.ascent()) / 2;
            if (mShown < 1f) {
                int alpha = Math.round(255 * (1f - mShown));
                float total = restWidth() - 2 * mPad;
                float x = (left + right) / 2 - total / 2;
                float divider = mDividerWidth;
                float dividerHalf = mDividerHalf;
                float lw = partWidth(mLeft);
                if (lw > 0f) {
                    drawPart(canvas, mLeft, x, middle, softBase, alpha);
                    x += lw + mGap;
                    mDivider.setAlpha(Math.round(0x2E * (1f - mShown)));
                    canvas.drawRect(x, middle - dividerHalf, x + divider, middle + dividerHalf, mDivider);
                    x += divider + mGap;
                }
                mText.setAlpha(Math.round(240 * (1f - mShown)));
                canvas.drawText(mTime, x, base, mText);
                x += mText.measureText(mTime);
                if (mShowDate && mDate != null) {
                    x += mGap;
                    mSoft.setAlpha(alpha);
                    canvas.drawText(mDate, x, softBase, mSoft);
                    x += mSoft.measureText(mDate);
                }
                float rw = partWidth(mRight);
                if (rw > 0f) {
                    x += mGap;
                    mDivider.setAlpha(Math.round(0x2E * (1f - mShown)));
                    canvas.drawRect(x, middle - dividerHalf, x + divider, middle + dividerHalf, mDivider);
                    x += divider + mGap;
                    drawPart(canvas, mRight, x, middle, softBase, alpha);
                }
            }
            if (mShown > 0f) {
                int alpha = Math.round(255 * mShown);
                float x = left + mPad;
                if (mSymbol != null) {
                    canvas.save();
                    canvas.translate(x, middle - mSymbol.getBounds().height() / 2f);
                    mSymbol.setAlpha(alpha);
                    mSymbol.draw(canvas);
                    canvas.restore();
                    x += mSymbol.getBounds().width() + mGap;
                }
                if (mWord != null) {
                    mSoft.setAlpha(alpha);
                    canvas.drawText(mWord, x, softBase, mSoft);
                    x += mSoft.measureText(mWord) + mGap;
                }
                if (mTitle != null) {
                    mText.setAlpha(alpha);
                    CharSequence fit = TextUtils.ellipsize(mTitle, mText, Math.max(0f, right - mPad - x), TextUtils.TruncateAt.END);
                    canvas.drawText(fit, 0, fit.length(), x, base, mText);
                }
            }
            canvas.restore();
            mText.setAlpha(240);
            mSoft.setAlpha(255);
            if (line()) {
                float from = left + mCorner;
                float to = right - mCorner;
                float y = h - mLineFoot;
                float r = mLine / 2;
                canvas.drawRoundRect(from, y - mLine, to, y, r, r, mTrack);
                if (mProgress > 0f) {
                    canvas.drawRoundRect(from, y - mLine, from + (to - from) * mProgress, y, r, r, mDone);
                }
            }
        }

        /** One of the things beside the time, from [x], centred on [middle]. */
        private void drawPart(Canvas canvas, int item, float x, float middle, float softBase, int alpha) {
            switch (item) {
                case LaternaData.NOTCH_CHANNEL:
                    if (mAvatar != null) {
                        canvas.save();
                        canvas.translate(x, middle - mAvatar.getBounds().height() / 2f);
                        mAvatar.setAlpha(alpha);
                        mAvatar.draw(canvas);
                        canvas.restore();
                    }
                    break;
                case LaternaData.NOTCH_RING: {
                    float stroke = mRingTrack.getStrokeWidth();
                    mArc.set(x + stroke / 2, middle - mRing / 2 + stroke / 2, x + mRing - stroke / 2, middle + mRing / 2 - stroke / 2);
                    mRingTrack.setAlpha(Math.round(0x38 * alpha / 255f));
                    mRingDone.setAlpha(alpha);
                    canvas.drawArc(mArc, 0, 360, false, mRingTrack);
                    if (mProgress > 0f) {
                        canvas.drawArc(mArc, -90, 360 * mProgress, false, mRingDone);
                    }
                    break;
                }
                case LaternaData.NOTCH_TIME_LEFT:
                    if (mTimeLeft != null) {
                        mSoft.setAlpha(alpha);
                        canvas.drawText(mTimeLeft, x, softBase, mSoft);
                    }
                    break;
                case LaternaData.NOTCH_ENDS:
                    if (mEnds != null) {
                        mSoft.setAlpha(alpha);
                        canvas.drawText(mEnds, x, softBase, mSoft);
                    }
                    break;
                case LaternaData.NOTCH_CARD_CHANNEL:
                    cardChannel(canvas, x, middle, softBase, alpha);
                    break;
                case LaternaData.NOTCH_CARD_DETAILS:
                    cardDetails(canvas, x, middle, softBase, alpha);
                    break;
                case LaternaData.NOTCH_LIKES:
                    if (mLikes != null && mThumb != null) {
                        drawSymbol(canvas, mThumb, x, middle, alpha);
                        mSoft.setAlpha(alpha);
                        canvas.drawText(mLikes, x + mThumb.getBounds().width() + mSmallGap, softBase, mSoft);
                    }
                    break;
                case LaternaData.NOTCH_CHAPTER:
                    if (mChapterText != null && mSmallChapters != null) {
                        drawSymbol(canvas, mSmallChapters, x, middle, alpha);
                        mSoft.setAlpha(alpha);
                        canvas.drawText(mChapterText, x + mSmallChapters.getBounds().width() + mSmallGap, softBase, mSoft);
                    }
                    break;
                default:
                    break;
            }
        }

        private static void drawSymbol(Canvas canvas, Drawable symbol, float x, float middle, int alpha) {
            canvas.save();
            canvas.translate(x, middle - symbol.getBounds().height() / 2f);
            symbol.setAlpha(alpha);
            symbol.draw(canvas);
            canvas.restore();
        }
    }
}
