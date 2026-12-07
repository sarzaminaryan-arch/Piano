package com.mohamadrezalak.pianolaxpartem

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.mohamadrezalak.pianolaxpartem.core.AppContainer
import com.mohamadrezalak.pianolog.CrashHandler

/**
 * اپ با رفتن به پس‌زمینه، پورت MIDI را آزاد می‌کند و در بازگشت دوباره وصل می‌شود.
 * این کار از «فلپینگ» کابل و مصرف باتری جلوگیری می‌کند و از قطع اتصال با چرخش صفحه
 * (چون مالک پورت Application است، نه Activity) هم مطمئن است.
 */
class PianoApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        CrashHandler.install(container.diagnosticsLog)
        container.diagnosticsLog.info(
            "App",
            "---- App started: version ${BuildConfig.VERSION_NAME} (${BuildConfig.BUILD_TYPE}) ----"
        )
        // شروع گوش دادن به وصل و قطع شدن پیانو.
        container.pianoConnection.start()
        // مسیر‌دهی صدا (پیانو یا synth). AudioTrack با اولین نت لازم راه می‌افتد.
        container.audioBridge.start()

        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                container.pianoConnection.onAppForegrounded()
                container.audioBridge.onForeground()
            }

            override fun onStop(owner: LifecycleOwner) {
                container.pianoConnection.onAppBackgrounded()
                // صدا در پس‌زمینه کاملاً آزاد می‌شود؛ در بازگشت از نو ساخته می‌شود.
                container.audioBridge.onBackground()
            }
        })
    }
}
