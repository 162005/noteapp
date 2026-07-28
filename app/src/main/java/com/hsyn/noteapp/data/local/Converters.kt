package com.hsyn.noteapp.data.local

import androidx.room.TypeConverter

/**
 * Room'un ilkel olmayan tipleri sutuna yazabilmesi icin donusturuculer.
 *
 * Siklar icin JSON yerine ayirac kullaniyoruz: ek bir kutuphane gerektirmiyor
 * ve sik metni icinde gecebilecek hicbir karakterle cakismiyor.
 * Secilen ayirac U+001F (Unit Separator) tam da bu is icin tanimlanmis,
 * klavyeden yazilamayan bir kontrol karakteri.
 */
class Converters {

    @TypeConverter
    fun stringListToString(value: List<String>): String = value.joinToString(SEPARATOR)

    @TypeConverter
    fun stringToStringList(value: String): List<String> =
        // Bos metni split etmek [""] dondurur; bos liste istiyoruz.
        if (value.isEmpty()) emptyList() else value.split(SEPARATOR)

    private companion object {
        // Karakterin kendisini yazmak yerine kodundan uretiyoruz: boylece
        // kaynak kodda gorunmez bir kontrol karakteri kalmiyor.
        val SEPARATOR: String = 31.toChar().toString()
    }
}
