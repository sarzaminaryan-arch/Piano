package com.mohamadrezalak.pianolaxpartem.feature.diagnostics

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import com.mohamadrezalak.pianolaxpartem.BuildConfig
import com.mohamadrezalak.pianolaxpartem.R
import java.util.Locale

data class InfoRow(@StringRes val labelRes: Int, val value: String)

/** اطلاعات گوشی و نسخهٔ اپ برای نمایش و برای گزارش. */
object DeviceInfoProvider {
    fun collect(context: Context): List<InfoRow> {
        val pm = context.packageManager
        fun yesNo(value: Boolean): String =
            context.getString(if (value) R.string.value_yes else R.string.value_no)

        return listOf(
            InfoRow(R.string.info_device, "${Build.MANUFACTURER} ${Build.MODEL}"),
            InfoRow(R.string.info_android, "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"),
            InfoRow(R.string.info_app_version, "${BuildConfig.VERSION_NAME} (${BuildConfig.BUILD_TYPE})"),
            InfoRow(R.string.info_abi, Build.SUPPORTED_ABIS.firstOrNull() ?: "?"),
            InfoRow(R.string.info_midi_feature, yesNo(pm.hasSystemFeature(PackageManager.FEATURE_MIDI))),
            InfoRow(R.string.info_usb_host, yesNo(pm.hasSystemFeature(PackageManager.FEATURE_USB_HOST))),
            InfoRow(R.string.info_language, Locale.getDefault().toLanguageTag()),
        )
    }
}
