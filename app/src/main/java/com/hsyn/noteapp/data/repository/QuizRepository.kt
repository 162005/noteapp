package com.hsyn.noteapp.data.repository

import com.hsyn.noteapp.data.local.QuestionEntity
import com.hsyn.noteapp.data.local.QuizAttemptEntity
import com.hsyn.noteapp.data.local.QuizDao
import com.hsyn.noteapp.data.local.QuizEntity
import com.hsyn.noteapp.data.local.QuizWithQuestions
import kotlinx.coroutines.flow.Flow

/** Testlerin uretilmesi, saklanmasi ve cozum sonuclarinin kaydi. */
class QuizRepository(private val dao: QuizDao) {

    fun observeQuizzesOfNote(noteId: Long): Flow<List<QuizWithQuestions>> =
        dao.observeQuizzesOfNote(noteId)

    fun observeAttempts(quizId: Long): Flow<List<QuizAttemptEntity>> =
        dao.observeAttempts(quizId)

    suspend fun getQuiz(quizId: Long): QuizWithQuestions? = dao.getQuizWithQuestions(quizId)

    /**
     * Yapay zekadan gelen sorulari kaydeder.
     *
     * [questions] listesindeki sira korunur; sorularin uretildigi mantiksal
     * sirayi (kolaydan zora, konu sirasi vb.) bozmamak icin orderIndex yaziyoruz.
     */
    suspend fun saveGeneratedQuiz(
        noteId: Long,
        questions: List<GeneratedQuestion>,
    ): Long = dao.insertQuizWithQuestions(
        quiz = QuizEntity(noteId = noteId, createdAt = System.currentTimeMillis()),
        questions = questions.mapIndexed { index, q ->
            QuestionEntity(
                quizId = 0L, // gercek kimlik insertQuizWithQuestions icinde atanir
                questionText = q.questionText,
                options = q.options,
                correctIndex = q.correctIndex,
                explanation = q.explanation,
                orderIndex = index,
            )
        },
    )

    suspend fun recordAttempt(quizId: Long, correctCount: Int, totalCount: Int) {
        dao.insertAttempt(
            QuizAttemptEntity(
                quizId = quizId,
                correctCount = correctCount,
                totalCount = totalCount,
                completedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deleteQuiz(quizId: Long) = dao.deleteQuiz(quizId)
}

/**
 * Yapay zekadan gelen ham soru.
 *
 * Veritabani varliginin (QuestionEntity) kendisini kullanmiyoruz ki AI katmani
 * veritabani ayrintilarini (kimlik, siralama sutunu) bilmek zorunda kalmasin.
 */
data class GeneratedQuestion(
    val questionText: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String? = null,
)
