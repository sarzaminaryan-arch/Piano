// core-music: منطق موسیقی و مدل‌های مشترک، بدون هیچ وابستگی اندرویدی.
// اینجا فقط Kotlin خالص و coroutines مجاز است تا تست‌هایش روی JVM و در CI اجرا شوند.
plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

tasks.withType<Test>().configureEach {
    useJUnit()
    testLogging {
        events("failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}
