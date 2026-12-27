package com.mohamed.salih.zoharybrowser.core

import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** What another app handed us: a shared link, shared text, or a VIEW url. */
object Incoming {

    private val urlRegex = Regex("https?://[^\\s]+", RegexOption.IGNORE_CASE)

    fun read(intent: Intent?): String? {
        if (intent == null) return null
        return when (intent.action) {
            Intent.ACTION_VIEW -> intent.dataString?.takeIf { it.isNotBlank() }
            Intent.ACTION_SEND -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                    ?: intent.getStringExtra(Intent.EXTRA_SUBJECT)
                val body = text?.trim().orEmpty()
                if (body.isEmpty()) {
                    null
                } else {
                    // a shared message can carry a link inside text; take the first one
                    urlRegex.find(body)?.value ?: body
                }
            }
            else -> null
        }
    }
}

/** Asks the browser to open find-in-page; bumped from the menu. */
object FindSignal {
    var pending by mutableStateOf(0)
}

/** Cold start and onNewIntent both land here; the UI picks it up once. */
object ShareSignal {
    var pending by mutableStateOf<String?>(null)
}
