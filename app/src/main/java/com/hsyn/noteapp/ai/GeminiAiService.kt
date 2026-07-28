package com.hsyn.noteapp.ai

import com.hsyn.noteapp.data.repository.GeneratedQuestion
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Google Gemini API uzerinden gercek yapay zeka islemleri.
 *
 * Neden hazir bir kutuphane yerine dogrudan HTTP:
 * Firebase AI Logic SDK'si bir Firebase projesi ve google-services.json
 * dosyasi gerektiriyordu. Sadece uc metin istegi icin bu kurulum agir kaldi.
 * HttpURLConnection ve org.json Android'in icinde hazir geldigi icin bu yol
 * sifir ek bagimlilik demek - projede yasadigimiz surum catismalarindan
 * sonra bu onemli bir avantaj.
 *
 * Istek bicimi gercek API'ye karsi test edilerek dogrulandi.
 */
class GeminiAiService(private val apiKey: String) : AiService {

    override val isDemoMode: Boolean = false

    override suspend fun cleanUpOcrText(rawText: String): Result<String> {
        if (rawText.isBlank()) return Result.failure(AiError.TextTooShort)
        return requestText(
            prompt = Prompts.cleanUpOcr(rawText),
            // Duzeltilmis metin girdiden uzun olmamali ama guvenli pay birakiyoruz.
            maxOutputTokens = 4096,
        )
    }

    override suspend fun summarize(noteText: String): Result<String> {
        if (noteText.length < MIN_TEXT_LENGTH) return Result.failure(AiError.TextTooShort)
        return requestText(
            prompt = Prompts.summarize(noteText),
            maxOutputTokens = 1500,
        )
    }

    override suspend fun generateQuiz(
        noteText: String,
        questionCount: Int,
    ): Result<List<GeneratedQuestion>> {
        if (noteText.length < MIN_TEXT_LENGTH) return Result.failure(AiError.TextTooShort)
        val count = questionCount.coerceIn(1, MAX_QUESTIONS)

        val raw = requestText(
            prompt = Prompts.generateQuiz(noteText, count),
            maxOutputTokens = 8192,
            responseSchema = quizResponseSchema(),
        )

        return raw.fold(
            onSuccess = { QuizResponseParser.parse(it) },
            onFailure = { Result.failure(it) },
        )
    }

    // --- Ag katmani ---

    /**
     * Gemini'ye tek bir istek gonderir ve uretilen metni dondurur.
     *
     * [responseSchema] verilirse model, ciktisinin bu JSON semasina
     * uymasini garanti eder; bu sayede cevabi ayristirirken "acaba
     * duzgun JSON mu dondurdu" endisesi ortadan kalkar.
     */
    private suspend fun requestText(
        prompt: String,
        maxOutputTokens: Int,
        responseSchema: JSONObject? = null,
    ): Result<String> = withContext(Dispatchers.IO) {
        val body = buildRequestBody(prompt, maxOutputTokens, responseSchema)

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("x-goog-api-key", apiKey)
            }

            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            val status = connection.responseCode
            if (status !in 200..299) {
                val errorBody = connection.errorStream
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    .orEmpty()
                return@withContext Result.failure(mapHttpError(status, errorBody))
            }

