package com.mohamed.salih.zoharybrowser.ui

import com.mohamed.salih.zoharybrowser.R

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.mohamed.salih.zoharybrowser.core.DomTranslate
import com.mohamed.salih.zoharybrowser.core.Ocr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Translate screen: typed text, a camera shot, or a picture from the gallery.
 * OCR runs on the device; only the text goes to the translation service.
 */
@Composable
fun TranslateScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(0) }          // 0 text, 1 camera, 2 gallery
    var target by remember { mutableStateOf("ar") }     // ar | en
    var source by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var note by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var captured by remember { mutableStateOf<Uri?>(null) }

    fun runTranslate() {
        val text = source.trim()
        if (text.isEmpty()) {
            note = ctx.getString(R.string.k061)
            return
        }
        busy = true
        note = null
        scope.launch(Dispatchers.IO) {
            val plain = DomTranslate.translatePlain(text, target)
            withContext(Dispatchers.Main) {
                busy = false
                if (plain.error != null) {
                    note = ctx.getString(R.string.k078) + plain.error
                } else {
                    result = plain.text
                    note = if (plain.alternative) ctx.getString(R.string.k046) else null
                }
            }
        }
    }

    fun readImage(uri: Uri) {
        busy = true
        note = ctx.getString(R.string.k128)
        Ocr.read(ctx, uri) { text, error ->
            busy = false
            if (error != null) {
                note = error
            } else {
                source = text
                note = ctx.getString(R.string.k119)
            }
        }
    }

    val captureUri = remember {
        runCatching {
            val f = File(ctx.filesDir, "capture.jpg")
            FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
        }.getOrNull()
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) captureUri?.let { readImage(it) }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) readImage(uri)
    }

    Backdrop(BackdropKind.AURORA) {
        Column(Modifier.fillMaxSize()) {
            TopBar(stringResource(R.string.k076), onBack = onBack)
            TopBannerSlot("translate-top")
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Zc.cardTop)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(stringResource(R.string.k276), stringResource(R.string.k203), stringResource(R.string.k185)).forEachIndexed { i, label ->
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (mode == i) Zc.purple else Color.Transparent)
                                .clickable { mode = i }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (mode == i) Color.White else Zc.textDim
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ar" to stringResource(R.string.k038), "en" to stringResource(R.string.k037)).forEach { (code, label) ->
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (target == code) Zc.purple.copy(alpha = 0.18f) else Zc.card)
                                .clickable { target = code }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (target == code) Zc.purpleLight else Zc.textDim
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                if (mode == 1) {
                    GlassCard(Modifier.fillMaxWidth(), radius = 20.dp) {
                        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Zi.Language, null, tint = Zc.cyan, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                stringResource(R.string.k186),
                                style = MaterialTheme.typography.bodySmall,
                                color = Zc.textDim,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            GradientButton(stringResource(R.string.k058), Modifier.fillMaxWidth(), height = 48.dp) {
                                if (captureUri != null) camera.launch(captureUri) else note = ctx.getString(R.string.k103)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (mode == 2) {
                    GlassCard(Modifier.fillMaxWidth(), radius = 20.dp) {
                        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                stringResource(R.string.k049),
                                style = MaterialTheme.typography.bodySmall,
                                color = Zc.textDim,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            GradientButton(stringResource(R.string.k048), Modifier.fillMaxWidth(), height = 48.dp) {
                                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                GlassCard(Modifier.fillMaxWidth(), radius = 20.dp) {
                    Column(Modifier.padding(14.dp)) {
                        Text(stringResource(R.string.k117), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 90.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Zc.cardTop)
                                .padding(12.dp)
                        ) {
                            BasicTextField(
                                value = source,
                                onValueChange = { source = it },
                                textStyle = TextStyle(color = Zc.text, fontSize = 14.sp),
                                cursorBrush = SolidColor(Zc.purpleLight),
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (source.isEmpty()) {
                                Text(
                                    stringResource(R.string.k062),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Zc.textMuted
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        GradientButton(
                            if (busy) stringResource(R.string.k131) else stringResource(R.string.k141),
                            Modifier.fillMaxWidth(),
                            height = 50.dp
                        ) { if (!busy) runTranslate() }
                    }
                }

                if (result.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    GlassCard(Modifier.fillMaxWidth(), radius = 20.dp) {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.k076), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text(
                                    stringResource(R.string.k271),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Zc.purpleLight,
                                    modifier = Modifier.clickable {
                                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("zohary", result))
                                        note = ctx.getString(R.string.k047)
                                    }
                                )
                                Spacer(Modifier.width(14.dp))
                                Text(
                                    stringResource(R.string.k245),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Zc.purpleLight,
                                    modifier = Modifier.clickable {
                                        runCatching {
                                            ctx.startActivity(
                                                Intent.createChooser(
                                                    Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_TEXT, result)
                                                    },
                                                    ctx.getString(R.string.k246)
                                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(result, style = MaterialTheme.typography.bodyMedium, color = Zc.text)
                        }
                    }
                }



                note?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        it,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Zc.textDim,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    stringResource(R.string.k201),
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.textMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
            }

            // the page's bottom ad, outside the scroll so it can never sit over the text
            BannerSlot(slot = "translate-bottom")
        }
    }
}
