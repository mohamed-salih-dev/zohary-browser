package com.mohamed.salih.zoharybrowser.core

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Reads the page aloud with the voice already on the phone: no download, no network and no
 * engine of its own.
 *
 * Everything here is built around one rule: it never fails quietly. If there is no voice, if
 * the phone has no Arabic voice, if the engine refuses to start or the utterance never begins,
 * he gets a line on screen saying which one it was, and a tap that opens the system's
 * text-to-speech settings.
 */
object PageSpeech {

    var speaking by mutableStateOf(false)
        private set

    /** A reason for the screen, with a way to the settings that fix it. Null when all is well. */
    var notice by mutableStateOf<String?>(null)
        private set

    /** The language he forced by hand. Null means: follow the page. */
    var manual by mutableStateOf<Locale?>(null)
        private set

    /** The language detected from the page he is reading right now. */
    var detected by mutableStateOf<Locale?>(null)
        private set

    /** The voice the engine actually took, shown on the bar so a wrong language is visible. */
    var voiceLabel by mutableStateOf<String?>(null)
        private set

    private var tts: TextToSpeech? = null
    private var ready = false
    private var initFailed = false
    private var earlyStatus: Int? = null
    private var appCtx: Context? = null
    private var pending: Pair<String, (String) -> Unit>? = null
    private var focusRequest: Any? = null
    private var started = false
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    private var watchdog: Runnable? = null

    private const val LAST = "zohary-speech-last"
    private const val PREFS = "zohary_speech"
    private const val LANG_KEY = "speech_language"
    private var languagesCache: List<Locale> = emptyList()
    private var pageLang: String? = null

    fun speak(
        ctx: Context,
        title: String,
        body: String,
        langTag: String? = null,
        onMessage: (String) -> Unit
    ) {
        appCtx = ctx.applicationContext
        pageLang = langTag
        detected = detect(langTag, body)
        if (manual == null) {
            // the choice he made last time, so a new session does not start over in another language
            val saved = runCatching {
                ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getString(LANG_KEY, null)
            }.getOrNull()
            if (!saved.isNullOrBlank()) {
                manual = runCatching { Locale.forLanguageTag(saved) }.getOrNull()
            }
        }
        notice = null
        val text = ((if (title.isBlank()) "" else title.trim() + ".\n") + body.trim())
        if (text.isBlank()) {
            onMessage(str(com.mohamed.salih.zoharybrowser.R.string.k292))
            return
        }
        val engine = tts
        if (engine != null && ready) {
            start(engine, text, onMessage)
            return
        }
        pending = text to onMessage
        if (engine != null && !initFailed) return // still coming up: the listener picks the job up
        if (initFailed) {
            pending = null
            onMessage(str(com.mohamed.salih.zoharybrowser.R.string.k293))
            notice = str(com.mohamed.salih.zoharybrowser.R.string.k293)
            return
        }
        // The engine can call its listener before this assignment completes on some ROMs, so the
        // listener must not read `tts` directly: it hands the status back through earlyStatus.
        earlyStatus = null
        val created = TextToSpeech(ctx.applicationContext) { status -> onInit(status) }
        tts = created
        val early = earlyStatus
        if (early != null) onInit(early)
    }

    /** Brings the engine up without speaking, so the language list can be filled. */
    fun warmUp(ctx: Context) {
        appCtx = ctx.applicationContext
        if (tts != null) return
        earlyStatus = null
        val created = TextToSpeech(ctx.applicationContext) { status -> onInit(status) }
        tts = created
        val early = earlyStatus
        if (early != null) onInit(early)
    }

    /** The voices the phone reports, Arabic first, then the rest by tag. */
    fun languages(ctx: Context): List<Locale> {
        warmUp(ctx)
        if (!ready) return languagesCache
        if (languagesCache.isEmpty()) {
            val engine = tts ?: return languagesCache
            val installed = runCatching { engine.availableLanguages }.getOrNull().orEmpty()
            // An engine that has Arabic reports both "ar" and "ar-EG", and the same for other
            // languages. A bare language next to a country variant of the same language is the
            // same voice twice: keep the country variant, drop the bare one.
            val withCountry = installed.filter { it.country.isNotBlank() }.map { it.language }.toSet()
            languagesCache = installed
                .filter { it.country.isNotBlank() || it.language !in withCountry }
                .distinctBy { it.toLanguageTag() }
                .sortedWith(compareBy({ if (it.language == "ar") 0 else 1 }, { it.toLanguageTag() }))
        }
        return languagesCache
    }

