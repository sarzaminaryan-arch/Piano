package com.mohamadrezalak.pianolaxpartem.core.navigation

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf

/**
 * راه رفتن بین بخش‌ها از داخل یک بخش.
 *
 * چرا CompositionLocal و نه وابستگی مستقیم: بخش‌ها اجازه ندارند به هم وابسته شوند
 * (تست مرز همین را می‌سنجد)، ولی گزارش پایان تمرین باید بتواند «درس مربوط» را باز
 * کند. ناوبری در `core` تعریف می‌شود و بخش‌ها فقط همین قرارداد را می‌شناسند.
 */
class SectionNavigator(
    /** رفتن به فهرست یک بخش. */
    val openSection: (AppSection) -> Unit,
    /** رفتن به بخش یادگیری، مستقیماً روی یک درس مشخص. */
    val openLesson: (Int) -> Unit,
) {
    companion object {
        val Noop = SectionNavigator(openSection = {}, openLesson = {})
    }
}

val LocalSectionNavigator = compositionLocalOf { SectionNavigator.Noop }

/**
 * درخواست «این درس را باز کن» که پس از رفتن به بخش یادگیری خوانده می‌شود.
 *
 * یک `MutableState` مشترک است، نه یک رخداد یک‌بارمصرف؛ سادگی‌اش عمدی است: اگر
 * صفحهٔ یادگیری دوباره ساخته شد، همان درس باز می‌ماند و کاربر گم نمی‌شود.
 */
val LocalPendingLesson: MutableState<Int?> = mutableStateOf(null)

/** میان‌بُر برای ساختن حالت درست در تست‌ها و پیش‌نمایش‌ها. */
fun pendingLessonState(initial: Int? = null): MutableState<Int?> = mutableStateOf(initial)
