package io.github.erenkng.vhscam.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.erenkng.vhscam.R
import kotlinx.coroutines.launch

/**
 * "A new version is ready": the release's notes and a button that downloads and installs it.
 * The app shows it once for each new release; Settings → Check for updates does the same any time.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatePrompt(release: Release, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // null: not started; a value: downloading (NaN while the size is unknown).
    var progress by remember { mutableStateOf<Float?>(null) }
    var failed by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.update_ready_title, release.version),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            val notes = remember(release.notes) { plainNotes(release.notes) }
            if (notes.isNotBlank()) {
                Text(
                    notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                )
            }
            val now = progress
            when {
                now != null -> {
                    Text(stringResource(R.string.update_downloading, release.version), style = MaterialTheme.typography.bodyMedium)
                    if (now.isNaN()) {
                        LinearWavyProgressIndicator(Modifier.fillMaxWidth())
                    } else {
                        LinearWavyProgressIndicator(progress = { now }, modifier = Modifier.fillMaxWidth())
                    }
                }
                else -> {
                    if (failed) {
                        Text(stringResource(R.string.update_failed), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
                        TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_later)) }
                        Button(onClick = {
                            failed = false
                            progress = Float.NaN
                            scope.launch {
                                runCatching {
                                    val apk = Updater.download(context, release) { p -> progress = p ?: Float.NaN }
                                    Updater.install(context, apk)
                                }.onFailure { failed = true }
                                progress = null
                            }
                        }) { Text(stringResource(R.string.update_install)) }
                    }
                }
            }
        }
    }
}

/** Release notes are Markdown; shows them as plain text without the marks. */
private fun plainNotes(markdown: String): String = markdown
    .lines()
    .filterNot { it.trimStart().startsWith("1.") && "Assets" in it || "**Assets**" in it }
    .joinToString("\n") { line ->
        line.trimStart('#', ' ').replace("**", "").replace(Regex("`([^`]*)`"), "$1").replace(Regex("^- "), "• ")
    }
    .replace(Regex("\n{3,}"), "\n\n")
    .trim()
