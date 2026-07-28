package com.hsyn.noteapp.di

import android.annotation.SuppressLint
import android.content.Context
import com.hsyn.noteapp.BuildConfig
import com.hsyn.noteapp.ai.AiService
import com.hsyn.noteapp.ai.FakeAiService
import com.hsyn.noteapp.ai.GeminiAiService
import com.hsyn.noteapp.data.local.AppDatabase
import com.hsyn.noteapp.data.repository.NoteRepository
import com.hsyn.noteapp.data.repository.QuizRepository
import com.hsyn.noteapp.ocr.MlKitOcr

/**
 * Basit bagimlilik saglayici.
 *
 * Hilt/Koin gibi bir kutuphane yerine elle yazilmis bir "service locator"
 * kullaniliyor: bu olcekteki bir uygulamada tam bir bagimlilik enjeksiyonu
 * cercevesi kurmak, kazandirdigindan fazla kurulum maliyeti getirirdi.
 * Tek noktadan olusturma avantaji yine de korunuyor.
 */
object ServiceLocator {

    private var database: AppDatabase? = null

    lateinit var noteRepository: NoteRepository
        private set

    lateinit var quizRepository: QuizRepository
        private set

    lateinit var aiService: AiService
        private set

    /**
     * Uygulama boyunca tek OCR ornegi.
     *
     * ML Kit tanimlayicisi olusturmak pahali (model yuklenir); her ekran
     * acilisinda yenisini yaratmak yerine paylasilan bir ornek tutuyoruz.
     *
     * Lint burada "static alanda Context tutuluyor, bellek sizintisi" uyarisi
     * veriyor. Uyari yerinde degil: [MlKitOcr] verilen context'i degil onun
     * `applicationContext`'ini sakliyor (bkz. MlKitOcr) ve uygulama context'i
     * zaten surec boyunca yasiyor. Lint bu ayrimi goremedigi icin uyari
     * gerekcesiyle bastiriliyor.
     */
    @SuppressLint("StaticFieldLeak")
    lateinit var ocr: MlKitOcr
        private set

    /** API anahtari tanimli mi. Ekranlarda "demo modu" uyarisi gostermek icin. */
    val hasApiKey: Boolean
        get() = BuildConfig.GEMINI_API_KEY.isNotBlank()

    fun init(context: Context) {
        if (database != null) return
        // Bu nesne statik ve uygulama boyunca yasiyor; bir Activity context'i
        // tutmak sizintiya yol acardi. Girisi burada bir kez guvene aliyoruz.
        val appContext = context.applicationContext

        val db = AppDatabase.get(appContext)
        database = db
        noteRepository = NoteRepository(db.noteDao())
        quizRepository = QuizRepository(db.quizDao())
        ocr = MlKitOcr(appContext)

        // Anahtar varsa gercek Gemini, yoksa demo modu. Bu secim sayesinde
        // uygulama anahtarsiz da calisir; sunumda kota dolarsa cokmez.
        aiService = if (hasApiKey) {
            GeminiAiService(BuildConfig.GEMINI_API_KEY)
        } else {
            FakeAiService()
        }
    }
}
