# Akıllı Not Defteri

Ders notlarını fotoğraftan okuyup düzelten, özetleyen ve nottan sınav üreten
bir Android uygulaması.

Bilgisayar mühendisliği staj projesi olarak geliştirildi. Amaç, bir öğrencinin
defterine yazdığı notu telefonla çekip; hem düzgün bir metne çevirmek hem de
o metinden kendi kendini test edebileceği çoktan seçmeli bir sınav üretmek.

---

## Ekran görüntüleri

| Not listesi | Not düzenleme | Karanlık tema |
|---|---|---|
| <img src="docs/screenshots/01-not-listesi.png" width="240"> | <img src="docs/screenshots/02-not-duzenleme.png" width="240"> | <img src="docs/screenshots/05-karanlik-tema.png" width="240"> |

| Sınav çözme | Sonuç ve değerlendirme |
|---|---|
| <img src="docs/screenshots/03-test-cozme.png" width="240"> | <img src="docs/screenshots/04-test-sonucu.png" width="240"> |

Sorular ve açıklamalar gerçekten üretilmiş çıktılardır; ekran görüntüleri
düzenlenmemiştir.

---

## Ne yapıyor?

| Özellik | Açıklama |
|---|---|
| **Not yönetimi** | Not ekleme, düzenleme, silme ve arama. Veriler telefonda kalıcı olarak saklanır. |
| **Fotoğraftan metin (OCR)** | Kamerayla çekilen veya galeriden seçilen fotoğraftaki yazı, cihaz üzerinde metne çevrilir. |
| **Yapay zekâ ile düzeltme** | OCR çıktısındaki harf hataları ve bozuk satırlar düzeltilir; içerik değiştirilmez. |
| **Özetleme** | Uzun bir notun kısa özeti çıkarılır ve nota kaydedilir. |
| **Sınav üretme** | Nottan 8 soruluk çoktan seçmeli test üretilir, çözülür ve puanlanır. Her soru için açıklama gösterilir. |
| **Etiketler** | Notlara ders/konu etiketi eklenir, liste etikete göre filtrelenir. |
| **PDF dışa aktarma** | Not (varsa özetiyle birlikte) PDF'e çevrilip başka uygulamalarla paylaşılır. |
| **Karanlık tema** | Sistem temasına göre açık/karanlık geçiş. |

Türkçe arayüz; tüm metinler `strings.xml` içinde.

---

## Kurulum

### Gereksinimler

- Android Studio (AGP 9.3.1 ile uyumlu bir sürüm)
- Android SDK **36.1**
- minSdk **29** (Android 10) — targetSdk 36

### Yapay zekâ anahtarı

