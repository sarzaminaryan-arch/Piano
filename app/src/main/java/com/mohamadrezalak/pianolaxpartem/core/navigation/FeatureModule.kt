package com.mohamadrezalak.pianolaxpartem.core.navigation

import androidx.compose.runtime.Composable
import com.mohamadrezalak.pianolaxpartem.core.AppContainer
import com.mohamadrezalak.pianolaxpartem.core.health.HealthCheck
import com.mohamadrezalak.pianolaxpartem.core.health.PendingHealthCheck
import com.mohamadrezalak.pianolaxpartem.core.ui.PlaceholderScreen

/**
 * هر بخش اپ یک FeatureModule است.
 * برای ساختن یک بخش جدید فقط کافی است ماژول همان بخش را (داخل پوشهٔ feature/...) عوض کنید؛
 * بقیهٔ اپ (منو، مسیرها، تست سلامت) خودکار از روی FeatureRegistry کار می‌کند.
 */
interface FeatureModule {
    val section: AppSection

    @Composable
    fun Content(onBack: () -> Unit)

    fun healthChecks(container: AppContainer): List<HealthCheck>
}

/** ماژول بخش‌های ساخته‌نشده: صفحهٔ «این بخش در مرحلهٔ بعد ساخته می‌شود». */
open class PlaceholderFeatureModule(override val section: AppSection) : FeatureModule {

    @Composable
    override fun Content(onBack: () -> Unit) {
        PlaceholderScreen(section = section, onBack = onBack)
    }

    override fun healthChecks(container: AppContainer): List<HealthCheck> =
        listOf(PendingHealthCheck(section.titleRes))
}
