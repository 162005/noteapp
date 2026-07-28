package com.hsyn.noteapp.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    /**
     * Liste ekraninin tek sorgusu: hem metin aramasi hem etiket filtresi burada.
     *
     * Ikisi de opsiyonel. Bos arama metni ve null etiket "filtre yok" demek;
     * bu sayede ekranda ayri ayri sorgu yazmak yerine tek akis dinleniyor.
     */
    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE (:query = '' OR searchText LIKE '%' || :query || '%')
          AND (:tagId IS NULL OR EXISTS (
                SELECT 1 FROM note_tag_cross_ref
                WHERE note_tag_cross_ref.noteId = notes.id
                  AND note_tag_cross_ref.tagId = :tagId
              ))
        ORDER BY updatedAt DESC
        """
    )
    fun observeNotes(query: String, tagId: Long?): Flow<List<NoteWithTags>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :noteId")
    fun observeNote(noteId: Long): Flow<NoteWithTags?>

    @Query("SELECT * FROM notes WHERE id = :noteId")
    suspend fun getNote(noteId: Long): NoteEntity?

    @Insert
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteById(noteId: Long)

    // --- Etiketler ---

    @Query("SELECT * FROM tags ORDER BY name")
    fun observeTags(): Flow<List<TagEntity>>

    /** Ayni isimli etiket varsa yenisini eklemez; mevcut kimligi cagiran taraf bulur. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun findTagByName(name: String): TagEntity?

    @Query("DELETE FROM tags WHERE id = :tagId")
    suspend fun deleteTag(tagId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun linkTag(crossRef: NoteTagCrossRef)

    @Query("DELETE FROM note_tag_cross_ref WHERE noteId = :noteId")
    suspend fun clearTagsOfNote(noteId: Long)

    /**
     * Bir notun etiketlerini tek islemde yeniden yazar.
     *
     * @Transaction sart: silme ile ekleme arasinda hata olursa notun
     * etiketleri tamamen kaybolmasin, islem geri alinsin.
     */
    @Transaction
    suspend fun replaceTagsOfNote(noteId: Long, tagIds: List<Long>) {
        clearTagsOfNote(noteId)
        tagIds.forEach { linkTag(NoteTagCrossRef(noteId = noteId, tagId = it)) }
    }
}
