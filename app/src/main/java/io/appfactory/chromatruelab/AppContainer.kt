package io.appfactory.chromatruelab

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import io.appfactory.chromatruelab.data.local.BoardDao
import io.appfactory.chromatruelab.data.local.ChromaDatabase
import io.appfactory.chromatruelab.data.local.ComparisonDao
import io.appfactory.chromatruelab.data.local.SwatchDao
import io.appfactory.chromatruelab.data.preferences.ChromaPreferencesRepository
import io.appfactory.chromatruelab.domain.session.ActiveColorSession
import io.appfactory.chromatruelab.domain.vision.SurfaceSegmenter
import io.appfactory.chromatruelab.platform.AccessibilityTtsSpeaker
import io.appfactory.chromatruelab.platform.AccountAuthRepository
import io.appfactory.chromatruelab.platform.AppTelemetryHook
import io.appfactory.chromatruelab.platform.CloudSyncRepository
import io.appfactory.chromatruelab.platform.EntitlementRepository
import io.appfactory.chromatruelab.platform.FlavorPlatformFactory
import io.appfactory.chromatruelab.platform.InAppReviewHelper
import io.appfactory.chromatruelab.platform.SurfaceSegmenterProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * Lightweight manual dependency-injection container scoped to the application lifecycle.
 */
class AppContainer(
    context: Context,
    private val customPreferencesDataStore: DataStore<Preferences>? = null,
    private val customEntitlementDataStore: DataStore<Preferences>? = null,
) {
    val appContext: Context = context.applicationContext
    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: ChromaDatabase by lazy { ChromaDatabase.getInstance(appContext) }
    val swatchDao: SwatchDao by lazy { database.swatchDao() }
    val boardDao: BoardDao by lazy { database.boardDao() }
    val comparisonDao: ComparisonDao by lazy { database.comparisonDao() }
    val preferencesRepository: ChromaPreferencesRepository by lazy {
        if (customPreferencesDataStore != null) {
            ChromaPreferencesRepository(appContext, customPreferencesDataStore)
        } else {
            ChromaPreferencesRepository(appContext)
        }
    }
    val entitlementRepository: EntitlementRepository by lazy {
        FlavorPlatformFactory.createEntitlementRepository(
            appContext,
            repositoryScope,
            customEntitlementDataStore,
        )
    }
    val telemetryHook: AppTelemetryHook by lazy {
        FlavorPlatformFactory.createTelemetryHook(appContext)
    }
    val accountAuthRepository: AccountAuthRepository by lazy {
        FlavorPlatformFactory.createAuthRepository(appContext, telemetryHook, repositoryScope)
    }
    val cloudSyncRepository: CloudSyncRepository by lazy {
        FlavorPlatformFactory.createCloudSyncRepository(
            context = appContext,
            swatchDao = swatchDao,
            preferencesRepository = preferencesRepository,
            telemetryHook = telemetryHook,
            scope = repositoryScope,
        )
    }
    val inAppReviewHelper: InAppReviewHelper by lazy {
        FlavorPlatformFactory.createInAppReviewHelper()
    }

    @Volatile
    private var segmenterInitialized = false

    @Volatile
    private var ttsInitialized = false

    val activeColorSession: ActiveColorSession by lazy { ActiveColorSession() }
    val surfaceSegmenter: SurfaceSegmenter by lazy {
        segmenterInitialized = true
        SurfaceSegmenterProvider.create(appContext)
    }
    val ttsSpeaker: AccessibilityTtsSpeaker by lazy {
        ttsInitialized = true
        AccessibilityTtsSpeaker(appContext)
    }

    fun stopTtsIfInitialized() {
        if (ttsInitialized) {
            ttsSpeaker.stop()
        }
    }

    fun close() {
        repositoryScope.cancel()
        if (ttsInitialized) {
            ttsSpeaker.shutdown()
        }
        if (segmenterInitialized) {
            surfaceSegmenter.close()
        }
    }
}
