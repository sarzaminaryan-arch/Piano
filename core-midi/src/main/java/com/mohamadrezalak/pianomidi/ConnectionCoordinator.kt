package com.mohamadrezalak.pianomidi

/**
 * تصمیم‌گیرندهٔ «چه‌وقت وصل/قطع کنیم» — بدون هیچ وابستگی اندرویدی تا قابل تست باشد.
 *
 * مشکلاتی که حل می‌کند:
 * 1. **flapping:** بعضی کابل‌ها/پیانوها در چند صد میلی‌ثانیه چند بار وصل و قطع می‌شوند.
 *    اتصال تازه فقط وقتی شروع می‌شود که دستگاه به‌مدت [debounceMs] پایدار بماند.
 * 2. **صف‌بندی:** هر درخواست open/close با یک شمارهٔ نسل (generation) مهر می‌شود. اگر در
 *    فاصلهٔ باز شدن، دستگاه قطع شود یا دستگاه بهتری وصل شود، پاسخ دیررس نادیده گرفته می‌شود.
 * 3. **طبقه‌بندی درخواست‌ها:** همهٔ تغییرها از یک نقطه (ترد مدیریت) عبور می‌کنند؛ این کلاس
 *    مشترکِ آن نقطه است و خودش ترد ندارد.
 *
 * الگوی استفاده در لایهٔ اندروید:
 * ```
 * val action = coordinator.onDeviceAdded(id, score, now)
 * when (action) {
 *     is Action.ConnectNow -> openDevice(action.deviceId, action.generation)
 *     is Action.WaitForStability -> handler.postDelayed(..., action.delayMs) { onStable(action.deviceId) }
 *     Action.None -> Unit
 * }
 * ```
 */
class ConnectionCoordinator(
    private val debounceMs: Long = DEFAULT_DEBOUNCE_MS,
    /**
     * آیا در شروع برنامه (اسکن اولیه) دبانس لازم است؟
     * خیر: دستگاه از قبل وصل است، پس flapping معنا ندارد و صبر کردن فقط اتصال را کند می‌کند.
     */
    private val skipDebounceOnFirstScan: Boolean = true,
) {

    sealed interface Action {
        /** همین حالا وصل شو. [generation] را نگه دار و به [isCurrent] بده. */
        data class ConnectNow(val deviceId: Int, val generation: Long) : Action

        /** فعلاً وصل نشو؛ بعد از [delayMs] دوباره با [onStable] بررسی کن. */
        data class WaitForStability(val deviceId: Int, val delayMs: Long) : Action

        /** کاری لازم نیست (مثلاً همین دستگاه از قبل وصل است). */
        data object None : Action
    }

    private var generation = 0L
    private var hasScanned = false
    private var pendingDeviceId: Int? = null
    private var pendingSince = 0L
    private var connectedDeviceId: Int? = null
    private var connectedScore = Int.MIN_VALUE

    val currentGeneration: Long get() = generation
    val activeDeviceId: Int? get() = connectedDeviceId
    val isConnected: Boolean get() = connectedDeviceId != null
    val pendingFor: Int? get() = pendingDeviceId
    val isDebounceEnabled: Boolean get() = debounceMs > 0

    /**
     * دستگاهی وصل شد. [score] از [PianoDeviceSelector] می‌آید.
     * اگر از دستگاه فعلی بهتر نباشد و دستگاه فعلی سالم باشد، کاری نمی‌کنیم.
     */
    /**
     * اسکن اولیهٔ شروع برنامه: اگر دستگاهی از قبل وصل است، بی‌درنگ وصل می‌شویم.
     * این از دبانس رد نمی‌شود و یک بار بیش‌تر هم اجرا نمی‌شود.
     */
    fun onInitialScan(deviceId: Int): Action {
        if (hasScanned) return Action.None
        hasScanned = true
        pendingDeviceId = null
        return Action.ConnectNow(deviceId, ++generation)
    }

    fun onDeviceAdded(deviceId: Int, score: Int, now: Long): Action {
        if (connectedDeviceId == deviceId) {
            connectedScore = score
            return Action.None
        }
        if (connectedDeviceId != null && score <= connectedScore) {
            // دستگاه فعلی بهتر (یا مساوی) است؛ جابه‌جایی فقط وقتی که فعلی از دست برود.
            return Action.None
        }
        if (pendingDeviceId == deviceId) {
            val elapsed = now - pendingSince
            return if (elapsed >= debounceMs) {
                Action.ConnectNow(deviceId, ++generation)
            } else {
                Action.WaitForStability(deviceId, debounceMs - elapsed)
            }
        }
        pendingDeviceId = deviceId
        pendingSince = now
        return Action.WaitForStability(deviceId, debounceMs)
    }

    /** مهلت پایداری تمام شد؛ اگر دستگاه هنوز مورد نظر است، اتصال را شروع کن. */
    fun onStable(deviceId: Int): Action =
        if (pendingDeviceId == deviceId) {
            Action.ConnectNow(deviceId, ++generation)
        } else {
            Action.None
        }

    /** اتصال با موفقیت برقرار شد. اگر پاسخ مربوط به تلاش کهنه باشد، نادیده گرفته می‌شود. */
    fun onConnected(deviceId: Int, score: Int, generation: Long): Boolean {
        if (generation != this.generation) return false
        connectedDeviceId = deviceId
        connectedScore = score
        pendingDeviceId = null
        return true
    }

    /**
     * دستگاه قطع شد (کابل کشیده شد).
     *
     * نسل در هر دو حالت باطل می‌شود: چه اتصال برقرار بوده، چه فقط در حال باز شدن بوده.
     * در غیر این صورت پاسخ دیررسِ `openDevice` می‌توانست دستگاهی را «وصل» کند که دیگر آنجا نیست.
     */
    fun onDeviceRemoved(deviceId: Int): Boolean {
        val wasPending = pendingDeviceId == deviceId
        if (wasPending) pendingDeviceId = null
        val wasConnected = connectedDeviceId == deviceId
        if (wasConnected) {
            connectedDeviceId = null
            connectedScore = Int.MIN_VALUE
        }
        if (wasPending || wasConnected) {
            generation++
            return wasConnected
        }
        return false
    }

    /** اتصال شکست خورد یا مهلتش گذشت. */
    fun onConnectFailed(deviceId: Int) {
        if (pendingDeviceId == deviceId) pendingDeviceId = null
        if (connectedDeviceId == deviceId) {
            connectedDeviceId = null
            connectedScore = Int.MIN_VALUE
        }
        generation++
    }

    /** آیا پاسخ async مربوط به همین تلاش است؟ (برای دور ریختن پاسخ‌های کهنه) */
    fun isCurrent(generation: Long): Boolean = generation == this.generation

    /** قطع کردن به‌خواست کاربر/برنامه. */
    fun onDisconnected() {
        connectedDeviceId = null
        connectedScore = Int.MIN_VALUE
        pendingDeviceId = null
        generation++
    }

    fun reset() {
        connectedDeviceId = null
        connectedScore = Int.MIN_VALUE
        pendingDeviceId = null
        pendingSince = 0L
        generation++
    }

    companion object {
        /** ~۳۰۰ms طبق تصمیم مشاور. */
        const val DEFAULT_DEBOUNCE_MS = 300L
    }
}
