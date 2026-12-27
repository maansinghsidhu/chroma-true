package io.appfactory.chromatruelab.platform

import android.app.Activity
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.entitlementDataStore by preferencesDataStore(name = "entitlements")

/**
 * Local DataStore-backed EntitlementRepository for pre-Play-Console builds and FOSS builds.
 * Lets users and QA toggle between FREE and PRO preview at runtime with zero billing dependency.
 */
class LocalPreviewEntitlementRepository(
    context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    customDataStore: DataStore<Preferences>? = null,
) : EntitlementRepository {
    private val dataStore: DataStore<Preferences> =
        customDataStore ?: context.applicationContext.entitlementDataStore
    private val tierKey = stringPreferencesKey("preview_tier")
    private val planKey = stringPreferencesKey("selected_plan")
    private val tierMutex = Mutex()
    private var hasExplicitWrite: Boolean = false
    private val _tier = MutableStateFlow(AppTier.FREE)
    private val _source = MutableStateFlow(EntitlementSource.DEFAULT_FREE)
    private val _selectedPlan = MutableStateFlow(BillingPlan.YEARLY)
    private val _billingCatalog = MutableStateFlow(BillingCatalogState())

    override val tier: StateFlow<AppTier> = _tier.asStateFlow()
    override val source: StateFlow<EntitlementSource> = _source.asStateFlow()
    override val selectedPlan: StateFlow<BillingPlan> = _selectedPlan.asStateFlow()
    override val billingCatalog: StateFlow<BillingCatalogState> = _billingCatalog.asStateFlow()
    override val isBillingLive: Boolean = false

    init {
        scope.launch {
            tierMutex.withLock {
                if (!hasExplicitWrite) {
                    refreshUnlocked()
                }
            }
        }
    }

    override suspend fun setPreviewTier(tier: AppTier) {
        tierMutex.withLock {
            hasExplicitWrite = true
            try {
                withContext(Dispatchers.IO) {
                    dataStore.edit { prefs ->
                        prefs[tierKey] = tier.name
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                // Fallback to in-memory update if DataStore disk write fails
            } catch (_: IllegalStateException) {
                // Safe guard for closed DataStore
            }
            applyTier(tier)
        }
    }

    override suspend fun selectPlan(plan: BillingPlan) {
        _selectedPlan.value = plan
        try {
            withContext(Dispatchers.IO) {
                dataStore.edit { prefs -> prefs[planKey] = plan.name }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            // Non-fatal DataStore disk error guard
        } catch (_: IllegalStateException) {
            // Safe guard for closed DataStore
        }
    }

    override suspend fun purchaseOrPreviewUpgrade(plan: BillingPlan, activity: Activity?): Result<AppTier> {
        selectPlan(plan)
        setPreviewTier(AppTier.PRO)
        return Result.success(AppTier.PRO)
    }

    override suspend fun refreshEntitlements() {
        tierMutex.withLock {
            refreshUnlocked()
        }
    }

    private suspend fun refreshUnlocked() {
        val prefs =
            withContext(Dispatchers.IO) {
                dataStore.data
                    .catch { error ->
                        if (error is IOException) emit(emptyPreferences()) else throw error
                    }.first()
            }
        val saved = prefs[tierKey]
        val parsed = runCatching { AppTier.valueOf(saved ?: AppTier.FREE.name) }.getOrDefault(AppTier.FREE)
        applyTier(parsed)
        val savedPlan = prefs[planKey]
        if (savedPlan != null) {
            _selectedPlan.value =
                runCatching { BillingPlan.valueOf(savedPlan) }.getOrDefault(BillingPlan.YEARLY)
        }
    }

    override suspend fun restorePurchases(): Result<AppTier> {
        refreshEntitlements()
        return Result.success(_tier.value)
    }

    private fun applyTier(newTier: AppTier) {
        _tier.value = newTier
        _source.value =
            if (newTier == AppTier.PRO) {
                EntitlementSource.LOCAL_PREVIEW_UNLOCK
            } else {
                EntitlementSource.DEFAULT_FREE
            }
    }
}
