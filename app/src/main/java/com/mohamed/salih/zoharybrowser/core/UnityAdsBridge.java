package com.mohamed.salih.zoharybrowser.core;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.FrameLayout;

import com.unity3d.ads.BannerAd;
import com.unity3d.ads.BannerConfiguration;
import com.unity3d.ads.BannerShowListener;
import com.unity3d.ads.BannerSize;
import com.unity3d.ads.IUnityAdsInitializationListener;
import com.unity3d.ads.IUnityAdsLoadListener;
import com.unity3d.ads.IUnityAdsShowListener;
import com.unity3d.ads.LoadListener;
import com.unity3d.ads.UnityAds;
import com.unity3d.ads.UnityAdsError;

import java.lang.ref.WeakReference;

/**
 * Unity Ads wiring. Written in Java on purpose: the 4.22 banner API is Kotlin-first
 * (BannerConfiguration.Builder + BannerAd.load), and Java ignores the Kotlin nullability
 * that would otherwise pin the listener signatures.
 *
 * Banners only, at the sizes each slot asks for. No interstitial and no overlay format:
 * he wants every ad to sit inside the page as a box.
 */
public final class UnityAdsBridge {

    public static final String GAME_ID = "800551223";
    /**
     * Every banner placement, in the order slots use them. Adding or reordering an ad slot is
     * one edit here: a slot key ending in -p2 takes entry 2, -p3 entry 3, everything else entry 1.
     */
    public static final String[] BANNER_PLACEMENTS = {
            "Zohary_Banner",
            "Zohary_Banner_2",
            "Zohary_Banner_3"
    };
    public static final String INTERSTITIAL_PLACEMENT = "Zohary_Interstitial";

    /** Test mode off: these are the live placements, as asked. */
    private static final boolean TEST_MODE = false;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static WeakReference<Activity> activity = new WeakReference<Activity>(null);

    /** One banner per slot key, kept for the life of the process so a screen rebuild reuses it. */
    private static final java.util.Map<String, WeakReference<View>> banners =
            new java.util.HashMap<String, WeakReference<View>>();
    /**
     * Slots with a load in flight. Per slot only, and always with a timeout: a request the
     * SDK never answers must not be able to hold the rest of the app's banners hostage.
     */
    private static final java.util.Set<String> loading = new java.util.HashSet<String>();
    private static final long LOAD_TIMEOUT_MS = 8000L;

    private static volatile boolean initialized = false;

    private UnityAdsBridge() { }

    /**
     * Which placement a slot uses. An empty entry in BANNER_PLACEMENTS is skipped, so a
     * placement that is not created in the dashboard yet simply falls back to the first one.
     */
    private static String placementFor(String slotKey) {
        int index = 0;
        if (slotKey.endsWith("-p2")) index = 1;
        else if (slotKey.endsWith("-p3")) index = 2;
        for (int i = index; i >= 0; i--) {
            if (i < BANNER_PLACEMENTS.length && BANNER_PLACEMENTS[i] != null
                    && !BANNER_PLACEMENTS[i].isEmpty()) {
                return BANNER_PLACEMENTS[i];
            }
        }
        return BANNER_PLACEMENTS[0];
    }

    public static void attach(Activity a) {
        activity = new WeakReference<Activity>(a);
    }

    public static void init(final Context ctx) {
        if (initialized) return;
        UnityAdsState.INSTANCE.noteInit("بتبدأ…");
        try {
            UnityAds.setDebugMode(false);
            UnityAds.initialize(ctx.getApplicationContext(), GAME_ID, TEST_MODE,
                    new IUnityAdsInitializationListener() {
                        @Override
                        public void onInitializationComplete() {
                            initialized = true;
                            UnityAdsState.INSTANCE.noteInit(
                                    "تمت التهيئة — SDK " + UnityAds.getVersion(), true);
                        }

                        @Override
                        public void onInitializationFailed(
                                UnityAds.UnityAdsInitializationError error, String message) {
                            initialized = false;
                            UnityAdsState.INSTANCE.noteInit(
                                    "فشلت التهيئة: " + error + " — " + message, false);
                        }
                    });
        } catch (Throwable t) {
            UnityAdsState.INSTANCE.noteInit("التهيئة رمت خطأ: " + t, false);
        }
    }

    public static boolean isInitialized() {
        return initialized;
    }

    private static int dp(Context ctx, int value) {
        return Math.round(value * ctx.getResources().getDisplayMetrics().density);
    }

