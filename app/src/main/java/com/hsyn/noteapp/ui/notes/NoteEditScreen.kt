package com.hsyn.noteapp.ui.notes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hsyn.noteapp.R
import com.hsyn.noteapp.export.NoteExporter
import com.hsyn.noteapp.ui.components.SelectableTagChip
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditScreen(
    noteId: Long,
    onBack: () -> Unit,
    onQuizReady: (Long) -> Unit,
    viewModel: NoteEditViewModel = viewModel(
        factory = NoteEditViewModel.factory(noteId),
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val allTags by viewModel.allTags.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }
    var newTagName by remember { mutableStateOf("") }
    var isExporting by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val exportFailedText = stringResource(R.string.export_failed)
    val chooserTitle = stringResource(R.string.export_chooser_title)
    val summaryHeading = stringResource(R.string.export_pdf_summary_heading)
    val scope = rememberCoroutineScope()

    val errorText = state.errorRes?.let { res ->
        if (state.errorArg != null) stringResource(res, state.errorArg!!) else stringResource(res)
    }
    LaunchedEffect(errorText) {
        errorText?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.dismissError()
        }
    }

    // Cihazin geri tusu de kaydetsin; sadece ust bardaki ok degil.
    // Aksi halde kullanici geri tusuyla cikinca yazdiklari kaybolurdu.
    BackHandler { viewModel.save(onBack) }

    Scaffold(
        // imePadding olmadan alt bardaki "Ozetle" ve "Test olustur" dugmeleri
        // klavyenin arkasinda kalir ve kullanici onlara hic ulasamaz.
        // Klavye acilinca icerik yukari kaysin diye ekleniyor.
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (noteId == 0L) R.string.edit_title_new
                            else R.string.edit_title_existing
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.save(onBack) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.edit_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        // Disa aktarma surerken dugme kapali: kullanici arka arkaya
                        // basip ayni dosyayi birden cok kez uretmesin.
                        enabled = state.content.isNotBlank() && !isExporting,
                        onClick = {
                            isExporting = true
                            scope.launch {
                                val uri = NoteExporter.exportToPdf(
                                    context = context,
                                    title = state.title,
                                    content = state.content,
                                    summary = state.summary,
                                    summaryHeading = summaryHeading,
                                )
                                isExporting = false
                                if (uri != null) {
                                    NoteExporter.share(context, uri, chooserTitle)
                                } else {
                                    snackbarHostState.showSnackbar(exportFailedText)
                                }
                            }
                        },
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = stringResource(R.string.export_share),
                        )
                    }
                    if (noteId != 0L) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = stringResource(R.string.edit_delete),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            BottomAppBar {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = viewModel::summarize,
                        enabled = state.canUseAi,
                        modifier = Modifier.weight(1f),
                    ) { Text(stringResource(R.string.edit_summarize)) }

                    Button(
                        onClick = { viewModel.generateQuiz(onQuizReady) },
                        enabled = state.canUseAi,
                        modifier = Modifier.weight(1f),
                    ) { Text(stringResource(R.string.edit_generate_quiz)) }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        // Yukleme bitmeden alanlari cizmiyoruz: bos deger bir an gorunup
        // kullanicinin yazisinin ustune yazilmasin.
        if (!state.isLoaded) return@Scaffold

        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            OutlinedTextField(
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                label = { Text(stringResource(R.string.edit_field_title)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = state.content,
                onValueChange = viewModel::onContentChange,
                label = { Text(stringResource(R.string.edit_field_content)) },
                minLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )

            // --- Etiketler ---
            Text(
                text = stringResource(R.string.tags_title),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                allTags.forEach { tag ->
                    SelectableTagChip(
                        tag = tag,
                        selected = tag.id in state.selectedTagIds,
                        onClick = { viewModel.toggleTag(tag.id) },
                    )
                }
                AssistChip(
                    onClick = { showTagDialog = true },
                    label = { Text(stringResource(R.string.tags_add)) },
                )
            }

            if (state.isDemoMode) {
                Text(
                    text = stringResource(R.string.edit_demo_notice),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else if (state.isTextTooShort && state.content.isNotBlank()) {
                // Bilerek isTextTooShort kullaniliyor, canUseAi degil: canUseAi
                // uretim sirasinda da false oluyor ve "notu uzat" uyarisi
                // yanlislikla islem sirasinda gorunuyordu.
                Text(
                    text = stringResource(R.string.edit_ai_needs_text),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            if (state.isSummarizing) {
                ProgressRow(stringResource(R.string.edit_summarizing))
            }
            if (state.isGeneratingQuiz) {
                ProgressRow(stringResource(R.string.edit_generating_quiz))
            }

            state.summary?.let { ozet ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.edit_summary_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = ozet,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
        }
    }

    if (showTagDialog) {
        AlertDialog(
            onDismissRequest = { showTagDialog = false; newTagName = "" },
            title = { Text(stringResource(R.string.tags_add)) },
            text = {
                OutlinedTextField(
                    value = newTagName,
                    onValueChange = { newTagName = it },
                    label = { Text(stringResource(R.string.tags_add_hint)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newTagName.isNotBlank(),
                    onClick = {
                        viewModel.addTag(newTagName)
                        newTagName = ""
                        showTagDialog = false
                    },
                ) { Text(stringResource(R.string.tags_add)) }
            },
            dismissButton = {
                TextButton(onClick = { showTagDialog = false; newTagName = "" }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.edit_delete_confirm_title)) },
            text = { Text(stringResource(R.string.edit_delete_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.delete(onBack)
                    },
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ProgressRow(label: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
    }
}
