package com.mohamed.salih.zoharybrowser.core

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Reads the page aloud with the voice already on the phone: no download, no network, and no
 * engine of its own. When the phone has no Arabic voice installed it says so instead of
 * staying silent.
 */
object PageSpeech {

    var speaking by mutableStateOf(false)
        private set

    private var tts: TextToSpeech? = null
    private var ready = false
    private var appCtx: Context? = null
    private var pending: Pair<String, (String) -> Unit>? = null

    private const val LAST = "zohary-speech-last"

    fun speak(ctx: Context, title: String, body: String, onMessage: (String) -> Unit) {
        appCtx = ctx.applicationContext
        val text = ((if (title.isBlank()) "" else title.trim() + ".\n") + body.trim())
        if (text.isBlank()) {
            onMessage(ctx.getString(com.mohamed.salih.zoharybrowser.R.string.k292))
            return
        }
        val engine = tts
        if (engine != null && ready) {
            start(engine, text, onMessage)
            return
        }
        pending = text to onMessage
        if (engine == null) {
            tts = TextToSpeech(ctx.applicationContext) { status ->
                val e = tts
                val cb = pending?.second
                if (status != TextToSpeech.SUCCESS || e == null) {
                    pending = null
                    speaking = false
                    cb?.invoke(
                        ctx.getString(com.mohamed.salih.zoharybrowser.R.string.k293)
                    )
                    return@TextToSpeech
                }
                ready = true
                e.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        speaking = true
                    }

                    override fun onDone(utteranceId: String?) {
                        if (utteranceId == LAST) speaking = false
                    }

                    @Deprecated("kept for older engines")
                    override fun onError(utteranceId: String?) {
                        speaking = false
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        speaking = false
                    }
                })
                val job = pending
                pending = null
                job?.let { (t, c) -> start(e, t, c) }
            }
        }
    }

    private fun start(engine: TextToSpeech, text: String, onMessage: (String) -> Unit) {
        val ctx = appCtx
        val status = runCatching { engine.setLanguage(Locale("ar")) }
            .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (status == TextToSpeech.LANG_MISSING_DATA || status == TextToSpeech.LANG_NOT_SUPPORTED) {
            speaking = false
            onMessage(
                ctx?.getString(com.mohamed.salih.zoharybrowser.R.string.k290) ?: ""
            )
            return
        }
        runCatching { engine.stop() }
        val parts = chunks(text)
        if (parts.isEmpty()) {
            speaking = false
            onMessage(ctx?.getString(com.mohamed.salih.zoharybrowser.R.string.k292) ?: "")
            return
        }
        parts.forEachIndexed { index, part ->
            val id = if (index == parts.lastIndex) LAST else "zohary-speech-" + index
            val mode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            runCatching { engine.speak(part, mode, null, id) }
        }
        speaking = true
    }

    /** The engine caps one utterance at about 4000 characters; cut on word edges. */
    private fun chunks(text: String): List<String> {
        val out = ArrayList<String>()
        var rest = text
        while (rest.isNotEmpty()) {
            if (rest.length <= 3200) {
                out.add(rest)
                break
            }
            var cut = rest.lastIndexOf(' ', 3200)
            if (cut < 1000) cut = 3200
            out.add(rest.substring(0, cut))
            rest = rest.substring(cut).trimStart()
        }
        return out
    }

    fun stop() {
        runCatching { tts?.stop() }
        speaking = false
    }
}
