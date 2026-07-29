# Rapor ve sunum notları

Bu belge, projenin raporunda ve jüri sunumunda kullanılmak üzere hazırlandı.
"Neden böyle yaptın?" sorularının cevaplarını, karşılaşılan teknik sorunları
ve verilen ödünleri toplar.

---

## 1. Problem ve amaç

Öğrenciler ders notlarını çoğunlukla deftere elle yazar. Bu notlar:

- aranabilir değildir (bir konuyu bulmak için sayfa çevirmek gerekir),
- kaybolabilir,
- sınav öncesi tekrar için elverişsizdir — okumak var, kendini test etmek yok.

**Amaç:** deftere yazılmış bir notu telefonla fotoğraflayıp aranabilir dijital
metne çevirmek ve o metinden kendi kendini sınayabileceği bir test üretmek.

**Kapsam dışı bırakılanlar:** bulut yedekleme, kullanıcı hesabı, not paylaşımı
ve çoklu cihaz eşitlemesi. Bunlar sunucu maliyeti ve kişisel veri sorumluluğu
getirirdi; staj projesinin süresi ve bütçesi (0 TL) buna uygun değildi.

---

## 2. Teknoloji seçimleri ve değerlendirilen alternatifler

### Veri saklama: Room (yerel SQLite)

| Alternatif | Neden seçilmedi |
|---|---|
| Firebase Firestore | Ücretsiz katmanı var ama kullanıcı hesabı ve internet bağımlılığı getiriyor. Notlar kişisel veri; sunucuda tutmanın sorumluluğunu almamak tercih edildi. |
| Düz dosya (JSON) | Arama ve ilişkisel sorgular (etiket filtresi) elle yazılmak zorunda kalırdı. |

**Seçim gerekçesi:** Room derleme anında SQL sorgularını doğruluyor — yanlış
bir sorgu uygulamayı çalıştırmadan hata veriyor. Ayrıca `Flow` desteği
sayesinde veri değişince arayüz kendiliğinden güncelleniyor.

### OCR: ML Kit Text Recognition

| Alternatif | Neden seçilmedi |
|---|---|
| Google Cloud Vision API | Daha doğru sonuç veriyor ama ücretli ve her fotoğrafı sunucuya gönderiyor. |
| Tesseract | Cihaz üstü çalışıyor ama Android entegrasyonu zahmetli ve Türkçe doğruluğu düşük. |

**Seçim gerekçesi:** Ücretsiz, çevrimdışı ve fotoğraf cihazdan hiç çıkmıyor.
Gizlilik açısından da savunulabilir bir tercih.

### Yapay zekâ: Gemini API

Firebase AI Logic (Spark planı) ile başlandı, sonra **doğrudan REST çağrısına**
geçildi: Firebase SDK'sı projeye kayda değer bir boyut ve kurulum yükü
getiriyordu, oysa ihtiyaç tek bir HTTP isteğiydi. `HttpURLConnection` ile
yazıldı; ek bir ağ kütüphanesi (Retrofit/OkHttp) eklenmedi.

**Model seçimi denenerek yapıldı:**

| Model | Sonuç |
|---|---|
| `gemini-2.5-flash` | Yeni anahtarlara kapalı — 404 dönüyor. |
| `gemini-flash-latest` | Cevabı yarıda kesiyor. |
| `gemini-3-flash-preview` | Cevabı yarıda kesiyor. |
| **`gemini-3.1-flash-lite`** | **Tam ve temiz Türkçe çıktı — seçildi.** |

Yarıda kesilmesinin sebebi: bu modeller çıktı bütçesinin büyük kısmını
görünmeyen "düşünme" adımına harcıyor, geriye JSON'u tamamlayacak yer kalmıyor.

### Arayüz: Jetpack Compose + Material 3

XML tabanlı klasik görünüm sistemi yerine Compose seçildi: Google'ın güncel
önerisi ve durum odaklı yazım daha az kod gerektiriyor.

