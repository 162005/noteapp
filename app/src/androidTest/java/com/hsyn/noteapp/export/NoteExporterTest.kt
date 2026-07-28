package com.hsyn.noteapp.export

import android.content.Context
import android.graphics.pdf.PdfRenderer
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * PDF disa aktarmanin gercek cihazda dogrulanmasi.
 *
 * Enstrumante test olmasi sart: [android.graphics.pdf.PdfDocument] ve
 * FileProvider Android'in kendi siniflari, masaustu birim testinde calismazlar.
 *
 * Calistirmak icin bagli bir cihaz veya emulator gerekir:
 *   gradlew connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class NoteExporterTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        exportDir().deleteRecursively()
    }

    @After
    fun tearDown() {
        exportDir().deleteRecursively()
    }

    private fun exportDir() = File(context.cacheDir, "exports")

    /** Uretilen dosyayi cache klasorunden bulur (tek dosya bekleniyor). */
    private fun exportedFile(): File {
        val files = exportDir().listFiles().orEmpty()
        assertEquals("Tek bir PDF dosyasi bekleniyordu", 1, files.size)
        return files.first()
    }

    /** PDF'in gecerliligini ve sayfa sayisini Android'in kendi okuyucusuyla dogrular. */
    private fun pageCountOf(file: File): Int =
        android.os.ParcelFileDescriptor
            .open(file, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
            .use { descriptor -> PdfRenderer(descriptor).use { it.pageCount } }

    @Test
    fun notPdfOlarakYazilirVeOkunabilirDurumdadir() = runBlocking {
        val uri = NoteExporter.exportToPdf(
            context = context,
            title = "Turev Konusu",
            content = "Turev, bir fonksiyonun degisim hizidir. Egimi verir.",
            summary = null,
            summaryHeading = "Ozet",
        )

        assertNotNull("PDF uretilemedi", uri)

        val file = exportedFile()
        assertTrue("PDF dosyasi bos", file.length() > 0)
        // Gecerli bir PDF her zaman "%PDF" imzasiyla baslar.
        assertEquals("%PDF", file.readBytes().take(4).toByteArray().decodeToString())
        assertEquals(1, pageCountOf(file))
    }

    @Test
    fun dosyaAdiBasliktanUretilirVeBosluklarAltCizgiOlur() = runBlocking {
        NoteExporter.exportToPdf(
            context = context,
            title = "Turev Konusu",
            content = "Icerik",
            summary = null,
            summaryHeading = "Ozet",
        )

        assertEquals("Turev_Konusu.pdf", exportedFile().name)
    }

    @Test
    fun basliksizNotVarsayilanAdlaKaydedilir() = runBlocking {
        val uri = NoteExporter.exportToPdf(
            context = context,
            title = "   ",
            content = "Baslik girilmeden yazilmis bir not.",
            summary = null,
            summaryHeading = "Ozet",
        )

        assertNotNull(uri)
        assertEquals("not.pdf", exportedFile().name)
    }

    @Test
    fun dosyaAdindakiSorunluKarakterlerTemizlenir() = runBlocking {
        // Egik cizgi ve iki nokta Windows/Android dosya adlarinda gecersizdir;
        // temizlenmezse dosya hic olusmazdi.
        NoteExporter.exportToPdf(
            context = context,
            title = "Bolum 1/2: Giris",
            content = "Icerik",
            summary = null,
            summaryHeading = "Ozet",
        )

        val name = exportedFile().name
        assertTrue("Gecersiz karakter kalmis: $name", name.none { it == '/' || it == ':' })
        assertTrue(name.endsWith(".pdf"))
    }

    @Test
    fun uzunNotBirdenCokSayfayaBolunur() = runBlocking {
        // Tek sayfaya sigmayacak kadar uzun bir metin: her satir ayri paragraf.
        val uzunMetin = (1..200).joinToString("\n") {
            "Satir $it: bu metin sayfa bolme davranisini dogrulamak icin yazildi."
        }

        NoteExporter.exportToPdf(
            context = context,
            title = "Uzun Not",
            content = uzunMetin,
            summary = null,
            summaryHeading = "Ozet",
        )

        val pages = pageCountOf(exportedFile())
        assertTrue("Uzun not tek sayfada kalmis (sayfa: $pages)", pages > 1)
    }

    @Test
    fun ozetVarsaPdfeEklenir() = runBlocking {
        val ozetsiz = NoteExporter.exportToPdf(
            context = context,
            title = "Ayni Not",
            content = "Kisa bir icerik.",
            summary = null,
            summaryHeading = "Ozet",
        )
        assertNotNull(ozetsiz)
        val ozetsizBoyut = exportedFile().length()
        exportDir().deleteRecursively()

        val ozetli = NoteExporter.exportToPdf(
            context = context,
            title = "Ayni Not",
            content = "Kisa bir icerik.",
            summary = "Bu notun yapay zeka tarafindan uretilmis ozetidir.",
            summaryHeading = "Ozet",
        )
        assertNotNull(ozetli)

        // Ozet metni sayfaya cizildigi icin dosya buyumeli.
        assertTrue("Ozet PDF'e islenmemis", exportedFile().length() > ozetsizBoyut)
    }

    @Test
    fun uretilenAdresFileProviderUzerindenOkunabilir() = runBlocking {
        val uri = NoteExporter.exportToPdf(
            context = context,
            title = "Paylasilacak Not",
            content = "Paylasim akisinda bu icerik okunabilmeli.",
            summary = null,
            summaryHeading = "Ozet",
        )!!

        // Paylasim hedefi dosyayi bu adres uzerinden acar; acilamiyorsa
        // kullanici "dosya bulunamadi" hatasi alirdi.
        assertEquals("content", uri.scheme)
        val okunan = context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
        assertTrue(okunan.isNotEmpty())
        assertEquals("%PDF", okunan.take(4).toByteArray().decodeToString())
    }
}
