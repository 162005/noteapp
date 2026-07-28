package com.hsyn.noteapp.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hsyn.noteapp.data.local.NoteWithTags
import com.hsyn.noteapp.data.local.TagEntity
import com.hsyn.noteapp.data.repository.NoteRepository
import com.hsyn.noteapp.di.ServiceLocator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Not listesi ekraninin durumu ve islemleri. */
class NotesViewModel(private val repository: NoteRepository) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTagId = MutableStateFlow<Long?>(null)
    val selectedTagId: StateFlow<Long?> = _selectedTagId.asStateFlow()

    val tags: StateFlow<List<TagEntity>> = repository.observeTags()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /**
     * Arama metni veya secili etiket degistiginde liste kendini yeniler.
     *
     * flatMapLatest onemli: kullanici yazmaya devam ederken eski sorgunun
     * sonucu gelirse listeyi bir an icin yanlis doldurmasin diye onceki
     * veritabani akisi iptal edilir.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val notes: StateFlow<List<NoteWithTags>> =
        combine(_searchQuery, _selectedTagId) { query, tagId -> query to tagId }
            .flatMapLatest { (query, tagId) -> repository.observeNotes(query, tagId) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun onSearchQueryChange(value: String) {
        _searchQuery.value = value
    }

    /** Ayni etikete tekrar basmak filtreyi kaldirir. */
    fun onTagClick(tagId: Long) {
        _selectedTagId.value = if (_selectedTagId.value == tagId) null else tagId
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch { repository.deleteNote(noteId) }
    }

    companion object {
        /**
         * Ekran arka plana alindiginda veritabani akisini hemen kesmeyip
         * 5 saniye bekleriz. Ekran donusu gibi kisa kesintilerde sorgu
         * bosuna yeniden calismaz.
         */
        private const val STOP_TIMEOUT_MS = 5_000L

        val Factory = viewModelFactory {
            initializer { NotesViewModel(ServiceLocator.noteRepository) }
        }
    }
}
