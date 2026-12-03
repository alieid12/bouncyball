package com.example.BouncyBall

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

object AdHelper {
    const val BANNER_AD_UNIT_ID = "ca-app-pub-2668008242135754/6484622379"
    const val REWARDED_AD_UNIT_ID = "ca-app-pub-2668008242135754/3784984994"

    private var rewardedAd: RewardedAd? = null
    private var isAdLoading = false

    fun initialize(context: Context) {
        MobileAds.initialize(context) { status ->
            Log.d("AdHelper", "Mobile Ads initialized: $status")
            loadRewardedAd(context)
        }
    }

    fun loadRewardedAd(context: Context) {
        if (rewardedAd != null || isAdLoading) return

        isAdLoading = true
        val adRequest = AdRequest.Builder().build()
        RewardedAd.load(context, REWARDED_AD_UNIT_ID, adRequest, object : RewardedAdLoadCallback() {
            override fun onAdFailedToLoad(adError: LoadAdError) {
                Log.d("AdHelper", adError.message)
                rewardedAd = null
                isAdLoading = false
            }

            override fun onAdLoaded(ad: RewardedAd) {
                Log.d("AdHelper", "Rewarded Ad was loaded.")
                rewardedAd = ad
                isAdLoading = false
            }
        })
    }

    fun showRewardedAd(activity: Activity, onRewardEarned: () -> Unit) {
        rewardedAd?.let { ad ->
            ad.show(activity) { rewardItem ->
                val rewardAmount = rewardItem.amount
                val rewardType = rewardItem.type
                Log.d("AdHelper", "User earned the reward: $rewardAmount $rewardType")
                onRewardEarned()
            }
            rewardedAd = null
            loadRewardedAd(activity)
        } ?: run {
            Log.d("AdHelper", "The rewarded ad wasn't ready yet.")
            loadRewardedAd(activity)
        }
    }

    fun isRewardedAdReady(): Boolean = rewardedAd != null
}
