package com.liskovsoft.smartyoutubetv2.tv.ui.dialogs;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.preference.CheckBoxPreference;
import androidx.preference.ListPreference;
import androidx.preference.MultiSelectListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.RowLook;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.TvHomeGlass;
import com.liskovsoft.smartyoutubetv2.tv.util.TvHomeLook;

/**
 * The rows of the settings sheet as in the design (Settings), while Laterna's look is on: an icon, the name, at the
 * right the current value with a chevron for a row that leads on, or a switch for one that turns something on and off.
 * The rows are SmartTube's own preferences; only how they show changes.
 */
public final class TvHomePreferences {
    private TvHomePreferences() {
    }

    /** A row of SmartTube's own that opens a list (Support SmartTube, a description): the chevron says so. */
    public static void leadsOn(@NonNull PreferenceViewHolder holder) {
        if (TvHomeLook.isOn(holder.itemView.getContext())) {
            trail(holder, null, true);
        }
    }

    /** A row that opens a page or runs an action, or one of a choice (a color of Laterna's accent page). */
    static final class Row extends Preference {
        @Nullable
        private final RowLook mLook;

        Row(Context context, @Nullable RowLook look) {
            super(context);
            mLook = look;
            if (look != null && look.swatch != null) {
                // The color the row is about, shown, not only named: a disc of its tones, as on the launcher.
                setIcon(disc(look.swatch));
            } else if (look != null && look.picture() instanceof Drawable) {
                setIcon((Drawable) look.picture());
            } else if (look != null && look.icon != 0) {
                setIcon(look.icon);
            }
            if (look != null && look.words() != null) {
                setSummary(look.words());
            }
        }

        @Override
        public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
            super.onBindViewHolder(holder);
            if (mLook == null) {
                // A plain action of a menu (Play next, Open channel) does not lead on.
                trail(holder, null, false, null, false);
                return;
            }
            // A page of the settings leads on (chevron); a row of a choice carries the check when it is the chosen one.
            Boolean chosen = mLook.chosen();
            trail(holder, mLook.value(), mLook.leadsOn(), mLook.valueSwatch(), Boolean.TRUE.equals(chosen));
        }