    /** His choice, kept for this session, for every page, and across restarts. */
    fun choose(ctx: Context, locale: Locale) {
        manual = locale
        runCatching {
            ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(LANG_KEY, locale.toLanguageTag()).apply()
        }
        val engine = tts
        if (engine != null && ready) {
            val result = runCatching { engine.setLanguage(locale) }
                .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (result < TextToSpeech.LANG_AVAILABLE) {
                // no fallback to another language, and he hears about it now, not mid-page
                voiceLabel = null
                notice = str(com.mohamed.salih.zoharybrowser.R.string.k327)
            } else {
                notice = null
                voiceLabel = voiceName(engine, locale)
            }
        }
    }

    /** What will be read: his choice, or what the page turned out to be. */
    fun current(): Locale? = manual ?: detected

    /** Back to following the page. */
    fun clearOverride(ctx: Context) {
        manual = null
        runCatching {
            ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().remove(LANG_KEY).apply()
        }
        notice = null
        voiceLabel = null
    }

    /** The name of the voice the engine took, for the bar. */
    private fun voiceName(engine: TextToSpeech, locale: Locale): String? {
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val match = voices.firstOrNull { it.locale.language == locale.language && it.locale.country == locale.country }
            ?: voices.firstOrNull { it.locale.language == locale.language }
        val raw = match?.name ?: return locale.getDisplayName(Locale.forLanguageTag("ar"))
        return raw.substringAfterLast('#').substringBefore('-', raw)
    }

