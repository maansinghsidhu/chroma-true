package io.appfactory.chromatruelab

import io.appfactory.chromatruelab.platform.BillingQueryDecision
import io.appfactory.chromatruelab.platform.resolveBillingQueryDecision
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayBillingDecisionTest {
    @Test
    fun partialQueryFailure_neverDowngradesCachedProToFree() {
        assertEquals(
            BillingQueryDecision.KEEP_CACHED,
            resolveBillingQueryDecision(
                subsOk = true,
                inAppOk = false,
                hasAcknowledgedPro = false,
                hasPendingPurchase = false,
            ),
        )
        assertEquals(
            BillingQueryDecision.KEEP_CACHED,
            resolveBillingQueryDecision(
                subsOk = false,
                inAppOk = false,
                hasAcknowledgedPro = false,
                hasPendingPurchase = false,
            ),
        )
    }

    @Test
    fun pendingPurchase_doesNotOverwriteCachedEntitlement() {
        assertEquals(
            BillingQueryDecision.PENDING_ONLY,
            resolveBillingQueryDecision(
                subsOk = true,
                inAppOk = true,
                hasAcknowledgedPro = false,
                hasPendingPurchase = true,
            ),
        )
    }

    @Test
    fun fullSuccessWithoutActiveOrPending_revokesToFreeAndAcknowledgedActivatesPro() {
        assertEquals(
            BillingQueryDecision.REVOKE_TO_FREE,
            resolveBillingQueryDecision(
                subsOk = true,
                inAppOk = true,
                hasAcknowledgedPro = false,
                hasPendingPurchase = false,
            ),
        )
        assertEquals(
            BillingQueryDecision.ACTIVATE_PRO,
            resolveBillingQueryDecision(
                subsOk = true,
                inAppOk = false,
                hasAcknowledgedPro = true,
                hasPendingPurchase = false,
            ),
        )
    }
}
