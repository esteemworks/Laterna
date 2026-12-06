package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.liskovsoft.mediaserviceinterfaces.ServiceManager;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Playlist;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.RowLook;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.utils.LaternaFamily;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * The bell's sheet (design: Notifications, M1 to M5). Every state has a face and one thing to do, nothing opens empty:
 * <ul>
 * <li>an update for Laterna waits: its row comes first, Install;</li>
 * <li>notifications: the new ones under New with their count, the rest under Earlier, each row with its thumbnail,
 * channel and time; OK plays, holding OK offers Play, Add to queue and Hide;</li>
 * <li>signed out: a notice that YouTube sends them only to an account, and Sign in;</li>
 * <li>none: a notice "Nothing new" with when it was checked, and Check again;</li>
 * <li>did not load: a notice, and Try again.</li>
 * </ul>
 * The bell is lit while its sheet is open and has a point while something waits: an update, or notifications newer
 * than the ones last seen in the sheet.
 */
public final class TvHomeNotifications {
    /** A sheet checks again when its last check is older than this; the bell checks on its own at most this often. */
    private static final long FRESH_MS = 15 * 60 * 1000;
    private static final String PREFS = "tvhome_notifications";
    private static final String SEEN = "seen";
    /** The thumbnail of a row, in the design's px. */
    private static final int THUMB_W = 192;
    private static final int THUMB_H = 108;

    @Nullable
    private static List<MediaItem> sItems;
    private static boolean sFailed;
    private static long sCheckedAt;
    private static boolean sLoading;
    @Nullable
    private static Runnable sShown;

    private TvHomeNotifications() {
    }

    /** What shows the bell's point; run again whenever an update or new notifications are found. */
    public static void watch(Context context, Runnable shown) {
        sShown = shown;
        LaternaFamily.onWaiting(shown);
        shown.run();
        // The bell knows of new notifications before the sheet is opened.
        if (signed() && (sCheckedAt == 0 || System.currentTimeMillis() - sCheckedAt > FRESH_MS)) {
            load(context.getApplicationContext(), null);
        }
    }

    /** Whether the bell has its point: an update waits, or there are notifications newer than the ones last seen. */
    public static boolean pointed(Context context) {
        if (LaternaFamily.waiting() != null) {
            return true;
        }
        List<MediaItem> items = sItems;
        if (items == null || items.isEmpty() || !signed()) {
            return false;
        }
        return !key(items.get(0)).equals(prefs(context).getString(SEEN, null));
    }

    /** The bell was pressed: its sheet, after a fresh check if the last one is old. */
    public static void open(View bell) {
        Context context = bell.getContext();
        if (signed() && (sItems == null && !sFailed || System.currentTimeMillis() - sCheckedAt > FRESH_MS)) {
            load(context, () -> show(bell));
            return;
        }
        show(bell);
    }

    private static boolean signed() {
        return YouTubeServiceManager.instance().getSignInService().isSigned();
    }

    private static void load(Context context, @Nullable Runnable then) {
        if (sLoading && then == null) {
            return;
        }
        sLoading = true;
        ServiceManager youTube = YouTubeServiceManager.instance();
        RxHelper.execute(youTube.getNotificationsService().getNotificationItemsObserve(), group -> {
            sItems = items(group);
            sFailed = false;
        }, error -> {
            sFailed = sItems == null;
            done(context, then);
        }, () -> done(context, then));
    }

    private static void done(Context context, @Nullable Runnable then) {
        if (!sLoading) {
            return; // the error and the end both report: once is enough
        }
        sLoading = false;
        sCheckedAt = System.currentTimeMillis();
        if (sShown != null) {
            sShown.run();
        }
        if (then != null) {
            then.run();
        }
    }

    private static List<MediaItem> items(@Nullable MediaGroup group) {
        List<MediaItem> items = new ArrayList<>();
        if (group != null && group.getMediaItems() != null) {
            for (MediaItem item : group.getMediaItems()) {
                if (item != null && item.getTitle() != null) {
                    items.add(item);
                }
            }
        }
        return items;
    }

