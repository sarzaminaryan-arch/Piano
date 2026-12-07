package com.mohamadrezalak.pianoaudio.architecture

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * مرز «synth خالص».
 *
 * خواستهٔ گام ۱: بخش synth باید کاملاً JVM بماند تا در CI بدون شبیه‌ساز تست شود.
 * اگر کسی یک ایمپورت `android.*` در پکیج `synth` بگذارد، این تست قرمز می‌شود —
 * و آن لحظه است که می‌فهمیم تست‌های synth دیگر روی JVM معنا ندارند.
 */
class SynthPurityTest {

    private val sourceRoot = File("src/main/java/com/mohamadrezalak/pianoaudio")

    private fun kotlinFiles(dir: File): List<File> =
        dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    @Test
    fun `source directory is where we think it is`() {
        assertTrue("سورس پیدا نشد: ${sourceRoot.absolutePath}", sourceRoot.isDirectory)
        assertTrue(kotlinFiles(sourceRoot).isNotEmpty())
    }

    @Test
    fun `synth package has no android imports`() {
        val synth = File(sourceRoot, "synth")
        val violations = kotlinFiles(synth).flatMap { file ->
            file.readLines().mapIndexedNotNull { index, line ->
                val ok = line.startsWith("import ") &&
                    (line.contains("android.") || line.contains("androidx."))
                if (ok) "${file.name}:${index + 1} $line" else null
            }
        }
        assertTrue(
            "پکیج synth باید خالص JVM بماند:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun `synth does not touch the filesystem or network`() {
        val synth = File(sourceRoot, "synth")
        val forbidden = listOf("java.io.", "java.net.", "java.nio.file")
        val violations = kotlinFiles(synth).flatMap { file ->
            file.readLines().mapIndexedNotNull { index, line ->
                if (!line.startsWith("import ")) return@mapIndexedNotNull null
                val hit = forbidden.firstOrNull { line.contains(it) }
                if (hit != null) "${file.name}:${index + 1} $line" else null
            }
        }
        assertTrue("synth نباید به فایل یا شبکه دست بزند:\n${violations.joinToString("\n")}", violations.isEmpty())
    }

    @Test
    fun `player layer is the only place that knows about AudioTrack`() {
        // اگر AudioTrack جای دیگری استفاده شود، جداسازی «منطق خالص / لایهٔ اندروید» شکسته است.
        val offenders = kotlinFiles(sourceRoot)
            .filter { file -> file.readText().contains("AudioTrack") }
            .filterNot { file -> file.parentFile?.name == "player" }
            // توضیحات فارسی باگ را «ذکر» می‌کنند؛ سنجه، ایمپورت است نه کلمه.
            .filter { file ->
                file.readLines().any { line ->
                    line.startsWith("import ") && line.contains("AudioTrack")
                }
            }
            .map { file -> file.name }
        assertTrue("AudioTrack فقط باید در پکیج player باشد: $offenders", offenders.isEmpty())
    }

    @Test
    fun `synth implements the shared NoteOutput contract`() {
        val synthSource = File(sourceRoot, "synth/Synth.kt").readText()
        assertTrue("Synth باید NoteOutput را پیاده کند", synthSource.contains(": NoteOutput"))
        listOf("noteOn", "noteOff", "sustain", "allNotesOff").forEach {
            assertTrue("متد $it باید باشد", synthSource.contains("override fun $it"))
        }
    }
}
