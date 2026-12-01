package io.appfactory.chromatruelab

import android.app.Application

/**
 * Application-scoped dependency host so AppContainer, TTS, and DataStores survive configuration changes.
 */
class ChromaApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onTerminate() {
        container.close()
        super.onTerminate()
    }
}
