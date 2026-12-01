package io.appfactory.chromatruelab.platform

import kotlinx.coroutines.flow.StateFlow

enum class AppTier {
    FREE,
    PRO,
}

enum class EntitlementSource {
    DEFAULT_FREE,
    LOCAL_PREVIEW_UNLOCK,
    PLAY_BILLING,
}

enum class BillingPlan(
    val id: String,
    val title: String,
    val priceLabel: String,
    val cadenceLabel: String,
    val highlightBadge: String?,
) {
    MONTHLY("chroma_pro_monthly", "Monthly", "$2.99", "per month", null),
    YEARLY("chroma_pro_yearly", "Yearly", "$19.99", "per year", "SAVE 44%"),
    LIFETIME("chroma_pro_lifetime", "Lifetime", "$39.99", "one-time", "BEST VALUE"),
}

/**
 * Single source of truth for Free vs Pro entitlements across the app.
 * UI & ViewModels read [tier] only, allowing full Free/Pro testing before
 * Google Play Billing is connected in `src/play/`.
 */
interface EntitlementRepository {
    val tier: StateFlow<AppTier>
    val source: StateFlow<EntitlementSource>
    val isBillingLive: Boolean

    suspend fun setPreviewTier(tier: AppTier)

    suspend fun refreshEntitlements()

    suspend fun restorePurchases(): Result<AppTier>
}