    private static void show(View bell) {
        Context context = bell.getContext();
        AppDialogPresenter dialog = AppDialogPresenter.instance(context);
        String waiting = LaternaFamily.waiting();
        if (waiting != null) {
            dialog.appendSingleButton(UiOptionItem.from(context.getString(R.string.laterna_update_ready, waiting), option -> {
                dialog.closeDialog();
                LaternaFamily.offerWaiting(context);
            }, false, new Look(icon(context, R.drawable.tvhome_ic_lantern), context.getString(R.string.tvhome_notif_update_words),
                    context.getString(R.string.tvhome_notif_install))));
        }
        if (!signed()) {
            notice(dialog, context, R.drawable.tvhome_ic_bell, R.string.tvhome_notif_signin, context.getString(R.string.tvhome_notif_signin_words));
            dialog.appendSingleButton(UiOptionItem.from(context.getString(R.string.tvhome_notif_signin_button), option -> {
                dialog.closeDialog();
                SignInPresenter.instance(context).start();
            }, false, new Look(icon(context, R.drawable.tvhome_ic_account), null, null)));
        } else if (sFailed) {
            notice(dialog, context, R.drawable.tvhome_ic_retry, R.string.tvhome_notif_failed, context.getString(R.string.tvhome_notif_failed_words));
            dialog.appendSingleButton(UiOptionItem.from(context.getString(R.string.tvhome_notif_retry), option -> again(bell),
                    false, new Look(icon(context, R.drawable.tvhome_ic_retry), null, null)));
        } else if (sItems == null || sItems.isEmpty()) {
            String checked = context.getString(R.string.tvhome_notif_checked,
                    android.text.format.DateFormat.getTimeFormat(context).format(new Date(sCheckedAt)));
            notice(dialog, context, R.drawable.tvhome_ic_bell, R.string.tvhome_notif_empty,
                    context.getString(R.string.tvhome_notif_empty_words) + "\n" + checked);
            dialog.appendSingleButton(UiOptionItem.from(context.getString(R.string.tvhome_notif_check), option -> again(bell),
                    false, new Look(icon(context, R.drawable.tvhome_ic_retry), null, null)));
        } else {
            list(dialog, bell, sItems);
        }
        TvHomeLook.barTileLit(bell, true);
        dialog.showDialog(context.getString(R.string.header_notifications), () -> TvHomeLook.barTileLit(bell, false));
    }

    /** Checks again and shows the sheet anew with what came back. */
    private static void again(View bell) {
        AppDialogPresenter.instance(bell.getContext()).closeDialog();
        load(bell.getContext(), () -> show(bell));
    }

    /** The notifications: the new ones under New with their count, the rest under Earlier; all seen from now on. */
    private static void list(AppDialogPresenter dialog, View bell, List<MediaItem> items) {
        Context context = bell.getContext();
        SharedPreferences prefs = prefs(context);
        String seen = prefs.getString(SEEN, null);
        int fresh = 0;
        if (seen != null) {
            while (fresh < items.size() && !key(items.get(fresh)).equals(seen)) {
                fresh++;
            }
            if (fresh == items.size()) {
                fresh = 0; // the last seen one is gone from the list: no line to draw
            }
        }
        for (int i = 0; i < items.size(); i++) {
            if (fresh > 0 && i == 0) {
                dialog.appendCategory(OptionCategory.header(context.getString(R.string.tvhome_notif_count, fresh)));
            }
            if (fresh > 0 && i == fresh) {
                dialog.appendCategory(OptionCategory.header(context.getString(R.string.tvhome_notif_earlier)));
            }
            row(dialog, bell, items.get(i));
        }
        prefs.edit().putString(SEEN, key(items.get(0))).apply();
        if (sShown != null) {
            sShown.run();
        }
    }

    private static void row(AppDialogPresenter dialog, View bell, MediaItem item) {
        Context context = bell.getContext();
        Thumb thumb = new Thumb(context, item.getCardImageUrl());
        Runnable held = () -> menu(bell, item);
        dialog.appendSingleButton(UiOptionItem.from(item.getTitle(), option -> {
            dialog.closeDialog();
            PlaybackPresenter.instance(context).openVideo(Video.from(item));
        }, false, new Look(thumb, words(item.getSecondTitle()), null, held)));
    }

    /** Holding OK on a notification: Play, Add to queue, Hide; a page of its own over the sheet. */
    private static void menu(View bell, MediaItem item) {
        Context context = bell.getContext();
        AppDialogPresenter dialog = AppDialogPresenter.instance(context);
        dialog.appendSingleButton(UiOptionItem.from(context.getString(R.string.tvhome_notif_play), option -> {
            dialog.closeDialog();
            PlaybackPresenter.instance(context).openVideo(Video.from(item));
        }, false, new Look(icon(context, R.drawable.tvhome_ic_play), null, null)));
        dialog.appendSingleButton(UiOptionItem.from(context.getString(R.string.tvhome_notif_queue), option -> {
            Video video = Video.from(item);
            video.fromQueue = true;
            Playlist.instance().add(video);
            MessageHelpers.showMessage(context, context.getString(R.string.added_to_playback_queue));
            dialog.goBack();
        }, false, new Look(icon(context, R.drawable.tvhome_ic_queue), null, null)));
        dialog.appendSingleButton(UiOptionItem.from(context.getString(R.string.tvhome_notif_hide), option -> {
            RxHelper.execute(YouTubeServiceManager.instance().getNotificationsService().hideNotificationObserve(item));
            if (sItems != null) {
                sItems.remove(item);
            }
            dialog.closeDialog();
            show(bell);
        }, false, new Look(icon(context, R.drawable.tvhome_ic_hide), null, null)));
        dialog.showDialog(item.getTitle());
    }

