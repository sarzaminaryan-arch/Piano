package com.mohamadrezalak.pianolaxpartem.core.ui.piano

import androidx.annotation.StringRes
import com.mohamadrezalak.pianolaxpartem.R
import com.mohamadrezalak.pianomusic.ConnectionStatus

/**
 * متن فارسی وضعیت اتصال.
 * در `core` است تا صفحه‌های مختلف (پیانو، خانه، عیب‌یابی) مجبور نباشند به `feature` یکدیگر
 * وابسته شوند.
 */
@StringRes
fun ConnectionStatus.labelRes(): Int = when (this) {
    ConnectionStatus.UNSUPPORTED -> R.string.piano_status_unsupported
    ConnectionStatus.DISCONNECTED -> R.string.piano_status_disconnected
    ConnectionStatus.CONNECTING -> R.string.piano_status_connecting
    ConnectionStatus.CONNECTED -> R.string.piano_status_connected
}
