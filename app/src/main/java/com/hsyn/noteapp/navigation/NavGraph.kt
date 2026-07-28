package com.hsyn.noteapp.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hsyn.noteapp.ui.notes.NoteEditScreen
import com.hsyn.noteapp.ui.notes.NoteListScreen
import com.hsyn.noteapp.ui.quiz.QuizScreen
import com.hsyn.noteapp.ui.scan.ScanScreen

/** Ekran adresleri tek yerde toplanir; yazim hatasi riskini azaltir. */
object Routes {
    const val NOTE_LIST = "notes"
    const val SCAN = "scan"

    const val NOTE_EDIT_ARG = "noteId"
    const val NOTE_EDIT = "note/{$NOTE_EDIT_ARG}"

    const val QUIZ_ARG = "quizId"
    const val QUIZ = "quiz/{$QUIZ_ARG}"

    /** Kimlik 0 gonderilirse yeni not olusturulur. */
    fun noteEdit(noteId: Long) = "note/$noteId"

    fun quiz(quizId: Long) = "quiz/$quizId"
}

@Composable
fun AppNavGraph() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.NOTE_LIST) {

        composable(Routes.NOTE_LIST) {
            NoteListScreen(
                onNoteClick = { noteId -> navController.navigate(Routes.noteEdit(noteId)) },
                onNewNoteClick = { navController.navigate(Routes.noteEdit(0L)) },
                onScanClick = { navController.navigate(Routes.SCAN) },
            )
        }

        composable(Routes.SCAN) {
            ScanScreen(
                onBack = { navController.popBackStack() },
                onNoteCreated = { noteId ->
                    // Tarama ekranini yigindan cikarip dogrudan yeni notu aciyoruz;
                    // kullanici geri basinca listeye donsun, tarama ekranina degil.
                    navController.popBackStack()
                    navController.navigate(Routes.noteEdit(noteId))
                },
            )
        }

        composable(
            route = Routes.NOTE_EDIT,
            arguments = listOf(
                navArgument(Routes.NOTE_EDIT_ARG) { type = NavType.LongType },
            ),
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getLong(Routes.NOTE_EDIT_ARG) ?: 0L
            NoteEditScreen(
                noteId = noteId,
                onBack = { navController.popBackStack() },
                onQuizReady = { quizId -> navController.navigate(Routes.quiz(quizId)) },
            )
        }

        composable(
            route = Routes.QUIZ,
            arguments = listOf(
                navArgument(Routes.QUIZ_ARG) { type = NavType.LongType },
            ),
        ) { backStackEntry ->
            val quizId = backStackEntry.arguments?.getLong(Routes.QUIZ_ARG) ?: 0L
            QuizScreen(
                quizId = quizId,
                // Geri donunce notun duzenleme ekranina donulur; test yigindan cikar.
                onBack = { navController.popBackStack() },
            )
        }
    }
}
