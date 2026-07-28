package com.hsyn.noteapp.ocr

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Kamerayla cekilecek fotograf icin gecici dosya ve adres uretir.
 *
 * Android'in kamera araciligi (ActivityResultContracts.TakePicture) fotografi
 * kendisi dondurmez; bizim verdigimiz adrese yazar. Bu yuzden once dosyayi
 * olusturup FileProvider'dan bir content:// adresi almamiz gerekiyor.
 */
object ImageCapture {

    private const val IMAGES_DIR = "images"

    /**
     * Yeni bir fotograf icin bos dosya olusturur ve paylasilabilir adresini dondurur.
     *
     * Dosya adinda zaman damgasi var: kullanici arka arkaya birden cok
     * fotograf cekerse birbirinin uzerine yazmasin.
     */
    fun createImageUri(context: Context): Uri {
        val directory = File(context.cacheDir, IMAGES_DIR).apply { mkdirs() }
        val file = File(directory, "not_${System.currentTimeMillis()}.jpg")

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }

    /**
     * OCR bittikten sonra gecici fotograflari siler.
     *
     * Metin veritabaninda saklandigi icin gorsele artik ihtiyac yok.
     * Temizlemezsek kullanicinin depolama alani zamanla dolar.
     */
    fun clearTempImages(context: Context) {
        val directory = File(context.cacheDir, IMAGES_DIR)
        if (directory.exists()) {
            directory.listFiles()?.forEach { it.delete() }
        }
    }
}
