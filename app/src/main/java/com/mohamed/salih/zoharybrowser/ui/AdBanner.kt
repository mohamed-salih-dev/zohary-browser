package com.mohamed.salih.zoharybrowser.ui

import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * The banner slot: Unity only. Unity Ads is the only ad network in the app.
 *
 * An empty slot takes no space at all, so a screen never shows a gap where an ad would go.
 */
@Composable
fun BannerSlot(
    modifier: Modifier = Modifier,
    slot: String = "home"
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        UnityBanner(slotKey = slot, width = 320, height = 50)
    }
}

/**
 * The big block: a 320x50 strip first, because that is the size the SDK has actually served,
 * then the 300x250 swapped into the same place once it loads. If the medium rectangle never
 * arrives the strip stays, so the page always has an ad instead of an empty box.
 */
@Composable
fun BigAdSlot(slotKey: String, modifier: Modifier = Modifier) {
    var fallback by remember(slotKey) { mutableStateOf(false) }
    if (fallback) {
        UnityBanner(slotKey = slotKey + "-strip", width = 320, height = 50, modifier = modifier)
    } else {
        // ask for the medium rectangle straight away and keep it; only a medium rectangle
        // that never arrives switches the slot to the strip, once
        UnityBanner(
            slotKey = slotKey + "-big",
            width = 300,
            height = 250,
            modifier = modifier,
            onGiveUp = { fallback = true }
        )
    }
}

/**
 * One Unity banner of a given size for one slot.
 *
 * The request runs from an effect, after the view exists. It waits for the SDK, asks again on
 * a timer if the answer is slow, and reports back: onLoaded when the banner is on screen,
 * onGiveUp when it never arrives, so the caller can collapse the slot or fall back.
 */
@Composable
fun UnityBanner(
    slotKey: String,
    width: Int = 320,
    height: Int = 50,
    modifier: Modifier = Modifier,
    onLoaded: () -> Unit = {},
    onGiveUp: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val initOk = com.mohamed.salih.zoharybrowser.core.UnityAdsState.initOk
    var holder by remember(slotKey) { mutableStateOf<FrameLayout?>(null) }
    var loaded by remember(slotKey) { mutableStateOf(false) }

    LaunchedEffect(slotKey, initOk, holder) {
        if (!initOk) {
            // the SDK initialises at process start, when the network may not be up yet. A failed
            // start used to leave every slot dead for the whole session, which is what he saw.
            repeat(3) {
                kotlinx.coroutines.delay(2000)
                com.mohamed.salih.zoharybrowser.core.UnityAdsBridge.init(ctx)
                if (com.mohamed.salih.zoharybrowser.core.UnityAdsState.initOk) return@LaunchedEffect
            }
            return@LaunchedEffect
        }
        val h = holder ?: return@LaunchedEffect
        kotlinx.coroutines.delay(300)
        repeat(6) {
            if (com.mohamed.salih.zoharybrowser.core.UnityAdsBridge.isSlotLoaded(slotKey)) {
                loaded = true
                onLoaded()
                return@LaunchedEffect
            }
            // ask the SDK and attach its view at once, at its real size. The slot clips it to
            // zero height until it fills, so the SDK always has an attached, measured view and
            // the page still reserves no space.
            val v = runCatching {
                com.mohamed.salih.zoharybrowser.core.UnityAdsBridge
                    .createBanner(ctx, slotKey, width, height)
            }.getOrNull()
            if (v != null && v.parent == null) {
                h.removeAllViews()
                h.addView(v)
            }
            repeat(4) {
                kotlinx.coroutines.delay(700)
                if (com.mohamed.salih.zoharybrowser.core.UnityAdsBridge.isSlotLoaded(slotKey)) {
                    loaded = true
                    onLoaded()
                    return@LaunchedEffect
                }
            }
        }
        onGiveUp()
        kotlinx.coroutines.delay(20_000)
        repeat(4) {
            if (com.mohamed.salih.zoharybrowser.core.UnityAdsBridge.isSlotLoaded(slotKey)) {
                loaded = true
                return@LaunchedEffect
            }
            runCatching {
                com.mohamed.salih.zoharybrowser.core.UnityAdsBridge.createBanner(ctx, slotKey, width, height)
            }
            kotlinx.coroutines.delay(1500)
        }
    }

    // An empty slot takes no space at all: no gap, no strip, nothing to see. It grows to the
    // ad's own height the moment an ad is in it, and collapses again if the ad goes away.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (loaded) height.dp else 0.dp)
            .clipToBounds()
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .height(height.dp),
            factory = { c -> FrameLayout(c).also { holder = it } },
            update = { view ->
                if (view.childCount == 0) {
                    runCatching {
                        com.mohamed.salih.zoharybrowser.core.UnityAdsBridge.cachedBanner(slotKey)
                    }.getOrNull()?.let { view.addView(it) }
                }
            }
        )
    }
}

/**
 * A 320x50 strip for the top of a screen, directly under the header.
 *
 * It takes no space until an ad is in it, then grows to the ad's height and pushes the page
 * down. Top slots use the second placement in BANNER_PLACEMENTS (-p2); bottom slots use the
 * first. A third stacked slot is a key ending in -p3.
 */
@Composable
fun TopBannerSlot(slot: String, modifier: Modifier = Modifier) {
    UnityBanner(slotKey = slot + "-p2", width = 320, height = 50, modifier = modifier)
}
