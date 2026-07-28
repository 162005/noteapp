package com.hsyn.noteapp.data.repository

import com.hsyn.noteapp.data.local.NoteDao
import com.hsyn.noteapp.data.local.NoteEntity
import com.hsyn.noteapp.data.local.NoteWithTags
import com.hsyn.noteapp.data.local.TagEntity
import kotlinx.coroutines.flow.Flow

/**
 * Notlar icin tek giris noktasi.
 *
 * Ekranlar ve ViewModel'lar Room'u dogrudan gormez. Boylece ileride veri
 * kaynagi degisirse (ornegin bulut senkronu eklenirse) sadece bu sinif degisir.
 * Ayrica "arama metnini normallestirme" ve "guncelleme zamanini yazma" gibi
 * kurallar tek yerde toplanmis olur; her ekranda tekrar edilmez.
 */
class NoteRepository(private val dao: NoteDao) {

    fun observeNotes(query: String, tagId: Long?): Flow<List<NoteWithTags>> =
        dao.observeNotes(
            query = NoteEntity.normalizeForSearch(query),
            tagId = tagId,
        )

    fun observeNote(noteId: Long): Flow<NoteWithTags?> = dao.observeNote(noteId)

    fun observeTags(): Flow<List<TagEntity>> = dao.observeTags()

    /**
     * Notu kaydeder; kimlik 0 ise yeni kayit acar, degilse gunceller.
     * Yeni kaydin kimligini dondurur ki cagiran taraf duzenlemeye devam edebilsin.
     */
    suspend fun saveNote(
        id: Long,
        title: String,
        content: String,
        rawOcrText: String? = null,
        summary: String? = null,
    ): Long {
        val now = System.currentTimeMillis()
        val searchText = NoteEntity.normalizeForSearch(title, content)

        return if (id == 0L) {
            dao.insert(
                NoteEntity(
                    title = title,
                    content = content,
                    rawOcrText = rawOcrText,
                    summary = summary,
                    searchText = searchText,
                    createdAt = now,
                    updatedAt = now,
                )
            )
        } else {
            // Var olan kaydi okuyup uzerine yaziyoruz ki createdAt ve
            // burada verilmeyen alanlar (ornegin daha once uretilmis ozet) kaybolmasin.
            val existing = dao.getNote(id) ?: return 0L
            dao.update(
                existing.copy(
                    title = title,
                    content = content,
                    rawOcrText = rawOcrText ?: existing.rawOcrText,
                    summary = summary ?: existing.summary,
                    searchText = searchText,
                    updatedAt = now,
                )
            )
            id
        }
    }

    /** Yapay zekanin urettigi ozeti nota isler. */
    suspend fun updateSummary(noteId: Long, summary: String) {
        val existing = dao.getNote(noteId) ?: return
        dao.update(existing.copy(summary = summary, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteNote(noteId: Long) = dao.deleteById(noteId)

    /**
     * Etiketi ismiyle bulur, yoksa olusturur ve kimligini dondurur.
     * Kullanici ayni etiketi iki kez yazdiginda kopya olusmasini engeller.
     */
    suspend fun getOrCreateTag(name: String, colorIndex: Int): Long {
        val trimmed = name.trim()
        dao.findTagByName(trimmed)?.let { return it.id }
        val newId = dao.insertTag(TagEntity(name = trimmed, colorIndex = colorIndex))
        // insert IGNORE ile cakisma olursa -1 doner; o an baska bir islem
        // ayni etiketi eklemis demektir, tekrar okuyup kimligini aliyoruz.
        return if (newId == -1L) dao.findTagByName(trimmed)?.id ?: 0L else newId
    }

    suspend fun setTagsOfNote(noteId: Long, tagIds: List<Long>) =
        dao.replaceTagsOfNote(noteId, tagIds)

    suspend fun deleteTag(tagId: Long) = dao.deleteTag(tagId)
}
