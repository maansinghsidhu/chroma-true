package io.appfactory.chromatruelab

import android.content.Context
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import io.appfactory.chromatruelab.data.local.ChromaDatabase
import io.appfactory.chromatruelab.data.local.SwatchEntity
import io.appfactory.chromatruelab.platform.AccountState
import io.appfactory.chromatruelab.platform.AppTier
import io.appfactory.chromatruelab.platform.AuthProvider
import io.appfactory.chromatruelab.platform.BillingPlan
import io.appfactory.chromatruelab.platform.DistributionInfo
import io.appfactory.chromatruelab.ui.screens.auth.AuthMode
import io.appfactory.chromatruelab.ui.screens.auth.AuthScreen
import io.appfactory.chromatruelab.ui.screens.auth.AuthViewModel
import io.appfactory.chromatruelab.ui.screens.settings.SettingsScreen
import io.appfactory.chromatruelab.ui.screens.settings.SettingsViewModel
import io.appfactory.chromatruelab.ui.screens.subscription.SubscriptionScreen
import io.appfactory.chromatruelab.ui.screens.subscription.SubscriptionViewModel
import io.appfactory.chromatruelab.ui.theme.ChromaTrueTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AuthSyncAndSubscriptionTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private var activeContainer: AppContainer? = null
    private var dataStoreScope: CoroutineScope? = null
    private var prefsStore: DataStore<Preferences>? = null
    private var entitlementStore: DataStore<Preferences>? = null

    private fun createContainer(): AppContainer = AppContainer(
        context = context,
        customPreferencesDataStore = prefsStore,
        customEntitlementDataStore = entitlementStore,
    ).also { activeContainer = it }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ChromaDatabase.closeAndReset()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { dataStoreScope = it }
        prefsStore =
            PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { File(tempFolder.root, "chroma_preferences.preferences_pb") },
            )
        entitlementStore =
            PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { File(tempFolder.root, "entitlements.preferences_pb") },
            )
        resetSharedState(
            context = context,
            prefsStore = prefsStore,
            entitlementStore = entitlementStore,
            waitForRoomSettle = false,
        )
    }

    @After
    fun tearDown() {
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.DESTROYED)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        activeContainer?.close()
        activeContainer = null
        resetSharedState(
            context = context,
            prefsStore = prefsStore,
            entitlementStore = entitlementStore,
            waitForRoomSettle = true,
        )
        dataStoreScope?.cancel()
        dataStoreScope = null
        prefsStore = null
        entitlementStore = null
        ChromaDatabase.closeAndReset()
    }

    @Test
    fun authViewModel_validatesFormsTogglesVisibilityAndResetsPassword() = runBlocking {
        withTimeout(60_000L) {
            val events = mutableListOf<String>()
            val fakeAuth = FakeAccountAuthRepository(events = events)
            val fakeSync = FakeCloudSyncRepository(events = events)
            val container = createContainer().apply { installFakeAuthAndSync(fakeAuth, fakeSync) }
            val store = ViewModelStore()
            try {
                val vm = ViewModelProvider(store, AuthViewModel.Factory(container))[AuthViewModel::class.java]

                vm.updateEmail("invalid-email")
                vm.updatePassword("secret123")
                vm.submitEmailForm()
                assertEquals("Please enter a valid email address.", vm.uiState.value.errorMessage)

                vm.updateEmail("alice@example.com")
                vm.updatePassword("")
                vm.submitEmailForm()
                assertEquals("Please enter your password.", vm.uiState.value.errorMessage)

                vm.switchSignInOrCreate(createAccount = true)
                vm.updatePassword("12345")
                vm.submitEmailForm()
                assertEquals("Password must be at least 6 characters.", vm.uiState.value.errorMessage)

                assertFalse(vm.uiState.value.isPasswordVisible)
                vm.togglePasswordVisibility()
                assertTrue(vm.uiState.value.isPasswordVisible)
                vm.togglePasswordVisibility()
                assertFalse(vm.uiState.value.isPasswordVisible)

                vm.updateEmail("bad-email")
                vm.sendPasswordReset()
                assertTrue(vm.uiState.value.errorMessage?.contains("Enter your email") == true)

                vm.updateEmail("alice@example.com")
                vm.sendPasswordReset()
                awaitTestCondition { vm.uiState.value.infoMessage != null }
                assertEquals("alice@example.com", fakeAuth.lastResetEmail)
                assertEquals("Password reset instructions sent to alice@example.com.", vm.uiState.value.infoMessage)
                assertTrue(events.contains("sendPasswordReset"))
            } finally {
                store.clear()
                Shadows.shadowOf(Looper.getMainLooper()).idle()
            }
        }
    }

    @Test
    fun authViewModel_completesSignInAndCreateAccountWithCloudSync() = runBlocking {
        withTimeout(60_000L) {
            val events = mutableListOf<String>()
            val fakeAuth = FakeAccountAuthRepository(events = events)
            val fakeSync = FakeCloudSyncRepository(events = events)
            val container = createContainer().apply { installFakeAuthAndSync(fakeAuth, fakeSync) }
            val store = ViewModelStore()
            try {
                val vm = ViewModelProvider(store, AuthViewModel.Factory(container))[AuthViewModel::class.java]

                vm.updateEmail("alice@example.com")
                vm.updatePassword("secret123")
                vm.submitEmailForm()
                awaitTestCondition { vm.uiState.value.authCompleted }
                assertEquals("", vm.uiState.value.password)
                assertEquals(listOf("uid-email"), fakeSync.syncedUids)

                vm.consumeCompletion()
                assertFalse(vm.uiState.value.authCompleted)

                vm.switchSignInOrCreate(createAccount = true)
                vm.updateDisplayName("Alice Studio")
                vm.updateEmail("new@example.com")
                vm.updatePassword("chroma123")
                vm.submitEmailForm()
                awaitTestCondition { vm.uiState.value.authCompleted }
                assertEquals(Triple("Alice Studio", "new@example.com", "chroma123"), fakeAuth.lastCreatedAccount)
                assertEquals(listOf("uid-email", "uid-created"), fakeSync.syncedUids)
            } finally {
                store.clear()
                Shadows.shadowOf(Looper.getMainLooper()).idle()
            }
        }
    }

    @Test
    fun authViewModel_reauthDeletesCloudDataOnlyAfterReauthSucceeds() = runBlocking {
        withTimeout(60_000L) {
            val events = mutableListOf<String>()
            val initialUser =
                AccountState.SignedIn(
                    uid = "uid-alice",
                    displayName = "Alice",
                    email = "alice@example.com",
                    provider = AuthProvider.EMAIL_FIREBASE,
                )
            val fakeAuth =
                FakeAccountAuthRepository(initialState = initialUser, events = events).apply {
                    requiresRecentLogin = true
                }
            val fakeSync = FakeCloudSyncRepository(events = events)
            val container = createContainer().apply { installFakeAuthAndSync(fakeAuth, fakeSync) }
            val store = ViewModelStore()
            try {
                val settingsVm =
                    ViewModelProvider(store, SettingsViewModel.Factory(context, container))[
                        SettingsViewModel::class.java,
                    ]
                val authVm = ViewModelProvider(store, AuthViewModel.Factory(container))[AuthViewModel::class.java]

                var reauthRequested: Pair<AuthProvider, String>? = null
                settingsVm.deleteAccount { provider, email -> reauthRequested = provider to email }
                awaitTestCondition { reauthRequested != null }
                assertEquals(AuthProvider.EMAIL_FIREBASE to "alice@example.com", reauthRequested)
                assertTrue(fakeSync.deletedUids.isEmpty())

                authVm.configureMode(AuthMode.REAUTH, "alice@example.com", AuthProvider.EMAIL_FIREBASE)
                fakeAuth.reauthError = IllegalStateException("Incorrect password.")
                authVm.updatePassword("wrong-pass")
                authVm.submitEmailForm()
                awaitTestCondition { authVm.uiState.value.errorMessage == "Incorrect password." }
                assertFalse(authVm.uiState.value.accountDeletedAfterReauth)
                assertTrue(fakeSync.deletedUids.isEmpty())

                fakeAuth.reauthError = null
                authVm.updatePassword("correct-pass")
                authVm.submitEmailForm()
                awaitTestCondition { authVm.uiState.value.accountDeletedAfterReauth }

                assertEquals(listOf("uid-alice"), fakeSync.deletedUids)
                assertEquals(AccountState.SignedOut, fakeAuth.accountState.value)
                assertEquals(1, fakeSync.resetCount)
                val reauthIdx = events.indexOf("reauthenticateWithEmail")
                val beforeDeleteIdx = events.indexOf("deleteAccount:beforeAuthDelete")
                val cloudDeleteIdx = events.indexOf("deleteUserCloudData:uid-alice")
                assertTrue(reauthIdx >= 0 && beforeDeleteIdx > reauthIdx && cloudDeleteIdx > beforeDeleteIdx)
            } finally {
                store.clear()
                Shadows.shadowOf(Looper.getMainLooper()).idle()
            }
        }
    }

    @Test
    fun settingsViewModel_handlesLogoutDeleteRoutingAndCacheClear() = runBlocking {
        withTimeout(60_000L) {
            val events = mutableListOf<String>()
            val initialUser =
                AccountState.SignedIn(
                    uid = "uid-alice",
                    displayName = "Alice",
                    email = "alice@example.com",
                    provider = AuthProvider.EMAIL_FIREBASE,
                )
            val fakeAuth = FakeAccountAuthRepository(initialState = initialUser, events = events)
            val fakeSync = FakeCloudSyncRepository(events = events)
            val container = createContainer().apply { installFakeAuthAndSync(fakeAuth, fakeSync) }
            val store = ViewModelStore()
            try {
                val vm =
                    ViewModelProvider(store, SettingsViewModel.Factory(context, container))[
                        SettingsViewModel::class.java,
                    ]

                vm.signOut()
                awaitTestCondition { fakeAuth.accountState.value == AccountState.SignedOut && fakeSync.resetCount == 1 }
                assertEquals("Signed out. Your local swatches remain safe on device.", vm.uiState.value.statusMessage)

                fakeAuth.signInWithEmail("alice@example.com", "chroma123")
                vm.deleteAccount { _, _ -> fail("Should not require recent login when reauth is not needed") }
                awaitTestCondition {
                    fakeAuth.accountState.value == AccountState.SignedOut && fakeSync.deletedUids.size == 1
                }
                assertEquals(listOf("uid-email"), fakeSync.deletedUids)
                assertEquals("Cloud account deleted. Returned to offline mode.", vm.uiState.value.statusMessage)

                container.swatchDao.insertSwatch(
                    SwatchEntity(
                        label = "Keep Me",
                        plainName = "Olive",
                        calibratedArgb = 0xFF4B573E.toInt(),
                        rawArgb = 0xFF4B573E.toInt(),
                        hex = "#4B573E",
                        labL = 35.0,
                        labA = -7.0,
                        labB = 11.0,
                        ralCode = "RAL 6003",
                        ralName = "Olive",
                        deltaE = 0.2,
                        cctKelvin = 6500,
                        isCalibrated = false,
                        createdAtMs = 1_000L,
                    ),
                )
                val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val tempExport = File(exportsDir, "board.svg").apply { writeBytes(ByteArray(2048) { 1 }) }
                val tempPhoto =
                    File(context.filesDir, "studio_session_photo.png.tmp").apply {
                        writeBytes(ByteArray(1024))
                    }
                vm.clearStatus()

                vm.clearTemporaryCache()
                awaitTestCondition { vm.uiState.value.statusMessage?.contains("Cleared") == true }
                assertFalse(tempExport.exists())
                assertFalse(tempPhoto.exists())
                assertEquals(1, container.swatchDao.getAllSwatchesSync().size)
            } finally {
                store.clear()
                Shadows.shadowOf(Looper.getMainLooper()).idle()
            }
        }
    }

    @Test
    fun subscriptionViewModel_selectsAllPlansAndRestoresPurchases() = runBlocking {
        withTimeout(60_000L) {
            val container = createContainer()
            val store = ViewModelStore()
            try {
                val vm =
                    ViewModelProvider(store, SubscriptionViewModel.Factory(container))[
                        SubscriptionViewModel::class.java,
                    ]
                assertEquals(BillingPlan.YEARLY, vm.uiState.value.selectedPlan)

                vm.selectPlan(BillingPlan.MONTHLY)
                assertEquals(BillingPlan.MONTHLY, vm.uiState.value.selectedPlan)

                vm.selectPlan(BillingPlan.LIFETIME)
                assertEquals(BillingPlan.LIFETIME, vm.uiState.value.selectedPlan)

                vm.selectPlan(BillingPlan.YEARLY)
                assertEquals(BillingPlan.YEARLY, vm.uiState.value.selectedPlan)

                vm.restorePurchases()
                awaitTestCondition { vm.uiState.value.statusMessage != null && !vm.uiState.value.isProcessing }
                assertEquals("Checked Google Play purchases — currently on Free Plan.", vm.uiState.value.statusMessage)

                vm.clearStatus()
                assertNull(vm.uiState.value.statusMessage)

                container.entitlementRepository.setPreviewTier(AppTier.PRO)
                vm.restorePurchases()
                awaitTestCondition { vm.uiState.value.statusMessage == "Pro Studio access restored." }
                assertEquals(AppTier.PRO, vm.uiState.value.tier)
            } finally {
                store.clear()
                Shadows.shadowOf(Looper.getMainLooper()).idle()
            }
        }
    }

    @Test
    fun authAndSubscriptionScreens_renderWithoutRawDeveloperStrings() {
        val container = createContainer()
        val store = ViewModelStore()
        try {
            val authVm = ViewModelProvider(store, AuthViewModel.Factory(container))[AuthViewModel::class.java]
            val subVm =
                ViewModelProvider(store, SubscriptionViewModel.Factory(container))[
                    SubscriptionViewModel::class.java,
                ]

            composeRule.setContent {
                var showPlans by remember { mutableStateOf(false) }
                ChromaTrueTheme {
                    if (!showPlans) {
                        AuthScreen(
                            viewModel = authVm,
                            onContinueOffline = { showPlans = true },
                            onAuthSucceeded = {},
                            onAccountDeletedAfterReauth = {},
                        )
                    } else {
                        SubscriptionScreen(viewModel = subVm, onBack = { showPlans = false })
                    }
                }
            }

            composeRule.onNodeWithText("Sync Your Color Vault").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Continue with Google").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Sign In with Email").performScrollTo().assertIsDisplayed()
            assertNoRawDeveloperStrings(composeRule)

            composeRule.onNodeWithTag("auth_continue_offline").performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 3_000) {
                composeRule.onAllNodesWithText("ChromaTrue Plans").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Free vs. Pro Studio").performScrollTo().assertIsDisplayed()
            if (DistributionInfo.IS_FOSS) {
                composeRule.onNodeWithText("100% Open Source & Air-Gapped").performScrollTo().assertIsDisplayed()
            } else {
                composeRule.onNodeWithText("Choose Your Pro Studio Plan").performScrollTo().assertIsDisplayed()
                composeRule.onNodeWithTag("subscription_restore_button").performScrollTo().assertIsDisplayed()
            }
            assertNoRawDeveloperStrings(composeRule)
        } finally {
            store.clear()
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xxhdpi", fontScale = 1.5f)
    fun settingsScreen_highFontScale_rendersWithoutRawDeveloperStrings() {
        val container = createContainer()
        val store = ViewModelStore()
        try {
            val settingsVm =
                ViewModelProvider(store, SettingsViewModel.Factory(context, container))[
                    SettingsViewModel::class.java,
                ]

            composeRule.setContent {
                val snackbarHostState = remember { SnackbarHostState() }
                ChromaTrueTheme {
                    Scaffold(snackbarHost = { SnackbarHost(hostState = snackbarHostState) }) { innerPadding ->
                        SettingsScreen(
                            viewModel = settingsVm,
                            snackbarHostState = snackbarHostState,
                            modifier = Modifier.padding(innerPadding),
                        )
                    }
                }
            }

            composeRule.onNodeWithText("Subscription & Plan").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("App & Optical Preferences").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Data & Privacy").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("settings_developer_preview_toggle").performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 3_000) {
                composeRule.onAllNodesWithTag("developer_pro_preview_switch").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("developer_pro_preview_switch").performScrollTo().assertIsDisplayed()
            assertNoRawDeveloperStrings(composeRule)
        } finally {
            store.clear()
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
    }
}

private fun resetSharedState(
    context: Context,
    prefsStore: DataStore<Preferences>?,
    entitlementStore: DataStore<Preferences>?,
    waitForRoomSettle: Boolean,
) {
    runBlocking {
        withTimeout(45_000L) {
            val container =
                AppContainer(
                    context = context,
                    customPreferencesDataStore = prefsStore,
                    customEntitlementDataStore = entitlementStore,
                )
            try {
                if (waitForRoomSettle) {
                    withContext(Dispatchers.IO) {
                        delay(120L)
                    }
                }
                if (container.accountAuthRepository.capabilities.isSignInSupported) {
                    container.accountAuthRepository.signOut()
                    container.cloudSyncRepository.resetLocalSyncMetadata()
                }
            } finally {
                container.close()
            }
        }
    }
    Shadows.shadowOf(Looper.getMainLooper()).idle()
}

private fun assertNoRawDeveloperStrings(composeRule: ComposeTestRule) {
    listOf("BILLING_ENABLED", "DEFAULT_FREE", "LOCAL_PREVIEW_UNLOCK").forEach { forbidden ->
        assertTrue(
            "Forbidden developer string '$forbidden' appeared on screen",
            composeRule.onAllNodesWithText(forbidden, substring = true).fetchSemanticsNodes().isEmpty(),
        )
    }
}

private suspend fun awaitTestCondition(
    timeoutMs: Long = 5_000L,
    condition: suspend () -> Boolean,
) {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < deadline) {
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        if (condition()) return
        delay(20L)
    }
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertTrue("Timed out after ${timeoutMs}ms waiting for condition", condition())
}
