package com.mohamadrezalak.pianolaxpartem.feature.settings

import androidx.compose.runtime.Composable
import com.mohamadrezalak.pianolaxpartem.core.AppContainer
import com.mohamadrezalak.pianolaxpartem.core.health.HealthCheck
import com.mohamadrezalak.pianolaxpartem.core.navigation.AppSection
import com.mohamadrezalak.pianolaxpartem.core.navigation.FeatureModule

object SettingsModule : FeatureModule {
    override val section: AppSection = AppSection.SETTINGS

    @Composable
    override fun Content(onBack: () -> Unit) {
        SettingsScreen(onBack = onBack)
    }

    override fun healthChecks(container: AppContainer): List<HealthCheck> = emptyList()
}
