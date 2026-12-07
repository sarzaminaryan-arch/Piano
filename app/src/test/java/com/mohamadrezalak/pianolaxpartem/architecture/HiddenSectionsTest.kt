package com.mohamadrezalak.pianolaxpartem.architecture

import com.mohamadrezalak.pianolaxpartem.core.navigation.AppSection
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تست «هیچ بخش ساخته‌نشده‌ای در منو نیست».
 *
 * قاعدهٔ این نسخه: منو فقط مقصدهای واقعی را نشان می‌دهد. این تست جلوی برگشت
 * تدریجی صفحه‌های «در مرحلهٔ بعد ساخته می‌شود» را می‌گیرد — که آسان‌ترین راه برای
 * پر کردن منو و سخت‌ترین راه برای اعتماد کاربر است.
 */
class HiddenSectionsTest {

    private val registry = File(
        "src/main/java/com/mohamadrezalak/pianolaxpartem/core/navigation/FeatureRegistry.kt",
    )

    @Test
    fun `menu has exactly the five real destinations`() {
        assertEquals(
            listOf(
                AppSection.PIANO,
                AppSection.LEARN,
                AppSection.QUIZ,
                AppSection.SONGS,
                AppSection.SETTINGS,
            ),
            menuSections(),
        )
    }

    @Test
    fun `no placeholder module is registered`() {
        val text = registry.readText()
        assertTrue(
            "PlaceholderFeatureModule نباید در رجیستری باشد",
            !text.contains("PlaceholderFeatureModule"),
        )
    }

    @Test
    fun `registry and container are the only core hubs importing features`() {
        // همان قاعدهٔ ModuleBoundaryTest، ولی اینجا برای اطمینان از اینکه
        // ناوبری تازه (SectionNavigator) چیزی از feature ایمپورت نکرده است.
        val navigator = File(
            "src/main/java/com/mohamadrezalak/pianolaxpartem/core/navigation/SectionNavigator.kt",
        )
        assertTrue(navigator.isFile)
        assertTrue(!navigator.readText().contains(".feature."))
    }

    private fun menuSections(): List<AppSection> {
        val text = registry.readText()
        val block = text.substringAfter("val modules: List<FeatureModule> = listOf(")
            .substringBefore(")")
        val modules = block.lines()
            .map { it.trim().removeSuffix(",") }
            .filter { it.endsWith("Module") }
        return modules.mapNotNull { moduleName ->
            val section = moduleToSection[moduleName]
            assertTrue("ماژول ناشناخته در منو: $moduleName", section != null)
            section
        }
    }

    private val moduleToSection = mapOf(
        "PianoModule" to AppSection.PIANO,
        "LearnModule" to AppSection.LEARN,
        "NoteQuizModule" to AppSection.QUIZ,
        "SongsModule" to AppSection.SONGS,
        "SettingsModule" to AppSection.SETTINGS,
        "DiagnosticsModule" to AppSection.DIAGNOSTICS,
    )
}