Yapay zekâ özellikleri [Google AI Studio](https://aistudio.google.com/apikey)
üzerinden alınan ücretsiz bir Gemini API anahtarı ile çalışır.

Proje kök dizinindeki `local.properties` dosyasına şu satırı ekleyin:

```properties
geminiApiKey=BURAYA_ANAHTARINIZI_YAZIN
```

`local.properties` `.gitignore` içindedir; anahtar depoya girmez.

> **Anahtar olmadan da çalışır.** Anahtar tanımlı değilse uygulama otomatik
> olarak *demo moduna* düşer: yapay zekâ çağrıları sahte ama gerçekçi
> cevaplar döndürür ve uygulama çökmez. Bu, sunum sırasında internet ya da
> kota sorunu yaşanma ihtimaline karşı bilinçli bir tasarım tercihidir.

### Derleme ve çalıştırma

```bash
./gradlew :app:assembleDebug          # APK üret
./gradlew :app:installDebug           # bağlı cihaza kur
./gradlew :app:testDebugUnitTest      # birim testleri
./gradlew :app:connectedDebugAndroidTest   # cihaz/emülatör testleri
./gradlew :app:assembleRelease        # dağıtım APK'sı (küçültülmüş + imzalı)
```

### Release imzalama

`assembleRelease` doğrudan kurulabilir bir APK üretir. Kendi imza anahtarınızı
kullanmak isterseniz `local.properties` dosyasına şunları ekleyin:

```properties
releaseStoreFile=C:/yol/anahtar.jks
releaseStorePassword=...
releaseKeyAlias=...
releaseKeyPassword=...
```

Bu satırlar yoksa SDK'nın debug anahtarına düşülür — APK yine kurulabilir,
ancak Google Play'e yüklenemez. Anahtar ve parolalar `local.properties`
içinde kaldığı için depoya girmez.

---

## Mimari

Uygulama katmanlı bir yapıda: arayüz veriye doğrudan dokunmaz, aradaki her
katmanın tek bir sorumluluğu vardır. Bu sayede bir katman değiştiğinde
diğerleri etkilenmez — örneğin yapay zekâ sağlayıcısı değişse yalnızca
`ai` paketi güncellenir.

```mermaid
flowchart TD
    subgraph ui["Arayüz — Jetpack Compose"]
        L[NoteListScreen]
        E[NoteEditScreen]
        S[ScanScreen]
        Q[QuizScreen]
    end

    subgraph vm["Durum yönetimi — ViewModel"]
        LV[NotesViewModel]
        EV[NoteEditViewModel]
        SV[ScanViewModel]
        QV[QuizViewModel]
    end

    subgraph repo["Veri erişimi — Repository"]
        NR[NoteRepository]
        QR[QuizRepository]
    end

    subgraph src["Kaynaklar"]
        DB[(Room / SQLite<br/>noteapp.db)]
        AI[AiService<br/>Gemini · demo]
        OCR[MlKitOcr<br/>cihaz üstü]
        PDF[NoteExporter<br/>PdfDocument]
    end

    L --> LV
    E --> EV
    S --> SV
    Q --> QV

    LV --> NR
    EV --> NR
    EV --> QR
    EV --> AI
    SV --> NR
    SV --> AI
    SV --> OCR
    QV --> QR

    NR --> DB
    QR --> DB
    E -. PDF paylaş .-> PDF

    SL[ServiceLocator] -. bağımlılıkları sağlar .-> vm
```

### Katmanlar

| Paket | Sorumluluk |
|---|---|
| `ui/` | Ekranlar (Compose) ve her ekranın `ViewModel`'ı. Ekranlar yalnızca durumu çizer, iş mantığı içermez. |
| `data/local/` | Room varlıkları, DAO'lar ve veritabanı tanımı. |
| `data/repository/` | Veritabanı işlemlerini anlamlı işlere dönüştürür (`saveNote`, `setTagsOfNote` …). ViewModel'lar DAO'yu doğrudan görmez. |
| `ai/` | `AiService` arayüzü, Gemini uygulaması ve demo (`FakeAiService`) uygulaması. |
| `ocr/` | ML Kit ile cihaz üstü metin tanıma ve kamera/galeri yardımcıları. |
| `export/` | Notu PDF'e çevirme ve paylaşma. |
| `navigation/` | Ekranlar arası geçişler ve adres tanımları. |
| `di/` | `ServiceLocator` — bağımlılıkların tek noktadan üretildiği yer. |

### Veri akışı

Veritabanı değişiklikleri `Flow` ile yayınlanır; ViewModel bunu `StateFlow`'a
çevirir, ekran da `collectAsStateWithLifecycle` ile dinler. Yani bir not
kaydedildiğinde liste ekranı kendiliğinden güncellenir — kimse listeyi elle
"yenile" demez.

---

## Veri modeli

```mermaid
erDiagram
    notes {
        INTEGER id PK
        TEXT    title
        TEXT    content
        TEXT    rawOcrText "OCR ham çıktısı, boş olabilir"
        TEXT    summary    "yapay zekâ özeti, boş olabilir"
        TEXT    searchText "aramaya hazır küçük harfli metin"
        INTEGER createdAt
        INTEGER updatedAt
    }

    tags {
        INTEGER id PK
        TEXT    name       "benzersiz"
        INTEGER colorIndex "palet sırası"
    }

    note_tag_cross_ref {
        INTEGER noteId PK "notes.id"
        INTEGER tagId  PK "tags.id"
    }

    quizzes {
        INTEGER id PK
        INTEGER noteId FK
        INTEGER createdAt
    }

    questions {
        INTEGER id PK
        INTEGER quizId FK
        TEXT    questionText
        TEXT    options      "tek sütunda saklanır"
        INTEGER correctIndex
        TEXT    explanation
        INTEGER orderIndex
    }

    quiz_attempts {
        INTEGER id PK
        INTEGER quizId FK
        INTEGER correctCount
        INTEGER totalCount
        INTEGER completedAt
    }

    notes    ||--o{ note_tag_cross_ref : "etiketlenir"
    tags     ||--o{ note_tag_cross_ref : "kullanılır"
    notes    ||--o{ quizzes            : "kaynak olur"
    quizzes  ||--o{ questions          : "içerir"
    quizzes  ||--o{ quiz_attempts      : "çözülür"
```

Tüm yabancı anahtarlar `ON DELETE CASCADE`: bir not silindiğinde ona bağlı
etiket bağları, testler, sorular ve çözme kayıtları da silinir. Böylece
veritabanında sahipsiz satır kalmaz.

### İki tasarım ayrıntısı

**`searchText` neden ayrı bir sütun?**
SQLite'ın `LIKE` operatörü büyük/küçük harf ayrımını yalnızca ASCII harflerde
yok sayar. Türkçe'de `İ` ile `i`, `I` ile `ı` eşleşmez; kullanıcı "istanbul"
yazınca "İSTANBUL" başlıklı not bulunamazdı. Bu yüzden başlık ve içerik
Türkçe yerel ayarıyla küçük harfe çevrilip ayrı bir sütunda tutuluyor ve
arama sorgusu da aynı kuraldan geçiriliyor.

**Etiket rengi neden kod değil sıra numarası?**
`colorIndex` paletteki sırayı tutar, rengin kendisini değil. Veritabanına
sabit bir renk kodu yazılsaydı karanlık temaya geçildiğinde o renk okunmaz
hale gelebilirdi. Sıra tutulduğu için renk temadan çözülüyor ve her iki
temada da doğru görünüyor.

---

## Kullanılan teknolojiler

| Alan | Seçim | Neden |
|---|---|---|
| Arayüz | Jetpack Compose + Material 3 | Google'ın güncel önerisi; ekranlar daha az kodla ve durum odaklı yazılıyor. |
| Veritabanı | Room (SQLite) | Veri **yalnızca telefonda** tutuluyor; sunucu maliyeti ve kişisel veri sorumluluğu yok. Room derleme anında SQL doğrulaması yapıyor. |
| OCR | ML Kit Text Recognition | Ücretsiz, **çevrimdışı** ve cihaz üstünde çalışıyor; fotoğraf hiçbir sunucuya gitmiyor. |
| Yapay zekâ | Gemini API (`gemini-3.1-flash-lite`) | Ücretsiz katmanı staj projesine yetiyor. Model seçimi denenerek yapıldı; diğerleri ya kapalı ya da cevabı yarıda kesiyordu. |
| Gezinme | Navigation Compose | Tek Activity, birden çok ekran. |
| Bağımlılıklar | Elle yazılmış `ServiceLocator` | Bu ölçekte Hilt/Koin kurmanın maliyeti kazancından fazlaydı. |
| PDF | Android'in kendi `PdfDocument` sınıfı | Sıfır ek bağımlılık; karşılığında metni satırlara elle bölmek gerekti. |

**Toplam maliyet: 0 TL.** Kullanılan her servisin ücretsiz katmanı yeterli.

---

## Testler

```
Birim testleri (JVM)          : 10
Cihaz üstü testler (emülatör) : 27
```

| Test | Neyi doğrular |
|---|---|
| `NoteDaoTest` | Gerçek SQLite üzerinde: sıralama, Türkçe arama, etiket filtresi, CASCADE silme. |
| `QuizResponseParserTest` | Yapay zekâdan gelen JSON'un ayrıştırılması; bozuk/eksik cevaplarda çökmemesi. |
| `NoteExporterTest` | PDF'in geçerli üretilmesi, uzun notun sayfalara bölünmesi, dosya adı temizliği, paylaşım adresinin okunabilirliği. |
| `ConvertersTest` | Şık listesinin tek sütuna yazılıp geri okunması. |
| `SearchNormalizationTest` | Türkçe büyük/küçük harf normalleştirmesi. |

Veritabanı testleri bellek içi (in-memory) veritabanı kullanır: her test temiz
başlar ve cihazda kalıcı dosya bırakmaz.

Etiket ekleme ve PDF paylaşma akışları ayrıca emülatörde elle doğrulandı
(paylaşım penceresinin açılması gibi adımlar otomatik testle kapsanamıyor).

---

## Bilinen sınırlar

- **El yazısı** OCR'ı matbu yazıya göre belirgin şekilde zayıf. Yapay zekâ
  düzeltmesi bunu kısmen telafi ediyor ama tamamen çözmüyor.
- Yapay zekâ özellikleri **internet gerektirir**; bağlantı yoksa kullanıcıya
  mesaj gösterilir, uygulama çalışmaya devam eder.
- Notlar yalnızca telefonda; **yedekleme veya cihazlar arası eşitleme yok.**
- Release APK'sı büyük (**44 MB**). Kod küçültme (R8) açık — küçültmeden önce
  66,5 MB'tı. Kalan boyutun büyük kısmı, ML Kit'in OCR yerel kütüphanelerinin
  dört işlemci mimarisi için birden paketlenmesinden geliyor (~39 MB). Tek
  mimariye indirmek veya App Bundle üretmek bunu da belirgin şekilde düşürür;
  ayrıntı için [rapor notları](docs/RAPOR-NOTLARI.md).

---

## Proje yapısı

```
app/src/main/java/com/hsyn/noteapp/
├── ai/            Gemini istemcisi, demo servisi, istem (prompt) metinleri
├── data/
│   ├── local/     Room varlıkları, DAO'lar, veritabanı
│   └── repository/
├── di/            ServiceLocator
├── export/        PDF üretimi ve paylaşımı
├── navigation/    Ekran adresleri ve geçişler
├── ocr/           ML Kit metin tanıma, kamera/galeri
└── ui/
    ├── components/  Ortak bileşenler (etiket çipi, boş durum …)
    ├── notes/       Liste ve düzenleme ekranları
    ├── quiz/        Sınav ekranı
    ├── scan/        Tarama ekranı
    └── theme/       Renk paleti, tipografi
```
