package com.mohamed.salih.zoharybrowser.ui

import com.mohamed.salih.zoharybrowser.R

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.mohamed.salih.zoharybrowser.core.QuickLink

@Composable
fun AddQuickLinkDialog(onDismiss: () -> Unit, onAdd: (QuickLink) -> Unit) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.k030)) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.k070)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(stringResource(R.string.k102)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = url.isNotBlank(),
                onClick = {
                    val clean = url.trim()
                    val full = when {
                        clean.startsWith("http://", true) || clean.startsWith("https://", true) -> clean
                        clean.contains("://") -> clean
                        else -> "https://" + clean
                    }
                    val label = name.trim().ifBlank { clean }
                    com.mohamed.salih.zoharybrowser.core.AdLog.add(
                        "home", "add shortcut: name=\"" + name + "\" url=\"" + url +
                            "\" -> \"" + label + "\" " + full
                    )
                    onAdd(QuickLink(label, full))
                }
            ) { Text(stringResource(R.string.k029)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.k036)) } },
        containerColor = Zc.card
    )
}

@Composable
fun TextInputDialog(
    title: String,
    label: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(value) }) { Text(stringResource(R.string.k166)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.k036)) } },
        containerColor = Zc.card
    )
}

@Composable
fun ChoiceDialog(
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (key, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(key) }
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (key == selected) Icon(Zi.Check, null, tint = Zc.mint, modifier = Modifier.size(20.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.k034)) } },
        containerColor = Zc.card
    )
}

@Composable
fun CrownDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Zi.Crown, null, tint = Zc.gold, modifier = Modifier.size(30.dp)) },
        title = { Text(stringResource(R.string.k012)) },
        text = { Text(stringResource(R.string.k207)) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.k151)) } },
        containerColor = Zc.card
    )
}

@Composable
fun ConfirmDialog(title: String, message: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) { Text(confirmLabel, color = Zc.red) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.k036)) } },
        containerColor = Zc.card
    )
}


/** Folder chooser that always works: the system picker is missing on his MIUI build. */
@Composable
fun DownloadFolderDialog(
    current: String,
    candidates: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit
) {
    var custom by remember { mutableStateOf(current) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.k222)) },
        text = {
            Column {
                candidates.forEach { (label, path) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(path) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                path,
                                style = MaterialTheme.typography.bodySmall,
                                color = Zc.textMuted,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                        if (path == current) Icon(Zi.Check, null, tint = Zc.mint, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = custom,
                    onValueChange = { custom = it; error = null },
                    label = { Text(stringResource(R.string.k232)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = Zc.red)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(custom.trim()) }) { Text(stringResource(R.string.k166)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.k036)) } },
        containerColor = Zc.card
    )
}