    private static String describe(UnityAdsError error) {
        if (error == null) return "بدون تفاصيل";
        return error.getCode() + " — " + error.getMessage();
    }

    /**
     * A 320x50 Unity banner inside a holder that keeps its height from the first frame.
     * The ad view arrives asynchronously and is added to the holder on the main thread.
     */
    /**
     * A Unity banner of the given size for one slot, or null when the SDK is not ready yet.
     * Null is the signal the UI waits on: it retries on the next pass instead of giving up.
     */
    public static View createBanner(final Context ctx, final String slotKey, final int width,
            final int height) {
        if (!initialized) return null;
        WeakReference<View> ref = banners.get(slotKey);
        View existing = ref == null ? null : ref.get();
        if (existing != null) {
            if (existing.getParent() instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) existing.getParent()).removeView(existing);
            }
            return existing;
        }
        if (loading.contains(slotKey)) return null;
        loading.add(slotKey);
        MAIN.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (loading.remove(slotKey)) {
                    UnityAdsState.INSTANCE.noteBanner("مهلة " + slotKey + " خلصت من غير رد");
                }
            }
        }, LOAD_TIMEOUT_MS);

        final FrameLayout holder = new FrameLayout(ctx);
        holder.setLayoutParams(new FrameLayout.LayoutParams(dp(ctx, width), dp(ctx, height)));
        BannerShowListener show = new BannerShowListener() {
            @Override
            public void onImpression(BannerAd ad) {
                UnityAdsState.INSTANCE.noteBanner("ظهر " + slotKey + " " + width + "x" + height);
            }

            @Override
            public void onClicked(BannerAd ad) {
                UnityAdsState.INSTANCE.noteBanner("اتضغط " + slotKey);
            }

            @Override
            public void onFailedToShow(BannerAd ad, UnityAdsError error) {
                UnityAdsState.INSTANCE.noteBanner("عرض " + slotKey + " فشل: " + describe(error));
            }
        };
        try {
            String placement = placementFor(slotKey);
            BannerConfiguration config = new BannerConfiguration.Builder(
                    placement, new BannerSize(width, height), show).build();
            UnityAdsState.INSTANCE.noteBanner(
                    "طلب " + slotKey + " " + width + "x" + height + " على " + placement);
            BannerAd.load(config, new LoadListener<BannerAd>() {
                @Override
                public void onAdLoaded(final BannerAd ad, UnityAdsError error) {
                    loading.remove(slotKey);
                    if (ad == null) {
                        UnityAdsState.INSTANCE.noteBanner(
                                "تحميل " + slotKey + " فشل: " + describe(error));
                        return;
                    }
                    banners.put(slotKey, new WeakReference<View>(holder));
                    MAIN.post(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                View view = ad.getView();
                                if (view != null) {
                                    holder.removeAllViews();
                                    holder.addView(view, new FrameLayout.LayoutParams(
                                            FrameLayout.LayoutParams.MATCH_PARENT, dp(ctx, height)));
                                }
                                UnityAdsState.INSTANCE.noteBanner(
                                        "اتحمّل " + slotKey + " (" + width + "x" + height + ")");
                            } catch (Throwable t) {
                                UnityAdsState.INSTANCE.noteBanner("رسم " + slotKey + " فشل: " + t);
                            }
                        }
                    });
                }
            });
        } catch (Throwable t) {
            loading.remove(slotKey);
            UnityAdsState.INSTANCE.noteBanner("طلب " + slotKey + " رمى خطأ: " + t);
            return null;
        }
        return holder;
    }

    /**
     * The already-loaded banner for a slot, detached from wherever it was, ready to be put
     * straight back into a rebuilt view. Null until that slot has actually loaded once.
     */
    public static View cachedBanner(String slotKey) {
        WeakReference<View> ref = banners.get(slotKey);
        View v = ref == null ? null : ref.get();
        if (v == null) return null;
        if (v.getParent() instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) v.getParent()).removeView(v);
        }
        return v;
    }

    /** True once this slot's banner is loaded and cached. */
    public static boolean isSlotLoaded(String slotKey) {
        WeakReference<View> ref = banners.get(slotKey);
        View v = ref == null ? null : ref.get();
        return v instanceof android.view.ViewGroup
                && ((android.view.ViewGroup) v).getChildCount() > 0;
    }

    /**
     * No interstitial, on purpose: he does not want any full-screen or overlay format.
     * Only the in-page banner slots are used. The Zohary_Interstitial placement is left
     * unused in the dashboard.
     */
}