### Bağımlılık yönetimi: elle yazılmış ServiceLocator

Hilt veya Koin gibi bir çerçeve kurulmadı. Bu ölçekte (4 ekran, 2 depo, 1
servis) kurulum maliyeti kazancından fazlaydı. Yine de bağımlılıklar tek
noktadan üretiliyor, yani ileride Hilt'e geçmek zor değil.

---

## 3. Öne çıkan teknik problemler ve çözümleri

### 3.1 Türkçe arama çalışmıyordu

**Sorun:** SQLite'ın `LIKE` operatörü büyük/küçük harf ayrımını yalnızca ASCII
harflerde yok sayar. Türkçe'de `İ`/`i` ve `I`/`ı` eşleşmiyor; kullanıcı
"istanbul" arayınca "İSTANBUL gezisi" başlıklı not bulunamıyordu.

**Çözüm:** Nota `searchText` adında ek bir sütun eklendi. Başlık ve içerik,
kaydedilirken Türkçe yerel ayarıyla küçük harfe çevrilip bu sütuna yazılıyor;
arama sorgusu da aynı dönüşümden geçiriliyor. Böylece karşılaştırma her zaman
aynı alfabede yapılıyor.

`SearchNormalizationTest` ve `NoteDaoTest` bu davranışı doğruluyor.

### 3.2 AGP 9 ile Room (KSP) çakışması

**Sorun:** Proje AGP 9.3.1 kullanıyor ve bu sürümde Kotlin desteği AGP'nin
içine gömülü. Room'un kod üreticisi KSP çalışmıyordu:

```
Using kotlin.sourceSets DSL to add Kotlin sources is not allowed with built-in Kotlin
```

**Çözüm:** `gradle.properties` içine `android.disallowKotlinSourceSets=false`.

### 3.3 Material ikonları çözümlenemiyordu

**Sorun:** `androidx.compose.material.icons` paketi Compose BOM'una dahil değil
ve geliştirilmesi durdurulmuş.

**Çözüm:** Sürüm elle sabitlendi (`material-icons-core:1.7.8`). Bu paketteki
ikon kümesi sınırlı olduğu için tarama eylemi ikon yerine **metin düğme**
("Fotoğraftan") olarak yapıldı — sırf bir ikon için ayrı paket eklemeye değmezdi.

### 3.4 Kotlin sürüm çakışması

**Sorun:** Coil 3.5.0 gibi güncel kütüphaneler kotlin-stdlib 2.4.0 çekiyor,
AGP'nin derleyicisi ise 2.2.10 — "Module was compiled with an incompatible
version of Kotlin" hatası.

**Çözüm:** Coil çıkarıldı, görsel gösterimi Android'in kendi araçlarıyla yapıldı.

### 3.5 Yapay zekâdan gelen JSON her zaman temiz gelmiyor

**Sorun:** Dil modeli bazen JSON'u ```json bloğu içine alıyor, bazen sonuna
açıklama ekliyor, bazen şık sayısı eksik geliyor.

**Çözüm:** `QuizResponseParser` savunmacı yazıldı: kod bloğu işaretlerini
temizliyor, eksik/bozuk soruları atlıyor ve hiç geçerli soru yoksa anlamlı bir
hata döndürüyor. Uygulama hiçbir durumda çökmüyor. 11 test bu durumları kapsıyor.

### 3.6 Sunum riski: internet veya kota sorunu

**Sorun:** Sunum sırasında internet kesilirse ya da ücretsiz kota biterse
uygulama işlevsiz görünürdü.

**Çözüm:** `AiService` bir arayüz; iki uygulaması var. Anahtar tanımlı değilse
`FakeAiService` devreye giriyor ve gerçekçi sahte cevaplar üretiyor. Ayrıca
kota/internet hataları kullanıcıya Türkçe mesajla gösteriliyor, uygulama
çökmüyor.

### 3.7 PDF üretimi arayüzü dondurabiliyordu

