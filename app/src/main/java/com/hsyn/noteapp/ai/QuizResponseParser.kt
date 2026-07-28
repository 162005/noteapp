package com.hsyn.noteapp.ai

import com.hsyn.noteapp.data.repository.GeneratedQuestion
import org.json.JSONObject

/**
 * Modelin urettigi JSON'u soru listesine cevirir.
 *
 * Ag kodundan ayri duruyor cunku burasi asil risk noktasi: API'nin
 * responseSchema ozelligi ciktinin *bicimini* garanti eder ama
 * *anlamli* olmasini garanti etmez. Model pekala 3 secenekli bir soru
 * ya da aralik disinda bir dogru cevap indeksi uretebilir.
 *
 * Kural: bozuk sorulari sessizce at, saglam olanlari dondur. Hicbiri
 * saglam degilse hata dondur - kullaniciya bos bir test gostermektense
 * "uretilemedi" demek dogru.
 */
object QuizResponseParser {

    /** Bir sorunun anlamli olmasi icin gereken en az sik sayisi. */
    private const val MIN_OPTIONS = 2

    fun parse(json: String): Result<List<GeneratedQuestion>> = runCatching {
        val array = JSONObject(json).getJSONArray("questions")

        val questions = (0 until array.length()).mapNotNull { index ->
            parseSingle(array.optJSONObject(index))
        }

        if (questions.isEmpty()) {
            throw AiError.Unexpected("Model gecerli soru uretemedi")
        }
        questions
    }.recoverCatching { error ->
        throw if (error is AiError) {
            error
        } else {
            AiError.Unexpected("Sorular okunamadi: ${error.message}")
        }
    }

    /** Tek soruyu okur; gecersizse null doner ve o soru atlanir. */
    private fun parseSingle(item: JSONObject?): GeneratedQuestion? {
        if (item == null) return null

        val text = item.optString("question").trim()
        if (text.isBlank()) return null

        val optionsArray = item.optJSONArray("options") ?: return null
        val options = (0 until optionsArray.length())
            .map { optionsArray.optString(it).trim() }
            .filter { it.isNotBlank() }

        if (options.size < MIN_OPTIONS) return null

        // optInt varsayilani -1: alan eksikse veya sayi degilse gecersiz sayilir.
        val correctIndex = item.optInt("correctIndex", -1)
        if (correctIndex !in options.indices) return null

        return GeneratedQuestion(
            questionText = text,
            options = options,
            correctIndex = correctIndex,
            explanation = item.optString("explanation").trim().ifBlank { null },
        )
    }
}
