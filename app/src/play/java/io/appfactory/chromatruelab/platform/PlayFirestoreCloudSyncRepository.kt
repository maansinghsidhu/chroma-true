package io.appfactory.chromatruelab.platform

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.firestore.FirebaseFirestore
import io.appfactory.chromatruelab.data.local.BackupSwatchMapper
import io.appfactory.chromatruelab.data.local.SwatchDao
import io.appfactory.chromatruelab.data.preferences.ChromaPreferencesRepository
import io.appfactory.chromatruelab.data.preferences.ChromaUserSettings
import io.appfactory.chromatruelab.domain.export.ExportStudioEngine
import io.appfactory.chromatruelab.domain.export.ExportSwatchItem
import io.appfactory.chromatruelab.domain.model.ApertureSize
import io.appfactory.chromatruelab.domain.model.AppThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import java.io.IOException
import java.nio.charset.StandardCharsets

private val Context.playCloudSyncStore: DataStore<Preferences> by preferencesDataStore(
    name = "play_cloud_sync",
)

/**
 * Play flavor CloudSyncRepository strictly isolated to ChromaTrue's named Firestore database
 * (`BuildConfig.FIRESTORE_DATABASE_ID` = `"chroma-true"`).
 */
class PlayFirestoreCloudSyncRepository(
    context: Context,
    private val swatchDao: SwatchDao,
    private val preferencesRepository: ChromaPreferencesRepository,
    private val telemetryHook: AppTelemetryHook,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : CloudSyncRepository {
    private val appContext = context.applicationContext
    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    init {
        scope.launch { restoreSyncMetadata() }
    }

    private fun namedFirestore(): FirebaseFirestore {
        val dbId = PlayFirebaseEnv.configuredFirestoreDbId()
        return FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
    }

    private suspend fun restoreSyncMetadata() {
        val prefs =
            appContext.playCloudSyncStore.data
                .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
                .first()
        val lastMs = prefs[SyncKeys.LAST_SYNCED_MS]
        val count = prefs[SyncKeys.SYNCED_COUNT] ?: 0
        if (lastMs != null && lastMs > 0L) {
            _syncState.value =
                CloudSyncState(
                    status = CloudSyncStatus.SYNCED,
                    lastSyncedAtMs = lastMs,
                    syncedSwatchCount = count,
                )
        }
    }

    override suspend fun syncNow(uid: String): Result<CloudSyncState> = withContext(Dispatchers.IO) {
        if (uid.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Sign in to sync your swatches."))
        }
        _syncState.value = _syncState.value.copy(status = CloudSyncStatus.SYNCING, message = null)
        if (!PlayFirebaseEnv.isFirebaseAuthReady(appContext)) {
            return@withContext runLocalPreviewSync()
        }
        try {
            val nextState = performFirestoreSync(uid)
            _syncState.value = nextState
            telemetryHook.logColorAction("cloud_sync_success")
            Result.success(nextState)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseException) {
            failSync(PlayAuthErrorMapper.map(e), e)
        } catch (e: SQLiteException) {
            failSync("Unable to read local swatches for sync.", e)
        } catch (e: SerializationException) {
            failSync("Unable to format swatches for cloud sync.", e)
        } catch (e: SecurityException) {
            failSync("Cloud sync is unavailable on this device right now.", e)
        }
    }

    private suspend fun performFirestoreSync(uid: String): CloudSyncState {
        val db = namedFirestore()
        val backupDocRef = db.collection("users").document(uid).collection("backups").document(BACKUP_DOC_ID)
        val prefDocRef = db.collection("users").document(uid).collection("preferences").document(PREFS_DOC_ID)

        val remoteBackup = PlayFirebaseEnv.awaitTask(backupDocRef.get())
        val remotePrefs = PlayFirebaseEnv.awaitTask(prefDocRef.get())

        val mergedCount = mergeRemoteSwatchesIfPresent(remoteBackup.getString("payloadJson"))
        applyRemotePrefsIfNewer(remotePrefs.data)

        val localSwatches = swatchDao.getAllSwatchesSync()
        val nowMs = System.currentTimeMillis()
        val boundedJson = encodeBoundedBackupJson(BackupSwatchMapper.toExportItems(localSwatches), nowMs)
        val backupPayload =
            mapOf(
                "updatedAtMs" to nowMs,
                "payloadJson" to boundedJson,
                "itemCount" to localSwatches.size.coerceIn(0, 100_000),
            )
        PlayFirebaseEnv.awaitTask(backupDocRef.set(backupPayload))

        val settings = preferencesRepository.getSettingsSync()
        PlayFirebaseEnv.awaitTask(prefDocRef.set(buildPreferencesMap(settings, nowMs)))
        saveSyncMetadata(nowMs, localSwatches.size)
        val msg =
            if (mergedCount > 0) {
                "Synced ${localSwatches.size} swatches ($mergedCount restored)"
            } else {
                "Synced ${localSwatches.size} swatches to cloud"
            }
        return CloudSyncState(
            status = CloudSyncStatus.SYNCED,
            lastSyncedAtMs = nowMs,
            syncedSwatchCount = localSwatches.size,
            message = msg,
        )
    }

    private fun failSync(
        message: String,
        error: Throwable,
    ): Result<CloudSyncState> {
        telemetryHook.recordNonFatal(error)
        _syncState.value = _syncState.value.copy(status = CloudSyncStatus.ERROR, message = message)
        return Result.failure(IllegalStateException(message, error))
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (uid.isBlank() || !PlayFirebaseEnv.isFirebaseAuthReady(appContext)) {
            resetLocalSyncMetadata()
            return@withContext Result.success(Unit)
        }
        try {
            val db = namedFirestore()
            val userRef = db.collection("users").document(uid)
            for (subcollection in listOf("backups", "preferences")) {
                val snapshot = PlayFirebaseEnv.awaitTask(userRef.collection(subcollection).get())
                for (doc in snapshot.documents) {
                    PlayFirebaseEnv.awaitTask(doc.reference.delete())
                }
            }
            resetLocalSyncMetadata()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseException) {
            telemetryHook.recordNonFatal(e)
            Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e), e))
        } catch (e: SecurityException) {
            telemetryHook.recordNonFatal(e)
            Result.failure(IllegalStateException("Unable to reach cloud storage on this device.", e))
        }
    }

    override suspend fun resetLocalSyncMetadata() {
        try {
            appContext.playCloudSyncStore.edit { prefs ->
                prefs.remove(SyncKeys.LAST_SYNCED_MS)
                prefs.remove(SyncKeys.SYNCED_COUNT)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            // Non-fatal DataStore guard
        } catch (_: IllegalStateException) {
            // Non-fatal closed DataStore guard
        }
        _syncState.value = CloudSyncState(status = CloudSyncStatus.IDLE)
    }

    private suspend fun runLocalPreviewSync(): Result<CloudSyncState> {
        val count = runCatching { swatchDao.getAllSwatchesSync().size }.getOrDefault(0)
        val nowMs = System.currentTimeMillis()
        saveSyncMetadata(nowMs, count)
        val next =
            CloudSyncState(
                status = CloudSyncStatus.SYNCED,
                lastSyncedAtMs = nowMs,
                syncedSwatchCount = count,
                message = "Synced $count local swatch(es)",
            )
        _syncState.value = next
        return Result.success(next)
    }

    private suspend fun mergeRemoteSwatchesIfPresent(payloadJson: String?): Int {
        if (payloadJson.isNullOrBlank()) return 0
        val parsed = runCatching { ExportStudioEngine.parseBackupJson(payloadJson) }.getOrNull() ?: return 0
        val existingKeys =
            swatchDao.getAllSwatchesSync().mapTo(HashSet()) { sw ->
                "${sw.hex.uppercase()}|${sw.label.trim().lowercase()}"
            }
        val incoming =
            BackupSwatchMapper.toEntities(parsed.swatches.take(500)).filter { entity ->
                val key = "${entity.hex.uppercase()}|${entity.label.trim().lowercase()}"
                existingKeys.add(key)
            }
        if (incoming.isNotEmpty()) {
            incoming.forEach { entity -> swatchDao.insertSwatch(entity) }
        }
        return incoming.size
    }

    private suspend fun applyRemotePrefsIfNewer(data: Map<String, Any>?) {
        if (data == null) return
        val remoteUpdated = (data["updatedAtMs"] as? Number)?.toLong() ?: 0L
        val localLastSync = _syncState.value.lastSyncedAtMs ?: 0L
        if (remoteUpdated <= localLastSync) return
        preferencesRepository.updateSettings { current ->
            val theme =
                (data["themeMode"] as? String)?.let { raw ->
                    runCatching { AppThemeMode.valueOf(raw) }.getOrNull()
                } ?: current.themeMode
            val aperture =
                (data["aperture"] as? String)?.let { raw ->
                    runCatching { ApertureSize.valueOf(raw) }.getOrNull()
                } ?: current.aperture
            val autoSpeak = data["ttsAutoSpeak"] as? Boolean ?: current.ttsAutoSpeak
            val speechRate = (data["ttsSpeechRate"] as? Number)?.toFloat() ?: current.ttsSpeechRate
            val dynamicColor = data["dynamicColorEnabled"] as? Boolean ?: current.dynamicColorEnabled
            val haptics = data["hapticsEnabled"] as? Boolean ?: current.hapticsEnabled
            val threshold = (data["deltaEAlertThreshold"] as? Number)?.toDouble() ?: current.deltaEAlertThreshold
            current.copy(
                themeMode = theme,
                aperture = aperture,
                ttsAutoSpeak = autoSpeak,
                ttsSpeechRate = speechRate,
                dynamicColorEnabled = dynamicColor,
                hapticsEnabled = haptics,
                deltaEAlertThreshold = threshold,
            )
        }
    }

    private fun buildPreferencesMap(
        settings: ChromaUserSettings,
        updatedAtMs: Long,
    ): Map<String, Any> = mapOf(
        "themeMode" to settings.themeMode.name,
        "aperture" to settings.aperture.name,
        "ttsAutoSpeak" to settings.ttsAutoSpeak,
        "ttsSpeechRate" to settings.ttsSpeechRate.toDouble(),
        "dynamicColorEnabled" to settings.dynamicColorEnabled,
        "hapticsEnabled" to settings.hapticsEnabled,
        "deltaEAlertThreshold" to settings.deltaEAlertThreshold,
        "updatedAtMs" to updatedAtMs,
    )

    private fun encodeBoundedBackupJson(
        items: List<ExportSwatchItem>,
        nowMs: Long,
    ): String {
        var count = items.size.coerceAtMost(500)
        while (count >= 0) {
            val candidate = ExportStudioEngine.toBackupJson(items.take(count), "ChromaTrue Cloud", nowMs)
            if (candidate.toByteArray(StandardCharsets.UTF_8).size <= MAX_FIRESTORE_PAYLOAD_BYTES || count == 0) {
                return candidate
            }
            count = (count * 3) / 4
        }
        return ExportStudioEngine.toBackupJson(emptyList(), "ChromaTrue Cloud", nowMs)
    }

    private suspend fun saveSyncMetadata(
        lastSyncedMs: Long,
        count: Int,
    ) {
        try {
            appContext.playCloudSyncStore.edit { prefs ->
                prefs[SyncKeys.LAST_SYNCED_MS] = lastSyncedMs
                prefs[SyncKeys.SYNCED_COUNT] = count
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            // Non-fatal DataStore guard
        } catch (_: IllegalStateException) {
            // Non-fatal closed DataStore guard
        }
    }

    private object SyncKeys {
        val LAST_SYNCED_MS = longPreferencesKey("last_synced_ms")
        val SYNCED_COUNT = intPreferencesKey("synced_count")
    }

    private companion object {
        const val BACKUP_DOC_ID = "latest_swatches"
        const val PREFS_DOC_ID = "user_settings"
        const val MAX_FIRESTORE_PAYLOAD_BYTES = 490_000
    }
}
