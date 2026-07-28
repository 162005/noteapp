package com.hsyn.noteapp.ai

import androidx.annotation.StringRes
import com.hsyn.noteapp.R
import com.hsyn.noteapp.data.repository.GeneratedQuestion

/**
 * Yapay zeka islemleri icin saglayicidan bagimsiz arayuz.
 *
 * Ekranlar ve ViewModel'lar bu arayuzu gorur; arkasinda gercek Gemini mi
 * yoksa demo modu mu oldugunu bilmezler. Bunun iki somut faydasi var:
 *  1. API anahtari yokken (veya internet yokken) uygulama calismaya devam eder.
 *  2. Testlerde sahte uygulamasi kullanilabilir, ag cagrisi gerekmez.
 *
 * Tum fonksiyonlar [Result] donduruyor: hata firlatmak yerine hatayi veri
 * olarak tasiyoruz ki ekran "internet yok" gibi durumlari kullaniciya
 * duzgun bir mesajla gosterebilsin.
 */
interface AiService {

    /** Gercek bir yapay zeka mi kullaniliyor, yoksa demo modu mu. */
    val isDemoMode: Boolean

    /**
     * OCR'dan gelen bozuk metni duzeltir.
     *
     * ML Kit el yazisini okurken harf hatalari yapar ve satirlari karistirir.
     * Bu adim metni okunabilir hale getirir; icerigi degistirmez, sadece duzeltir.
     */
    suspend fun cleanUpOcrText(rawText: String): Result<String>

    /** Notun kisa ozetini ve ana basliklarini cikarir. */
    suspend fun summarize(noteText: String): Result<String>

    /** Nottan coktan secmeli sinav sorulari uretir. */
    suspend fun generateQuiz(noteText: String, questionCount: Int = 10): Result<List<GeneratedQuestion>>
}

/**
 * Yapay zeka cagrilarinda olusabilecek, kullaniciya gosterilebilir hatalar.
 *
 * Mesaj metni burada degil strings.xml'de tutuluyor: bu sinif Context
 * bilmiyor (bilmemeli de), ekran ise [messageRes] ile dogru dildeki
 * metni cozebiliyor. [technicalMessage] sadece gunluk kayitlari icin.
 */
sealed class AiError(
    @param:StringRes val messageRes: Int,
    val messageArg: String? = null,
    technicalMessage: String,
) : Exception(technicalMessage) {

    data object NoApiKey : AiError(
        messageRes = R.string.ai_error_no_key,
        technicalMessage = "API key not configured",
    )

    data object NoInternet : AiError(
        messageRes = R.string.ai_error_no_internet,
        technicalMessage = "No internet connection",
    )

    data object QuotaExceeded : AiError(
        messageRes = R.string.ai_error_quota,
        technicalMessage = "Free tier quota exceeded",
    )

    /** Metin bos veya anlamli sonuc uretemeyecek kadar kisa. */
    data object TextTooShort : AiError(
        messageRes = R.string.ai_error_text_short,
        technicalMessage = "Text too short",
    )

    class Unexpected(detail: String) : AiError(
        messageRes = R.string.ai_error_unexpected,
        messageArg = detail,
        technicalMessage = detail,
    )
}
