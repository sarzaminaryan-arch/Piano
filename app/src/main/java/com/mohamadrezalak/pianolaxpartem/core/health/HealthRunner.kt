package com.mohamadrezalak.pianolaxpartem.core.health

import android.content.Context
import androidx.annotation.StringRes
import com.mohamadrezalak.pianolaxpartem.core.log.DiagnosticsLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HealthItem(@StringRes val titleRes: Int, val result: HealthResult)

/**
 * تست‌های سلامت را پشت سر هم اجرا می‌کند و نتیجه را نگه می‌دارد.
 * نتیجه‌ها با چرخش صفحه از بین نمی‌روند چون این کلاس به چرخهٔ عمر صفحه وابسته نیست.
 */
class HealthRunner(
    private val context: Context,
    private val log: DiagnosticsLog,
    private val checksProvider: () -> List<HealthCheck>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _items = MutableStateFlow<List<HealthItem>>(emptyList())
    private val _running = MutableStateFlow(false)

    val items: StateFlow<List<HealthItem>> = _items.asStateFlow()
    val running: StateFlow<Boolean> = _running.asStateFlow()

    fun runAll() {
        if (!_running.compareAndSet(false, true)) return
        _items.value = emptyList()
        scope.launch {
            try {
                val results = mutableListOf<HealthItem>()
                for (check in checksProvider()) {
                    val result = try {
                        check.run(context)
                    } catch (t: Throwable) {
                        log.error("Health", "Health check failed with exception", t)
                        HealthResult(HealthStatus.FAIL, t.message ?: t.javaClass.simpleName)
                    }
                    results += HealthItem(check.titleRes, result)
                    _items.value = results.toList()
                }
                val pass = results.count { it.result.status == HealthStatus.PASS }
                val fail = results.count { it.result.status == HealthStatus.FAIL }
                val pending = results.count { it.result.status == HealthStatus.PENDING }
                log.info("Health", "Health check finished: pass=$pass fail=$fail pending=$pending")
            } finally {
                _running.value = false
            }
        }
    }
}
