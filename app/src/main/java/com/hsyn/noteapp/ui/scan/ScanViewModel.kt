package com.hsyn.noteapp.ui.scan

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hsyn.noteapp.R
import com.hsyn.noteapp.ai.AiError
import com.hsyn.noteapp.ai.AiService
import com.hsyn.noteapp.data.repository.NoteRepository
import com.hsyn.noteapp.di.ServiceLocator
import com.hsyn.noteapp.ocr.MlKitOcr
import com.hsyn.noteapp.ocr.OcrError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ScanUiState(
    val imageUri: Uri? = null,

    /** ML Kit'in okudugu ham metin. Duzeltilmemis hali. */
    val rawText: String? = null,

    /** Yapay zekanin duzelttigi metin. Henuz duzeltilmediyse null. */
    val cleanedText: String? = null,

    val isRecognizing: Boolean = false,
    val isCleaning: Boolean = false,

    /**
     * Gosterilecek hata metninin kaynak kimligi (strings.xml).
     * Metnin kendisi degil kimligi tutuluyor cunku ViewModel'in
     * Context bilmesi gerekmiyor.
     */
    @param:StringRes val errorRes: Int? = null,
    val errorArg: String? = null,

    val isDemoMode: Boolean = false,
) {
    /** Nota kaydedilecek metin: varsa duzeltilmis, yoksa ham metin. */
    val textToSave: String? get() = cleanedText ?: rawText

    val canClean: Boolean get() = !rawText.isNullOrBlank() && !isCleaning && !isRecognizing
    val canSave: Boolean get() = !textToSave.isNullOrBlank() && !isCleaning && !isRecognizing
}

/**
 * Tarama ekraninin mantigi: fotograf -> ham metin -> duzeltilmis metin -> not.
 *
 * Ham metin bilerek saklaniyor ve ekranda gosteriliyor. Iki sebebi var:
 * kullanici duzeltmenin ne kadar ise yaradigini gorebiliyor, ve model
 * yanlis bir "duzeltme" yaparsa aslina donebiliyor.
 */
class ScanViewModel(
    private val ocr: MlKitOcr,
    private val aiService: AiService,
    private val noteRepository: NoteRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ScanUiState(isDemoMode = aiService.isDemoMode))
    val state: StateFlow<ScanUiState> = _state.asStateFlow()

    /** Kameradan veya galeriden gorsel secildiginde cagrilir; OCR hemen baslar. */
    fun onImageSelected(uri: Uri) {
        _state.value = _state.value.copy(
            imageUri = uri,
            rawText = null,
            cleanedText = null,
            errorRes = null,
            errorArg = null,
            isRecognizing = true,
        )

        viewModelScope.launch {
            ocr.recognize(uri).fold(
                onSuccess = { text ->
                    _state.value = _state.value.copy(rawText = text, isRecognizing = false)
                },
                onFailure = { error ->
                    val ocrError = error as? OcrError
                    _state.value = _state.value.copy(
                        isRecognizing = false,
                        errorRes = ocrError?.messageRes ?: R.string.ocr_error_unexpected,
                        errorArg = ocrError?.messageArg ?: error.message,
                    )
                },
            )
        }
    }

    /** Ham metni yapay zekaya duzelttirir. */
    fun cleanUpText() {
        val raw = _state.value.rawText ?: return
        _state.value = _state.value.copy(isCleaning = true, errorRes = null, errorArg = null)

        viewModelScope.launch {
            aiService.cleanUpOcrText(raw).fold(
                onSuccess = { cleaned ->
                    _state.value = _state.value.copy(cleanedText = cleaned, isCleaning = false)
                },
                onFailure = { error ->
                    // Duzeltme basarisiz olsa da ham metin duruyor; kullanici
                    // yine de kaydedebilir. Bu yuzden sadece uyari gosteriyoruz.
                    val aiError = error as? AiError
                    _state.value = _state.value.copy(
                        isCleaning = false,
                        errorRes = aiError?.messageRes ?: R.string.ai_error_unexpected,
                        errorArg = aiError?.messageArg ?: error.message,
                    )
                },
            )
        }
    }

    /**
     * Metni yeni bir not olarak kaydeder.
     *
     * Basarili olursa olusan notun kimligi [onSaved] ile bildirilir ki
     * ekran dogrudan o notun duzenleme sayfasina gecebilsin.
     */
    fun saveAsNote(onSaved: (Long) -> Unit) {
        val text = _state.value.textToSave ?: return

        viewModelScope.launch {
            val noteId = noteRepository.saveNote(
                id = 0L,
                // Baslik olarak ilk satiri kullaniyoruz; kullanici sonra degistirebilir.
                title = text.lineSequence().firstOrNull()?.take(60).orEmpty(),
                content = text,
                rawOcrText = _state.value.rawText,
            )
            onSaved(noteId)
        }
    }

    fun dismissError() {
        _state.value = _state.value.copy(errorRes = null, errorArg = null)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ScanViewModel(
                    ocr = ServiceLocator.ocr,
                    aiService = ServiceLocator.aiService,
                    noteRepository = ServiceLocator.noteRepository,
                )
            }
        }
    }
}
