package com.hsyn.noteapp.ocr

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import com.google.mlkit.vision.common.InputImage
import com.hsyn.noteapp.R
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.IOException
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * OCR sirasinda olusabilecek, kullaniciya gosterilebilir hatalar.
 *
 * [AiError] ile ayni desen: mesaj metni strings.xml'de, burada sadece
 * hangi metin oldugunu gosteren kaynak kimligi tutuluyor.
 */
sealed class OcrError(
    @param:StringRes val messageRes: Int,
    val messageArg: String? = null,
    technicalMessage: String,
) : Exception(technicalMessage) {

    data object ImageUnreadable : OcrError(
        messageRes = R.string.ocr_error_unreadable,
        technicalMessage = "Image could not be decoded",
    )

    data object NoTextFound : OcrError(
        messageRes = R.string.ocr_error_no_text,
        technicalMessage = "No text detected in image",
    )

    class Unexpected(detail: String) : OcrError(
        messageRes = R.string.ocr_error_unexpected,
        messageArg = detail,
        technicalMessage = detail,
    )
}

/**
 * Cihaz uzerinde calisan metin tanima (OCR).
 *
 * ML Kit tamamen telefonda calisir: internet gerektirmez, ucretsizdir ve
 * fotograf disari cikmaz. Bunun karsiliginda **el yazisinda zayiftir** -
 * harfleri karistirir, Turkce karakterleri bozar, satirlari yanlis sirada
 * birlestirebilir.
 *
 * Bu yuzden buradan cikan metin dogrudan kullaniciya gosterilmez; once
 * yapay zeka duzeltme adimindan (bkz. AiService.cleanUpOcrText) gecer.
 * Ham metin de saklanir ki kullanici ikisini karsilastirabilsin.
 */
class MlKitOcr(context: Context) {

    /**
     * Uygulama context'i saklaniyor, verilen context degil.
     *
     * Bu sinif uygulama boyunca yasiyor (ServiceLocator icinde). Eger bir
     * Activity context'i tutsaydi, o ekran kapandiktan sonra da bellekte
     * kalir ve sizinti olustururdu. applicationContext zaten uygulama
     * boyunca yasadigi icin guvenli.
     */
    private val context: Context = context.applicationContext

    // Latin alfabesi tanimlayicisi Turkce icin de kullanilir.
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    /**
     * Verilen gorseldeki yaziyi cikarir.
     *
     * ML Kit geri cagirma (callback) tabanli bir API sunuyor; burada onu
     * askiya alinabilir bir fonksiyona ceviriyoruz ki cagiran taraf duz
     * kod yazabilsin ve islem iptal edilebilsin.
     */
    suspend fun recognize(uri: Uri): Result<String> = suspendCancellableCoroutine { continuation ->
        val image = try {
            InputImage.fromFilePath(context, uri)
        } catch (e: IOException) {
            continuation.resume(Result.failure(OcrError.ImageUnreadable))
            return@suspendCancellableCoroutine
        }

        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                val text = visionText.text.trim()
                continuation.resume(
                    if (text.isBlank()) Result.failure(OcrError.NoTextFound)
                    else Result.success(text)
                )
            }
            .addOnFailureListener { error ->
                continuation.resume(
                    Result.failure(
                        OcrError.Unexpected(error.message ?: error::class.java.simpleName)
                    )
                )
            }
    }

    /** Tanimlayiciyi kapatir. Ekran kapaninca cagrilmali, yoksa kaynak sizar. */
    fun close() = recognizer.close()
}
