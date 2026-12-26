package com.c1benk.muse.update

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.c1benk.muse.R
import com.c1benk.muse.SquareApplication

/** Covers the whole app, with no way past it but updating. */
@Composable
fun ForcedUpdateGate() {
    val required by ForcedUpdate.required.collectAsStateWithLifecycle()
    val update = required ?: return

    val context = LocalContext.current
    val updater = remember(context) { (context.applicationContext as SquareApplication).updater }
    val state by updater.state.collectAsStateWithLifecycle()

    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        if (updater.canInstall()) updater.install(update)
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.update_required_title),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Text(
                    stringResource(R.string.update_required_body, update.version),
                    textAlign = TextAlign.Center,
                )
                if (update.notes.isNotEmpty()) {
                    Text(update.notes, style = MaterialTheme.typography.bodySmall)
                }
                val downloading = state as? Updater.State.Downloading
                if (downloading != null) {
                    Text(stringResource(R.string.update_downloading))
                    val progress = downloading.progress
                    if (progress == null) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    }
                } else {
                    if (state is Updater.State.Failed) {
                        Text(stringResource(R.string.update_failed))
                    }
                    Button(
                        onClick = {
                            if (updater.canInstall()) {
                                updater.install(update)
                            } else {
                                permission.launch(updater.permissionIntent())
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.update_now))
                    }
                }
            }
        }
    }
}