**Sorun:** PDF çizimi ve dosyaya yazma işlemi ana iş parçacığında yapılıyordu.
Kısa notlarda fark edilmiyordu ama uzun bir notta arayüz o süre boyunca
donacaktı.

**Çözüm:** `NoteExporter.exportToPdf` `suspend` fonksiyona çevrildi ve içinde
`Dispatchers.Default`'a geçiyor. Geçişi çağıran tarafa bırakmak yerine
fonksiyonun içinde yapmak, ileride biri fonksiyonu yanlış yerden çağırsa bile
sorunun tekrarlamasını engelliyor. Ayrıca dışa aktarma sürerken paylaş düğmesi
kapatılıyor, aynı dosya iki kez üretilmiyor.

### 3.8 Kod küçültme açılınca uygulama yalnızca release'de çöküyordu

**Sorun:** APK boyutunu düşürmek için R8 açıldığında uygulama açılışın ilk
saniyesinde çöktü. Debug yapısında hiçbir belirti yoktu — hata yalnızca
dağıtım sürümünde ortaya çıkıyordu.

**Teşhis:** `NoSuchMethodException:
com.google.mlkit.common.internal.CommonComponentRegistrar.<init> []`.
ML Kit, hangi bileşenleri yükleyeceğini AndroidManifest'teki `<meta-data>`
girdilerinden okuyup sınıfları *adıyla*, yansıma (reflection) ile oluşturuyor.
Kodda bu yapıcıya doğrudan çağrı olmadığı için R8 onu ölü kod sanıp sildi.

**Çözüm:** `app/proguard-rules.pro` içinde ilgili yapıcıları koruyan bir keep
kuralı. Ayrıntı ve ölçümler için 4b bölümü.

**Alınan ders:** R8'in tehlikeli olduğu yer, kodun statik olarak görünmeyen
bağlantılarıdır. Bu yüzden küçültme açıldıktan sonra uygulamanın release
sürümü baştan sona elle denendi — birim testleri debug üzerinde çalıştığı için
bu hatayı yakalayamazdı.

---

## 4. Verilen ödünler (savunulması gereken tercihler)

| Tercih | Kazanç | Ödün |
|---|---|---|
| Veriler yalnızca telefonda | Sıfır maliyet, gizlilik, internetsiz çalışma | Yedekleme ve cihazlar arası eşitleme yok |
| PDF için hazır kütüphane yerine `PdfDocument` | Sıfır ek bağımlılık | Metni satırlara elle bölmek gerekti |
| Dinamik renk (Material You) kapalı | Uygulama her cihazda aynı görünüyor, ekran görüntüleri tutarlı | Kullanıcının kişisel renk paleti uygulanmıyor |
| ServiceLocator, Hilt değil | Daha az kurulum, daha az sihir | Proje büyürse elle yazılan bu yapı yetersiz kalır |
| OCR cihaz üstünde | Ücretsiz, gizli | El yazısında doğruluk bulut servislerinin altında |
| Tek APK, dört işlemci mimarisi birden | Aynı dosya her cihazda kurulur | ~30 MB gereksiz yer kaplıyor (bkz. 4b) |

---

## 4b. APK boyutu ve R8 (kod küçültme)

### Başlangıç durumu

Release APK'sı **66,5 MB**'tı ve ayrıca **imzasızdı**
(`app-release-unsigned.apk`) — yani hiçbir cihaza kurulamıyordu. Dağılım
ölçüldü:

| Bileşen | Boyut |
|---|---|
| Yerel kütüphaneler (4 mimari × ML Kit OCR) | ~39 MB |
| Derlenmiş kod (`classes*.dex`, küçültme kapalı) | ~25 MB |
| ML Kit OCR modeli | ~1,4 MB |
| Kaynaklar | ~1 MB |

### Yapılan iki değişiklik

**1. İmzalama eklendi.** Android imzasız paket kurmaz. `local.properties`
içinde bir release anahtarı tanımlıysa o kullanılıyor, yoksa SDK'nın debug
anahtarına düşülüyor. Böylece APK her durumda kurulabilir, anahtar ve
parolalar ise depoya girmiyor (API anahtarında kullanılan yöntemin aynısı).

