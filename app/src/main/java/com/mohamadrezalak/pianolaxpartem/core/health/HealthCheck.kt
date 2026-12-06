package com.mohamadrezalak.pianolaxpartem.core.health

import android.content.Context
import androidx.annotation.StringRes
import com.mohamadrezalak.pianolaxpartem.R

enum class HealthStatus { PASS, FAIL, PENDING }

data class HealthResult(val status: HealthStatus, val message: String)

/** هر بخش اپ می‌تواند یک یا چند تست سلامت ارائه کند. */
interface HealthCheck {
    @get:StringRes
    val titleRes: Int

    suspend fun run(context: Context): HealthResult
}

/** برای بخش‌هایی که هنوز ساخته نشده‌اند. */
class PendingHealthCheck(@StringRes override val titleRes: Int) : HealthCheck {
    override suspend fun run(context: Context): HealthResult =
        HealthResult(HealthStatus.PENDING, context.getString(R.string.health_pending))
}