    private static void notice(AppDialogPresenter dialog, Context context, int icon, int title, CharSequence words) {
        dialog.appendSingleButton(UiOptionItem.from(context.getString(title), option -> {
        }, false, new Notice(icon(context, icon), words)));
    }

    /** The channel and the time under a notification's title, without SmartTube's dots between them. */
    @Nullable
    static CharSequence words(@Nullable CharSequence second) {
        if (second == null) {
            return null;
        }
        String[] parts = second.toString().split("\\s*[\u2022\u00B7]\\s*");
        StringBuilder words = new StringBuilder();
        for (String part : parts) {
            if (part.trim().isEmpty()) {
                continue;
            }
            if (words.length() > 0) {
                words.append(", ");
            }
            words.append(part.trim());
        }
        return words.length() > 0 ? words.toString() : null;
    }

    private static String key(MediaItem item) {
        return item.getVideoId() != null ? item.getVideoId() : String.valueOf(item.getTitle());
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @Nullable
    private static Drawable icon(Context context, int id) {
        return ContextCompat.getDrawable(context, id);
    }

    /** A row of the sheet: its picture, the words under the name, the value at the right; no chevron. */
    private static final class Look extends RowLook {
        @Nullable
        private final Object mPicture;
        @Nullable
        private final CharSequence mWords;
        @Nullable
        private final Runnable mHeld;

        Look(@Nullable Object picture, @Nullable CharSequence words, @Nullable CharSequence value) {
            this(picture, words, value, null);
        }

        Look(@Nullable Object picture, @Nullable CharSequence words, @Nullable CharSequence value, @Nullable Runnable held) {
            super(0, value);
            mPicture = picture;
            mWords = words;
            mHeld = held;
        }

        @Nullable
        @Override
        public Object picture() {
            return mPicture;
        }

        @Nullable
        @Override
        public CharSequence words() {
            return mWords;
        }

        @Override
        public boolean leadsOn() {
            return false;
        }

        @Nullable
        @Override
        public int[] pictureSize() {
            return mPicture instanceof Thumb ? new int[] {THUMB_W, THUMB_H} : null;
        }

        @Nullable
        @Override
        public Runnable held() {
            return mHeld;
        }
    }

    /** A state with nothing to list: the symbol in its disc, the name and the words centred. */
    private static final class Notice extends RowLook {
        @Nullable
        private final Drawable mPicture;
        private final CharSequence mWords;

        Notice(@Nullable Drawable picture, CharSequence words) {
            super(0, null);
            mPicture = picture;
            mWords = words;
        }

        @Nullable
        @Override
        public Object picture() {
            return mPicture;
        }

        @Nullable
        @Override
        public CharSequence words() {
            return mWords;
        }

        @Override
        public boolean notice() {
            return true;
        }
    }

    /** A notification's thumbnail: a quiet plate until the picture has come, then the picture, cropped to fill. */
    static final class Thumb extends Drawable {
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint mPlate = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int mWidth;
        private final int mHeight;
        @Nullable
        private Bitmap mBitmap;
        private final Rect mSource = new Rect();

        Thumb(Context context, @Nullable String url) {
            mWidth = TvHomeGlass.pxi(context, THUMB_W);
            mHeight = TvHomeGlass.pxi(context, THUMB_H);
            if (url == null) {
                return;
            }
            Glide.with(context.getApplicationContext()).asBitmap().load(url).into(new CustomTarget<Bitmap>(mWidth, mHeight) {
                @Override
                public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                    mBitmap = resource;
                    invalidateSelf();
                }

                @Override
                public void onLoadCleared(@Nullable Drawable placeholder) {
                    mBitmap = null;
                }
            });
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect bounds = getBounds();
            Bitmap bitmap = mBitmap;
            if (bitmap == null || bitmap.isRecycled()) {
                mPlate.setColor(0x14FFFFFF);
                canvas.drawRect(bounds, mPlate);
                return;
            }
            // Cropped to fill: the middle of the picture in the shape of the bounds.
            float scale = Math.max(bounds.width() / (float) bitmap.getWidth(), bounds.height() / (float) bitmap.getHeight());
            int w = Math.round(bounds.width() / scale);
            int h = Math.round(bounds.height() / scale);
            int x = (bitmap.getWidth() - w) / 2;
            int y = (bitmap.getHeight() - h) / 2;
            mSource.set(x, y, x + w, y + h);
            canvas.drawBitmap(bitmap, mSource, bounds, mPaint);
        }

        @Override
        public int getIntrinsicWidth() {
            return mWidth;
        }

        @Override
        public int getIntrinsicHeight() {
            return mHeight;
        }

        @Override
        public void setAlpha(int alpha) {
            mPaint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            mPaint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