    private fun onInit(status: Int) {
        val engine = tts
        if (engine == null) {
            earlyStatus = status
            return
        }
        if (status != TextToSpeech.SUCCESS) {
            initFailed = true
            ready = false
            val cb = pending?.second
            pending = null
            val msg = str(com.mohamed.salih.zoharybrowser.R.string.k293)
            notice = msg
            cb?.invoke(msg)
            return
        }
        ready = true
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                started = true
                speaking = true
                cancelWatchdog()
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId == LAST) {
                    speaking = false
                    abandonFocus()
                }
            }

            @Deprecated("kept for older engines")
            override fun onError(utteranceId: String?) {
                cancelWatchdog()
                speaking = false
                notice = str(com.mohamed.salih.zoharybrowser.R.string.k294)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                cancelWatchdog()
                speaking = false
                notice = str(com.mohamed.salih.zoharybrowser.R.string.k294)
            }
        })
        val job = pending
        pending = null
        job?.let { (text, cb) -> start(engine, text, cb) }
    }

    private fun start(engine: TextToSpeech, text: String, onMessage: (String) -> Unit) {
        val ctx = appCtx ?: return
        // route it as speech on the media stream, so a silent-notification profile still speaks
        runCatching {
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
        }
        // His choice reads the page, not a guess from the text. Arabic first when he has not
        // chosen yet, because the app speaks Arabic; if that voice is missing we say so and stop.
        // the engine may only come up now: detect again from the same text and page tag
        detected = detect(pageLang, text) ?: detected
        val wanted = manual ?: detected ?: defaultLanguage(engine)
        if (wanted == null) {
            speaking = false
            val msg = str(com.mohamed.salih.zoharybrowser.R.string.k295)
            notice = msg
            onMessage(msg)
            return
        }
        val applied = runCatching { engine.setLanguage(wanted) }
            .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (applied < TextToSpeech.LANG_AVAILABLE) {
            speaking = false
            voiceLabel = null
            val msg = if (wanted.language == "ar") {
                str(com.mohamed.salih.zoharybrowser.R.string.k298)
            } else {
                str(com.mohamed.salih.zoharybrowser.R.string.k327)
            }
            notice = msg
            onMessage(msg)
            return
        }
        voiceLabel = voiceName(engine, wanted)
        requestFocus(ctx)
        runCatching { engine.stop() }
        val parts = chunks(text)
        if (parts.isEmpty()) {
            speaking = false
            onMessage(str(com.mohamed.salih.zoharybrowser.R.string.k292))
            return
        }
        started = false
        var accepted = 0
        parts.forEachIndexed { index, part ->
            val id = if (index == parts.lastIndex) LAST else "zohary-speech-" + index
            val mode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val result = runCatching { engine.speak(part, mode, null, id) }
                .getOrDefault(TextToSpeech.ERROR)
            if (result == TextToSpeech.SUCCESS) accepted++
        }
        if (accepted == 0) {
            speaking = false
            abandonFocus()
            val msg = str(com.mohamed.salih.zoharybrowser.R.string.k294)
            notice = msg
            onMessage(msg)
            return
        }
        speaking = true
        // The engine accepted the text but never started: say so instead of leaving a silent bar.
        cancelWatchdog()
        val w = Runnable {
            if (!started) {
                speaking = false
                notice = str(com.mohamed.salih.zoharybrowser.R.string.k294)
            }
        }
        watchdog = w
        main.postDelayed(w, 2500)
    }

    /**
     * What the page is, decided in this order: the text itself when it is clearly Arabic or
     * clearly not (an in-place translation leaves the page's old lang attribute behind, and the
     * text is what is actually being read), then the page's own lang attribute. The result is
     * matched to a voice the phone really has; null means this phone cannot read that language.
     */
    private fun detect(pageLang: String?, text: String): Locale? {
        val engine = tts ?: return null
        val installed = runCatching { engine.availableLanguages }.getOrNull().orEmpty()
        if (installed.isEmpty()) return null
        val arabic = text.any { it in '\u0600'..'\u06FF' }
        val tag = pageLang?.trim()?.lowercase().orEmpty()
        val wantArabic = arabic || tag.startsWith("ar")
        if (wantArabic) {
            return installed.firstOrNull { it.language == "ar" && it.country == "EG" }
                ?: installed.firstOrNull { it.language == "ar" }
                ?: return null
        }
        val want = tag.substringBefore('-').substringBefore('_')
        if (want.isNotBlank()) {
            installed.firstOrNull { it.language == want && it.country.isNotBlank() }
                ?.let { return it }
            installed.firstOrNull { it.language == want }?.let { return it }
        }
        val device = Locale.getDefault()
        return installed.firstOrNull { it.language == device.language } ?: installed.firstOrNull()
    }

    /** Arabic first when the phone has it, otherwise the phone's own language. */
    private fun defaultLanguage(engine: TextToSpeech): Locale? {
        val installed = runCatching { engine.availableLanguages }.getOrNull().orEmpty()
        val arabic = installed.firstOrNull { it.language == "ar" && it.country == "EG" }
            ?: installed.firstOrNull { it.language == "ar" }
        if (arabic != null) return arabic
        val device = Locale.getDefault()
        val result = runCatching { engine.setLanguage(device) }.getOrDefault(-2)
        return if (result >= 0) device else installed.firstOrNull()
    }

    private fun requestFocus(ctx: Context) {
        runCatching {
            val manager = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .build()
                manager.requestAudioFocus(request)
                focusRequest = request
            } else {
                @Suppress("DEPRECATION")
                manager.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        }
    }

    private fun abandonFocus() {
        runCatching {
            val manager = appCtx?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val request = focusRequest
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && request is AudioFocusRequest) {
                manager.abandonAudioFocusRequest(request)
            } else if (request == null) {
                @Suppress("DEPRECATION")
                manager.abandonAudioFocus(null)
            }
            focusRequest = null
        }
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

    private fun cancelWatchdog() {
        watchdog?.let { main.removeCallbacks(it) }
        watchdog = null
    }

    fun stop() {
        cancelWatchdog()
        runCatching { tts?.stop() }
        speaking = false
        abandonFocus()
    }

    fun dismissNotice() {
        notice = null
    }

    /** Straight to the screen where a voice is installed. Never silently does nothing. */
    fun openSettings(ctx: Context) {
        val candidates = listOf(
            Intent("com.android.settings.TTS_SETTINGS"),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val opened = runCatching { ctx.startActivity(intent) }.isSuccess
            if (opened) return
        }
    }

    private fun str(id: Int): String = appCtx?.getString(id).orEmpty()
}
