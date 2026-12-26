package com.mohamed.salih.zoharybrowser.core

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

/**
 * Reads text off a picture with ML Kit on the device. The models are the Play-services variants,
 * so they download once and then work offline; nothing leaves the phone for OCR.
 */
object Ocr {

    fun read(ctx: Context, uri: Uri, onDone: (String, String?) -> Unit) {
        val image = runCatching { InputImage.fromFilePath(ctx, uri) }.getOrNull()
        if (image == null) {
            onDone("", "مش قادر أقرا الصورة دي")
            return
        }
        val recognizer: TextRecognizer =
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        var finished = false
        fun done(text: String, error: String?) {
            if (finished) return
            finished = true
            runCatching { recognizer.close() }
            onDone(text, error)
        }

        recognizer.process(image)
            .addOnSuccessListener { result ->
                val text = result.text.trim()
                if (text.isEmpty()) done("", "مفيش نص واضح في الصورة") else done(text, null)
            }
            .addOnFailureListener { e ->
                done("", "قارئ النصوص مش متاح على الجهاز (" + e.javaClass.simpleName + ")")
            }
    }
}
