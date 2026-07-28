package com.hsyn.noteapp.data.local

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Turkce arama normallestirmesi.
 *
 * Bu, projedeki en kolay gozden kacan hata kaynagi. Turkce'de:
 *   buyuk "İ" (noktali)  -> kucuk "i" (noktali)
 *   buyuk "I" (noktasiz) -> kucuk "ı" (noktasiz)
 * Yanlis yerel ayarla kucultme yapilirsa kullanici "istanbul" yazdiginda
 * "İSTANBUL" baslikli notu bulamaz.
 */
class SearchNormalizationTest {

    @Test
    fun `buyuk harfli metin kucuk harfe cevrilir`() {
        assertEquals("ödev matematik", NoteEntity.normalizeForSearch("ÖDEV", "MATEMATİK"))
    }

    @Test
    fun `noktali buyuk I harfi noktali kucuk i olur`() {
        assertEquals("istanbul", NoteEntity.normalizeForSearch("İSTANBUL"))
    }

    @Test
    fun `noktasiz buyuk I harfi noktasiz kucuk i olur`() {
        assertEquals("ısparta", NoteEntity.normalizeForSearch("ISPARTA"))
    }

    @Test
    fun `turkce kurali varsayilan yerel ayardan farkli sonuc verir`() {
        // Varsayilan (ROOT) kural "İ" harfini "i" + ayri birlesik nokta olarak
        // iki karaktere ayirir; bu yuzden arama eslesmesi bozulur.
        // Bu testin amaci birisi Locale parametresini kaldirirsa uyari vermek.
        val turkish = NoteEntity.normalizeForSearch("İSTANBUL")
        val root = "İSTANBUL".lowercase(Locale.ROOT)

        assertNotEquals(root, turkish)
        assertTrue(
            "Turkce sonuc daha kisa olmali (birlesik nokta eklenmemeli)",
            turkish.length < root.length,
        )
    }

    @Test
    fun `birden fazla parca bosluklarla birlestirilir`() {
        assertEquals(
            "başlık içerik metni",
            NoteEntity.normalizeForSearch("Başlık", "İçerik metni"),
        )
    }
}
