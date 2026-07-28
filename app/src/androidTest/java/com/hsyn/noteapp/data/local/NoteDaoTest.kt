package com.hsyn.noteapp.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Veritabani sorgularinin gercek SQLite uzerinde dogrulanmasi.
 *
 * Bellek ici (in-memory) veritabani kullaniliyor: her test temiz basliyor
 * ve cihazda kalici dosya birakmiyor.
 *
 * Calistirmak icin bagli bir cihaz veya emulator gerekir:
 *   gradlew connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class NoteDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var noteDao: NoteDao
    private lateinit var quizDao: QuizDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .build()
        noteDao = database.noteDao()
        quizDao = database.quizDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun insertNote(
        title: String,
        content: String = "",
    ): Long = noteDao.insert(
        NoteEntity(
            title = title,
            content = content,
            searchText = NoteEntity.normalizeForSearch(title, content),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
        )
    )

    @Test
    fun eklenenNotListedeGorunur() = runTest {
        insertNote("Matematik dersi")

        val notes = noteDao.observeNotes(query = "", tagId = null).first()

        assertEquals(1, notes.size)
        assertEquals("Matematik dersi", notes.first().note.title)
    }

    @Test
    fun notlarEnSonGuncellenenUsttteSiralanir() = runTest {
        val firstId = insertNote("Eski not")
        // updatedAt degerlerinin farkli olmasini garanti etmek icin
        // ikinci notu acikca daha yeni bir zamanla yaziyoruz.
        val older = noteDao.getNote(firstId)!!
        noteDao.update(older.copy(updatedAt = 1_000L))
        insertNote("Yeni not")

        val notes = noteDao.observeNotes(query = "", tagId = null).first()

        assertEquals("Yeni not", notes.first().note.title)
    }

    @Test
    fun aramaTurkceBuyukKucukHarfAyrimiYapmaz() = runTest {
        insertNote("İSTANBUL gezisi notlari")

        // Kullanici kucuk harfle ariyor; normallestirme sayesinde eslesmeli.
        val query = NoteEntity.normalizeForSearch("istanbul")
        val notes = noteDao.observeNotes(query = query, tagId = null).first()

        assertEquals(1, notes.size)
    }

    @Test
    fun aramaIcerikteDeArar() = runTest {
        insertNote(title = "Ders notu", content = "Turev ve integral konulari")

        val query = NoteEntity.normalizeForSearch("integral")
        val notes = noteDao.observeNotes(query = query, tagId = null).first()

        assertEquals(1, notes.size)
    }

    @Test
    fun eslesmeyenAramaBosDoner() = runTest {
        insertNote("Fizik")

        val query = NoteEntity.normalizeForSearch("kimya")
        val notes = noteDao.observeNotes(query = query, tagId = null).first()

        assertTrue(notes.isEmpty())
    }

    @Test
    fun etiketFiltresiSadeceOEtiketliNotlariDondurur() = runTest {
        val mathNoteId = insertNote("Turev")
        insertNote("Roman ozeti")

        val tagId = noteDao.insertTag(TagEntity(name = "Matematik"))
        noteDao.linkTag(NoteTagCrossRef(noteId = mathNoteId, tagId = tagId))

        val notes = noteDao.observeNotes(query = "", tagId = tagId).first()

        assertEquals(1, notes.size)
        assertEquals("Turev", notes.first().note.title)
        assertEquals("Matematik", notes.first().tags.single().name)
    }

    @Test
    fun silinenNotListedenKalkar() = runTest {
        val noteId = insertNote("Silinecek")

        noteDao.deleteById(noteId)

        assertNull(noteDao.getNote(noteId))
        assertTrue(noteDao.observeNotes(query = "", tagId = null).first().isEmpty())
    }

    @Test
    fun notSilinincaTestleriDeSilinir() = runTest {
        val noteId = insertNote("Kaynak not")
        val quizId = quizDao.insertQuizWithQuestions(
            quiz = QuizEntity(noteId = noteId, createdAt = System.currentTimeMillis()),
            questions = listOf(
                QuestionEntity(
                    quizId = 0L,
                    questionText = "Turev nedir?",
                    options = listOf("Egim", "Alan", "Hacim", "Aci"),
                    correctIndex = 0,
                    orderIndex = 0,
                )
            ),
        )
        assertNotNull(quizDao.getQuizWithQuestions(quizId))

        noteDao.deleteById(noteId)

        // Yabanci anahtar CASCADE kurali: kaynak not gidince testi de gitmeli.
        assertNull(quizDao.getQuizWithQuestions(quizId))
    }

    @Test
    fun notunEtiketleriYenidenYazilir() = runTest {
        val noteId = insertNote("Not")
        val tagA = noteDao.insertTag(TagEntity(name = "Fizik"))
        val tagB = noteDao.insertTag(TagEntity(name = "Kimya"))

        noteDao.replaceTagsOfNote(noteId, listOf(tagA, tagB))
        assertEquals(2, noteDao.observeNote(noteId).first()!!.tags.size)

        noteDao.replaceTagsOfNote(noteId, listOf(tagB))
        val tags = noteDao.observeNote(noteId).first()!!.tags

        assertEquals(1, tags.size)
        assertEquals("Kimya", tags.single().name)
    }
}
