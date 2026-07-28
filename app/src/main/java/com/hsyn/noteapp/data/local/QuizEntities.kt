package com.hsyn.noteapp.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * Bir nottan uretilmis test.
 *
 * Not silinince testleri de silinsin diye CASCADE: kaynak metin yoksa
 * ondan uretilmis sorularin da anlami kalmaz.
 */
@Entity(
    tableName = "quizzes",
    indices = [Index("noteId")],
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class QuizEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val noteId: Long,
    val createdAt: Long,
)

/** Coktan secmeli tek soru. */
@Entity(
    tableName = "questions",
    indices = [Index("quizId")],
    foreignKeys = [
        ForeignKey(
            entity = QuizEntity::class,
            parentColumns = ["id"],
            childColumns = ["quizId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val quizId: Long,
    val questionText: String,

    /** Siklar. Converters ile tek sutuna yazilir. */
    val options: List<String>,

    /** Dogru sikkin [options] icindeki sirasi (0 tabanli). */
    val correctIndex: Int,

    /** Cevabin neden dogru oldugunun aciklamasi. Sonuc ekraninda gosterilir. */
    val explanation: String? = null,

    /** Sorularin uretildigi sirayi korumak icin. */
    val orderIndex: Int,
)

/** Kullanicinin bir testi cozme denemesi. Ayni test birden cok kez cozulebilir. */
@Entity(
    tableName = "quiz_attempts",
    indices = [Index("quizId")],
    foreignKeys = [
        ForeignKey(
            entity = QuizEntity::class,
            parentColumns = ["id"],
            childColumns = ["quizId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val quizId: Long,
    val correctCount: Int,
    val totalCount: Int,
    val completedAt: Long,
)

/** Test ve sorulari birlikte. */
data class QuizWithQuestions(
    @Embedded val quiz: QuizEntity,
    @Relation(parentColumn = "id", entityColumn = "quizId")
    val questions: List<QuestionEntity>,
)
