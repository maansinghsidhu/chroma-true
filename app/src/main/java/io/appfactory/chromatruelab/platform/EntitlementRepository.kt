package io.appfactory.chromatruelab.platform

import androidx.annotation.StringRes
import io.appfactory.chromatruelab.R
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
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.plan_monthly_title
                YEARLY -> R.string.plan_yearly_title
                LIFETIME -> R.string.plan_lifetime_title
            }

    @get:StringRes
    val cadenceRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.plan_cadence_monthly
                YEARLY -> R.string.plan_cadence_yearly
                LIFETIME -> R.string.plan_cadence_lifetime
            }

    @get:StringRes
    val highlightBadgeRes: Int?
        get() =
            when (this) {
                MONTHLY -> null
                YEARLY -> R.string.plan_yearly_badge
                LIFETIME -> R.string.plan_lifetime_badge
            }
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
