package com.hsyn.noteapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Etiket cipleri icin renk paleti.
 *
 * Veritabaninda rengin kendisi degil paletteki *sirasi* saklaniyor
 * (TagEntity.colorIndex). Boylece tema degistiginde (ornegin karanlik moda
 * gecildiginde) etiket renkleri de temayla uyumlu kaliyor; veritabaninda
 * sabitlenmis bir renk kodu olsaydi karanlik modda okunmaz hale gelebilirdi.
 */
object TagColors {

    /** Paletteki renk sayisi. Yeni etiketlere sirayla renk atamak icin kullanilir. */
    const val COUNT = 6

    @Composable
    fun container(colorIndex: Int): Color {
        val scheme = MaterialTheme.colorScheme
        return when (colorIndex.mod(COUNT)) {
            0 -> scheme.primaryContainer
            1 -> scheme.secondaryContainer
            2 -> scheme.tertiaryContainer
            3 -> scheme.surfaceVariant
            4 -> scheme.inversePrimary
            else -> scheme.errorContainer
        }
    }

    @Composable
    fun content(colorIndex: Int): Color {
        val scheme = MaterialTheme.colorScheme
        return when (colorIndex.mod(COUNT)) {
            0 -> scheme.onPrimaryContainer
            1 -> scheme.onSecondaryContainer
            2 -> scheme.onTertiaryContainer
            3 -> scheme.onSurfaceVariant
            4 -> scheme.onPrimaryContainer
            else -> scheme.onErrorContainer
        }
    }
}
