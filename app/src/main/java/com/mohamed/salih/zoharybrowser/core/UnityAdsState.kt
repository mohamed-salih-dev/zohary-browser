package com.mohamed.salih.zoharybrowser.core

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Live Unity Ads state for the code-side log. Nothing here is shown in a screen:
 * the settings diagnostics stay out of the release UI.
 */
object UnityAdsState {
    var init by mutableStateOf("لسه ما بدأتش")
        private set
    var initOk = false
        private set
    var banner by mutableStateOf("لسه")
        private set
    var interstitial by mutableStateOf("لسه")
        private set
    /** Slots that used up their load attempts: the screen collapses them instead of leaving a hole. */
    var failedSlots by mutableStateOf(emptySet<String>())
        private set

    fun noteSlotFailed(slot: String) {
        failedSlots = failedSlots + slot
        AdLog.add("unity", "slot gave up: " + slot)
    }

    fun noteInit(text: String) = noteInit(text, false)

    fun noteInit(text: String, ok: Boolean) {
        init = text
        initOk = ok
        AdLog.add("unity", "init: " + text)
    }

    fun noteBanner(text: String) {
        banner = text
        AdLog.add("unity", "banner: " + text)
    }

    fun noteInterstitial(text: String) {
        interstitial = text
        AdLog.add("unity", "interstitial: " + text)
    }
}
