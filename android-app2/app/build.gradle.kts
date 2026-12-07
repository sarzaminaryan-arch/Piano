plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.mohamadrezalak.pianoacademy"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.mohamadrezalak.pianoacademy.parmis"
        // اندروید ۷ (API 24) و بالاتر — همهٔ گوشی‌ها
        minSdk = 24
        targetSdk = 34
        versionCode = 2
        versionName = "1.0.0 (Design B)"
    }

    signingConfigs {
        create("piano") {
            storeFile = file(System.getenv("PIANO_KEYSTORE_PATH") ?: "../../release-keystore.jks")
            storePassword = System.getenv("PIANO_STORE_PASSWORD") ?: "piano145bparmis"
            keyAlias = System.getenv("PIANO_KEY_ALIAS") ?: "piano145bparmis"
            keyPassword = System.getenv("PIANO_KEY_PASSWORD") ?: "piano145bparmis"
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        debug {
            if (file(System.getenv("PIANO_KEYSTORE_PATH") ?: "../../release-keystore.jks").exists()) {
                signingConfig = signingConfigs.getByName("piano")
            }
        }
        release {
            isMinifyEnabled = false
            isCrunchPngs = false
            if (file(System.getenv("PIANO_KEYSTORE_PATH") ?: "../../release-keystore.jks").exists()) {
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
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    // سرو کردن فایل‌های سایت داخل assets با آدرس امن https (بدون هیچ سرور یا اینترنتی)
    implementation("androidx.webkit:webkit:1.11.0")
}
