package com.liskovsoft.smartyoutubetv2.tv.util;

import android.animation.ValueAnimator;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.leanback.app.BrowseSupportFragment;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The head of a page while its rows scroll (design "Kopf beim Scrollen", 04.12.2026): it shrinks instead of going.
 * The title stands small without the app's name, the bar at the top right at 80 percent, and the glass moves 124 up,
 * so almost half a row more fits on the screen. One soft motion both ways.
 */
public final class TvHomeHeader {
    /** How far the glass moves up, in design px. */
    private static final int GLASS_UP = 124;
    private static final float TITLE_SMALL = 0.5f;
    private static final float BAR_SMALL = 0.8f;
    /** The bar a little higher, so its middle stands by the small title's. */
    private static final int BAR_UP = 6;
    private static final int MOTION_MS = 300;
    /** How long the app's name takes to come back beside the title. */
    private static final int NAME_MS = 320;

    private TvHomeHeader() {
    }

    /**
     * Leanback hides the title once the focus leaves the first row and shows it on the way back: here the head shrinks
     * and grows instead. False where the look is off: then Leanback does as before.
     */
    public static boolean show(BrowseSupportFragment browse, boolean show) {
        View title = browse.getTitleView();
        View root = browse.getView();
        if (title == null || root == null || !TvHomeLook.isOn(title.getContext())) {
            return false;
        }
        title.setTag(R.id.tvhome_header_small, show ? null : Boolean.TRUE);
        if (title.getVisibility() != View.VISIBLE) {
            title.setVisibility(View.VISIBLE);
        }
        if (TvHomeSearch.isOpen(root)) {
            return true; // the search keeps the full head; it comes back to this when it closes
        }
        go(browse, show ? 0f : 1f, true);
        return true;
    }

    /** The full head at once, the page's wish kept: the search opens. */
    static void full(BrowseSupportFragment browse) {
        go(browse, 0f, false);
    }

    /** Back to what the page wants, after the search. */
    static void restore(BrowseSupportFragment browse) {
        View title = browse.getTitleView();
        if (title != null) {
            go(browse, title.getTag(R.id.tvhome_header_small) != null ? 1f : 0f, true);
        }
    }

    /** True while the head is small or shrinking: the title keeps the section's name alone. */
    static boolean isSmall(View section) {
        return section.getTag(R.id.tvhome_header_small) != null;
    }

