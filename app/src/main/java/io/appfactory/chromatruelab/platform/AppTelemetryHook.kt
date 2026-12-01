package io.appfactory.chromatruelab.platform

/**
 * Flavor-isolated analytics, crash reporting, and remote config hook.
 * - `foss`: strictly no-op (zero network, zero telemetry, zero Play Services).
 * - `play`: Firebase Analytics + Crashlytics + Remote Config when `google-services.json` is configured.
 */
interface AppTelemetryHook {
    val isRemoteConfigActive: Boolean

    fun initialize()

    fun logScreenView(screenName: String)

    fun logColorAction(
        actionName: String,
        catalogSource: String? = null,
    )

    fun setUserId(uid: String?)

    fun recordNonFatal(throwable: Throwable)
}
