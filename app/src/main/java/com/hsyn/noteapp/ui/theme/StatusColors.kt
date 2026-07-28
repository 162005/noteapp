package com.hsyn.noteapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * "Dogru" durumu icin yesil renkler.
 *
 * Material 3'un renk semasinda hata (error) icin hazir bir rol var ama basari
 * icin yok. Test sonucu ekraninda dogru cevaplar once ana renkle (mavi)
 * gosteriliyordu; yanlislarin kirmizisi yaninda bu ayrimi zayif birakiyordu,
 * cunku mavi "dogru" anlamina gelmiyor, sadece "secili" hissi veriyor.
 * Bu yuzden semaya ek olarak kucuk bir yesil cift tanimlandi.
 *
 * Renkler acik ve karanlik tema icin ayri ayri secildi: karanlikta acik yesil
 * zemin goz aliyor, acik temada koyu yesil zemin uzerindeki yazi okunmuyor.
 */
object StatusColors {

    private val SuccessContainerLight = Color(0xFFC3EFCF)
    private val OnSuccessContainerLight = Color(0xFF06210F)

    private val SuccessContainerDark = Color(0xFF17492A)
    private val OnSuccessContainerDark = Color(0xFFB7EFC5)

    /** Dogru cevap kartinin zemin rengi. */
    @Composable
    fun successContainer(): Color =
        if (isSystemInDarkTheme()) SuccessContainerDark else SuccessContainerLight

    /** Dogru cevap kartinin uzerindeki yazi rengi. */
    @Composable
    fun onSuccessContainer(): Color =
        if (isSystemInDarkTheme()) OnSuccessContainerDark else OnSuccessContainerLight
}
