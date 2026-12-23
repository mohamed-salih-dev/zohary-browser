package com.mohamed.salih.zoharybrowser.ui

// TEMPORARY DIAGNOSTIC SCREEN.
// Hidden behind seven taps on the version row in "من نحن". Delete this whole file, the
// seven-tap counter in AboutScreen, the Screen.AdLog entry and its branch in MainActivity
// once the ad problem is settled.

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AdLogScreen(onBack: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    val raw = com.mohamed.salih.zoharybrowser.core.AdLog.dump()
    val lines = raw.lines().filter { it.isNotBlank() }.takeLast(80)
    val body = if (lines.isEmpty()) "مفيش سطور في اللوج." else lines.joinToString("\n")

    Box(Modifier.fillMaxSize().background(Zc.panel)) {
        Column(Modifier.fillMaxSize()) {
            TopBar("سجل التشخيص", onBack = onBack)
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
            ) {
                Text("آخر 80 سطر", style = MaterialTheme.typography.labelMedium, color = Zc.textDim)
                Spacer(Modifier.height(8.dp))
                SelectionContainer {
                    Text(
                        body,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = Zc.text,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(16.dp))
                OutlineButton("نسخ اللوج", Modifier.fillMaxWidth(), height = 46.dp) {
                    clipboard.setText(AnnotatedString(body))
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
