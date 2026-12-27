package io.appfactory.chromatruelab.platform

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class PlatformEntitlementRepository(
    context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    dataStore: DataStore<Preferences>? = null,
    private val delegate: LocalPreviewEntitlementRepository =
        LocalPreviewEntitlementRepository(context, scope, dataStore),
) : EntitlementRepository by delegate
