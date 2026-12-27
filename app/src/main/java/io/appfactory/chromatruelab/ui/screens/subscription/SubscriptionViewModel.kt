package io.appfactory.chromatruelab.ui.screens.subscription

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.chromatruelab.AppContainer
import io.appfactory.chromatruelab.R
import io.appfactory.chromatruelab.platform.AppLocaleManager
import io.appfactory.chromatruelab.platform.AppTier
import io.appfactory.chromatruelab.platform.BillingCatalogState
import io.appfactory.chromatruelab.platform.BillingPlan
import io.appfactory.chromatruelab.platform.DistributionInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SubscriptionUiState(
    val tier: AppTier = AppTier.FREE,
    val isBillingLive: Boolean = false,
    val isFoss: Boolean = DistributionInfo.IS_FOSS,
    val selectedPlan: BillingPlan = BillingPlan.YEARLY,
    val billingCatalog: BillingCatalogState = BillingCatalogState(),
    val isProcessing: Boolean = false,
    val statusMessage: String? = null,
)

class SubscriptionViewModel(
    private val container: AppContainer,
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            SubscriptionUiState(
                tier = container.entitlementRepository.tier.value,
                isBillingLive = container.entitlementRepository.isBillingLive,
                selectedPlan = container.entitlementRepository.selectedPlan.value,
                billingCatalog = container.entitlementRepository.billingCatalog.value,
            ),
        )
    val uiState: StateFlow<SubscriptionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            container.entitlementRepository.tier.collect { currentTier ->
                _uiState.update { it.copy(tier = currentTier) }
            }
        }
        viewModelScope.launch {
            container.entitlementRepository.selectedPlan.collect { plan ->
                _uiState.update { it.copy(selectedPlan = plan) }
            }
        }
        viewModelScope.launch {
            container.entitlementRepository.billingCatalog.collect { catalog ->
                _uiState.update { it.copy(billingCatalog = catalog) }
            }
        }
    }

    fun selectPlan(plan: BillingPlan) {
        _uiState.update { it.copy(selectedPlan = plan) }
        viewModelScope.launch {
            container.entitlementRepository.selectPlan(plan)
        }
    }

    fun requestUpgrade(activity: Activity? = null) {
        val state = _uiState.value
        val ctx = AppLocaleManager.wrapContext(container.appContext)
        if (!state.isBillingLive) {
            _uiState.update { it.copy(statusMessage = ctx.getString(R.string.sub_msg_billing_soon)) }
            return
        }
        if (_uiState.value.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            val res = container.entitlementRepository.purchaseOrPreviewUpgrade(state.selectedPlan, activity)
            val msg =
                res.fold(
                    onSuccess = { newTier ->
                        if (newTier == AppTier.PRO) {
                            ctx.getString(R.string.sub_msg_restored_pro)
                        } else {
                            ctx.getString(
                                R.string.sub_msg_checkout_format,
                                ctx.getString(state.selectedPlan.titleRes),
                            )
                        }
                    },
                    onFailure = { err -> err.message ?: ctx.getString(R.string.sub_msg_restore_error) },
                )
            _uiState.update { it.copy(isProcessing = false, statusMessage = msg) }
        }
    }

    fun refreshEntitlements() {
        viewModelScope.launch {
            container.entitlementRepository.refreshEntitlements()
        }
    }

    fun restorePurchases() {
        if (_uiState.value.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            val result = container.entitlementRepository.restorePurchases()
            val ctx = AppLocaleManager.wrapContext(container.appContext)
            val msg =
                result.fold(
                    onSuccess = { restoredTier ->
                        if (restoredTier == AppTier.PRO) {
                            ctx.getString(R.string.sub_msg_restored_pro)
                        } else {
                            ctx.getString(R.string.sub_msg_restored_free)
                        }
                    },
                    onFailure = { err -> err.message ?: ctx.getString(R.string.sub_msg_restore_error) },
                )
            _uiState.update { it.copy(isProcessing = false, statusMessage = msg) }
        }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SubscriptionViewModel(container) as T
    }
}
