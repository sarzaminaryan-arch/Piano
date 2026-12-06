package com.mohamadrezalak.pianolaxpartem.feature.storage

import android.content.Context
import com.mohamadrezalak.pianolaxpartem.R
import com.mohamadrezalak.pianolaxpartem.core.AppContainer
import com.mohamadrezalak.pianolaxpartem.core.health.HealthCheck
import com.mohamadrezalak.pianolaxpartem.core.health.HealthResult
import com.mohamadrezalak.pianolaxpartem.core.health.HealthStatus
import com.mohamadrezalak.pianolaxpartem.core.navigation.AppSection
import com.mohamadrezalak.pianolaxpartem.core.navigation.PlaceholderFeatureModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** ذخیرهٔ داده: صفحهٔ کامل در مرحلهٔ بعد؛ نوشتن و خواندن پایه از همین حالا بررسی می‌شود. */
object StorageModule : PlaceholderFeatureModule(AppSection.STORAGE) {
    override fun healthChecks(container: AppContainer): List<HealthCheck> =
        listOf(StorageHealthCheck())
}

private class StorageHealthCheck : HealthCheck {
    override val titleRes: Int = R.string.section_storage_title

    override suspend fun run(context: Context): HealthResult = withContext(Dispatchers.IO) {
        val ok = try {
            val token = System.nanoTime().toString()

            val prefs = context.getSharedPreferences("health_check", Context.MODE_PRIVATE)
            val committed = prefs.edit().putString("token", token).commit()
            val prefsOk = committed && prefs.getString("token", null) == token

            val file = File(context.filesDir, "health_check.tmp")
            file.writeText(token)
            val fileOk = file.readText() == token
            file.delete()

            prefsOk && fileOk
        } catch (e: Throwable) {
            false
        }
        if (ok) {
            HealthResult(HealthStatus.PASS, context.getString(R.string.health_storage_ok))
        } else {
            HealthResult(HealthStatus.FAIL, context.getString(R.string.health_storage_failed))
        }
    }
}
