package com.c1benk.muse.ui.onboarding

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Set by the app shell: opens the search page on a genre. */
object GenreSearch {
    var open: (String) -> Unit = {}
}

/** The genres picked on the way in, at the top of Home, and where to change them. */
@Composable
fun GenreRow() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("onboarding", Context.MODE_PRIVATE) }
    var picked by remember { mutableStateOf(prefs.getStringSet("genres", emptySet()).orEmpty().toSet()) }
    var editing by remember { mutableStateOf(false) }

    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(Genres.filter { it in picked }) { genre ->
            AssistChip(onClick = { GenreSearch.open(genre) }, label = { Text(genre) })
        }
        item {
            TextButton(onClick = { editing = true }) {
                Text(if (picked.isEmpty()) "Pilih genre favorit" else "Ubah genre")
            }
        }
    }

    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Genre favorit") },
            text = {
                LazyColumn(Modifier.height(320.dp)) {
                    items(Genres) { genre ->
                        FilterChip(
                            selected = genre in picked,
                            onClick = {
                                picked = if (genre in picked) picked - genre else picked + genre
                                prefs.edit().putStringSet("genres", picked).apply()
                            },
                            label = { Text(genre) },
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { editing = false }) { Text("Selesai") } },
        )
    }
}
