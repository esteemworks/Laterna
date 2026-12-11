package com.liskovsoft.smartyoutubetv2.tv.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.liskovsoft.smartyoutubetv2.common.prefs.LaternaData;
import com.liskovsoft.smartyoutubetv2.tv.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

/**
 * A channel's page under the channel's banner (Leon, 11.12.2026: "der Kanalbanner lebt oben und bekommt dann so einen
 * Fade in eine Solid Color, die aber zum Kanal passt"): the banner as YouTube shows it on the web, a strip of about six
 * to one, across the top at the screen's width, so it is never blown up; below it a color of its own lower edge, into
 * which it fades. The color is brought into the theme's range of lightness (light under dark writing in the day, dark
 * under light writing at night) and its saturation tempered; a veil of it from the left keeps the channel's name and
 * controls readable on any banner. In place of the scene; the glass lies on it as on the scene.
 *
 * The TV client's answers carry no banner: it comes from the web client's channel page, asked without an account.
 */
public final class TvHomeChannelBanner {
    private static final String BROWSE = "https://www.youtube.com/youtubei/v1/browse?prettyPrint=false";
    private static final String CLIENT_VERSION = "2.20251201.01.00";
    private static final Pattern WIDTH = Pattern.compile("=w\\d+-");
    private static final LruCache<String, String> sUrls = new LruCache<>(64); // UC id to banner, "" for none
    private static final ExecutorService sAsk = Executors.newSingleThreadExecutor();
    private static final Handler sMain = new Handler(Looper.getMainLooper());
    private static final int VEIL_FADE = 420;
    private static final int VEIL_PAST = 48;

    private TvHomeChannelBanner() {
    }

