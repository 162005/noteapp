package com.hsyn.noteapp.ui.scan

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hsyn.noteapp.R
import com.hsyn.noteapp.ocr.ImageCapture
import com.hsyn.noteapp.ui.components.rememberImageFromUri

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
    onBack: () -> Unit,
    onNoteCreated: (Long) -> Unit,
    viewModel: ScanViewModel = viewModel(factory = ScanViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Kamera fotografi bizim verdigimiz adrese yazar; adresi burada tutuyoruz.
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { basarili ->
        if (basarili) pendingCameraUri?.let(viewModel::onImageSelected)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let(viewModel::onImageSelected)
    }

    // Hata metni burada cozuluyor: ViewModel sadece kaynak kimligini tutuyor.
    val errorText = state.errorRes?.let { res ->
        if (state.errorArg != null) stringResource(res, state.errorArg!!) else stringResource(res)
    }

    LaunchedEffect(errorText) {
        errorText?.let { mesaj ->
            snackbarHostState.showSnackbar(mesaj)
            viewModel.dismissError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.scan_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        val uri = ImageCapture.createImageUri(context)
                        pendingCameraUri = uri
                        cameraLauncher.launch(uri)
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.scan_take_photo)) }

                OutlinedButton(
                    onClick = {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.scan_pick_gallery)) }
            }

            val onizleme = rememberImageFromUri(state.imageUri)
            if (onizleme != null) {
                Image(
                    bitmap = onizleme,
                    contentDescription = stringResource(R.string.scan_photo_description),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .padding(top = 16.dp),
                )
            }

            if (state.isRecognizing) {
                LabeledProgress(stringResource(R.string.scan_recognizing))
            }

            state.rawText?.let { ham ->
                TextCard(
                    title = stringResource(R.string.scan_raw_title),
                    description = stringResource(R.string.scan_raw_description),
                    text = ham,
                    highlighted = false,
                )

                Button(
                    onClick = viewModel::cleanUpText,
                    enabled = state.canClean,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                ) {
                    Text(
                        stringResource(
                            if (state.isDemoMode) R.string.scan_clean_action_demo
                            else R.string.scan_clean_action
                        )
                    )
                }
            }

            if (state.isCleaning) {
                LabeledProgress(stringResource(R.string.scan_cleaning))
            }

            state.cleanedText?.let { duzeltilmis ->
                TextCard(
                    title = stringResource(R.string.scan_clean_title),
                    description = stringResource(R.string.scan_clean_description),
                    text = duzeltilmis,
                    highlighted = true,
                )
            }

            if (state.canSave) {
                Button(
                    onClick = { viewModel.saveAsNote(onNoteCreated) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                ) { Text(stringResource(R.string.scan_save)) }
            }
        }
    }
}

@Composable
private fun LabeledProgress(label: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.padding(end = 12.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
    }
}

@Composable
private fun TextCard(
    title: String,
    description: String,
    text: String,
    highlighted: Boolean,
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        colors = if (highlighted) {
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            )
        } else {
            CardDefaults.cardColors()
        },
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                description,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
            )
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
