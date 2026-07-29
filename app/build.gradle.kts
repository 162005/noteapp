plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

/**
 * local.properties icindeki bir ayari okur; yoksa bos metin doner.
 *
 * local.properties .gitignore icinde oldugu icin buradaki degerler (API
 * anahtari, imzalama parolalari) depoya girmez.
 *
 * providers.fileContents kullaniliyor cunku Gradle'in yapilandirma onbellegi
 * bu yolu takip edebiliyor; duz dosya okuma bayat deger dondurebilirdi.
 */
fun localProperty(name: String): String = providers
    .fileContents(rootProject.layout.projectDirectory.file("local.properties"))
    .asText
    .map { text ->
        text.lineSequence()
            .map(String::trim)
            .firstOrNull { it.startsWith("$name=") }
            ?.substringAfter("=")
            ?.trim()
            .orEmpty()
    }
    .getOrElse("")

// Anahtar yoksa uygulama otomatik olarak demo (sahte AI) moduna duser, cokmez.
val geminiApiKey: String = localProperty("geminiApiKey")

/**
 * Release imzalama.
 *
 * Android hicbir imzasiz APK'yi kurmaz. Onceden release yapisinin imzalama
 * ayari yoktu, bu yuzden `app-release-unsigned.apk` uretiliyor ve hicbir
 * cihaza kurulamiyordu.
 *
 * Cozum: gercek bir release anahtari varsa (yolu local.properties'te) o
 * kullanilir; yoksa Android SDK'nin debug anahtarina dusulur. Boylece
 * release APK her durumda kurulabilir olur, anahtar dosyasi ve parolalar
 * ise depoya girmez.
 */
val releaseStoreFile: String = localProperty("releaseStoreFile")
val hasReleaseKeystore: Boolean = releaseStoreFile.isNotEmpty() && file(releaseStoreFile).exists()

android {
    namespace = "com.hsyn.noteapp"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.hsyn.noteapp"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiApiKey\"")
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = localProperty("releaseStorePassword")
                keyAlias = localProperty("releaseKeyAlias")
                keyPassword = localProperty("releaseKeyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8'i acar: kullanilmayan kodu ve kaynaklari siler, kalani optimize
            // eder. Olculen etki docs/RAPOR-NOTLARI.md bolum 4b'de.
            // Korunmasi gereken noktalar proguard-rules.pro icinde acikliniyor.
            optimization {
                enable = true
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )

            signingConfig = signingConfigs.getByName(
                if (hasReleaseKeystore) "release" else "debug"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        // BuildConfig AGP 8'den beri varsayilan olarak kapali; anahtari
        // koda tasiyabilmek icin aciyoruz.
        buildConfig = true
    }
}

// Room'un uerettigi veritabani semasini surum kontrolune alir.
// Ileride migration (surum yukseltme) testleri yazabilmek icin gerekli.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Ekranlar arasi gecis
    implementation(libs.androidx.navigation.compose)

    // Yerel veritabani
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Cihaz ustu OCR
    implementation(libs.mlkit.text.recognition)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
