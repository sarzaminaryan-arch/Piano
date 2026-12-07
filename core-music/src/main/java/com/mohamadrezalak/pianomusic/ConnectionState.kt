package com.mohamadrezalak.pianomusic

/** وضعیت اتصال یک منبع ورودی (پیانو، میکروفون، …) — مستقل از اندروید تا تست‌پذیر باشد. */
enum class ConnectionStatus { UNSUPPORTED, DISCONNECTED, CONNECTING, CONNECTED }

/**
 * وضعیت خالص اتصال. جزئیات مخصوص اندروید (نام دستگاه، کد خطا) در لایهٔ بالاتر
 * به این اضافه می‌شود؛ این کلاس فقط چیزی را نگه می‌دارد که منطق اپ به آن نیاز دارد.
 */
data class ConnectionState(
    val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val deviceName: String? = null,
    val lastError: String? = null,
    /** بعد از «جست‌وجوی دوباره» اگر دستگاهی پیدا نشد true می‌شود. */
    val scanFoundNothing: Boolean = false,
) {
    val isConnected: Boolean get() = status == ConnectionStatus.CONNECTED
    val isUnsupported: Boolean get() = status == ConnectionStatus.UNSUPPORTED
    val isBusy: Boolean
        get() = status == ConnectionStatus.CONNECTED || status == ConnectionStatus.CONNECTING

    companion object {
        fun unsupported(): ConnectionState =
            ConnectionState(status = ConnectionStatus.UNSUPPORTED)

        fun connecting(deviceName: String?): ConnectionState =
            ConnectionState(status = ConnectionStatus.CONNECTING, deviceName = deviceName)

        fun connected(deviceName: String?): ConnectionState =
            ConnectionState(status = ConnectionStatus.CONNECTED, deviceName = deviceName)

        fun failed(reason: String?): ConnectionState =
            ConnectionState(status = ConnectionStatus.DISCONNECTED, lastError = reason)
    }
}