    private static void go(BrowseSupportFragment browse, float to, boolean animate) {
        View title = browse.getTitleView();
        View root = browse.getView();
        if (title == null || root == null) {
            return;
        }
        Object running = title.getTag(R.id.tvhome_header_motion);
        if (running instanceof ValueAnimator) {
            ((ValueAnimator) running).cancel();
            title.setTag(R.id.tvhome_header_motion, null);
        }
        Object at = title.getTag(R.id.tvhome_header_level);
        float from = at instanceof Float ? (Float) at : 0f;
        if (from == to) {
            return;
        }
        Context context = title.getContext();
        View frame = root.findViewById(R.id.scale_frame);
        TextView section = title.findViewById(R.id.tvhome_section_title);
        if (to > 0f) {
            // Room below for what the glass shows once it has moved up: the page reaches as far past the screen.
            room(frame, TvHomeGlass.pxi(context, GLASS_UP));
            name(section, true);
        }
        if (!animate || !TvHomeGlass.motion(context)) {
            level(title, frame, to);
            settle(frame, section, to);
            return;
        }
        ValueAnimator motion = ValueAnimator.ofFloat(from, to);
        motion.setDuration(TvHomeGlass.ms(context, MOTION_MS));
        motion.setInterpolator(new android.view.animation.PathInterpolator(0.4f, 0f, 0.2f, 1f));
        motion.addUpdateListener(a -> level(title, frame, (float) a.getAnimatedValue()));
        motion.addListener(new android.animation.AnimatorListenerAdapter() {
            private boolean mCancelled;

            @Override
            public void onAnimationCancel(android.animation.Animator animation) {
                mCancelled = true;
            }

            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                title.setTag(R.id.tvhome_header_motion, null);
                if (!mCancelled) {
                    settle(frame, section, to);
                }
            }
        });
        title.setTag(R.id.tvhome_header_motion, motion);
        motion.start();
    }

    /** [level] 0: the full head, 1: the small one. */
    private static void level(View title, View frame, float level) {
        Context context = title.getContext();
        title.setTag(R.id.tvhome_header_level, level);
        View section = title.findViewById(R.id.tvhome_section_title);
        if (section != null) {
            float scale = 1f + (TITLE_SMALL - 1f) * level;
            section.setPivotX(section.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? section.getWidth() : 0f);
            section.setPivotY(0f);
            section.setScaleX(scale);
            section.setScaleY(scale);
        }
        View bar = title.findViewById(R.id.tvhome_top_right);
        if (bar != null) {
            float scale = 1f + (BAR_SMALL - 1f) * level;
            bar.setPivotX(bar.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? 0f : bar.getWidth());
            bar.setPivotY(0f);
            bar.setScaleX(scale);
            bar.setScaleY(scale);
            bar.setTranslationY(-TvHomeGlass.px(context, BAR_UP) * level);
        }
        if (frame != null) {
            frame.setTranslationY(-TvHomeGlass.px(context, GLASS_UP) * level);
        }
    }

    /** At rest: the full head gives back the room below and the app's name beside the title. */
    private static void settle(View frame, TextView section, float level) {
        if (level == 0f) {
            room(frame, 0);
            name(section, false);
        }
    }

    private static void room(View frame, int below) {
        if (frame == null || frame.getLayoutParams() == null || !(frame.getParent() instanceof View)) {
            return;
        }
        // Leanback's dock measures its child without margins: a height of its own, as much taller as needed.
        int dock = ((View) frame.getParent()).getHeight();
        int height = below > 0 && dock > 0 ? dock + below : ViewGroup.LayoutParams.MATCH_PARENT;
        ViewGroup.LayoutParams params = frame.getLayoutParams();
        if (params.height != height) {
            params.height = height;
            frame.setLayoutParams(params);
        }
    }

    /** The small title is the section's name alone; the full one names the app beside it again. */
    private static void name(TextView section, boolean small) {
        if (section == null || isSmall(section) == small) {
            return;
        }
        CharSequence text = section.getText();
        if (small) {
            section.setTag(R.id.tvhome_header_small, text);
            String app = section.getContext().getApplicationInfo().loadLabel(section.getContext().getPackageManager()).toString();
            int cut = text.toString().lastIndexOf(" " + app);
            section.setText(cut > 0 ? text.subSequence(0, cut).toString() : text.toString());
        } else {
            CharSequence full = (CharSequence) section.getTag(R.id.tvhome_header_small);
            section.setTag(R.id.tvhome_header_small, null);
            String now = section.getText().toString();
            if (full != null && full.toString().startsWith(now + " ")) {
                section.setText(full);
            } else {
                TvHomeLook.sectionTitle((View) section.getParent(), now);
            }
            appear(section);
        }
    }

    /** The app's name comes back softly beside the title, not at once (Leon, 10.12.2026). */
    private static void appear(TextView section) {
        CharSequence text = section.getText();
        if (!(text instanceof android.text.Spanned)) {
            return;
        }
        TvHomeLook.AppName[] names = ((android.text.Spanned) text).getSpans(0, text.length(), TvHomeLook.AppName.class);
        if (names.length == 0) {
            return;
        }
        TvHomeLook.AppName name = names[0];
        name.setAlpha(0f);
        section.invalidate();
        ValueAnimator fade = ValueAnimator.ofFloat(0f, 1f);
        fade.setDuration(TvHomeGlass.ms(section.getContext(), NAME_MS));
        fade.setInterpolator(new android.view.animation.PathInterpolator(0.2f, 0f, 0f, 1f));
        fade.addUpdateListener(a -> {
            name.setAlpha((float) a.getAnimatedValue());
            section.invalidate();
        });
        fade.start();
    }
}