            val responseText = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            extractText(JSONObject(responseText))
        } catch (e: UnknownHostException) {
            // Alan adi cozulemedi - neredeyse her zaman internet yoklugu demek.
            Result.failure(AiError.NoInternet)
        } catch (e: IOException) {
            Result.failure(AiError.NoInternet)
        } catch (e: Exception) {
            Result.failure(AiError.Unexpected(e.message ?: e::class.java.simpleName))
        } finally {
            connection?.disconnect()
        }
    }

    private fun buildRequestBody(
        prompt: String,
        maxOutputTokens: Int,
        responseSchema: JSONObject?,
    ): JSONObject {
        val generationConfig = JSONObject().put("maxOutputTokens", maxOutputTokens)
        if (responseSchema != null) {
            generationConfig.put("responseMimeType", "application/json")
            generationConfig.put("responseSchema", responseSchema)
        }

        return JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt)),
                    )
                )
            )
            put("generationConfig", generationConfig)
        }
    }

    /**
     * Yanit govdesinden uretilen metni cikarir.
     *
     * Guvenlik filtresi devreye girerse veya cikti token siniri asilirsa
     * "candidates" bos gelebilir ya da metin yarim kalabilir; bu durumlari
     * sessizce gecmek yerine anlamli hataya ceviriyoruz.
     */
    private fun extractText(response: JSONObject): Result<String> {
        val candidates = response.optJSONArray("candidates")
        if (candidates == null || candidates.length() == 0) {
            val blockReason = response.optJSONObject("promptFeedback")
                ?.optString("blockReason")
                .orEmpty()
            return Result.failure(
                AiError.Unexpected(
                    if (blockReason.isNotEmpty()) "Icerik engellendi ($blockReason)"
                    else "Model bos yanit dondurdu",
                )
            )
        }

        val candidate = candidates.getJSONObject(0)
        val text = candidate.optJSONObject("content")
            ?.optJSONArray("parts")
            ?.optJSONObject(0)
            ?.optString("text")
            .orEmpty()

        if (text.isBlank()) {
            val finishReason = candidate.optString("finishReason")
            return Result.failure(
                AiError.Unexpected("Bos yanit (bitis nedeni: ${finishReason.ifBlank { "bilinmiyor" }})")
            )
        }

        return Result.success(text.trim())
    }

    private fun mapHttpError(status: Int, body: String): AiError {
        val message = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")

        return when (status) {
            // 429: dakikalik veya gunluk ucretsiz kota doldu.
            429 -> AiError.QuotaExceeded
            // 400/403: cogunlukla gecersiz veya yetkisiz anahtar.
            400, 401, 403 -> AiError.Unexpected(
                message.ifBlank { "API anahtari reddedildi (HTTP $status)" }
            )
            404 -> AiError.Unexpected(
                message.ifBlank { "Model bulunamadi (HTTP 404)" }
            )
            in 500..599 -> AiError.Unexpected("Gemini sunucusu su an yanit vermiyor (HTTP $status)")
            else -> AiError.Unexpected(message.ifBlank { "HTTP $status" })
        }
    }

    // --- Test sorulari ---

    /**
     * Modelin uretecegi JSON'un semasi.
     *
     * Tip adlari buyuk harf olmali (OBJECT/ARRAY/STRING/INTEGER); Gemini
     * kucuk harfli JSON Schema tiplerini kabul etmiyor.
     */
    private fun quizResponseSchema(): JSONObject {
        val questionSchema = JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().apply {
                    put("question", JSONObject().put("type", "STRING"))
                    put(
                        "options",
                        JSONObject()
                            .put("type", "ARRAY")
                            .put("items", JSONObject().put("type", "STRING")),
                    )
                    put("correctIndex", JSONObject().put("type", "INTEGER"))
                    put("explanation", JSONObject().put("type", "STRING"))
                },
            )
            put(
                "required",
                JSONArray()
                    .put("question")
                    .put("options")
                    .put("correctIndex")
                    .put("explanation"),
            )
        }

        return JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().put(
                    "questions",
                    JSONObject().put("type", "ARRAY").put("items", questionSchema),
                ),
            )
            put("required", JSONArray().put("questions"))
        }
    }

    private companion object {
        /**
         * Dogrulanmis calisan model. Secim gerekcesi:
         * gemini-2.5-flash yeni kullanicilara kapali (404 doner);
         * gemini-flash-latest ve gemini-3-flash-preview cevabi kesiyor
         * cunku cikti butcesinin buyuk kismini gorunmeyen "dusunme"
         * adimina harciyorlar. Bu model tam ve temiz Turkce cikti veriyor.
         */
        const val MODEL = "gemini-3.1-flash-lite"

        const val ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"

        const val CONNECT_TIMEOUT_MS = 15_000
        const val READ_TIMEOUT_MS = 60_000
        const val MIN_TEXT_LENGTH = 30
        const val MAX_QUESTIONS = 20
    }
}
