package com.hsyn.noteapp.ai

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Modelin urettigi JSON'un okunmasi.
 *
 * androidTest altinda cunku org.json Android'in bir parcasi; duz JVM
 * testlerinde sahte (stub) hali calisir ve gercek ayristirma yapmaz.
 *
 * Testlerin cogu "model kotu veri uretirse ne olur" senaryolari. Sema
 * dogru *bicimi* garanti eder ama dogru *icerigi* garanti etmez; asil
 * risk orada.
 */
@RunWith(AndroidJUnit4::class)
class QuizResponseParserTest {

    /**
     * Gercek Gemini yanitindan alinmis ornek (27 Tem 2026, gemini-3.1-flash-lite).
     * Uydurma degil, canli API ciktisi - bicimin gercekten boyle geldiginin kaniti.
     */
    private val gercekYanit = """
        {"questions": [
          {"question": "Türev kavramı aşağıdakilerden hangisini ölçer?",
           "options": ["Fonksiyonun aldığı en büyük değeri", "Fonksiyonun değişim hızını",
                       "Eğri altında kalan toplam alanı", "Fonksiyonun limit değerini"],
           "correctIndex": 1,
           "explanation": "Ders notunda türevin değişim hızını ölçtüğü belirtilmiştir."},
          {"question": "f(x)=x^2 fonksiyonunun türevi nedir?",
           "options": ["x", "2", "2x", "x^2"],
           "correctIndex": 2,
           "explanation": "Ders notunda türevin 2x olduğu ifade edilmiştir."}
        ]}
    """.trimIndent()

    @Test
    fun gercekApiYanitiDogruOkunur() {
        val result = QuizResponseParser.parse(gercekYanit)

        assertTrue(result.isSuccess)
        val questions = result.getOrThrow()
        assertEquals(2, questions.size)

        val ilk = questions.first()
        assertEquals("Türev kavramı aşağıdakilerden hangisini ölçer?", ilk.questionText)
        assertEquals(4, ilk.options.size)
        assertEquals(1, ilk.correctIndex)
        assertEquals("Fonksiyonun değişim hızını", ilk.options[ilk.correctIndex])
    }

    @Test
    fun aralikDisindaDogruCevapOlanSoruAtlanir() {
        // correctIndex=7 ama sadece 4 sik var -> bu soru kullanilamaz.
        val json = """
            {"questions": [
              {"question": "Bozuk soru", "options": ["a","b","c","d"], "correctIndex": 7, "explanation": ""},
              {"question": "Saglam soru", "options": ["a","b"], "correctIndex": 0, "explanation": ""}
            ]}
        """.trimIndent()

        val questions = QuizResponseParser.parse(json).getOrThrow()

        assertEquals(1, questions.size)
        assertEquals("Saglam soru", questions.single().questionText)
    }

    @Test
    fun negatifDogruCevapIndeksiOlanSoruAtlanir() {
        val json = """
            {"questions": [
              {"question": "Bozuk", "options": ["a","b"], "correctIndex": -1, "explanation": ""},
              {"question": "Saglam", "options": ["a","b"], "correctIndex": 1, "explanation": ""}
            ]}
        """.trimIndent()

        assertEquals(1, QuizResponseParser.parse(json).getOrThrow().size)
    }

    @Test
    fun tekSikliSoruAtlanir() {
        // Tek secenekli bir soru sorulamaz.
        val json = """
            {"questions": [
              {"question": "Tek sikli", "options": ["sadece bu"], "correctIndex": 0, "explanation": ""},
              {"question": "Saglam", "options": ["a","b"], "correctIndex": 0, "explanation": ""}
            ]}
        """.trimIndent()

        assertEquals(1, QuizResponseParser.parse(json).getOrThrow().size)
    }

    @Test
    fun bosSiklarTemizlenirVeIndeksKorunur() {
        // Model bos sik uretirse temizlenir; correctIndex kalan siklara gore gecerli olmali.
        val json = """
            {"questions": [
              {"question": "Soru", "options": ["Dogru","","Yanlis"], "correctIndex": 0, "explanation": ""}
            ]}
        """.trimIndent()

        val soru = QuizResponseParser.parse(json).getOrThrow().single()

        assertEquals(2, soru.options.size)
        assertEquals("Dogru", soru.options[soru.correctIndex])
    }

    @Test
    fun bosAciklamaNullOlur() {
        val json = """
            {"questions": [
              {"question": "Soru", "options": ["a","b"], "correctIndex": 0, "explanation": "   "}
            ]}
        """.trimIndent()

        assertNull(QuizResponseParser.parse(json).getOrThrow().single().explanation)
    }

    @Test
    fun bosSorusuzSoruAtlanir() {
        val json = """
            {"questions": [
              {"question": "   ", "options": ["a","b"], "correctIndex": 0, "explanation": ""},
              {"question": "Saglam", "options": ["a","b"], "correctIndex": 0, "explanation": ""}
            ]}
        """.trimIndent()

        assertEquals(1, QuizResponseParser.parse(json).getOrThrow().size)
    }

    @Test
    fun hicSaglamSoruYoksaHataDoner() {
        val json = """{"questions": [{"question": "", "options": [], "correctIndex": 0}]}"""

        val result = QuizResponseParser.parse(json)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AiError)
    }

    @Test
    fun bozukJsonHataDoner() {
        val result = QuizResponseParser.parse("{bu gecerli json degil")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AiError)
    }

    @Test
    fun questionsAlaniYoksaHataDoner() {
        val result = QuizResponseParser.parse("""{"baskaAlan": []}""")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AiError)
    }

    @Test
    fun bosSoruListesiHataDoner() {
        val result = QuizResponseParser.parse("""{"questions": []}""")

        assertTrue(result.isFailure)
    }
}
