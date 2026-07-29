# R8 (kod kucultme ve karartma) kurallari - release yapisi icin.
#
# R8 ne yapar: kullanilmayan siniflari/metotlari siler (shrinking), kalanlarin
# adlarini kisaltir (obfuscation) ve kodu optimize eder. Kazanc buyuk, ama R8
# kodu *statik olarak* analiz eder: bir sinifa sadece calisma aninda, adiyla
# ulasiliyorsa (yansima/reflection) R8 onu "kullanilmiyor" sanip silebilir.
# Asagidaki kurallar tam da bu noktalari koruyor.
#
# Kullanilan kutuphanelerin cogu (Room, ML Kit, Compose, coroutines) kendi
# keep kurallarini "consumer rules" olarak paketiyle birlikte gonderiyor;
# onlari burada tekrarlamaya gerek yok. Buradakiler bize ozel olanlar.


# --- Room ---------------------------------------------------------------
# Room, veritabani sinifinin derleme aninda uretilen "_Impl" karsiligini
# calisma aninda Class.forName("...AppDatabase_Impl") ile bulur. Bu bag
# statik analizde gorunmez; ad karartilirsa uygulama ilk veritabani
# erisiminde "cannot find implementation" diyerek coker.
# Room kendi consumer kurallarini gonderiyor, bu bir emniyet kemeri.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class com.hsyn.noteapp.data.local.**_Impl { *; }


# --- Kendi siniflarimizin adlari ----------------------------------------
# -keepnames = "silinebilir ama adi degistirilemez".
#
# Neden: boyut kazancinin neredeyse tamami kullanilmayan kodun *silinmesinden*
# geliyor; ad kisaltmanin katkisi birkac yuz KB. Buna karsilik adlari korumak
# iki somut fayda sagliyor:
#   1. Cokme raporlarinda "a.b.c" yerine gercek sinif adi gorunur.
#   2. GeminiAiService ve MlKitOcr, beklenmedik hatalarda kullaniciya
#      hata sinifinin adini gosteriyor (e::class.java.simpleName). Karartma
#      acikken bu mesaj "a" gibi anlamsiz bir harfe donerdi.
-keepnames class com.hsyn.noteapp.**


# --- ML Kit (OCR) -------------------------------------------------------
# Bu kural olmadan uygulama release yapisinda ACILIR ACILMAZ coker.
#
# ML Kit, hangi bilesenleri yukleyecegini AndroidManifest'teki <meta-data>
# girdilerinden okur:
#     name  = com.google.firebase.components:...TextRegistrar
#     value = com.google.firebase.components.ComponentRegistrar
# Ardindan bu sinifi adiyla bulup parametresiz yapicisiyla ornekler.
#
# Kodun hicbir yerinde bu yapiciya dogrudan cagri yok; R8 onu "olu kod"
# sanip siliyordu. Sonuc: NoSuchMethodException -> OCR nesnesi bos kaliyor
# -> NoteApp'in olusturulmasi basarisiz -> uygulama aciliste coker.
# (Bu hata gercekten yasandi ve testte yakalandi; ayrinti RAPOR-NOTLARI 4b.)
-keep class * implements com.google.firebase.components.ComponentRegistrar {
    <init>();
}
