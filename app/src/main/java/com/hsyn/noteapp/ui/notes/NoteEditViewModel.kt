package com.hsyn.noteapp.ui.notes

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hsyn.noteapp.R
import com.hsyn.noteapp.ai.AiError
import com.hsyn.noteapp.ai.AiService
import com.hsyn.noteapp.data.local.TagEntity
import com.hsyn.noteapp.data.repository.NoteRepository
import com.hsyn.noteapp.data.repository.QuizRepository
import com.hsyn.noteapp.di.ServiceLocator
import com.hsyn.noteapp.ui.theme.TagColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NoteEditUiState(
    val title: String = "",
    val content: String = "",
    val summary: String? = null,

    /** Veritabanindan yukleme bitti mi. Bitmeden alanlari cizmeyiz ki yazi kaybolmasin. */
    val isLoaded: Boolean = false,

    val isSummarizing: Boolean = false,
    val isGeneratingQuiz: Boolean = false,

    /** Bu nota bagli etiketlerin kimlikleri. */
    val selectedTagIds: Set<Long> = emptySet(),

    @param:StringRes val errorRes: Int? = null,
    val errorArg: String? = null,

    val isDemoMode: Boolean = false,
) {
    /** Metin yapay zeka icin cok mu kisa. */
    val isTextTooShort: Boolean
        get() = content.length < MIN_CONTENT_LENGTH

    /** Yapay zeka islemleri icin yeterli metin var mi ve baska bir islem sürmüyor mu. */
    val canUseAi: Boolean
        get() = !isTextTooShort && !isSummarizing && !isGeneratingQuiz

    private companion object {
        const val MIN_CONTENT_LENGTH = 30
    }
}

/**
 * Tek bir notun duzenlenmesi ve uzerindeki yapay zeka islemleri.
 *
 * [noteId] sifirsa yeni not olusturuluyor demektir.
 */
