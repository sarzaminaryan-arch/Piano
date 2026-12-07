// core-audio: synth خالص JVM + لایهٔ نازک AudioTrack.
//
// * بخش synth (`com.mohamadrezalak.pianoaudio.synth`) **هیچ ایمپورت اندرویدی ندارد** و
//   روی JVM تست می‌شود؛ فقط `Synth.render` صدا می‌سازد.
// * لایهٔ اندرویدی (`com.mohamadrezalak.pianoaudio.player`) فقط بافر را به `AudioTrack`
//   می‌دهد و هیچ منطق موسیقی ندارد.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.mohamadrezalak.pianoaudio"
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

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    api(project(":core-music"))
    api(project(":core-log"))

    testImplementation(libs.junit)
}
