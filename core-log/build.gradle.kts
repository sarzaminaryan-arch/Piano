// core-log: ثبت لاگ و کرش. تنها ماژولی که همه به آن وابسته‌اند.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.mohamadrezalak.pianolog"
    compileSdk = 34

    defaultConfig {
        minSdk = 23
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // coroutines-core کافی است؛ این ماژول هیچ UI ای ندارد.
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
}
