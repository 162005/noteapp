package com.hsyn.noteapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface QuizDao {

    @Transaction
    @Query("SELECT * FROM quizzes WHERE id = :quizId")
    suspend fun getQuizWithQuestions(quizId: Long): QuizWithQuestions?

    /** Bir notun testleri, en yenisi ustte. */
    @Transaction
    @Query("SELECT * FROM quizzes WHERE noteId = :noteId ORDER BY createdAt DESC")
    fun observeQuizzesOfNote(noteId: Long): Flow<List<QuizWithQuestions>>

    @Query("SELECT * FROM quiz_attempts WHERE quizId = :quizId ORDER BY completedAt DESC")
    fun observeAttempts(quizId: Long): Flow<List<QuizAttemptEntity>>

    @Insert
    suspend fun insertQuiz(quiz: QuizEntity): Long

    @Insert
    suspend fun insertQuestions(questions: List<QuestionEntity>)

    @Insert
    suspend fun insertAttempt(attempt: QuizAttemptEntity): Long

    @Query("DELETE FROM quizzes WHERE id = :quizId")
    suspend fun deleteQuiz(quizId: Long)

    /**
     * Test ve sorularini birlikte kaydeder.
     *
     * Sorular, testin kimligine ihtiyac duydugu icin once test eklenir.
     * @Transaction sayesinde sorular eklenirken hata olursa yarim kalmis
     * (sorusuz) bir test kaydi kalmaz.
     */
    @Transaction
    suspend fun insertQuizWithQuestions(
        quiz: QuizEntity,
        questions: List<QuestionEntity>,
    ): Long {
        val quizId = insertQuiz(quiz)
        insertQuestions(questions.map { it.copy(quizId = quizId) })
        return quizId
    }
}
