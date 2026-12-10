package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Outline;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.VideoMenuPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;

/**
 * The head of a video's menu (design: Round 4, R3): what the menu is about, instead of the title alone. The video's
 * picture at the left, its title, the channel with its picture, and views and age. Only for the menu of a video; its
 * other sheets (a playlist to save to) keep their plain title.
 */
public final class TvHomeMenuHead {
    private TvHomeMenuHead() {
    }

    public static void video(@Nullable View view, @Nullable CharSequence title) {
        View frame = view != null ? view.findViewById(R.id.main_frame) : null;
        if (!(frame instanceof LinearLayout) || title == null || !TvHomeLook.isOn(frame.getContext())
                || frame.findViewById(R.id.tvhome_menu_head) != null) {
            return;
        }
        Video video = VideoMenuPresenter.sVideoHolder.get();
        if (video == null || video.isChannel() || !TextUtils.equals(title, video.getTitle()) || TextUtils.isEmpty(video.getTitle())) {
            return;
        }
        Context c = frame.getContext();
        LinearLayout head = new LinearLayout(c);
        head.setId(R.id.tvhome_menu_head);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.TOP);
        // 40 on every side but the foot, as the sheet keeps its rows: the picture stood 8 under the top edge and 40 from the side
        // (Leon, 10.12.2026: "komplett unbalanced").
        head.setPaddingRelative(TvHomeGlass.pxi(c, 40), TvHomeGlass.pxi(c, 40), TvHomeGlass.pxi(c, 40), TvHomeGlass.pxi(c, 24));

        ImageView picture = new ImageView(c);
        picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        float radius = TvHomeGlass.px(c, 20);
        picture.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius);
            }
        });
        picture.setClipToOutline(true);
        picture.setBackgroundColor(TvHomeGlass.of(c).layer);
        head.addView(picture, new LinearLayout.LayoutParams(TvHomeGlass.pxi(c, 240), TvHomeGlass.pxi(c, 135)));
        String url = video.getCardImageUrl();
        if (!TextUtils.isEmpty(url)) {
            Glide.with(c).load(url).centerCrop().into(picture);
        }

        LinearLayout words = new LinearLayout(c);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView name = text(c, video.getTitle(), 800, 30, R.color.tvhome_text);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setLineSpacing(TvHomeGlass.px(c, 2), 1f);
        words.addView(name);

        List<String> parts = parts(video.getSecondTitle());
        String author = video.getAuthor();
        if (TextUtils.isEmpty(author) && !parts.isEmpty()) {
            author = parts.get(0);
        }
        if (!parts.isEmpty() && author != null && parts.get(0).equalsIgnoreCase(author.trim())) {
            parts.remove(0);
        }
        if (!TextUtils.isEmpty(author)) {
            LinearLayout channel = new LinearLayout(c);
            channel.setOrientation(LinearLayout.HORIZONTAL);
            channel.setGravity(Gravity.CENTER_VERTICAL);
            ImageView avatar = new ImageView(c);
            int size = TvHomeGlass.pxi(c, 30);
            String avatarUrl = TvHomeAvatars.url(c, video.channelId, author);
            Bitmap round = TvHomeAvatars.picture(c, avatarUrl, size, () -> {
                Bitmap later = TvHomeAvatars.picture(c, avatarUrl, size, null);
                if (later != null) {
                    avatar.setImageBitmap(later);
                    avatar.setVisibility(View.VISIBLE);
                }
            });
            avatar.setImageBitmap(round);
            avatar.setVisibility(round != null ? View.VISIBLE : View.GONE);
            LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(size, size);
            avatarParams.setMarginEnd(TvHomeGlass.pxi(c, 10));
            channel.addView(avatar, avatarParams);
            TextView who = text(c, author, 600, 26, 0);
            who.setTextColor(TvHomeLook.accentLight(c));
            who.setSingleLine(true);
            who.setEllipsize(TextUtils.TruncateAt.END);
            channel.addView(who);
            LinearLayout.LayoutParams channelParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            channelParams.topMargin = TvHomeGlass.pxi(c, 10);
            words.addView(channel, channelParams);
        }
        if (!parts.isEmpty()) {
            TextView facts = text(c, TextUtils.join(", ", parts), 600, 22, R.color.tvhome_text_soft);
            facts.setSingleLine(true);
            facts.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams factsParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            factsParams.topMargin = TvHomeGlass.pxi(c, 6);
            words.addView(facts, factsParams);
        }
        LinearLayout.LayoutParams wordsParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        wordsParams.setMarginStart(TvHomeGlass.pxi(c, 24));
        head.addView(words, wordsParams);

        // The head says what the menu is about: the sheet's own title would say it twice.
        View titleBox = view.findViewById(R.id.decor_title_container);
        if (titleBox != null) {
            titleBox.setVisibility(View.GONE);
        }
        ((LinearLayout) frame).addView(head, Math.min(1, ((LinearLayout) frame).getChildCount()), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    /** The facts YouTube gives below a title, without the dots between them. */
    static List<String> parts(@Nullable CharSequence second) {
        List<String> kept = new ArrayList<>();
        if (second != null) {
            for (String part : second.toString().split(TvHomeLook.META_PARTS)) {
                if (!part.trim().isEmpty()) {
                    kept.add(part.trim());
                }
            }
        }
        return kept;
    }

    private static TextView text(Context c, CharSequence words, int weight, int px, int color) {
        TextView text = new TextView(c);
        text.setText(words);
        text.setTypeface(TvHomeGlass.text(c, weight, px));
        text.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(c, px));
        text.setIncludeFontPadding(false);
        if (color != 0) {
            text.setTextColor(ContextCompat.getColor(c, color));
        }
        return text;
    }
}
