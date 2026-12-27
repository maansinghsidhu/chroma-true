package io.appfactory.chromatruelab

import android.content.Context
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import io.appfactory.chromatruelab.data.local.ChromaDatabase
import io.appfactory.chromatruelab.platform.AppTier
import io.appfactory.chromatruelab.ui.ChromaTrueApp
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
import org.junit.Assert.assertTrue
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
class AppRootUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tempFolder = TemporaryFolder()

    private var activeContainer: AppContainer? = null
    private var dataStoreScope: CoroutineScope? = null
    private var prefsStore: DataStore<Preferences>? = null
    private var entitlementStore: DataStore<Preferences>? = null

    private fun createContainer(context: Context): AppContainer = AppContainer(
        context = context,
        customPreferencesDataStore = prefsStore,
        customEntitlementDataStore = entitlementStore,
    ).also { activeContainer = it }

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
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
        resetContainerState(context, waitForRoomSettle = false)
    }

    @After
    fun tearDown() {
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.DESTROYED)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        activeContainer?.close()
        activeContainer = null
        val context = ApplicationProvider.getApplicationContext<Context>()
        resetContainerState(context, waitForRoomSettle = true)
        dataStoreScope?.cancel()
        dataStoreScope = null
        prefsStore = null
        entitlementStore = null
        ChromaDatabase.closeAndReset()
    }

    private fun resetContainerState(
        context: Context,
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
                            // Allow cancelled Room/arch_disk_io Flow queries from destroyed Activity to settle
                            delay(120L)
                        }
                    }
                    if (container.accountAuthRepository.capabilities.isSignInSupported) {
                        container.accountAuthRepository.signOut()
                    }
                } finally {
                    container.close()
                }
            }
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun studio_initialRenderAndFreeTierFlow() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = createContainer(context)
        composeRule.setContent {
            ChromaTrueApp(container = container)
        }

        composeRule.onNodeWithText("Studio").assertIsDisplayed()
        composeRule.onNodeWithText("Optical Reference & Photo Bench").assertIsDisplayed()
        composeRule.onNodeWithText("AUTO AWB").assertIsDisplayed()
        composeRule.onNodeWithText("White Cal").assertIsDisplayed()
        composeRule.onNodeWithText("Save").assertIsDisplayed()
        composeRule.onNodeWithText("Inspect").assertIsDisplayed()

        composeRule.onNodeWithText("RAL 6003 Olive").performScrollTo().performClick()
        composeRule.onNodeWithText("#424632", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText("White Cal").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("D65 CAL", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("D65 CAL", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText("Surface AI").performScrollTo().performClick()
        composeRule.onNodeWithText("Preview Pro").performScrollTo().performClick()
        composeRule.onNodeWithText("ChromaTrue Pro Studio").assertIsDisplayed()
        composeRule.onNodeWithTag("pro_sheet_view_plans_button").assertIsDisplayed()
        composeRule.onNodeWithText("Continue with Free Tier").assertIsDisplayed()

        // ModalBottomSheet uses a secondary Dialog window; trigger its wired button semantics action in Robolectric
        composeRule.onNodeWithTag("pro_sheet_view_plans_button").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Free vs. Pro Studio").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Free vs. Pro Studio").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Inspector").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Inspector").performClick()
        composeRule.onNodeWithText("Preview Pro Multi-Light Cards").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Boards").performClick()
        composeRule.onNodeWithText("Preview Pro Export Studio").assertIsDisplayed()
    }

    @Test
    fun proTierUnlock_unlocksSurfaceAiMultiLightAndExports() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = createContainer(context)
        composeRule.setContent {
            ChromaTrueApp(container = container)
        }

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithTag("settings_developer_preview_toggle").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithTag("developer_pro_preview_switch").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("developer_pro_preview_switch").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("◆ PRO ACTIVE").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("◆ PRO ACTIVE").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Manage Plan & Features").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Inspector").performClick()
        composeRule.onNodeWithText("Lock Light A").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Lock Light B").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Lock Light A").performClick()
        composeRule.onNodeWithText("Lock Light B").performClick()
        composeRule.onNodeWithText("Save Multi-Light Card").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Boards").performClick()
        composeRule.onNodeWithText("SVG Board").assertIsDisplayed()
        composeRule.onNodeWithText("CSS & Color.kt").assertIsDisplayed()
        composeRule.onNodeWithText("Adobe ASE").assertIsDisplayed()
        composeRule.onNodeWithText("Printable PDF").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w900dp-h700dp-xxhdpi")
    fun darkTheme_wideLayout_andAccessibilitySemantics() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = createContainer(context)
        composeRule.setContent {
            ChromaTrueTheme(darkTheme = true) {
                ChromaTrueApp(
                    container = container,
                    widthSizeClass = WindowWidthSizeClass.Expanded,
                )
            }
        }

        composeRule.onNodeWithContentDescription("Speak color name aloud").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Sample aperture Standard 5×5").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Inspect photo from gallery").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xxhdpi", fontScale = 1.5f)
    fun compactHighFontScale_scrollsActionsAndSavesToBoards() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = createContainer(context)
        composeRule.setContent {
            ChromaTrueApp(container = container)
        }

        composeRule.onNodeWithText("White Cal").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Save").performScrollTo().performClick()
        composeRule.onNodeWithText("Inspect").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Boards").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Saved Swatches (1)").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Saved Swatches (1)").assertIsDisplayed()
    }

    @Test
    fun accountSection_matchesFlavorCapabilitiesWithoutDeadControls() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = createContainer(context)
        composeRule.setContent {
            ChromaTrueApp(container = container)
        }

        if (!container.accountAuthRepository.capabilities.isSignInSupported) {
            composeRule.onNodeWithText("Settings").performClick()
            composeRule.onNodeWithText("100% Offline & Air-Gapped").performScrollTo().assertIsDisplayed()
            assertTrue(composeRule.onAllNodesWithText("Connect").fetchSemanticsNodes().isEmpty())
            assertTrue(composeRule.onAllNodesWithText("Sign Out").fetchSemanticsNodes().isEmpty())
            assertTrue(composeRule.onAllNodesWithTag("settings_sign_in_cta").fetchSemanticsNodes().isEmpty())

            composeRule.onNodeWithText("Boards").performClick()
            composeRule.onNodeWithText("On-Device Room Vault").assertIsDisplayed()
            assertTrue(composeRule.onAllNodesWithText("Connect").fetchSemanticsNodes().isEmpty())
            assertTrue(composeRule.onAllNodesWithText("Sign Out").fetchSemanticsNodes().isEmpty())
        } else {
            composeRule.onNodeWithText("Settings").performClick()
            composeRule.onNodeWithText("Account & Cloud Sync").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("settings_sign_in_cta").performScrollTo().assertIsDisplayed()

            composeRule.onNodeWithText("Boards").performClick()
            composeRule.onNodeWithText("Cloud Swatch Backup").assertIsDisplayed()
            composeRule.onNodeWithText("Sign In").assertIsDisplayed()
        }
    }

    @Test
    fun studio_resistorAndProSurfaceAi_renderAndExtract() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = createContainer(context)
        runBlocking { container.entitlementRepository.setPreviewTier(AppTier.PRO) }
        composeRule.setContent {
            ChromaTrueApp(container = container)
        }

        composeRule.onNodeWithText("Resistor & Wire").performScrollTo().performClick()
        composeRule
            .onNodeWithText("Align 4 resistor bands", substring = true)
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithText("Surface AI").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Isolate").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Isolate").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithText("Glare/Shadow Rejected", substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithText("Glare/Shadow Rejected", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
    }
}
