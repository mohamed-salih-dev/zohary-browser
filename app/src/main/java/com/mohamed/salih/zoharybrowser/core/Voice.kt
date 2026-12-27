package com.mohamed.salih.zoharybrowser.core

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * The phone's own speech recogniser, behind the microphone on the search bar.
 *
 * Nothing here brings its own engine: it asks the device, and when the device has none, or
 * refuses, or needs a connection it does not have, it says which of those happened so the
 * screen can tell him instead of the tap doing nothing.
 */
object Voice {

    const val FAIL_NO_ENGINE = "no_engine"
    const val FAIL_PERMISSION = "permission"
    const val FAIL_NO_MATCH = "no_match"
    const val FAIL_NETWORK = "network"
    const val FAIL_BUSY = "busy"
    const val FAIL_OTHER = "other"

    private var recognizer: SpeechRecognizer? = null

    /** The error code the engine last gave, so the screen can name it instead of guessing. */
    var lastErrorCode: Int = -1
        private set

    /**
     * Once the system voice screen has worked once, it is used first for the rest of the session:
     * the in-process recogniser fails on MIUI with error 9 however often it is retried.
     */
    var preferActivity: Boolean = false

    /**
     * Every speech service this phone actually has, by package. Empty means the device has no
     * recogniser at all - not that one is refusing - and then no retry can ever work.
     */
    fun services(ctx: Context): List<String> = runCatching {
        ctx.packageManager
            .queryIntentServices(Intent("android.speech.RecognitionService"), 0)
            .mapNotNull { it.serviceInfo?.packageName }
            .distinct()
    }.getOrDefault(emptyList())

    fun hasRecogniser(ctx: Context): Boolean =
        runCatching { SpeechRecognizer.isRecognitionAvailable(ctx) }.getOrDefault(false)

    /** Must be called from the main thread: the recogniser is a bound service. */
    fun listen(ctx: Context, onText: (String) -> Unit, onFail: (String) -> Unit) {
        stop()
        // Ask the device whether it has a recogniser, but do not take a "no" as final: some
        // ROMs answer no and still hand back a working service. Only a failed creation is fatal.
        val r = runCatching { SpeechRecognizer.createSpeechRecognizer(ctx) }.getOrNull()
        if (r == null) {
            onFail(FAIL_NO_ENGINE)
            return
        }
        recognizer = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onPartialResults(partialResults: Bundle?) {}

            override fun onEvent(eventType: Int, params: Bundle?) {}

            override fun onResults(results: Bundle?) {
                val heard = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                    .trim()
                stop()
                if (heard.isEmpty()) onFail(FAIL_NO_MATCH) else onText(heard)
            }

            override fun onError(error: Int) {
                lastErrorCode = error
                stop()
                onFail(
                    when (error) {
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> FAIL_PERMISSION
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> FAIL_NO_MATCH
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> FAIL_NETWORK
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> FAIL_BUSY
                        else -> FAIL_OTHER
                    }
                )
            }
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        runCatching { r.startListening(intent) }.onFailure {
            stop()
            onFail(FAIL_OTHER)
        }
    }

    fun stop() {
        val r = recognizer ?: return
        recognizer = null
        runCatching { r.cancel() }
        runCatching { r.destroy() }
    }
}
