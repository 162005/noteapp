package com.hsyn.noteapp.ui.quiz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hsyn.noteapp.R
import com.hsyn.noteapp.ui.components.EmptyState
import com.hsyn.noteapp.ui.theme.StatusColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    quizId: Long,
    onBack: () -> Unit,
    viewModel: QuizViewModel = viewModel(factory = QuizViewModel.factory(quizId)),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (state.isFinished) R.string.quiz_result_title else R.string.quiz_title
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        val contentModifier = Modifier
            .padding(innerPadding)
            .fillMaxSize()

        when {
            state.isLoading -> EmptyState(
                title = stringResource(R.string.quiz_loading),
                description = "",
                modifier = contentModifier,
            )

            state.questions.isEmpty() -> EmptyState(
                title = stringResource(R.string.quiz_empty),
                description = "",
                modifier = contentModifier,
            )

            state.isFinished -> QuizResult(
                state = state,
                onRestart = viewModel::restart,
                onBack = onBack,
                modifier = contentModifier,
            )

            else -> QuizQuestion(
                state = state,
                onSelect = viewModel::selectAnswer,
                onPrevious = viewModel::previous,
                onNext = viewModel::next,
                onFinish = viewModel::finish,
                modifier = contentModifier,
            )
        }
    }
}

/** Tek soru gorunumu. */
@Composable
private fun QuizQuestion(
    state: QuizUiState,
    onSelect: (Long, Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val question = state.currentQuestion ?: return

    Column(modifier = modifier.padding(16.dp)) {

        Text(
            text = stringResource(
                R.string.quiz_progress,
                state.currentIndex + 1,
                state.questions.size,
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LinearProgressIndicator(
            progress = { state.progress },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 24.dp),
        )

        Text(
            text = question.questionText,
            style = MaterialTheme.typography.titleMedium,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 16.dp),
        ) {
            question.options.forEachIndexed { index, option ->
                val secili = state.currentAnswer == index
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        // selectable + Role.RadioButton: ekran okuyucu bunu
                        // secenek listesi olarak tanisin diye.
                        .selectable(
                            selected = secili,
                            role = Role.RadioButton,
                            onClick = { onSelect(question.id, index) },
                        ),
                    colors = if (secili) {
                        CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                        )
                    } else {
                        CardDefaults.cardColors()
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = secili, onClick = null)
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onPrevious,
                enabled = state.currentIndex > 0,
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.quiz_previous)) }

            if (state.isLastQuestion) {
                Button(
                    onClick = onFinish,
                    enabled = state.allAnswered,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.quiz_finish)) }
            } else {
                Button(
                    onClick = onNext,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.quiz_next)) }
            }
        }
    }
}

/** Sonuc gorunumu: puan ve soru soru degerlendirme. */
@Composable
private fun QuizResult(
    state: QuizUiState,
    onRestart: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dogru = state.correctCount
    val toplam = state.questions.size

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text(
            text = stringResource(R.string.quiz_result_score, dogru, toplam),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(
                when {
                    dogru == toplam -> R.string.quiz_result_perfect
                    dogru * 2 >= toplam -> R.string.quiz_result_good
                    else -> R.string.quiz_result_poor
                }
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 20.dp),
        )

        state.questions.forEachIndexed { index, question ->
            val verilen = state.answers[question.id]
            val dogruMu = verilen == question.correctIndex

            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                // Dogru yesil, yanlis kirmizi: renk tek basina anlam tasimasin
                // diye kartin icinde ayrica "Dogru cevap: ..." yazisi da var,
                // renk korlugu olan bir kullanici da sonucu okuyabilsin.
                colors = CardDefaults.cardColors(
                    containerColor = if (dogruMu) {
                        StatusColors.successContainer()
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    contentColor = if (dogruMu) {
                        StatusColors.onSuccessContainer()
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
                ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "${index + 1}. ${question.questionText}",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(
                            R.string.quiz_result_your_answer,
                            verilen?.let { question.options.getOrNull(it) }
                                ?: stringResource(R.string.quiz_result_unanswered),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    if (!dogruMu) {
                        Text(
                            text = stringResource(
                                R.string.quiz_result_correct_answer,
                                question.options.getOrNull(question.correctIndex).orEmpty(),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    question.explanation?.let { aciklama ->
                        Text(
                            text = aciklama,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(onClick = onRestart, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.quiz_restart))
            }
            Button(onClick = onBack, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.quiz_back_to_note))
            }
        }
    }
}
