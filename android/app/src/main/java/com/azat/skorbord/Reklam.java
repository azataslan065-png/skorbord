package com.azat.skorbord;

import android.app.Activity;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;

import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

/* REKLAM DENEMESİ (2026-12-05, kullanıcı: "Deneme amaçlı Skorbord'a ekleyelim, bir süre olmazsa geri kaldırırız"):
   - Altta küçük reklam şeridi (uyarlanabilir banner), sayfanın altındaki canlı şeridin ALTINDA durur, onu kapatmaz.
   - Sekme değişince geçiş reklamı. AdMob kuralı her kullanıcı hareketinden sonra geçiş reklamını yasaklıyor (hesap kapatılabilir),
     bu yüzden en fazla ARALIK_MS'de bir gösterilir; arada yapılan sekme geçişleri reklamsız geçer.
   - AdMob hesabı henüz yok: aşağıdaki kimlikler Google'ın herkese açık TEST kimlikleridir ("Test Ad" yazar, para kazandırmaz).
     Hesap açılınca GERÇEK kimlikler buraya ve AndroidManifest.xml'deki APPLICATION_ID'ye yazılır.
   - Geri kaldırmak için: bu dosya, Ana.java'daki "Reklam." satırları, build.gradle'daki play-services-ads ve manifestteki meta-data silinir. */
final class Reklam {
    private static final String SERIT_ID = "ca-app-pub-3940256099942544/9214589741";   // TEST: uyarlanabilir banner
    private static final String GECIS_ID = "ca-app-pub-3940256099942544/1033173712";   // TEST: geçiş reklamı
    private static final long ARALIK_MS = 3 * 60 * 1000L;                                // iki geçiş reklamı arası en az 3 dakika

    private static AdView serit;
    private static InterstitialAd gecis;
    private static boolean yukleniyor;
    private static long sonGosterim;

    private Reklam() { }

    static void kur(Activity a, FrameLayout kutu) {
        new Thread(() -> MobileAds.initialize(a, d -> a.runOnUiThread(() -> { seritKur(a, kutu); gecisYukle(a); }))).start();
    }

    private static void seritKur(Activity a, FrameLayout kutu) {
        if (a.isFinishing() || serit != null) return;
        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        int genislikDp = (int) (dm.widthPixels / dm.density);
        serit = new AdView(a);
        serit.setAdUnitId(SERIT_ID);
        serit.setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(a, genislikDp));
        serit.setAdListener(new AdListener() {
            @Override public void onAdLoaded() { kutu.setVisibility(android.view.View.VISIBLE); }
            @Override public void onAdFailedToLoad(@NonNull LoadAdError e) { kutu.setVisibility(android.view.View.GONE); }   // reklam yoksa boş şerit kalmaz
        });
        kutu.removeAllViews();
        kutu.addView(serit, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        serit.loadAd(new AdRequest.Builder().build());
    }

    private static void gecisYukle(Activity a) {
        if (gecis != null || yukleniyor || a.isFinishing()) return;
        yukleniyor = true;
        InterstitialAd.load(a, GECIS_ID, new AdRequest.Builder().build(), new InterstitialAdLoadCallback() {
            @Override public void onAdLoaded(@NonNull InterstitialAd r) { yukleniyor = false; gecis = r; }
            @Override public void onAdFailedToLoad(@NonNull LoadAdError e) { yukleniyor = false; gecis = null; }
        });
    }

    /* Sayfada alt menüden başka bir sekmeye geçildi. */
    static void sekmeDegisti(Activity a) {
        long simdi = SystemClock.elapsedRealtime();
        if (gecis == null) { gecisYukle(a); return; }
        if (sonGosterim != 0 && simdi - sonGosterim < ARALIK_MS) return;
        if (a.isFinishing() || Guncelle.acik() || Cikis.acik()) return;
        final InterstitialAd r = gecis;
        gecis = null;
        sonGosterim = simdi;
        r.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override public void onAdDismissedFullScreenContent() { gecisYukle(a); }
            @Override public void onAdFailedToShowFullScreenContent(@NonNull com.google.android.gms.ads.AdError e) { gecisYukle(a); }
        });
        r.show(a);
    }

    static void durdur() { if (serit != null) serit.pause(); }
    static void surdur() { if (serit != null) serit.resume(); }
    static void bitir() { if (serit != null) { serit.destroy(); serit = null; } gecis = null; yukleniyor = false; }
}
