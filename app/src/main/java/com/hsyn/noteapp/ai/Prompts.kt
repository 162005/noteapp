package com.hsyn.noteapp.ai

/**
 * Yapay zekaya gonderilen tum yonergeler tek dosyada.
 *
 * Neden tek yerde: promptlar bu projede "ayar dugmesi" gibi calisiyor.
 * Cikti begenilmezse degistirilecek yer burasi; ekran veya ag kodunu
 * ellemeye gerek kalmiyor. Raporda da tek dosya olarak gosterilebiliyor.
 */
object Prompts {

    /**
     * OCR duzeltme.
     *
     * Kritik nokta: modele "icerigi degistirme" demek. Aksi halde metni
     * ozetlemeye veya guzellestirmeye calisiyor; oysa burada istenen sadece
     * el yazisi okunurken bozulan harflerin ve satirlarin duzeltilmesi.
     */
    fun cleanUpOcr(rawText: String): String = """
        Asagidaki metin, el yazisiyla yazilmis bir ders notunun fotografindan
        otomatik okuma (OCR) ile cikarilmistir. Bu yuzden harf hatalari,
        bozuk Turkce karakterler ve kirik satirlar icerebilir.

        Gorevin SADECE metni duzeltmek:
        - Yanlis okunmus harfleri duzelt (ornek: "Odev" -> "Odev", "gorusme" -> "gorusme").
        - Turkce karakterleri (c, g, i, o, s, u) dogru sekilde yerine koy.
        - Yanlis yerde bolunmus satirlari birlestir, paragraflari koru.
        - Noktalama isaretlerini duzelt.

        YAPMA:
        - Icerigi ozetleme, kisaltma veya genisletme.
        - Kendi yorumunu, basligini veya aciklamani ekleme.
        - Anlamadigin bir kelimeyi uydurma; oldugu gibi birak.

        Yanit olarak yalnizca duzeltilmis metni dondur, baska hicbir sey yazma.

        METIN:
        $rawText
    """.trimIndent()

    /**
     * Ozetleme.
     *
     * Ogrenciye yonelik oldugu icin "sinavda ise yarayacak" vurgusu var;
     * bu, modelin genel bir tanitim yazisi yerine calisma notu uretmesini saglar.
     */
    fun summarize(noteText: String): String = """
        Asagidaki ders notunu bir ogrencinin sinava calisirken kullanabilecegi
        sekilde ozetle.

        Bicim:
        - Once 2-3 cumlelik kisa bir genel ozet yaz.
        - Sonra "Ana Noktalar:" basligi altinda madde madde en onemli
          bilgileri listele (en fazla 6 madde).
        - Notta gecen tanimlari ve formulleri atlama.

        Kurallar:
        - Sadece notta gecen bilgileri kullan, disaridan bilgi ekleme.
        - Turkce yaz.
        - Baslik disinda markdown isareti (yildiz, kare) kullanma.

        DERS NOTU:
        $noteText
    """.trimIndent()

    /**
     * Test uretme.
     *
     * Cikti bicimini burada anlatmiyoruz; onu API'nin responseSchema ozelligi
     * garanti ediyor. Burada sadece sorularin kalitesini tarif ediyoruz.
     */
    fun generateQuiz(noteText: String, questionCount: Int): String = """
        Asagidaki ders notundan $questionCount adet coktan secmeli sinav sorusu uret.

        Kurallar:
        - Her sorunun tam olarak 4 secenegi olsun ve yalnizca biri dogru olsun.
        - Sorular yalnizca asagidaki notta gecen bilgilerden uretilsin.
        - Yanlis secenekler de inandirici olsun; "hicbiri" gibi bos secenekler kullanma.
        - Kolaydan zora dogru sirala.
        - Her soru icin, dogru cevabin neden dogru oldugunu notu referans alarak
          tek cumlede acikla.
        - Tum metin Turkce olsun.

        DERS NOTU:
        $noteText
    """.trimIndent()
}
