package com.mohamadrezalak.pianolaxpartem

import android.app.Application
import com.mohamadrezalak.pianolaxpartem.core.AppContainer
import com.mohamadrezalak.pianolaxpartem.core.log.CrashHandler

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
    }
}