    /** Lays the banner of the channel [channelId] (its UC id) behind the page in [content], when the switch is on. */
    public static void show(@Nullable ViewGroup content, @Nullable String channelId) {
        if (content == null || channelId == null || !channelId.startsWith("UC") || !TvHomeLook.isOn(content.getContext())
                || !LaternaData.channelBanner()) {
            return;
        }
        FrameLayout layer = content.findViewById(R.id.tvhome_channel_banner);
        if (layer != null && channelId.equals(layer.getTag())) {
            return;
        }
        if (layer == null) {
            layer = new FrameLayout(content.getContext());
            layer.setId(R.id.tvhome_channel_banner);
            layer.setAlpha(0f);
            content.addView(layer, 0, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        layer.setTag(channelId);
        layer.setTag(R.id.tvhome_channel_veil, null);
        layer.animate().cancel();
        layer.setAlpha(0f);
        String known = sUrls.get(channelId);
        FrameLayout target = layer;
        if (known != null) {
            load(target, channelId, known);
            return;
        }
        sAsk.execute(() -> {
            String url = ask(channelId);
            sMain.post(() -> {
                sUrls.put(channelId, url != null ? url : "");
                load(target, channelId, url != null ? url : "");
            });
        });
    }

    private static void load(FrameLayout layer, String channelId, String url) {
        if (url.isEmpty() || !channelId.equals(layer.getTag()) || !layer.isAttachedToWindow()) {
            return;
        }
        Context c = layer.getContext();
        int width = c.getResources().getDisplayMetrics().widthPixels;
        Glide.with(c).asBitmap().load(WIDTH.matcher(url).replaceFirst("=w" + Math.max(1280, width) + "-"))
                .into(new CustomTarget<Bitmap>() {
                    @Override
                    public void onResourceReady(Bitmap banner, @Nullable Transition<? super Bitmap> transition) {
                        if (channelId.equals(layer.getTag())) {
                            lay(layer, banner);
                        }
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {
                    }
                });
    }

    private static void lay(FrameLayout layer, Bitmap banner) {
        Context c = layer.getContext();
        layer.removeAllViews();
        int solid = color(c, banner);
        layer.setBackground(new ColorDrawable(solid));
        int width = layer.getWidth() > 0 ? layer.getWidth() : c.getResources().getDisplayMetrics().widthPixels;
        int height = Math.round(width * (banner.getHeight() / (float) Math.max(1, banner.getWidth())));
        ImageView picture = new ImageView(c);
        picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        picture.setImageBitmap(banner);
        layer.addView(picture, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height, Gravity.TOP));
        // Its lower part fades into the color.
        View fade = new View(c);
        fade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {Color.TRANSPARENT, ColorUtils.setAlphaComponent(solid, 0x99), solid}));
        int fadeHeight = Math.round(height * 0.55f);
        FrameLayout.LayoutParams fadeParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, fadeHeight, Gravity.TOP);
        fadeParams.topMargin = height - fadeHeight + 1;
        layer.addView(fade, fadeParams);
        // The veil from the left: whole behind the picture, the name and the controls, as far as they reach, then fading
        // out (PietSmiet's banner wrote its own lettering under the name).
        View veil = new View(c);
        veil.setBackground(new ColorDrawable(ColorUtils.setAlphaComponent(solid, 0xF0)));
        layer.addView(veil, new FrameLayout.LayoutParams(0, height, Gravity.TOP | Gravity.START));
        View veilEnd = new View(c);
        veilEnd.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {ColorUtils.setAlphaComponent(solid, 0xF0), ColorUtils.setAlphaComponent(solid, 0x80), Color.TRANSPARENT}));
        layer.addView(veilEnd, new FrameLayout.LayoutParams(TvHomeGlass.pxi(c, VEIL_FADE), height, Gravity.TOP | Gravity.START));
        layer.setTag(R.id.tvhome_channel_veil, new View[] {veil, veilEnd});
        fit(layer.getRootView());
        layer.animate().alpha(1f).setDuration(TvHomeGlass.ms(c, 420)).setInterpolator(TvHomeGlass.EASE_OUT).start();
    }

    /**
     * Fits the veil to the head: whole as far as the name, the subscribers and the controls reach, then fading out; the
     * subscribers in the writing's color while a banner lies under them, the accent being lost on many a banner.
     */
    public static void fit(@Nullable View root) {
        FrameLayout layer = root != null ? root.findViewById(R.id.tvhome_channel_banner) : null;
        Object tag = layer != null ? layer.getTag(R.id.tvhome_channel_veil) : null;
        if (!(tag instanceof View[])) {
            return;
        }
        View[] veils = (View[]) tag;
        Context c = layer.getContext();
        int end = 0;
        int[] at = new int[2];
        for (int id : new int[] {R.id.tvhome_channel_name, R.id.tvhome_channel_subs, R.id.tvhome_channel_actions}) {
            View one = root.findViewById(id);
            if (one == null || one.getVisibility() != View.VISIBLE) {
                continue;
            }
            one.getLocationOnScreen(at);
            int width = one.getWidth();
            if (one instanceof android.widget.TextView && ((android.widget.TextView) one).getLayout() != null) {
                width = (int) Math.ceil(((android.widget.TextView) one).getLayout().getLineWidth(0));
            } else if (one instanceof ViewGroup) {
                width = 0;
                ViewGroup group = (ViewGroup) one;
                for (int i = 0; i < group.getChildCount(); i++) {
                    if (group.getChildAt(i).getVisibility() != View.GONE) {
                        width = Math.max(width, group.getChildAt(i).getRight());
                    }
                }
            }
            end = Math.max(end, at[0] + width);
        }
        if (end == 0) {
            return; // not laid out yet: the head's next update fits it
        }
        int whole = end + TvHomeGlass.pxi(c, VEIL_PAST);
        veils[0].getLayoutParams().width = whole;
        ((FrameLayout.LayoutParams) veils[1].getLayoutParams()).setMarginStart(whole);
        veils[0].requestLayout();
        veils[1].requestLayout();
        android.widget.TextView subs = root.findViewById(R.id.tvhome_channel_subs);
        if (subs != null) {
            subs.setTextColor(androidx.core.content.ContextCompat.getColor(c, R.color.tvhome_text));
        }
    }

    /**
     * The color of the banner's lower edge: the mean of its lowest quarter, its saturation at most 0.5, its lightness
     * in the theme's range.
     */
    static int color(Context c, Bitmap banner) {
        Bitmap small = Bitmap.createScaledBitmap(banner, 48, 12, true);
        long r = 0;
        long g = 0;
        long b = 0;
        int n = 0;
        for (int y = 9; y < 12; y++) {
            for (int x = 0; x < 48; x++) {
                int p = small.getPixel(x, y);
                r += Color.red(p);
                g += Color.green(p);
                b += Color.blue(p);
                n++;
            }
        }
        if (small != banner) {
            small.recycle();
        }
        int mean = Color.rgb((int) (r / n), (int) (g / n), (int) (b / n));
        return tone(mean, TvHomeGlass.of(c).light);
    }

    /** [mean] brought into the theme's range: lightness 0.62 to 0.80 in a [light] theme, 0.10 to 0.20 in a dark one. */
    static int tone(int mean, boolean light) {
        float[] hsl = new float[3];
        ColorUtils.colorToHSL(mean, hsl);
        hsl[1] = Math.min(hsl[1], 0.5f);
        hsl[2] = light ? Math.max(0.62f, Math.min(0.80f, hsl[2])) : Math.max(0.10f, Math.min(0.20f, hsl[2]));
        return ColorUtils.HSLToColor(hsl);
    }

    /** The banner's address from the web client's channel page; none when it has none or the asking fails. */
    @Nullable
    private static String ask(String channelId) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(BROWSE).openConnection();
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");
            String body = "{\"context\":{\"client\":{\"clientName\":\"WEB\",\"clientVersion\":\"" + CLIENT_VERSION
                    + "\",\"hl\":\"en\"}},\"browseId\":\"" + channelId + "\"}";
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body.getBytes(StandardCharsets.UTF_8));
            }
            if (connection.getResponseCode() != 200) {
                return null;
            }
            ByteArrayOutputStream all = new ByteArrayOutputStream();
            try (InputStream in = connection.getInputStream()) {
                byte[] buffer = new byte[16384];
                for (int read; (read = in.read(buffer)) > 0; ) {
                    all.write(buffer, 0, read);
                }
            }
            JSONObject page = new JSONObject(all.toString("UTF-8"));
            return banner(page.optJSONObject("header"));
        } catch (Exception | OutOfMemoryError e) {
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /** The widest picture of the header's banner: the page header's of today, the tabbed header's of before. */
    @Nullable
    static String banner(@Nullable JSONObject header) {
        if (header == null) {
            return null;
        }
        JSONObject view = header.optJSONObject("pageHeaderRenderer");
        view = view != null ? view.optJSONObject("content") : null;
        view = view != null ? view.optJSONObject("pageHeaderViewModel") : null;
        view = view != null ? view.optJSONObject("banner") : null;
        view = view != null ? view.optJSONObject("imageBannerViewModel") : null;
        view = view != null ? view.optJSONObject("image") : null;
        String url = widest(view != null ? view.optJSONArray("sources") : null);
        if (url == null) {
            JSONObject tabbed = header.optJSONObject("c4TabbedHeaderRenderer");
            JSONObject old = tabbed != null ? tabbed.optJSONObject("banner") : null;
            url = widest(old != null ? old.optJSONArray("thumbnails") : null);
        }
        if (url != null && url.startsWith("//")) {
            url = "https:" + url;
        }
        return url;
    }

    @Nullable
    private static String widest(@Nullable JSONArray sources) {
        if (sources == null) {
            return null;
        }
        String best = null;
        int most = -1;
        for (int i = 0; i < sources.length(); i++) {
            JSONObject one = sources.optJSONObject(i);
            if (one != null && one.optString("url", null) != null && one.optInt("width", 0) > most) {
                most = one.optInt("width", 0);
                best = one.optString("url");
            }
        }
        return best;
    }
}