**2. R8 açıldı** (`optimization { enable = true }`). Kullanılmayan kod ve
kaynaklar siliniyor.

| | Önce | Sonra |
|---|---|---|
| Boyut | 66,5 MB | **44,0 MB** |
| Kurulabilir mi | Hayır (imzasız) | **Evet** |

Kazanç **22,5 MB (%34)**. Kalan boyutun büyük kısmı hâlâ dört mimarinin
yerel kütüphaneleri; bunu da düşürmenin yolu Android App Bundle
(`bundleRelease`) üretmek ya da ABI'ye göre bölünmüş APK çıkarmaktır. Tek
bir APK'nın her cihazda çalışması staj tesliminde daha önemli görüldüğü için
bu adım atılmadı.

### Yaşanan hata: R8 uygulamayı çökertti

Bu bölüm "neden test etmeden açmadık" sorusunun somut cevabı.

R8 ilk açıldığında uygulama **release yapısında, açılışın ilk saniyesinde**
çöktü. Debug yapısında hiçbir belirti yoktu.

- **Belirti:** `NoSuchMethodException:
  com.google.mlkit.common.internal.CommonComponentRegistrar.<init> []`,
  ardından `MlKitOcr` kurucusunda `NullPointerException`.
- **Sebep:** ML Kit, hangi bileşenleri yükleyeceğini AndroidManifest'teki
  `<meta-data>` girdilerinden okuyup sınıfları *adıyla*, yansıma
  (reflection) ile oluşturur. Kodda bu yapıcıya doğrudan çağrı olmadığı için
  R8 onu ölü kod sanıp sildi.
- **Çözüm:** `app/proguard-rules.pro` içinde
  `-keep class * implements com.google.firebase.components.ComponentRegistrar { <init>(); }`

Alınan ders: R8'in tehlikeli olduğu yer, kodun *statik olarak görünmeyen*
bağlantılarıdır — yansımayla ulaşılan sınıflar. Projede JSON'lar elle
`org.json` ile ayrıştırıldığı (yansıma kullanan bir kütüphane olmadığı) için
risk yalnızca bu tek noktada toplandı.

### Doğrulama

R8'li release APK emülatöre kurulup tüm akışlar tek tek denendi: not listesi
ve Room verileri, arama (Türkçe normalizasyon dâhil), etiket filtresi,
fotoğraftan OCR, yapay zeka ile metin düzeltme, test üretme ve puanlama, PDF
dışa aktarma, açık/karanlık tema. Hepsi çalışıyor; 10 birim ve 27 cihaz üstü
test de geçiyor.

---

## 5. Test yaklaşımı

Test yazarken hedef "her satırı kapsamak" değil, **yanlış gitmesi en olası
yerleri** doğrulamaktı:

- **Veritabanı sorguları** — elle yazılan SQL en kolay hata yapılan yer.
  Gerçek SQLite üzerinde, bellek içi veritabanıyla test edildi.
- **Dışarıdan gelen veri** — yapay zekânın döndürdüğü JSON kontrol edilemiyor;
  bozuk gelme ihtimaline karşı ayrıştırıcı ayrıca test edildi.
- **Türkçe metin işleme** — büyük/küçük harf dönüşümü sessizce yanlış
  çalışabilecek bir yer.
- **PDF üretimi** — çıktının gerçekten geçerli bir PDF olduğu, Android'in
  kendi PDF okuyucusuyla doğrulandı.

Arayüz akışlarının bir kısmı (paylaşım penceresinin açılması gibi) otomatik
testle kapsanamadığı için emülatörde elle doğrulandı.

| | Sayı |
|---|---|
| Birim testi (JVM) | 10 |
| Cihaz üstü test | 27 |

---

## 6. Geliştirme süreci

