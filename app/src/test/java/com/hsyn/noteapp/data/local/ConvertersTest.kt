package com.hsyn.noteapp.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Siklarin tek sutuna yazilip geri okunmasi.
 *
 * Bu testin asil amaci ayirac secimini korumak: birisi ileride ayiraci
 * virgul veya noktali virgul yaparsa, icinde o karakter gecen bir sik
 * ikiye bolunur ve test bunu yakalar.
 */
class ConvertersTest {

    private val converters = Converters()

    private fun roundTrip(options: List<String>): List<String> =
        converters.stringToStringList(converters.stringListToString(options))

    @Test
    fun `siklar ayni sirayla geri okunur`() {
        val options = listOf("Ankara", "Istanbul", "Izmir", "Bursa")
        assertEquals(options, roundTrip(options))
    }

    @Test
    fun `bos liste bos liste olarak geri gelir`() {
        // Bos metni split etmek [""] dondurur; bu tuzagi test ediyoruz.
        assertEquals(emptyList<String>(), roundTrip(emptyList()))
    }

    @Test
    fun `noktalama iceren siklar bolunmez`() {
        val options = listOf(
            "Evet, dogrudur",
            "Hayir; yanlistir",
            "Bazen | duruma gore",
            "a, b, c ve d",
        )
        assertEquals(options, roundTrip(options))
    }

    @Test
    fun `satir sonu iceren sik korunur`() {
        val options = listOf("Birinci satir\nIkinci satir", "Tek satir")
        assertEquals(options, roundTrip(options))
    }

    @Test
    fun `tek sik da dogru okunur`() {
        assertEquals(listOf("Tek secenek"), roundTrip(listOf("Tek secenek")))
    }
}
