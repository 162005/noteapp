package com.hsyn.noteapp.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Uygulamanin renk paleti.
 *
 * Ana renk olarak lacivert-mavi secildi: ders calisma ve sinav temasi tasiyan
 * bir uygulamada sakin ve ciddi durmasi, uzun sure ekrana bakarken yormamasi
 * icin. Yardimci renk olarak gri-mavi (slate) ve petrol mavisi kullaniliyor;
 * bunlar ana renkle ayni ailede oldugu icin arayuz dagilmiyor.
 *
 * Renkler Material 3'un "rol" mantigina gore adlandirildi: bir rengin adi
 * nerede kullanildigini soyler (ornegin [PrimaryContainerLight] "ana rengin
 * acik zemin hali"). Boylece ekran kodlarinda duz renk kodu yazmak yerine
 * `MaterialTheme.colorScheme.primaryContainer` yazilabiliyor ve karanlik
 * temaya gecince renk kendiliginden degisiyor.
 */

// --- Acik tema ---

val PrimaryLight = Color(0xFF2A4B8D)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFD8E2FF)
val OnPrimaryContainerLight = Color(0xFF001A43)

val SecondaryLight = Color(0xFF565E71)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFDAE2F9)
val OnSecondaryContainerLight = Color(0xFF131C2C)

val TertiaryLight = Color(0xFF3B6470)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFBEEAF8)
val OnTertiaryContainerLight = Color(0xFF001F27)

val ErrorLight = Color(0xFFBA1A1A)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF410002)

val BackgroundLight = Color(0xFFFDFBFF)
val OnBackgroundLight = Color(0xFF1A1B1F)
val SurfaceLight = Color(0xFFFDFBFF)
val OnSurfaceLight = Color(0xFF1A1B1F)
val SurfaceVariantLight = Color(0xFFE1E2EC)
val OnSurfaceVariantLight = Color(0xFF44474F)
val OutlineLight = Color(0xFF757780)
val OutlineVariantLight = Color(0xFFC4C6D0)
val InversePrimaryLight = Color(0xFFAFC6FF)
val InverseSurfaceLight = Color(0xFF2F3033)
val InverseOnSurfaceLight = Color(0xFFF1F0F4)

/*
 * Yuzey tonlari.
 *
 * Material 3'te kart, sayfa ve pencere gibi ustuste binen yuzeyler
 * birbirinden renkle ayrilir; "container" tonlari bunun icin. Bunlar
 * acikca verilmezse Material kendi varsayilan (hafif mor) grilerini
 * kullanir ve kartlar lacivert paletin yaninda kirli durur. Bu yuzden
 * hepsi mavimsi-notr grilere sabitlendi.
 */
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF7F8FC)
val SurfaceContainerLight = Color(0xFFF1F3F9)
val SurfaceContainerHighLight = Color(0xFFEBEEF5)
val SurfaceContainerHighestLight = Color(0xFFE5E9F1)

// --- Karanlik tema ---

val PrimaryDark = Color(0xFFAFC6FF)
val OnPrimaryDark = Color(0xFF002F65)
val PrimaryContainerDark = Color(0xFF0C4285)
val OnPrimaryContainerDark = Color(0xFFD8E2FF)

val SecondaryDark = Color(0xFFBEC6DC)
val OnSecondaryDark = Color(0xFF283041)
val SecondaryContainerDark = Color(0xFF3E4759)
val OnSecondaryContainerDark = Color(0xFFDAE2F9)

val TertiaryDark = Color(0xFFA2CEDD)
val OnTertiaryDark = Color(0xFF023541)
val TertiaryContainerDark = Color(0xFF214C58)
val OnTertiaryContainerDark = Color(0xFFBEEAF8)

val ErrorDark = Color(0xFFFFB4AB)
val OnErrorDark = Color(0xFF690005)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerDark = Color(0xFFFFDAD6)

val BackgroundDark = Color(0xFF1A1B1F)
val OnBackgroundDark = Color(0xFFE3E2E6)
val SurfaceDark = Color(0xFF1A1B1F)
val OnSurfaceDark = Color(0xFFE3E2E6)
val SurfaceVariantDark = Color(0xFF44474F)
val OnSurfaceVariantDark = Color(0xFFC4C6D0)
val OutlineDark = Color(0xFF8E9099)
val OutlineVariantDark = Color(0xFF44474F)
val InversePrimaryDark = Color(0xFF2A4B8D)
val InverseSurfaceDark = Color(0xFFE3E2E6)
val InverseOnSurfaceDark = Color(0xFF2F3033)

val SurfaceContainerLowestDark = Color(0xFF0E1116)
val SurfaceContainerLowDark = Color(0xFF1A1B1F)
val SurfaceContainerDark = Color(0xFF1E2025)
val SurfaceContainerHighDark = Color(0xFF282A2F)
val SurfaceContainerHighestDark = Color(0xFF33353A)
