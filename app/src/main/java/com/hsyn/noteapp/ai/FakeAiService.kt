package com.hsyn.noteapp.ai

import com.hsyn.noteapp.data.repository.GeneratedQuestion
import kotlinx.coroutines.delay

/**
 * API anahtari yokken devreye giren demo uygulamasi.
 *
 * Amaci sadece "bir seyler gostermek" degil: sunum sirasinda internet
 * kesilse veya kota dolsa bile uygulamanin cokmeden calismaya devam
 * etmesini saglar. Ayrica testlerde ag cagrisi yapmadan akisi dogrulamayi
 * mumkun kilar.
 *
 * Gercekci hissettirmesi icin kisa bir bekleme ekleniyor; aksi halde
 * sonuc aninda gelir ve yukleniyor gostergeleri hic gorunmezdi.
 */
class FakeAiService : AiService {

    override val isDemoMode: Boolean = true

    override suspend fun cleanUpOcrText(rawText: String): Result<String> {
        if (rawText.isBlank()) return Result.failure(AiError.TextTooShort)
        delay(SIMULATED_DELAY_MS)

        // Basit ama gercek bir duzeltme: OCR'in siklikla bozdugu bosluk ve
        // satir sonlarini toparlar. Demo modda bile bir ise yarar.
        val cleaned = rawText
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .lineSequence()
            .joinToString("\n") { it.trim() }
            .trim()

        return Result.success(cleaned)
    }

    override suspend fun summarize(noteText: String): Result<String> {
        if (noteText.length < MIN_TEXT_LENGTH) return Result.failure(AiError.TextTooShort)
        delay(SIMULATED_DELAY_MS)

        // Ilk cumleleri alarak kaba bir ozet cikarir.
        val sentences = noteText
            .split(Regex("(?<=[.!?])\\s+"))
            .filter { it.isNotBlank() }

        val summary = buildString {
            appendLine("[DEMO MODU — gerçek yapay zeka kullanılmıyor]")
            appendLine()
            appendLine("Özet:")
            sentences.take(3).forEach { appendLine("• ${it.trim()}") }
        }.trim()

        return Result.success(summary)
    }

    override suspend fun generateQuiz(
        noteText: String,
        questionCount: Int,
    ): Result<List<GeneratedQuestion>> {
        if (noteText.length < MIN_TEXT_LENGTH) return Result.failure(AiError.TextTooShort)
        delay(SIMULATED_DELAY_MS)

        val questions = (1..questionCount.coerceIn(1, 20)).map { index ->
            GeneratedQuestion(
                questionText = "[Demo] $index. örnek soru: Bu notun ana konusu nedir?",
                options = listOf(
                    "Birinci seçenek",
                    "İkinci seçenek",
                    "Üçüncü seçenek",
                    "Dördüncü seçenek",
                ),
                correctIndex = index % 4,
                explanation = "Bu bir demo sorusudur. Gerçek sorular için API anahtarı gerekli.",
            )
        }

        return Result.success(questions)
    }

    private companion object {
        const val SIMULATED_DELAY_MS = 700L
        const val MIN_TEXT_LENGTH = 30
    }
}
