package io.appfactory.chromatruelab.platform

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class PlatformEntitlementRepository(
    context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val delegate: LocalPreviewEntitlementRepository = LocalPreviewEntitlementRepository(context, scope),
) : EntitlementRepository by delegate
