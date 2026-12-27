package io.appfactory.chromatruelab.platform

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import io.appfactory.chromatruelab.data.local.SwatchDao
import io.appfactory.chromatruelab.data.preferences.ChromaPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

object FlavorPlatformFactory {
    fun createAuthRepository(
        context: Context,
        telemetryHook: AppTelemetryHook,
        scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    ): AccountAuthRepository = PlayFirebaseAccountRepository(context.applicationContext, telemetryHook, scope)

    fun createCloudSyncRepository(
        context: Context,
        swatchDao: SwatchDao,
        preferencesRepository: ChromaPreferencesRepository,
        telemetryHook: AppTelemetryHook,
        scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    ): CloudSyncRepository = PlayFirestoreCloudSyncRepository(
        context = context.applicationContext,
        swatchDao = swatchDao,
        preferencesRepository = preferencesRepository,
        telemetryHook = telemetryHook,
        scope = scope,
    )

    fun createTelemetryHook(context: Context): AppTelemetryHook = PlayFirebaseTelemetryHook(context.applicationContext)

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()

    fun createEntitlementRepository(
        context: Context,
        scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        entitlementDataStore: DataStore<Preferences>? = null,
    ): EntitlementRepository = PlatformEntitlementRepository(context.applicationContext, scope, entitlementDataStore)
}
