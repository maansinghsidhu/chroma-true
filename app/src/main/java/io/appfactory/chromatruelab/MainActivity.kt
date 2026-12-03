package io.appfactory.chromatruelab

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import io.appfactory.chromatruelab.platform.AppLocaleManager
import io.appfactory.chromatruelab.ui.ChromaTrueApp
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.concurrent.atomic.AtomicLong

data class SharedImageSignal(
    val eventId: Long,
    val uri: Uri,
)

class MainActivity : ComponentActivity() {
    private lateinit var appContainer: AppContainer
    private val launchModeSignal = MutableStateFlow<String?>(null)
    private val sharedImageSignal = MutableStateFlow<SharedImageSignal?>(null)
    private val shareCounter = AtomicLong(0L)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appContainer =
            (application as? ChromaApplication)?.container
                ?: AppContainer(applicationContext)
        appContainer.telemetryHook.initialize()
        if (savedInstanceState != null) {
            restorePendingLaunchSignals(savedInstanceState)
        }
        handleLaunchIntent(intent)

        setContent {
            val windowSize = calculateWindowSizeClass(this)
            ChromaTrueApp(
                container = appContainer,
                widthSizeClass = windowSize.widthSizeClass,
                launchModeSignal = launchModeSignal,
                sharedImageSignal = sharedImageSignal,
                onConsumeLaunchIntent = {
                    launchModeSignal.value = null
                    sharedImageSignal.value = null
                    intent?.removeExtra(EXTRA_LAUNCH_MODE)
                    if (intent?.action == Intent.ACTION_SEND) {
                        intent?.action = Intent.ACTION_MAIN
                    }
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        launchModeSignal.value?.let { outState.putString(KEY_PENDING_LAUNCH_MODE, it) }
        sharedImageSignal.value?.let { pending ->
            outState.putString(KEY_PENDING_SHARED_URI, pending.uri.toString())
            outState.putLong(KEY_PENDING_SHARE_EVENT_ID, pending.eventId)
        }
    }

    override fun onStop() {
        if (::appContainer.isInitialized) {
            appContainer.stopTtsIfInitialized()
        }
        super.onStop()
    }

    private fun restorePendingLaunchSignals(savedState: Bundle) {
        val savedMode = savedState.getString(KEY_PENDING_LAUNCH_MODE)
        if (!savedMode.isNullOrBlank()) {
            launchModeSignal.value = savedMode
        }
        val savedUri = savedState.getString(KEY_PENDING_SHARED_URI)
        if (!savedUri.isNullOrBlank()) {
            val savedId = savedState.getLong(KEY_PENDING_SHARE_EVENT_ID, 0L)
            if (savedId > shareCounter.get()) {
                shareCounter.set(savedId)
            }
            sharedImageSignal.value =
                SharedImageSignal(
                    eventId = savedId.takeIf { it > 0L } ?: shareCounter.incrementAndGet(),
                    uri = Uri.parse(savedUri),
                )
        }
    }

    private fun handleLaunchIntent(incoming: Intent?) {
        if (incoming == null) return
        val mode = incoming.getStringExtra(EXTRA_LAUNCH_MODE)
        if (!mode.isNullOrBlank()) {
            launchModeSignal.value = mode
        }
        if (incoming.action == Intent.ACTION_SEND && incoming.type?.startsWith("image/") == true) {
            val uri =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    incoming.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    incoming.getParcelableExtra(Intent.EXTRA_STREAM)
                }
            if (uri != null && sharedImageSignal.value?.uri != uri) {
                sharedImageSignal.value =
                    SharedImageSignal(
                        eventId = shareCounter.incrementAndGet(),
                        uri = uri,
                    )
            }
        }
    }

    companion object {
        const val EXTRA_LAUNCH_MODE: String = "extra_launch_mode"
        const val MODE_LOUPE: String = "loupe"
        const val MODE_COLOR_BLIND_EYE: String = "color_blind_eye"
        const val MODE_RESISTOR: String = "resistor"
        private const val KEY_PENDING_LAUNCH_MODE = "pending_launch_mode"
        private const val KEY_PENDING_SHARED_URI = "pending_shared_uri"
        private const val KEY_PENDING_SHARE_EVENT_ID = "pending_share_event_id"
    }
}
