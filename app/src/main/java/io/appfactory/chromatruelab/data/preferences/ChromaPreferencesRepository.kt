package io.appfactory.chromatruelab.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.chromatruelab.domain.model.ApertureSize
import io.appfactory.chromatruelab.domain.model.AppThemeMode
import io.appfactory.chromatruelab.domain.model.DaltonizationMode
import io.appfactory.chromatruelab.domain.model.VisionFilterIntent
import io.appfactory.chromatruelab.domain.model.WhiteBalanceCalibration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.chromaPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "chroma_preferences",
)

data class ChromaUserSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val aperture: ApertureSize = ApertureSize.PX_25,
    val daltonizationMode: DaltonizationMode = DaltonizationMode.NONE,
    val visionFilterIntent: VisionFilterIntent = VisionFilterIntent.ASSIST,
    val ttsAutoSpeak: Boolean = false,
    val ttsSpeechRate: Float = 1.0f,
    val dynamicColorEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val deltaEAlertThreshold: Double = 3.5,
    val calibration: WhiteBalanceCalibration = WhiteBalanceCalibration(),
)

class ChromaPreferencesRepository(
    context: Context,
    private val dataStore: DataStore<Preferences> = context.applicationContext.chromaPreferencesDataStore,
) {
    val settingsFlow: Flow<ChromaUserSettings> =
        dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }.map(::mapPreferences)

    suspend fun getSettingsSync(): ChromaUserSettings = withContext(Dispatchers.IO) { settingsFlow.first() }

    suspend fun updateSettings(transform: (ChromaUserSettings) -> ChromaUserSettings) {
        safeEdit { prefs ->
            val current = mapPreferences(prefs)
            val next = transform(current)
            val safeRate = if (next.ttsSpeechRate.isFinite()) next.ttsSpeechRate.coerceIn(0.5f, 2.0f) else 1.0f
            val safeThreshold =
                if (next.deltaEAlertThreshold.isFinite()) next.deltaEAlertThreshold.coerceIn(0.5, 25.0) else 3.5
            prefs[Keys.THEME_MODE] = next.themeMode.name
            prefs[Keys.APERTURE] = next.aperture.name
            prefs[Keys.DALTONIZATION_MODE] = next.daltonizationMode.name
            prefs[Keys.VISION_FILTER_INTENT] = next.visionFilterIntent.name
            prefs[Keys.TTS_AUTO_SPEAK] = next.ttsAutoSpeak
            prefs[Keys.TTS_SPEECH_RATE] = safeRate
            prefs[Keys.DYNAMIC_COLOR_ENABLED] = next.dynamicColorEnabled
            prefs[Keys.HAPTICS_ENABLED] = next.hapticsEnabled
            prefs[Keys.DELTA_E_ALERT_THRESHOLD] = safeThreshold
        }
    }

    suspend fun saveCalibration(calibration: WhiteBalanceCalibration) {
        safeEdit { prefs -> writeCalibration(prefs, calibration) }
    }

    suspend fun clearCalibration() {
        safeEdit { prefs -> writeCalibration(prefs, WhiteBalanceCalibration()) }
    }

    private suspend fun safeEdit(block: (MutablePreferences) -> Unit) {
        try {
            withContext(Dispatchers.IO) {
                dataStore.edit(block)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            // Non-fatal DataStore disk error guard
        } catch (_: IllegalStateException) {
            // Non-fatal closed/corrupt DataStore guard
        }
    }

    private fun writeCalibration(
        prefs: MutablePreferences,
        calibration: WhiteBalanceCalibration,
    ) {
        prefs[Keys.CAL_IS_CALIBRATED] = calibration.isCalibrated
        prefs[Keys.CAL_GAIN_R] = if (calibration.gainR.isFinite()) calibration.gainR.coerceIn(0.25, 4.0) else 1.0
        prefs[Keys.CAL_GAIN_G] = if (calibration.gainG.isFinite()) calibration.gainG.coerceIn(0.25, 4.0) else 1.0
        prefs[Keys.CAL_GAIN_B] = if (calibration.gainB.isFinite()) calibration.gainB.coerceIn(0.25, 4.0) else 1.0
        prefs[Keys.CAL_CCT_KELVIN] = calibration.estimatedCctKelvin.coerceIn(1800, 15000)
        prefs[Keys.CAL_REFERENCE_HEX] = calibration.referenceHex.ifBlank { "#FFFFFF" }
        prefs[Keys.CAL_AT_EPOCH_MS] = calibration.calibratedAtEpochMs
    }

    private fun mapPreferences(prefs: Preferences): ChromaUserSettings = ChromaUserSettings(
        themeMode = parseEnum(prefs[Keys.THEME_MODE], AppThemeMode.SYSTEM),
        aperture = parseEnum(prefs[Keys.APERTURE], ApertureSize.PX_25),
        daltonizationMode = parseEnum(prefs[Keys.DALTONIZATION_MODE], DaltonizationMode.NONE),
        visionFilterIntent = parseEnum(prefs[Keys.VISION_FILTER_INTENT], VisionFilterIntent.ASSIST),
        ttsAutoSpeak = prefs[Keys.TTS_AUTO_SPEAK] ?: false,
        ttsSpeechRate = finiteInRange(prefs[Keys.TTS_SPEECH_RATE], 1.0f, 0.5f, 2.0f),
        dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: false,
        hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
        deltaEAlertThreshold = finiteDoubleInRange(prefs[Keys.DELTA_E_ALERT_THRESHOLD], 3.5, 0.5, 25.0),
        calibration = mapCalibration(prefs),
    )

    private fun mapCalibration(prefs: Preferences): WhiteBalanceCalibration = WhiteBalanceCalibration(
        isCalibrated = prefs[Keys.CAL_IS_CALIBRATED] ?: false,
        gainR = finiteDoubleInRange(prefs[Keys.CAL_GAIN_R], 1.0, 0.25, 4.0),
        gainG = finiteDoubleInRange(prefs[Keys.CAL_GAIN_G], 1.0, 0.25, 4.0),
        gainB = finiteDoubleInRange(prefs[Keys.CAL_GAIN_B], 1.0, 0.25, 4.0),
        estimatedCctKelvin = (prefs[Keys.CAL_CCT_KELVIN] ?: 6500).coerceIn(1800, 15000),
        referenceHex = prefs[Keys.CAL_REFERENCE_HEX] ?: "#FFFFFF",
        calibratedAtEpochMs = prefs[Keys.CAL_AT_EPOCH_MS] ?: 0L,
    )

    private inline fun <reified T : Enum<T>> parseEnum(
        rawValue: String?,
        defaultValue: T,
    ): T = if (rawValue == null) {
        defaultValue
    } else {
        runCatching { enumValueOf<T>(rawValue) }.getOrDefault(defaultValue)
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APERTURE = stringPreferencesKey("aperture")
        val DALTONIZATION_MODE = stringPreferencesKey("daltonization_mode")
        val VISION_FILTER_INTENT = stringPreferencesKey("vision_filter_intent")
        val TTS_AUTO_SPEAK = booleanPreferencesKey("tts_auto_speak")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DELTA_E_ALERT_THRESHOLD = doublePreferencesKey("delta_e_alert_threshold")
        val CAL_IS_CALIBRATED = booleanPreferencesKey("cal_is_calibrated")
        val CAL_GAIN_R = doublePreferencesKey("cal_gain_r")
        val CAL_GAIN_G = doublePreferencesKey("cal_gain_g")
        val CAL_GAIN_B = doublePreferencesKey("cal_gain_b")
        val CAL_CCT_KELVIN = intPreferencesKey("cal_cct_kelvin")
        val CAL_REFERENCE_HEX = stringPreferencesKey("cal_reference_hex")
        val CAL_AT_EPOCH_MS = longPreferencesKey("cal_at_epoch_ms")
    }
}

private fun finiteInRange(
    raw: Float?,
    fallback: Float,
    min: Float,
    max: Float,
): Float = if (raw != null && raw.isFinite()) raw.coerceIn(min, max) else fallback

private fun finiteDoubleInRange(
    raw: Double?,
    fallback: Double,
    min: Double,
    max: Double,
): Double = if (raw != null && raw.isFinite()) raw.coerceIn(min, max) else fallback
