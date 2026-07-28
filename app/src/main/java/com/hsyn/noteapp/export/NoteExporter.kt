package com.hsyn.noteapp.export

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Notu PDF'e cevirir ve paylasir.
 *
 * Hazir bir PDF kutuphanesi kullanilmiyor: Android'in kendi [PdfDocument]
 * sinifi bu is icin yeterli ve sifir bagimlilik demek. Karsiliginda metni
 * satirlara elle bolmek gerekiyor (asagidaki wrapText), cunku PdfDocument
 * sadece duz cizim yapar, metin akisi yonetmez.
 */
object NoteExporter {

    // A4 boyutu, 72 dpi cozunurlukte (PDF'in standart birimi "point").
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 48f

    private const val TITLE_SIZE = 20f
    private const val HEADING_SIZE = 14f
    private const val BODY_SIZE = 11f
    private const val LINE_SPACING = 1.45f

    private const val EXPORT_DIR = "exports"

    /**
     * Notu PDF olarak yazar ve paylasilabilir adresini dondurur.
     * Hata olursa null doner; cagiran taraf kullaniciya mesaj gosterir.
     *
     * Fonksiyon `suspend` ve icinde arka plana geciyor: sayfa cizimi ve dosyaya
     * yazma islemi uzun bir notta yuz milisaniyeleri bulabilir, ana is
     * parcaciginda yapilirsa arayuz o sure boyunca donar. Gecisi cagiran tarafa
     * birakmak yerine burada yapmak, yanlis kullanimi bastan engelliyor.
     */
    suspend fun exportToPdf(
        context: Context,
        title: String,
        content: String,
        summary: String?,
        summaryHeading: String,
    ): Uri? = withContext(Dispatchers.Default) {
        runCatching {
            val document = PdfDocument()

            val titlePaint = Paint().apply {
                textSize = TITLE_SIZE
                isFakeBoldText = true
                isAntiAlias = true
            }
            val headingPaint = Paint().apply {
                textSize = HEADING_SIZE
                isFakeBoldText = true
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                textSize = BODY_SIZE
                isAntiAlias = true
            }

            val usableWidth = PAGE_WIDTH - 2 * MARGIN

            // Once tum satirlari hazirla, sonra sayfalara dagit.
            val lines = buildList {
                add(Line(title.ifBlank { "(Basliksiz)" }, titlePaint, extraSpaceAfter = 14f))
                if (!summary.isNullOrBlank()) {
                    add(Line(summaryHeading, headingPaint, extraSpaceAfter = 6f))
                    addAll(wrapText(summary, bodyPaint, usableWidth).map { Line(it, bodyPaint) })
                    add(Line("", bodyPaint, extraSpaceAfter = 12f))
                }
                addAll(wrapText(content, bodyPaint, usableWidth).map { Line(it, bodyPaint) })
            }

            var pageNumber = 1
            var page = startPage(document, pageNumber)
            var y = MARGIN + TITLE_SIZE

            for (line in lines) {
                val lineHeight = line.paint.textSize * LINE_SPACING
                // Sayfa dolduysa yenisini ac.
                if (y + lineHeight > PAGE_HEIGHT - MARGIN) {
                    document.finishPage(page)
                    pageNumber++
                    page = startPage(document, pageNumber)
                    y = MARGIN + BODY_SIZE
                }
                if (line.text.isNotEmpty()) {
                    page.canvas.drawText(line.text, MARGIN, y, line.paint)
                }
                y += lineHeight + line.extraSpaceAfter
            }
            document.finishPage(page)

            val directory = File(context.cacheDir, EXPORT_DIR).apply { mkdirs() }
            val file = File(directory, "${safeFileName(title)}.pdf")
            file.outputStream().use { document.writeTo(it) }
            document.close()

            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
    }

    /** PDF'i baska uygulamalara gonderir. */
    fun share(context: Context, uri: Uri, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            // Alici uygulamanin dosyayi okuyabilmesi icin gecici izin sart.
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun startPage(document: PdfDocument, number: Int): PdfDocument.Page =
        document.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, number).create()
        )

    /**
     * Metni verilen genislige sigacak satirlara boler.
     *
     * Kelime kelime ilerler; tek basina sigmayacak kadar uzun bir kelime
     * varsa (ornegin uzun bir baglanti) onu oldugu gibi birakir - kirpmak
     * yerine tasmasina izin vermek, bilgiyi kaybetmekten iyidir.
     */
    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()

        for (paragraph in text.split("\n")) {
            if (paragraph.isBlank()) {
                result.add("")
                continue
            }
            var current = StringBuilder()
            for (word in paragraph.split(" ")) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current = StringBuilder(candidate)
                } else {
                    if (current.isNotEmpty()) result.add(current.toString())
                    current = StringBuilder(word)
                }
            }
            if (current.isNotEmpty()) result.add(current.toString())
        }
        return result
    }

    /** Dosya adinda sorun cikarabilecek karakterleri temizler. */
    private fun safeFileName(title: String): String {
        val cleaned = title.trim()
            .replace(Regex("[^\\p{L}\\p{N} _-]"), "")
            .replace(' ', '_')
            .take(50)
        return cleaned.ifBlank { "not" }
    }

    private data class Line(
        val text: String,
        val paint: Paint,
        val extraSpaceAfter: Float = 0f,
    )
}