| Gün | Yapılanlar |
|---|---|
| 1 | Proje kurulumu, Room veri modeli, not listesi ve arama |
| 2 | Not ekleme/düzenleme/silme, kalıcılık, boş durum ekranları |
| 3 | ML Kit ile OCR, kamera ve galeri entegrasyonu |
| 4 | Gemini entegrasyonu: metin düzeltme, özetleme, sınav üretme ve çözme |
| 5 | Etiketler ve etikete göre filtreleme, PDF dışa aktarma |
| 6 | Tasarım cilası: renk paleti, uygulama simgesi, karanlık tema |
| 7 | Belgelendirme: README, mimari şeması, ER diyagramı, rapor notları |

---

## 7. Jüri sorularına hazır cevaplar

**"Yapay zekâyı sen mi eğittin?"**
Hayır. Hazır bir dil modeli (Google Gemini) API üzerinden kullanılıyor. Projenin
katkısı modelin kendisi değil; doğru istemlerin (prompt) yazılması, gelen
cevabın güvenli biçimde ayrıştırılması ve hata durumlarının yönetilmesi.

**"İnternet yokken ne oluyor?"**
Not alma, arama, etiketleme, PDF ve OCR tamamen çevrimdışı çalışıyor — OCR
cihaz üstünde. Yalnızca özetleme ve sınav üretme internet istiyor; bağlantı
yoksa kullanıcıya Türkçe bir mesaj gösteriliyor, uygulama çökmüyor.

**"Veriler nerede tutuluyor, güvenli mi?"**
Tüm veriler telefonun kendi depolamasında, uygulamaya özel alanda (Room/SQLite).
Başka uygulamalar erişemez. Sunucuya yalnızca özetleme/sınav için not **metni**
gidiyor; fotoğraflar hiçbir zaman gönderilmiyor.

**"Neden Firebase kullanmadın?"**
Başlangıçta Firebase AI Logic denendi. Tek bir HTTP isteği için SDK'nın
getirdiği boyut ve kurulum yükü gereksizdi; doğrudan REST çağrısına geçildi.
Veri tarafında da Firestore yerine yerel Room tercih edildi — maliyet ve
gizlilik gerekçesiyle.

**"Uygulama ölçeklenebilir mi?"**
Katmanlı yapı buna hazır: veri erişimi Repository arkasında olduğu için uzak
bir kaynak eklemek arayüzü değiştirmez. Bağımlılık yönetimi büyürse
ServiceLocator'dan Hilt'e geçilebilir.

**"Test yazdın mı?"**
Evet — 10 birim, 27 cihaz üstü test. Test edilecek yerler risk odaklı seçildi;
gerekçesi 5. bölümde.

**"APK neden bu kadar büyük?"**
44 MB'ın yaklaşık 39 MB'ı, OCR'ı çevrimdışı çalıştıran ML Kit'in yerel
kütüphaneleri — üstelik dört işlemci mimarisi için birden paketleniyor, gerçek
bir telefon bunlardan yalnızca birini kullanıyor. Yani boyut, "OCR bulut yerine
cihazda çalışsın" tercihinin bedeli. Android App Bundle üretmek veya ABI'ye
göre bölünmüş APK çıkarmak cihaza inen boyutu yaklaşık dörtte birine indirir;
tek bir APK'nın her cihazda çalışması teslim için daha önemli görüldüğünden bu
adım atılmadı. Kod küçültme (R8) zaten açık — 66,5 MB'tan 44 MB'a indirdi.

**"Beklenmedik bir hatayla karşılaştın mı, nasıl çözdün?"**
En öğreticisi 3.8'deki hata: kod küçültme açılınca uygulama *yalnızca* dağıtım
sürümünde açılışta çöküyordu, debug'da hiçbir belirti yoktu. Sebebi, R8'in
yansımayla erişilen bir sınıfı "kullanılmıyor" sanıp silmesiydi. Bu deneyim,
release sürümünün ayrıca test edilmesi gerektiğini gösterdi.