class NoteEditViewModel(
    private val noteRepository: NoteRepository,
    private val quizRepository: QuizRepository,
    private val aiService: AiService,
    private val noteId: Long,
) : ViewModel() {

    private val _state = MutableStateFlow(NoteEditUiState(isDemoMode = aiService.isDemoMode))
    val state: StateFlow<NoteEditUiState> = _state.asStateFlow()

    /** Uygulamadaki tum etiketler; kullanici var olanlardan secebilsin diye. */
    val allTags: StateFlow<List<TagEntity>> = noteRepository.observeTags()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Kaydettikten sonra olusan gercek kimlik; yeni notta 0'dan farklilasir. */
    private var currentId: Long = noteId

    init {
        if (noteId == 0L) {
            _state.value = _state.value.copy(isLoaded = true)
        } else {
            viewModelScope.launch {
                val existing = noteRepository.observeNote(noteId).first()
                _state.value = if (existing == null) {
                    // Not silinmis olabilir; bos ama yuklenmis kabul ediyoruz.
                    _state.value.copy(isLoaded = true)
                } else {
                    _state.value.copy(
                        title = existing.note.title,
                        content = existing.note.content,
                        summary = existing.note.summary,
                        selectedTagIds = existing.tags.map { it.id }.toSet(),
                        isLoaded = true,
                    )
                }
            }
        }
    }

    fun onTitleChange(value: String) {
        _state.value = _state.value.copy(title = value)
    }

    fun onContentChange(value: String) {
        _state.value = _state.value.copy(content = value)
    }

    /**
     * Notu kaydeder, is bitince [onSaved] cagrilir.
     *
     * Geri donmeden once kaydin tamamlanmasini beklemek onemli: ekran
     * kapaninca ViewModel'in is parcaciklari iptal edilir, yariya kalmis
     * bir yazma islemi veri kaybina yol acardi.
     */
    fun save(onSaved: () -> Unit) {
        val current = _state.value
        // Tamamen bos notu kaydetmenin anlami yok; listeyi bos kayitla kirletmeyelim.
        if (current.title.isBlank() && current.content.isBlank()) {
            onSaved()
            return
        }
        viewModelScope.launch {
            persist()
            onSaved()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        if (currentId == 0L) {
            onDeleted()
            return
        }
        viewModelScope.launch {
            noteRepository.deleteNote(currentId)
            onDeleted()
        }
    }

    /** Notu ozetler ve ozeti kalici olarak nota isler. */
    fun summarize() {
        val content = _state.value.content
        _state.value = _state.value.copy(isSummarizing = true, errorRes = null, errorArg = null)

        viewModelScope.launch {
            // Ozet nota yazilacagi icin notun once kaydedilmis olmasi gerekiyor.
            persist()

            aiService.summarize(content).fold(
                onSuccess = { summary ->
                    noteRepository.updateSummary(currentId, summary)
                    _state.value = _state.value.copy(summary = summary, isSummarizing = false)
                },
                onFailure = { error -> reportError(error) { copy(isSummarizing = false) } },
            )
        }
    }

    /**
     * Nottan test uretir ve kaydeder; hazir olunca test kimligiyle
     * [onQuizReady] cagrilir ki ekran cozme sayfasina gecebilsin.
     */
    fun generateQuiz(onQuizReady: (Long) -> Unit) {
        val content = _state.value.content
        _state.value = _state.value.copy(isGeneratingQuiz = true, errorRes = null, errorArg = null)

        viewModelScope.launch {
            // Test notun kimligine bagli (yabanci anahtar), once kaydetmeliyiz.
            persist()

            aiService.generateQuiz(content, QUESTION_COUNT).fold(
                onSuccess = { questions ->
                    val quizId = quizRepository.saveGeneratedQuiz(currentId, questions)
                    _state.value = _state.value.copy(isGeneratingQuiz = false)
                    onQuizReady(quizId)
                },
                onFailure = { error -> reportError(error) { copy(isGeneratingQuiz = false) } },
            )
        }
    }

    fun dismissError() {
        _state.value = _state.value.copy(errorRes = null, errorArg = null)
    }

    /** Var olan bir etiketi nota ekler veya cikarir. */
    fun toggleTag(tagId: Long) {
        val current = _state.value.selectedTagIds
        _state.value = _state.value.copy(
            selectedTagIds = if (tagId in current) current - tagId else current + tagId,
        )
    }

    /**
     * Yeni etiket olusturur (ayni isimde varsa onu kullanir) ve nota ekler.
     *
     * Renk, mevcut etiket sayisina gore siradaki paletten seciliyor;
     * boylece etiketler birbirinden ayirt edilebilir renklerde oluyor.
     */
    fun addTag(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return

        viewModelScope.launch {
            val colorIndex = allTags.value.size.mod(TagColors.COUNT)
            val tagId = noteRepository.getOrCreateTag(trimmed, colorIndex)
            if (tagId != 0L) {
                _state.value = _state.value.copy(
                    selectedTagIds = _state.value.selectedTagIds + tagId,
                )
            }
        }
    }

    /** Notu veritabanina yazar, etiketlerini isler ve [currentId] degerini gunceller. */
    private suspend fun persist() {
        val current = _state.value
        val title = current.title.ifBlank {
            current.content.lineSequence().firstOrNull()?.take(60).orEmpty()
        }
        currentId = noteRepository.saveNote(
            id = currentId,
            title = title,
            content = current.content,
        )
        if (currentId != 0L) {
            noteRepository.setTagsOfNote(currentId, current.selectedTagIds.toList())
        }
    }

    /**
     * Hatayi ekranda gosterilebilir hale getirir.
     *
     * [reset] ile ilgili yukleniyor bayragi kapatilir; boylece her cagri
     * kendi bayragini temizler ve digerlerine dokunmaz.
     */
    private fun reportError(error: Throwable, reset: NoteEditUiState.() -> NoteEditUiState) {
        val aiError = error as? AiError
        _state.value = _state.value.reset().copy(
            errorRes = aiError?.messageRes ?: R.string.ai_error_unexpected,
            errorArg = aiError?.messageArg ?: error.message,
        )
    }

    companion object {
        /** Uretilecek soru sayisi. Ucretsiz katmani zorlamayan, sinav hissi veren bir sayi. */
        private const val QUESTION_COUNT = 8

        /**
         * Duzenlenecek notun kimligi fabrikaya parametre olarak veriliyor.
         * Her not icin ayri bir gezinme hedefi (ve ayri bir ViewModel deposu)
         * oldugu icin bu guvenli.
         */
        fun factory(noteId: Long) = viewModelFactory {
            initializer {
                NoteEditViewModel(
                    noteRepository = ServiceLocator.noteRepository,
                    quizRepository = ServiceLocator.quizRepository,
                    aiService = ServiceLocator.aiService,
                    noteId = noteId,
                )
            }
        }
    }
}
