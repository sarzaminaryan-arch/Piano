package com.mohamadrezalak.pianolaxpartem.feature.theory

import android.content.Context
import com.mohamadrezalak.pianolaxpartem.R
import com.mohamadrezalak.pianolaxpartem.core.AppContainer
import com.mohamadrezalak.pianolaxpartem.core.health.HealthCheck
import com.mohamadrezalak.pianolaxpartem.core.health.HealthResult
import com.mohamadrezalak.pianolaxpartem.core.health.HealthStatus
import com.mohamadrezalak.pianolaxpartem.core.navigation.AppSection
import com.mohamadrezalak.pianolaxpartem.core.navigation.PlaceholderFeatureModule
import com.mohamadrezalak.pianomusic.NoteNameStyle
import com.mohamadrezalak.pianomusic.NoteNaming

/** نظریهٔ موسیقی: صفحهٔ کامل در مرحلهٔ بعد؛ نام‌گذاری نت‌ها از همین حالا کار می‌کند. */
object TheoryModule : PlaceholderFeatureModule(AppSection.THEORY) {
    override fun healthChecks(container: AppContainer): List<HealthCheck> =
        listOf(NamingHealthCheck())
}

private class NamingHealthCheck : HealthCheck {
    override val titleRes: Int = R.string.section_theory_title

    override suspend fun run(context: Context): HealthResult {
        val ok = NoteNaming.fullName(60, NoteNameStyle.ENGLISH) == "C4" &&
            NoteNaming.fullName(61, NoteNameStyle.ENGLISH) == "C#4" &&
            NoteNaming.fullName(21, NoteNameStyle.ENGLISH) == "A0" &&
            NoteNaming.letterName(64, NoteNameStyle.PERSIAN) == "می" &&
            NoteNaming.letterName(69, NoteNameStyle.PERSIAN) == "لا" &&
            NoteNaming.fullName(60, NoteNameStyle.PERSIAN) == "دو 4" &&
            NoteNaming.isBlackKey(70) && !NoteNaming.isBlackKey(71)
        return if (ok) {
            HealthResult(HealthStatus.PASS, context.getString(R.string.health_theory_ok))
        } else {
            HealthResult(HealthStatus.FAIL, context.getString(R.string.health_theory_failed))
        }
    }
}
