plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "net.servisplus.arama"
    compileSdk = 35

    defaultConfig {
        applicationId = "net.servisplus.arama"
        minSdk = 29
        targetSdk = 35
        // Önceki depodaki sürümlerin (1-30 arası) üstüne kurulabilsin diye 100 eklenir
        versionCode = 100 + (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "1.8"
    }

    // Sabit imza: her sürüm aynı anahtarla imzalanır, güncelleme eskisinin üstüne kurulur.
    signingConfigs {
        // İmza anahtarı depoda durmaz: derleme makinesinde gizli ayardan dosyaya yazılır.
        create("arama") {
            storeFile = file(System.getenv("ARAMA_KS_DOSYA") ?: "arama-release.jks")
            storePassword = System.getenv("ARAMA_KS_SIFRE") ?: ""
            keyAlias = System.getenv("ARAMA_KS_AD") ?: "arama"
            keyPassword = System.getenv("ARAMA_KS_SIFRE") ?: ""
        }
    }

    buildTypes {
        debug { signingConfig = signingConfigs.getByName("arama") }
        release {
            signingConfig = signingConfigs.getByName("arama")
            isMinifyEnabled = false
        }
    }

    flavorDimensions += "tasarim"
    productFlavors {
        // 31 Ara: İbrahim yeni koyu tasarımı seçti. Asıl uygulama artık "yeni" (ana paket adıyla, 1.1/1.2'nin üstüne kurulur).
        create("yeni") {
            dimension = "tasarim"
            buildConfigField("boolean", "YENI", "true")
            resValue("string", "app_name", "ServisPlus Arama")
        }
        // Eski açık tasarım yalnız arşiv için; dağıtılmaz.
        create("klasik") {
            dimension = "tasarim"
            applicationIdSuffix = ".klasik"
            buildConfigField("boolean", "YENI", "false")
            resValue("string", "app_name", "ServisPlus Arama Klasik")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
    buildFeatures { compose = true; buildConfig = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.10" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
}
