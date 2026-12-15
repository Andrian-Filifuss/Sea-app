
package com.example

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

class RewardedAdManager(
    context: Context
) {

    private val appContext = context.applicationContext

    private var rewardedAd: RewardedAd? = null
    private var isLoading = false

    fun loadAd(
        onLoaded: () -> Unit = {},
        onFailed: (String) -> Unit = {}
    ) {
        if (isLoading || rewardedAd != null) return

        isLoading = true

        val request = AdRequest.Builder().build()

        RewardedAd.load(
            appContext,
            AdMobIds.REWARDED,
            request,
            object : RewardedAdLoadCallback() {

                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    isLoading = false
                    onLoaded()
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    isLoading = false
                    onFailed(error.message)
                }
            }
        )
    }

    fun showAd(
        activity: Activity,
        onRewardEarned: (Int) -> Unit,
        onAdDismissed: () -> Unit = {},
        onAdFailed: (String) -> Unit = {},
        onAdReady: () -> Unit = {}
    ) {
        val ad = rewardedAd

        if (ad == null) {
            onAdFailed("Iklan belum siap. Silakan coba lagi.")
            loadAd(
                onLoaded = onAdReady,
                onFailed = onAdFailed
            )
            return
        }

        rewardedAd = null

        ad.fullScreenContentCallback =
            object : FullScreenContentCallback() {

                override fun onAdDismissedFullScreenContent() {
                    onAdDismissed()
                    loadAd(
                        onLoaded = onAdReady,
                        onFailed = onAdFailed
                    )
                }

                override fun onAdFailedToShowFullScreenContent(
                    error: AdError
                ) {
                    onAdFailed(error.message)
                    loadAd(
                        onLoaded = onAdReady,
                        onFailed = onAdFailed
                    )
                }
            }

        ad.show(activity) { rewardItem ->
            onRewardEarned(rewardItem.amount)
        }
    }
}
