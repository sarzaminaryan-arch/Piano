plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.mohamadrezalak.pianolaxpartem"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.mohamadrezalak.piano145bparmis"
        // ۲۴ (اندروید ۷) تا ۳۴ (اندروید ۱۴): تقریباً روی همهٔ گوشی‌های امروزی نصب می‌شود.
        minSdk = 24
        targetSdk = 34
        versionCode = 145
        versionName = "1.0.0 (145B)"
    }

    // امضای ثابت: اگر کلید داخل مخزن (release-keystore.jks) یا در Secrets گیت‌هاب باشد،
    // همین نسخه هم به صورت debug و هم به صورت release با همان کلید امضا می‌شود تا
    // نسخه‌های بعدی روی همین نسخه به‌روزرسانی شوند.
    signingConfigs {
        create("piano") {
            storeFile = file(System.getenv("PIANO_KEYSTORE_PATH") ?: "../release-keystore.jks")
            storePassword = System.getenv("PIANO_STORE_PASSWORD") ?: "piano145bparmis"
            keyAlias = System.getenv("PIANO_KEY_ALIAS") ?: "piano145bparmis"
            keyPassword = System.getenv("PIANO_KEY_PASSWORD") ?: "piano145bparmis"
            // هر سه طرح امضا فعال باشد: قدیمی‌ترین گوشی‌ها (v1) و جدیدترین‌ها (v3)
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        debug {
            if (file(System.getenv("PIANO_KEYSTORE_PATH") ?: "../release-keystore.jks").exists()) {
                signingConfig = signingConfigs.getByName("piano")
            }
        }
        release {
            isMinifyEnabled = false
            isCrunchPngs = false
            if (file(System.getenv("PIANO_KEYSTORE_PATH") ?: "../release-keystore.jks").exists()) {
                signingConfig = signingConfigs.getByName("piano")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        // سازگار با Kotlin 1.9.24
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.4")
    implementation("androidx.navigation:navigation-compose:2.7.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
}
