package com.c1benk.muse.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Palette
import com.c1benk.muse.R
import com.c1benk.muse.SquareApplication
import com.c1benk.muse.theming.ThemeController
import com.c1benk.muse.theming.ThemeEndpoints
import com.c1benk.muse.ui.glass.backdrop.Backdrop
import com.c1benk.muse.ui.theme.InkDim
import com.c1benk.muse.ui.theme.LocalLightTheme
import com.c1benk.muse.ui.theme.softShadow
import kotlinx.coroutines.launch

/**
 * Settings row and dialog for the seasonal theme: shows what is active, lets
 * the owner load a draft URL live before publishing, and lets them fetch the
 * published signed manifest without restarting the app.
 */
@Composable
internal fun SeasonalThemeSection(backdrop: Backdrop) {
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext as SquareApplication }
    val controller = remember(app) { app.themeController }
    val enabled by controller.enabled.collectAsStateWithLifecycle()
    val activeTheme by controller.activeTheme.collectAsStateWithLifecycle()
    val previewing by controller.previewing.collectAsStateWithLifecycle()
    var showDialog by remember { mutableStateOf(false) }
    val themeName = activeTheme?.name

    Section(stringResource(R.string.seasonal_theme_title)) {
        DownloadSwitch(
            label = stringResource(R.string.seasonal_theme_enable),
            checked = enabled,
            backdrop = backdrop,
            icon = PhosphorIcons.Regular.Palette,
            onChange = controller::setEnabled,
        )
        RowDivider()
        InfoRow(
            label = stringResource(R.string.seasonal_theme_active),
            value = when {
                previewing -> stringResource(R.string.seasonal_theme_previewing)
                themeName == null -> stringResource(R.string.seasonal_theme_none)
                else -> themeName
            },
        )
        RowDivider()
        ActionRow(
            label = stringResource(R.string.seasonal_theme_open),
            destructive = false,
            icon = PhosphorIcons.Regular.Palette,
        ) { showDialog = true }
    }

    if (showDialog) {
        ThemePreviewDialog(controller = controller, onDismiss = { showDialog = false })
    }
}

@Composable
private fun ThemePreviewDialog(controller: ThemeController, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf(ThemeEndpoints.MANIFEST_URL) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    val previewing by controller.previewing.collectAsStateWithLifecycle()
    val light = LocalLightTheme.current

    val loadingText = stringResource(R.string.seasonal_theme_loading)
    val previewLoadedText = stringResource(R.string.seasonal_theme_preview_loaded)
    val updateCheckedText = stringResource(R.string.seasonal_theme_update_checked)
    val previewStoppedText = stringResource(R.string.seasonal_theme_preview_stopped)
    val failedTemplate = stringResource(R.string.seasonal_theme_failed)

    fun resultMessage(result: Result<Unit>, success: String): String =
        result.fold(
            onSuccess = { success },
            onFailure = { failedTemplate.format(it.message ?: it.javaClass.simpleName) },
        )

    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = if (light) Color(0xFFF7F7FA) else Color(0xFF202126),
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .softShadow(RoundedCornerShape(28.dp), elevation = 24.dp),
        ) {
            Column(
                Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(R.string.seasonal_theme_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    stringResource(R.string.seasonal_theme_dialog_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkDim,
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(stringResource(R.string.seasonal_theme_url)) },
                    maxLines = 4,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                message?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (previewing) {
                        TextButton(
                            enabled = !busy,
                            onClick = {
                                controller.stopPreview()
                                failed = false
                                message = previewStoppedText
                            },
                        ) {
                            Text(stringResource(R.string.seasonal_theme_stop_preview))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        enabled = !busy && url.isNotBlank(),
                        onClick = {
                            busy = true
                            failed = false
                            message = null
                            scope.launch {
                                val result = controller.preview(url.trim())
                                val text = resultMessage(result, previewLoadedText)
                                failed = result.isFailure
                                message = text
                                busy = false
                            }
                        },
                    ) {
                        Text(
                            if (busy) loadingText else stringResource(R.string.seasonal_theme_load_preview),
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        enabled = !busy,
                        onClick = {
                            busy = true
                            failed = false
                            message = null
                            scope.launch {
                                val result = controller.refresh()
                                val text = resultMessage(result, updateCheckedText)
                                failed = result.isFailure
                                message = text
                                busy = false
                            }
                        },
                    ) {
                        Text(stringResource(R.string.seasonal_theme_check_update))
                    }
                    TextButton(enabled = !busy, onClick = onDismiss) {
                        Text(stringResource(R.string.close))
                    }
                }
            }
        }
    }
}
