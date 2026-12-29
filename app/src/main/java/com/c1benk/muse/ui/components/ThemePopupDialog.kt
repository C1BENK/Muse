package com.c1benk.muse.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.X
import com.c1benk.muse.R
import com.c1benk.muse.SquareApplication
import com.c1benk.muse.theming.ThemePopup
import com.c1benk.muse.ui.theme.InkDim
import com.c1benk.muse.ui.theme.LocalLightTheme
import com.c1benk.muse.ui.theme.softShadow

/**
 * Shows the seasonal launch popup as a centred card, at most once per local
 * day. The day is claimed by [com.c1benk.muse.theming.ThemeController] so a
 * rotation or a second composition does not repeat it.
 */
@Composable
fun ThemePopupHost(ready: Boolean) {
    if (!ready) return
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext as SquareApplication }
    val controller = remember(app) { app.themeController }
    val manifest by controller.manifest.collectAsStateWithLifecycle()
    val enabled by controller.enabled.collectAsStateWithLifecycle()
    val previewing by controller.previewing.collectAsStateWithLifecycle()
    var popup by remember { mutableStateOf<ThemePopup?>(null) }

    LaunchedEffect(manifest?.version, manifest?.popup?.id, enabled, previewing) {
        if (enabled && !previewing && popup == null) {
            popup = controller.claimPopup()
        }
    }

    popup?.let { shown ->
        ThemeAdDialog(popup = shown, onDismiss = { popup = null })
    }
}

@Composable
private fun ThemeAdDialog(popup: ThemePopup, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val light = LocalLightTheme.current
    val image = popup.imageUrl?.takeIf { it.isNotBlank() }
    val buttonText = popup.buttonText?.takeIf { it.isNotBlank() }
    val buttonUrl = popup.buttonUrl?.takeIf { it.isNotBlank() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = if (light) Color(0xFFF7F7FA) else Color(0xFF202126),
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .softShadow(RoundedCornerShape(28.dp), elevation = 26.dp),
            ) {
                Box(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth()) {
                        if (image != null) {
                            AsyncImage(
                                model = image,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(2f),
                            )
                        }
                        Column(
                            Modifier.padding(
                                start = 22.dp,
                                end = 22.dp,
                                top = if (image == null) 26.dp else 18.dp,
                                bottom = 20.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (popup.title.isNotBlank()) {
                                Text(
                                    popup.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(end = 36.dp),
                                )
                            }
                            if (popup.body.isNotBlank()) {
                                Text(
                                    popup.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkDim,
                                )
                            }
                            if (buttonText != null && buttonUrl != null) {
                                Button(
                                    onClick = {
                                        openExternal(context, buttonUrl)
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                ) {
                                    Text(buttonText)
                                }
                            }
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(36.dp)
                            .background(Color.Black.copy(alpha = 0.38f), CircleShape),
                    ) {
                        Icon(
                            PhosphorIcons.Regular.X,
                            contentDescription = stringResource(R.string.close),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun openExternal(context: Context, url: String) {
    val uri = Uri.parse(url)
    val scheme = uri.scheme?.lowercase()
    if (scheme != "http" && scheme != "https") return
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, uri)
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
