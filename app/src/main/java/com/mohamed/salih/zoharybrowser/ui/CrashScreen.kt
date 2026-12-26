package com.mohamed.salih.zoharybrowser.ui

import com.mohamed.salih.zoharybrowser.R

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Shown on the next launch when the previous one crashed, with the trace on screen. */
@Composable
fun CrashScreen(
    trace: String,
    version: String,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Zc.panel)
            .padding(20.dp)
    ) {
        Text(stringResource(R.string.k157), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.k067, version),
            style = MaterialTheme.typography.bodyMedium,
            color = Zc.textDim
        )
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Zc.panel)
                .verticalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            Text(
                trace,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Start
                ),
                color = Color(0xFFB9C0DC)
            )
        }
        Spacer(Modifier.height(14.dp))
        GradientButton(stringResource(R.string.k219), Modifier.fillMaxWidth()) { onDismiss() }
        Spacer(Modifier.height(10.dp))
        OutlineButton(stringResource(R.string.k028), Modifier.fillMaxWidth(), icon = Zi.Share) { onShare() }
    }
}

@Composable
fun CrashBadge(unused: Unit = Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {}
}
