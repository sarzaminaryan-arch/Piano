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
        val core = File(appSource, "com/mohamadrezalak/pianolaxpartem/core")
        val violations = kotlinFiles(core).flatMap { file ->
            importLines(file)
                .filter { (_, line) -> line.contains(".feature.") }
                .map { (n, line) -> "${file.relativeTo(appSource).path}:$n $line" }
        }
        assertTrue("پکیج core نباید به feature وابسته باشد:\n${report(violations)}", violations.isEmpty())
    }

    @Test
    fun `shared note models are imported from core-music`() {
        val forbidden = listOf(
            "com.mohamadrezalak.pianolaxpartem.feature.piano.NoteInputHub",
            "com.mohamadrezalak.pianolaxpartem.feature.theory.NoteNaming",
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
