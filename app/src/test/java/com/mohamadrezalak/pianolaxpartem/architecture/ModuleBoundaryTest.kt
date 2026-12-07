package com.mohamadrezalak.pianolaxpartem.architecture

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تست مرز ماژول‌ها.
 *
 * تا وقتی همه‌چیز در `:app` است، مرزها فقط با «قانون پکیج» قابل اعمال‌اند؛ این تست همان قانون
 * را در CI بررسی می‌کند. با جداسازی هر ماژول، دامنهٔ این تست به فایل آن ماژول محدود می‌شود.
 *
 * اگر این تست قرمز شد یعنی کسی از مرز عبور کرده؛ راه‌حل جابه‌جا کردن کد است، نه شل کردن تست.
 */
class ModuleBoundaryTest {

    private val appSource: File = File("src/main/java")

    private fun kotlinFiles(root: File): List<File> =
        root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    private fun importLines(file: File): List<Pair<Int, String>> =
        file.readLines().mapIndexedNotNull { index, line ->
            if (line.startsWith("import ")) index + 1 to line else null
        }

    private fun report(violations: List<String>) = violations.joinToString("\n")

    @Test
    fun `test source directory is where we think it is`() {
        assertTrue("مسیر منابع پیدا نشد: ${appSource.absolutePath}", appSource.isDirectory)
        assertTrue("هیچ فایل Kotlin ای پیدا نشد", kotlinFiles(appSource).isNotEmpty())
    }

    @Test
    fun `core must not depend on feature packages`() {
        // دو نقطهٔ تلاقی شناخته‌شده و مستند در core باقی می‌مانند: رجیستری بخش‌ها و درگاه اصلی.
        // این‌ها تنها جایی هستند که core مجاز است بخش‌ها را بشناسد (همان نقش app در معماری هدف).
        val allowedHubs = setOf(
            "core/navigation/FeatureRegistry.kt",
            "core/AppContainer.kt",
        )
        val core = File(appSource, "com/mohamadrezalak/pianolaxpartem/core")
        val violations = kotlinFiles(core).flatMap { file ->
            val relative = file.relativeTo(appSource).path.removePrefix("com/mohamadrezalak/pianolaxpartem/")
            if (relative in allowedHubs) emptyList() else
                importLines(file)
                    .filter { (_, line) -> line.contains(".feature.") }
                    .map { (n, line) -> "${file.relativeTo(appSource).path}:$n $line" }
        }
        assertTrue(
            "پکیج core نباید به feature وابسته باشد (به‌جز درگاه‌های شناخته‌شده):\n${report(violations)}",
            violations.isEmpty(),
        )
    }

    @Test
    fun `navigation does not import any feature`() {
        // ناوبری باید فقط از FeatureRegistry کار کند. اگر اینجا ایمپورتی اضافه شد،
        // یعنی یک بخش دوباره به ناوبری گره خورده است.
        val navHost = File(appSource, "com/mohamadrezalak/pianolaxpartem/core/navigation/AppNavHost.kt")
        val violations = importLines(navHost)
            .filter { (_, line) -> line.contains(".feature.") }
            .map { (n, line) -> "AppNavHost.kt:$n $line" }
        assertTrue("ناوبری باید از FeatureRegistry کار کند:\n${report(violations)}", violations.isEmpty())
    }

    @Test
    fun `shared note models are imported from core-music`() {
        val forbidden = listOf(
            "com.mohamadrezalak.pianolaxpartem.feature.piano.NoteInputHub",
            "com.mohamadrezalak.pianolaxpartem.feature.theory.NoteNaming",
            "com.mohamadrezalak.pianolaxpartem.core.log.",
            "com.mohamadrezalak.pianolaxpartem.core.piano.MidiParser",
            // منطق synth نباید داخل app دوباره نوشته شود؛ باید از core-audio بیاید.
            "com.mohamadrezalak.pianolaxpartem.core.audio.Synth(",
        )
        val violations = kotlinFiles(appSource).flatMap { file ->
            val text = file.readText()
            forbidden.filter { text.contains(it) }
                .map { "${file.relativeTo(appSource).path} → $it" }
        }
        assertTrue(
            "این کلاس‌ها باید از core-music وارد شوند:\n${report(violations)}",
            violations.isEmpty(),
        )
    }

    @Test
    fun `feature packages do not import each other`() {
        val featureRoot = File(appSource, "com/mohamadrezalak/pianolaxpartem/feature")
        val pattern = Regex("""^import com\.mohamadrezalak\.pianolaxpartem\.feature\.(\w+)\.""")
        val violations = mutableListOf<String>()
        kotlinFiles(featureRoot).forEach { file ->
            val ownPackage = file.relativeTo(featureRoot).path.split(File.separatorChar).first()
            importLines(file).forEach { (n, line) ->
                val imported = pattern.find(line)?.groupValues?.get(1)
                if (imported != null && imported != ownPackage) {
                    violations += "${file.relativeTo(featureRoot).path}:$n $line"
                }
            }
        }
        assertTrue(
            "بخش‌ها (feature) نباید به هم وابسته باشند؛ اشتراک باید در core باشد:\n" +
                report(violations),
            violations.isEmpty(),
        )
    }

    @Test
    fun `audio engine is created in exactly one place`() {
        // یک نمونهٔ سراسری AudioTrack؛ اگر دو جا ساخته شود، دو ترد صدا و دو فوکوس
        // صدا داریم و صدا قطع و وصل می‌شود.
        val constructions = kotlinFiles(appSource)
            .filter { it.readText().contains("AudioEngine(") }
            .map { it.relativeTo(appSource).path }
            .filterNot { it.contains("AudioEngine.kt") }
        assertTrue(
            "AudioEngine فقط باید در AppContainer ساخته شود، نه: $constructions",
            constructions.size == 1 && constructions.first().endsWith("core/AppContainer.kt"),
        )
    }

    @Test
    fun `only androidx google and jetbrains kotlin imports are allowed`() {
        val allowedPrefixes = listOf(
            "android.", "androidx.", "java.", "javax.", "kotlin.", "kotlinx.",
            "org.jetbrains.annotations.", "dalvik.", "com.mohamadrezalak.",
        )
        val violations = kotlinFiles(appSource).flatMap { file ->
            importLines(file)
                .filter { (_, line) ->
                    val fqcn = line.removePrefix("import ").trim().substringBefore(" as ")
                    allowedPrefixes.none { fqcn.startsWith(it) }
                }
                .map { (n, line) -> "${file.relativeTo(appSource).path}:$n $line" }
        }
        assertTrue(
            "کتابخانهٔ خارج از فهرست مجاز (AndroidX/Google/JetBrains):\n${report(violations)}",
            violations.isEmpty(),
        )
    }
}
