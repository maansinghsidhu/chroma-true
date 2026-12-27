package io.appfactory.chromatruelab.platform

import android.content.Context
import io.appfactory.chromatruelab.data.local.SwatchDao
import io.appfactory.chromatruelab.data.preferences.ChromaPreferencesRepository

object FlavorPlatformFactory {
    fun createAuthRepository(
        context: Context,
        telemetryHook: AppTelemetryHook,
    ): AccountAuthRepository = PlayFirebaseAccountRepository(context.applicationContext, telemetryHook)

    fun createCloudSyncRepository(
        context: Context,
        swatchDao: SwatchDao,
        preferencesRepository: ChromaPreferencesRepository,
        telemetryHook: AppTelemetryHook,
    ): CloudSyncRepository = PlayFirestoreCloudSyncRepository(
        context = context.applicationContext,
        swatchDao = swatchDao,
        preferencesRepository = preferencesRepository,
        telemetryHook = telemetryHook,
    )

    fun createTelemetryHook(context: Context): AppTelemetryHook = PlayFirebaseTelemetryHook(context.applicationContext)

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()

    fun createEntitlementRepository(context: Context): EntitlementRepository =
        PlatformEntitlementRepository(context.applicationContext)
}