        @Override
        public void performClick() {
            super.performClick();
            // The check moves at once: the rows of the choice are bound again to what is chosen now.
            if (mLook != null && mLook.chosen() != null && getParent() != null) {
                for (int i = 0; i < getParent().getPreferenceCount(); i++) {
                    Preference sibling = getParent().getPreference(i);
                    if (sibling instanceof Row) {
                        ((Row) sibling).notifyChanged();
                    }
                }
            }
        }
    }

    /** A disc of a color's tones, light at the upper left to deep at the lower right (the launcher's settingRow). */
    static Drawable disc(int[] tones) {
        android.graphics.drawable.GradientDrawable disc = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR, tones);
        disc.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        return disc;
    }

    /** A choice of one: the chosen entry stands at the right. */
    static final class Choice extends ListPreference {
        Choice(Context context) {
            super(context);
        }

        @Override
        public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
            super.onBindViewHolder(holder);
            trail(holder, getEntry(), true);
        }
    }

    /** A choice of several: how many are on stands at the right. */
    static final class Several extends MultiSelectListPreference {
        Several(Context context) {
            super(context);
        }

        @Override
        public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
            super.onBindViewHolder(holder);
            int on = getValues() != null ? getValues().size() : 0;
            int all = getEntries() != null ? getEntries().length : 0;
            trail(holder, all > 0 ? on + " / " + all : null, true);
        }
    }

    /** On or off: the old check box gives way to the design's switch at the right. */
    static final class Toggle extends CheckBoxPreference {
        Toggle(Context context) {
            super(context);
        }

        @Override
        public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
            super.onBindViewHolder(holder);
            View box = holder.findViewById(android.R.id.widget_frame);
            if (box != null) {
                box.setVisibility(View.GONE);
            }
            Context context = holder.itemView.getContext();
            View value = holder.itemView.findViewById(R.id.tvhome_pref_value);
            if (value != null) {
                value.setVisibility(View.GONE);
            }
            View knob = holder.itemView.findViewById(R.id.tvhome_pref_switch);
            if (knob == null && holder.itemView instanceof LinearLayout) {
                knob = new View(context);
                knob.setId(R.id.tvhome_pref_switch);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(TvHomeGlass.pxi(context, 80),
                        TvHomeGlass.pxi(context, 44));
                lp.gravity = Gravity.CENTER_VERTICAL;
                lp.setMarginStart(TvHomeGlass.pxi(context, 16));
                ((LinearLayout) holder.itemView).addView(knob, lp);
            }
            if (knob != null) {
                SwitchDrawable drawable = knob.getBackground() instanceof SwitchDrawable
                        ? (SwitchDrawable) knob.getBackground() : new SwitchDrawable(context);
                drawable.setOn(isChecked(), getKey());
                knob.setBackground(drawable);
            }
            icon(holder);
        }
    }

    /** The value at the right, soft, with the chevron after it; the row's icon at the design's size. */
    private static void trail(PreferenceViewHolder holder, @Nullable CharSequence text, boolean leadsOn) {
        trail(holder, text, leadsOn, null, false);
    }

    /** As above, with a small disc of a color before the value, and the check of a chosen row in place of the chevron. */
    private static void trail(PreferenceViewHolder holder, @Nullable CharSequence text, boolean leadsOn,
                              @Nullable int[] swatch, boolean checked) {
        Context context = holder.itemView.getContext();
        TextView value = holder.itemView.findViewById(R.id.tvhome_pref_value);
        if (value == null && holder.itemView instanceof LinearLayout) {
            value = new TextView(context);
            value.setId(R.id.tvhome_pref_value);
            value.setTypeface(TvHomeGlass.text(context, 500, 26));
            value.setTextSize(TypedValue.COMPLEX_UNIT_PX, TvHomeGlass.px(context, 26));
            value.setTextColor(ContextCompat.getColor(context, R.color.tvhome_text_soft));
            value.setSingleLine(true);
            value.setMaxWidth(TvHomeGlass.pxi(context, 360));
            value.setEllipsize(android.text.TextUtils.TruncateAt.END);
            value.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
            value.setCompoundDrawablePadding(TvHomeGlass.pxi(context, 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.gravity = Gravity.CENTER_VERTICAL;
            lp.setMarginStart(TvHomeGlass.pxi(context, 16));
            ((LinearLayout) holder.itemView).addView(value, lp);
        }
        if (value != null) {
            // Rows share their views as they scroll: the chevron or the check is set again on every bind.
            Drawable end = null;
            if (checked) {
                end = ContextCompat.getDrawable(context, R.drawable.tvhome_check);
                if (end != null) {
                    end = end.mutate();
                    end.setTint(TvHomeLook.accentLight(context));
                    int size = TvHomeGlass.pxi(context, 36);
                    end.setBounds(0, 0, size, size);
                }
            } else if (leadsOn) {
                end = ContextCompat.getDrawable(context, R.drawable.tvhome_chevron);
                if (end != null) {
                    int size = TvHomeGlass.pxi(context, 32);
                    end.setBounds(0, 0, size, size);
                }
            }
            Drawable start = null;
            if (swatch != null) {
                start = disc(swatch);
                int size = TvHomeGlass.pxi(context, 28);
                start.setBounds(0, 0, size, size);
            }
            value.setCompoundDrawablesRelative(start, null, end, null);
            value.setCompoundDrawablePadding(TvHomeGlass.pxi(context, start != null ? 14 : 8));
            value.setVisibility(leadsOn || checked || start != null || (text != null && text.length() > 0) ? View.VISIBLE : View.GONE);
            value.setText(text);
        }
        icon(holder);
    }

    private static void icon(PreferenceViewHolder holder) {
        View icon = holder.findViewById(android.R.id.icon);
        if (icon instanceof ImageView && icon.getVisibility() == View.VISIBLE) {
            Context context = icon.getContext();
            int size = TvHomeGlass.pxi(context, 36);
            ViewGroup.LayoutParams lp = icon.getLayoutParams();
            if (lp != null && lp.width != size) {
                lp.width = size;
                lp.height = size;
                if (lp instanceof ViewGroup.MarginLayoutParams) {
                    // The symbol of 36 centered in a slot of 48, the text 24 after the slot.
                    ((ViewGroup.MarginLayoutParams) lp).setMarginStart(TvHomeGlass.pxi(context, 6));
                    ((ViewGroup.MarginLayoutParams) lp).setMarginEnd(TvHomeGlass.pxi(context, 30));
                }
                icon.setLayoutParams(lp);
            }
        }
    }

    /**
     * The launcher's switch (Ui.Toggle): a dark track off, the accent deepened with black on, the knob soft off and
     * white on; switched by the user, the knob slides over in 160 ms.
     */
    static final class SwitchDrawable extends Drawable {
        private static final int TRACK = 0x4D000000;
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Context mContext;
        private final int mFill;
        private final int mSoft;
        private float mAt;
        private boolean mOn;
        @Nullable
        private String mKey;
        @Nullable
        private android.animation.ValueAnimator mSlide;

        SwitchDrawable(Context context) {
            mContext = context;
            mFill = TvHomeLook.underWhite(TvHomeGlass.mix(TvHomeLook.accent(context), 0xFF000000, 0.78f));
            mSoft = androidx.core.content.ContextCompat.getColor(context, R.color.tvhome_text_soft);
        }

        /** Slides only when the same setting changes; a row bound to another setting just shows its state. */
        void setOn(boolean on, @Nullable String key) {
            boolean same = key != null && key.equals(mKey);
            mKey = key;
            if (on == mOn && mSlide == null) {
                mAt = on ? 1f : 0f;
                invalidateSelf();
                return;
            }
            mOn = on;
            if (mSlide != null) {
                mSlide.cancel();
                mSlide = null;
            }
            if (!same || !TvHomeGlass.motion(mContext)) {
                mAt = on ? 1f : 0f;
                invalidateSelf();
                return;
            }
            android.animation.ValueAnimator slide = android.animation.ValueAnimator.ofFloat(mAt, on ? 1f : 0f);
            slide.setDuration(TvHomeGlass.ms(mContext, 160));
            slide.setInterpolator(TvHomeGlass.EASE_OUT);
            slide.addUpdateListener(a -> {
                mAt = (float) a.getAnimatedValue();
                invalidateSelf();
            });
            slide.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator animation) {
                    if (mSlide == animation) {
                        mSlide = null;
                    }
                }
            });
            mSlide = slide;
            slide.start();
        }

        private int between(int off, int on) {
            if (mAt <= 0f) {
                return off;
            }
            if (mAt >= 1f) {
                return on;
            }
            return (int) new android.animation.ArgbEvaluator().evaluate(mAt, off, on);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            android.graphics.Rect b = getBounds();
            float h = b.height();
            mPaint.setColor(between(TRACK, mFill));
            canvas.drawRoundRect(b.left, b.top, b.right, b.bottom, h / 2, h / 2, mPaint);
            mPaint.setColor(between(mSoft, 0xFFFFFFFF));
            float r = h * 16 / 44f;
            float off = h / 2;
            canvas.drawCircle(b.left + off + (b.width() - 2 * off) * mAt, b.top + h / 2, r, mPaint);
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter filter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
