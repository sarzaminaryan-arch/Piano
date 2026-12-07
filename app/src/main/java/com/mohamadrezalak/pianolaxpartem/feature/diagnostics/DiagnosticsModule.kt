package com.mohamadrezalak.pianolaxpartem.feature.diagnostics

import android.content.Context
import androidx.compose.runtime.Composable
import com.mohamadrezalak.pianolaxpartem.R
import com.mohamadrezalak.pianolaxpartem.core.AppContainer
import com.mohamadrezalak.pianolaxpartem.core.health.HealthCheck
import com.mohamadrezalak.pianolaxpartem.core.health.HealthResult
import com.mohamadrezalak.pianolaxpartem.core.health.HealthStatus
import com.mohamadrezalak.pianolaxpartem.core.log.DiagnosticsLog
import com.mohamadrezalak.pianolaxpartem.core.navigation.AppSection
import com.mohamadrezalak.pianolaxpartem.core.navigation.FeatureModule

object DiagnosticsModule : FeatureModule {
    override val section: AppSection = AppSection.DIAGNOSTICS

    @Composable
    override fun Content(onBack: () -> Unit) {
        DiagnosticsScreen(onBack = onBack)
    }

    override fun healthChecks(container: AppContainer): List<HealthCheck> =
        listOf(LogHealthCheck(container.diagnosticsLog))
}

/** بررسی می‌کند ثبت و خواندن گزارش واقعاً کار می‌کند. */
private class LogHealthCheck(private val log: DiagnosticsLog) : HealthCheck {
    override val titleRes: Int = R.string.health_title_log

    override suspend fun run(context: Context): HealthResult {
        val token = "self-test-" + System.nanoTime()
        log.info("Health", "Log self-test $token")
        val found = log.lines.value.any { it.contains(token) }
        return if (found) {
            HealthResult(HealthStatus.PASS, context.getString(R.string.health_log_ok))
        } else {
            HealthResult(HealthStatus.FAIL, context.getString(R.string.health_log_failed))
        }
    }
}
