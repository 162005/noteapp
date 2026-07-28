package com.hsyn.noteapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        NoteEntity::class,
        TagEntity::class,
        NoteTagCrossRef::class,
        QuizEntity::class,
        QuestionEntity::class,
        QuizAttemptEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao
    abstract fun quizDao(): QuizDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        /**
         * Tum uygulamada tek bir veritabani ornegi kullanilir.
         *
         * Iki is parcaciginin ayni anda ornek olusturmasini engellemek icin
         * cift kontrollu kilit (double-checked locking) kullaniliyor; ayni anda
         * iki baglanti acilirsa yazma islemleri birbirini kilitleyebilir.
         */
        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: build(context.applicationContext).also { instance = it }
            }

        private fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "noteapp.db")
                // Okuma ve yazmanin birbirini bloklamamasi icin. Liste ekrani
                // surekli okurken arka planda ozet/test kaydedilebilsin.
                // (Yabanci anahtar kisitlarini Room zaten kendisi aciyor.)
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .build()
    }
}
