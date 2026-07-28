package com.hsyn.noteapp.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hsyn.noteapp.R
import com.hsyn.noteapp.data.local.NoteWithTags
import com.hsyn.noteapp.ui.components.EmptyState
import com.hsyn.noteapp.ui.components.SelectableTagChip
import com.hsyn.noteapp.ui.components.TagBadge
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteListScreen(
    onNoteClick: (Long) -> Unit,
    onNewNoteClick: () -> Unit,
    onScanClick: () -> Unit,
    viewModel: NotesViewModel = viewModel(factory = NotesViewModel.Factory),
) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val selectedTagId by viewModel.selectedTagId.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.notes_title)) },
                actions = {
                    // Ikon yerine metin: Material ikon paketinde kamera ikonu yok
                    // ve sirf bunun icin ayri bir paket eklemeye degmez.
                    TextButton(onClick = onScanClick) {
                        Text(stringResource(R.string.notes_scan_action))
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNewNoteClick) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.notes_new))
            }
        },
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {

            OutlinedTextField(
                value = searchQuery,
                onValueChange = viewModel::onSearchQueryChange,
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.notes_search_hint)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            // Etiket filtresi yalnizca etiket varsa gosterilir; bos bir
            // satir yer kaplayip kafa karistirmasin.
            if (tags.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 8.dp),
                ) {
                    items(items = tags, key = { it.id }) { tag ->
                        SelectableTagChip(
                            tag = tag,
                            selected = selectedTagId == tag.id,
                            onClick = { viewModel.onTagClick(tag.id) },
                        )
                    }
                }
            }

            if (notes.isEmpty()) {
                EmptyState(
                    title = stringResource(
                        if (searchQuery.isBlank()) R.string.notes_empty_title
                        else R.string.notes_no_result_title
                    ),
                    description = if (searchQuery.isBlank()) {
                        stringResource(R.string.notes_empty_description)
                    } else {
                        stringResource(R.string.notes_no_result_description, searchQuery)
                    },
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp)) {
                    items(items = notes, key = { it.note.id }) { noteWithTags ->
                        NoteCard(
                            noteWithTags = noteWithTags,
                            onClick = { onNoteClick(noteWithTags.note.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteCard(
    noteWithTags: NoteWithTags,
    onClick: () -> Unit,
) {
    val note = noteWithTags.note
    // Card'in kendi onClick'i kullaniliyor, disaridan Modifier.clickable degil:
    // boylece dalga efekti kartin yuvarlatilmis kosesine gore kirpiliyor ve
    // kart erisilebilirlik agacinda "dugme" olarak gorunuyor.
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = note.title.ifBlank { stringResource(R.string.notes_untitled) },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (note.content.isNotBlank()) {
                Text(
                    text = note.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (noteWithTags.tags.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 10.dp),
                ) {
                    noteWithTags.tags.take(MAX_VISIBLE_TAGS).forEach { tag ->
                        TagBadge(tag = tag)
                    }
                }
            }

            Text(
                text = formatTimestamp(note.updatedAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

/** Kartta en fazla kac etiket gosterilecegi; fazlasi karti tasirirdi. */
private const val MAX_VISIBLE_TAGS = 3

private val timestampFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", Locale.forLanguageTag("tr"))

private fun formatTimestamp(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(timestampFormatter)
