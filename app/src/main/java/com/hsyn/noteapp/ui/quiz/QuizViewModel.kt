package com.hsyn.noteapp.ui.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hsyn.noteapp.data.local.QuestionEntity
import com.hsyn.noteapp.data.repository.QuizRepository
import com.hsyn.noteapp.di.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class QuizUiState(
    val questions: List<QuestionEntity> = emptyList(),

    /** Kacinci soruda oldugumuz (0 tabanli). */
    val currentIndex: Int = 0,

    /** Soru kimligi -> secilen sikkin sirasi. */
    val answers: Map<Long, Int> = emptyMap(),

    val isLoading: Boolean = true,

    /** Test bitirildi mi; bitince ayni ekran sonuc gorunumune gecer. */
    val isFinished: Boolean = false,
) {
    val currentQuestion: QuestionEntity?
        get() = questions.getOrNull(currentIndex)

    val isLastQuestion: Boolean
        get() = currentIndex == questions.lastIndex

    /** Simdiki sorunun secili cevabi (yoksa null). */
    val currentAnswer: Int?
        get() = currentQuestion?.let { answers[it.id] }

    /** Her soru cevaplandi mi. Bitirme dugmesini buna gore aciyoruz. */
    val allAnswered: Boolean
        get() = questions.isNotEmpty() && questions.all { answers.containsKey(it.id) }

    val correctCount: Int
        get() = questions.count { answers[it.id] == it.correctIndex }

    val progress: Float
        get() = if (questions.isEmpty()) 0f else (currentIndex + 1f) / questions.size
}

/**
 * Uretilmis bir testin cozulmesi.
 *
 * Sorular tek tek gosteriliyor: hepsini alt alta listelemek yerine
 * sayfalamak hem sinav hissi veriyor hem de uzun sorularda ekranin
 * kalabaliklasmasini onluyor.
 */
class QuizViewModel(
    private val repository: QuizRepository,
    private val quizId: Long,
) : ViewModel() {

    private val _state = MutableStateFlow(QuizUiState())
    val state: StateFlow<QuizUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val quiz = repository.getQuiz(quizId)
            _state.value = _state.value.copy(
                // Sorular uretildikleri sirada gosterilsin (kolaydan zora).
                questions = quiz?.questions.orEmpty().sortedBy { it.orderIndex },
                isLoading = false,
            )
        }
    }

    fun selectAnswer(questionId: Long, optionIndex: Int) {
        _state.value = _state.value.copy(
            answers = _state.value.answers + (questionId to optionIndex),
        )
    }

    fun next() {
        val state = _state.value
        if (state.currentIndex < state.questions.lastIndex) {
            _state.value = state.copy(currentIndex = state.currentIndex + 1)
        }
    }

    fun previous() {
        val state = _state.value
        if (state.currentIndex > 0) {
            _state.value = state.copy(currentIndex = state.currentIndex - 1)
        }
    }

    /** Testi bitirir, sonucu kaydeder ve sonuc gorunumune gecer. */
    fun finish() {
        val state = _state.value
        _state.value = state.copy(isFinished = true)

        viewModelScope.launch {
            repository.recordAttempt(
                quizId = quizId,
                correctCount = state.correctCount,
                totalCount = state.questions.size,
            )
        }
    }

    /** Ayni testi bastan cozmek icin. */
    fun restart() {
        _state.value = _state.value.copy(
            answers = emptyMap(),
            currentIndex = 0,
            isFinished = false,
        )
    }

    companion object {
        fun factory(quizId: Long) = viewModelFactory {
            initializer {
                QuizViewModel(
                    repository = ServiceLocator.quizRepository,
                    quizId = quizId,
                )
            }
        }
    }
}
