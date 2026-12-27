package io.appfactory.chromatruelab

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import io.appfactory.chromatruelab.data.local.ChromaDatabase
import io.appfactory.chromatruelab.data.local.MultiLightComparisonEntity
import io.appfactory.chromatruelab.data.local.ProjectBoardEntity
import io.appfactory.chromatruelab.data.local.SwatchEntity
import io.appfactory.chromatruelab.data.preferences.ChromaPreferencesRepository
import io.appfactory.chromatruelab.data.preferences.ChromaUserSettings
import io.appfactory.chromatruelab.domain.export.ExportStudioEngine
import io.appfactory.chromatruelab.domain.export.ExportSwatchItem
import io.appfactory.chromatruelab.domain.model.ApertureSize
import io.appfactory.chromatruelab.domain.model.AppThemeMode
import io.appfactory.chromatruelab.domain.model.ColorCatalogSource
import io.appfactory.chromatruelab.domain.model.DaltonizationMode
import io.appfactory.chromatruelab.domain.model.LabColor
import io.appfactory.chromatruelab.domain.model.ReticleMode
import io.appfactory.chromatruelab.domain.model.WhiteBalanceCalibration
import io.appfactory.chromatruelab.platform.AccountState
import io.appfactory.chromatruelab.platform.AppTier
import io.appfactory.chromatruelab.platform.ChromaShareFileHelper
import io.appfactory.chromatruelab.platform.DeleteAccountResult
import io.appfactory.chromatruelab.platform.EntitlementSource
import io.appfactory.chromatruelab.platform.FlavorPlatformFactory
import io.appfactory.chromatruelab.platform.LocalPreviewEntitlementRepository
import io.appfactory.chromatruelab.platform.PdfSwatchCardPrinter
import io.appfactory.chromatruelab.ui.screens.boards.BoardsViewModel
import io.appfactory.chromatruelab.ui.screens.boards.ExportFormat
import io.appfactory.chromatruelab.ui.screens.inspector.InspectorViewModel
import io.appfactory.chromatruelab.ui.screens.settings.SettingsViewModel
import io.appfactory.chromatruelab.ui.screens.studio.StudioViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.shadows.ShadowBitmapFactory
import java.io.File

@RunWith(RobolectricTestRunner::class)
class PersistenceAndEntitlementTest {
    private lateinit var context: Context
    private lateinit var database: ChromaDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ChromaDatabase.closeAndReset()
        resetSharedDataStores()
        database =
            Room
                .inMemoryDatabaseBuilder(context, ChromaDatabase::class.java)
                .allowMainThreadQueries()
                .build()
    }

    @After
    fun tearDown() {
        database.close()
        resetSharedDataStores()
        ChromaDatabase.closeAndReset()
    }

    private fun resetSharedDataStores() {
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        val resetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            runBlocking(Dispatchers.IO) {
                withTimeout(10_000L) {
                    val entitlement = LocalPreviewEntitlementRepository(context, scope = resetScope)
                    entitlement.setPreviewTier(AppTier.FREE)
                    val prefs = ChromaPreferencesRepository(context)
                    prefs.updateSettings { ChromaUserSettings() }
                    prefs.clearCalibration()
                    val telemetry = FlavorPlatformFactory.createTelemetryHook(context)
                    FlavorPlatformFactory.createAuthRepository(context, telemetry, resetScope).signOut()
                }
            }
        } finally {
            resetScope.cancel()
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun roomDao_crudSearchPinningAndBoardComparisonLifecycle() = runTest {
        val swatchDao = database.swatchDao()
        val ids =
            (1..5).map { idx ->
                swatchDao.insertSwatch(
                    SwatchEntity(
                        label = "Olive $idx",
                        plainName = "Olive Green",
                        calibratedArgb = 0xFF4B573E.toInt(),
                        rawArgb = 0xFF4B573E.toInt(),
                        hex = "#4B573E",
                        labL = 35.0,
                        labA = -7.0,
                        labB = 11.0,
                        ralCode = "RAL 600$idx",
                        ralName = "Green $idx",
                        deltaE = 0.2,
                        cctKelvin = 6500,
                        isCalibrated = false,
                        pinnedOnWidget = false,
                        createdAtMs = idx * 1_000L,
                    ),
                )
            }
        assertEquals(5, swatchDao.getAllSwatchesSync().size)

        val searchResults = swatchDao.searchSwatches("RAL 6003").first()
        assertEquals(1, searchResults.size)
        assertEquals("Olive 3", searchResults.first().label)

        ids.forEach { id -> swatchDao.setSwatchPinned(id, true) }
        val pinned = swatchDao.getPinnedSwatchesSync(4)
        assertEquals(4, pinned.size)

        swatchDao.deleteSwatchById(ids.first())
        assertEquals(4, swatchDao.getAllSwatchesSync().size)

        val boardDao = database.boardDao()
        val boardId =
            boardDao.insertBoard(
                ProjectBoardEntity(
                    name = "Kitchen Trim",
                    description = "Daylight wall palette",
                    paletteHexesCsv = "#4B573E,#EDE8DC",
                    createdAtMs = 5_000L,
                ),
            )
        assertEquals(1, boardDao.observeBoards().first().size)
        swatchDao.updateSwatch(swatchDao.getAllSwatchesSync().first().copy(boardId = boardId))
        assertEquals(1, swatchDao.getSwatchesForBoardSync(boardId).size)
        assertEquals(3, swatchDao.getUnboardedSwatchesSync().size)

        boardDao.deleteBoardById(boardId)
        assertTrue(boardDao.observeBoards().first().isEmpty())
        assertEquals(4, swatchDao.getUnboardedSwatchesSync().size)
        assertNull(swatchDao.getAllSwatchesSync().first().boardId)

        val comparisonDao = database.comparisonDao()
        val pairId =
            comparisonDao.insertComparison(
                MultiLightComparisonEntity(
                    title = "Hallway Sage",
                    lightALabel = "Daylight (6500K)",
                    lightAArgb = 0xFF6E8A72.toInt(),
                    lightACct = 6500,
                    lightBLabel = "Warm Bulb (2900K)",
                    lightBArgb = 0xFF8B7F58.toInt(),
                    lightBCct = 2900,
                    deltaE2000 = 8.4,
                    createdAtMs = 6_000L,
                ),
            )
        assertEquals(1, comparisonDao.observeComparisons().first().size)
        comparisonDao.deleteComparisonById(pairId)
        assertTrue(comparisonDao.observeComparisons().first().isEmpty())
    }

    @Test
    fun preferencesRepository_persistsCalibrationAndUserSettings() = runBlocking {
        withTimeout(10_000L) {
            val repo = ChromaPreferencesRepository(context)
            val cal =
                WhiteBalanceCalibration(
                    isCalibrated = true,
                    gainR = 0.62,
                    gainG = 1.01,
                    gainB = 1.95,
                    estimatedCctKelvin = 2950,
                    referenceHex = "#FFC68A",
                    calibratedAtEpochMs = 99_000L,
                )
            repo.saveCalibration(cal)
            val afterSave = repo.getSettingsSync()
            assertTrue(afterSave.calibration.isCalibrated)
            assertEquals(2950, afterSave.calibration.estimatedCctKelvin)
            assertEquals("#FFC68A", afterSave.calibration.referenceHex)

            repo.updateSettings { current ->
                current.copy(
                    themeMode = AppThemeMode.DARK,
                    aperture = ApertureSize.PX_64,
                    ttsAutoSpeak = true,
                    dynamicColorEnabled = true,
                    hapticsEnabled = false,
                )
            }
            val afterUpdate = repo.getSettingsSync()
            assertEquals(AppThemeMode.DARK, afterUpdate.themeMode)
            assertEquals(ApertureSize.PX_64, afterUpdate.aperture)
            assertTrue(afterUpdate.ttsAutoSpeak)
            assertTrue(afterUpdate.dynamicColorEnabled)
            assertFalse(afterUpdate.hapticsEnabled)

            repo.clearCalibration()
            val afterClear = ChromaPreferencesRepository(context).getSettingsSync()
            assertFalse(afterClear.calibration.isCalibrated)
            assertEquals(6500, afterClear.calibration.estimatedCctKelvin)
            assertEquals(AppThemeMode.DARK, afterClear.themeMode)
            assertFalse(afterClear.hapticsEnabled)
        }
    }

    @Test
    fun localPreviewEntitlementRepository_togglesAndPersistsAcrossRefresh() = runBlocking {
        val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            withTimeout(10_000L) {
                val repo = LocalPreviewEntitlementRepository(context, scope = repoScope)
                repo.refreshEntitlements()

                assertEquals(AppTier.FREE, repo.tier.value)
                assertEquals(EntitlementSource.DEFAULT_FREE, repo.source.value)

                repo.setPreviewTier(AppTier.PRO)
                assertEquals(AppTier.PRO, repo.tier.value)
                assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, repo.source.value)

                val freshRepo = LocalPreviewEntitlementRepository(context, scope = repoScope)
                freshRepo.refreshEntitlements()
                assertEquals(AppTier.PRO, freshRepo.tier.value)
                assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, freshRepo.source.value)
                val restoredPro = freshRepo.restorePurchases()
                assertTrue(restoredPro.isSuccess)
                assertEquals(AppTier.PRO, restoredPro.getOrNull())

                freshRepo.setPreviewTier(AppTier.FREE)
                freshRepo.refreshEntitlements()
                assertEquals(AppTier.FREE, freshRepo.tier.value)
                assertEquals(EntitlementSource.DEFAULT_FREE, freshRepo.source.value)
                val restoredFree = freshRepo.restorePurchases()
                assertTrue(restoredFree.isSuccess)
                assertEquals(AppTier.FREE, restoredFree.getOrNull())
            }
        } finally {
            repoScope.cancel()
        }
    }

    @Test
    fun accountAuthRepository_signsInAndOutCleanlyAcrossFlavors() = runBlocking {
        val authScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            withTimeout(10_000L) {
                val telemetry = FlavorPlatformFactory.createTelemetryHook(context)
                telemetry.initialize()
                telemetry.logScreenView("studio")
                telemetry.logColorAction("calibrate", "RAL_CLASSIC")

                val authRepo = FlavorPlatformFactory.createAuthRepository(context, telemetry, authScope)
                assertEquals(AccountState.SignedOut, authRepo.accountState.value)

                if (authRepo.capabilities.isSignInSupported) {
                    assertTrue(authRepo.capabilities.isCloudSyncSupported)
                    val result = authRepo.signInWithGoogle(context)
                    assertTrue(result.isSuccess)
                    assertTrue(authRepo.accountState.value is AccountState.SignedIn)

                    authRepo.signOut()
                    assertEquals(AccountState.SignedOut, authRepo.accountState.value)

                    val emailSignIn = authRepo.signInWithEmail("studio@chromatruelab.app", "chroma123")
                    assertTrue(emailSignIn.isSuccess)
                    assertTrue(authRepo.accountState.value is AccountState.SignedIn)

                    var beforeDeleteUid: String? = null
                    val deleteResult =
                        authRepo.deleteAccount { uid ->
                            beforeDeleteUid = uid
                            Result.success(Unit)
                        }
                    assertEquals(DeleteAccountResult.Success, deleteResult)
                    assertNotNull(beforeDeleteUid)
                    assertEquals(AccountState.SignedOut, authRepo.accountState.value)
                } else {
                    assertFalse(authRepo.capabilities.isCloudSyncSupported)
                    assertFalse(authRepo.capabilities.isEmailAuthSupported)
                    assertFalse(authRepo.capabilities.isLiveFirebaseConfigured)

                    val googleRes = authRepo.signInWithGoogle(context)
                    assertTrue(googleRes.isFailure)
                    assertEquals(AccountState.SignedOut, authRepo.accountState.value)

                    val emailRes = authRepo.signInWithEmail("studio@chromatruelab.app", "chroma123")
                    assertTrue(emailRes.isFailure)
                    assertEquals(AccountState.SignedOut, authRepo.accountState.value)

                    authRepo.signOut()
                    assertEquals(AccountState.SignedOut, authRepo.accountState.value)
                }
            }
        } finally {
            authScope.cancel()
        }
    }

    @Test
    fun migration1To2_validatesAgainstExportedRoomSchemas() {
        val helper =
            MigrationTestHelper(
                InstrumentationRegistry.getInstrumentation(),
                ChromaDatabase::class.java,
            )
        helper.createDatabase("migration_schema_test.db", 1).use { db ->
            db.execSQL("INSERT INTO project_boards VALUES (10, 'Trim', 'Desc', '#FFFFFF', 1000)")
            db.execSQL(
                "INSERT INTO swatches VALUES (1, 'Valid', 'White', -1, -1, '#FFFFFF', 100.0, 0.0, 0.0, " +
                    "'', '', 0.0, 6500, 0, 10, 0, 'D65', '', 1000)",
            )
            db.execSQL(
                "INSERT INTO swatches VALUES (2, 'Orphan', 'Gray', -1, -1, '#808080', 53.0, 0.0, 0.0, " +
                    "'', '', 0.0, 6500, 0, 999, 0, 'D65', '', 2000)",
            )
        }

        val migrated =
            helper.runMigrationsAndValidate(
                "migration_schema_test.db",
                2,
                true,
                ChromaDatabase.MIGRATION_1_2,
            )
        migrated.query("SELECT boardId FROM swatches ORDER BY id ASC").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(10L, cursor.getLong(0))
            assertTrue(cursor.moveToNext())
            assertTrue(cursor.isNull(0))
        }
        migrated.close()
    }

    @Test
    fun savedStateAndBoundedImport_preserveStateAndRejectOversizedFiles() = runBlocking {
        withTimeout(15_000L) {
            val handle = SavedStateHandle()
            val store = ViewModelStore()
            val firstContainer = AppContainer(context)
            try {
                val firstVm =
                    ViewModelProvider(store, StudioViewModel.Factory(context, firstContainer))[
                        StudioViewModel::class.java,
                    ]
                firstVm.setReticleMode(ReticleMode.SURFACE)
                firstVm.sampleBenchmarkColor(0xFF1E88E5.toInt())
            } finally {
                store.clear()
                firstContainer.close()
                Shadows.shadowOf(Looper.getMainLooper()).idle()
            }
            val manualStore = ViewModelStore()
            val recreatedStore = ViewModelStore()
            val manualContainer = AppContainer(context)
            val recreatedContainer = AppContainer(context)
            try {
                val manualVm =
                    ViewModelProvider(
                        manualStore,
                        savedStateStudioFactory(context, manualContainer, handle),
                    )[StudioViewModel::class.java]
                manualVm.setReticleMode(ReticleMode.SURFACE)
                manualVm.sampleBenchmarkColor(0xFF1E88E5.toInt())
                val recreatedVm =
                    ViewModelProvider(
                        recreatedStore,
                        savedStateStudioFactory(context, recreatedContainer, handle),
                    )[StudioViewModel::class.java]
                assertEquals(ReticleMode.SURFACE, recreatedVm.uiState.value.reticleMode)
                assertEquals("#1E88E5", recreatedVm.uiState.value.sampledColor.hex)
            } finally {
                recreatedStore.clear()
                manualStore.clear()
                recreatedContainer.close()
                manualContainer.close()
                Shadows.shadowOf(Looper.getMainLooper()).idle()
            }

            val tinyFile = File(context.cacheDir, "tiny.json").apply { writeText("""{"swatches":[]}""") }
            val tinyRead = ChromaShareFileHelper.readBoundedUtf8Text(context, Uri.fromFile(tinyFile), maxBytes = 64)
            assertTrue(tinyRead.isSuccess)

            val hugeFile =
                File(context.cacheDir, "huge.json").apply {
                    writeBytes(ByteArray(128) { 'a'.code.toByte() })
                }
            val hugeRead = ChromaShareFileHelper.readBoundedUtf8Text(context, Uri.fromFile(hugeFile), maxBytes = 32)
            assertTrue(hugeRead.isFailure)
        }
    }

    @Test
    fun settingsImportAndBitmapDecode_sanitizeFieldsAndHandleCorruptData() = runBlocking {
        withTimeout(15_000L) {
            val container = AppContainer(context)
            val store = ViewModelStore()
            try {
                val settingsVm =
                    ViewModelProvider(store, SettingsViewModel.Factory(context, container))[
                        SettingsViewModel::class.java,
                    ]
                val overlongCode = "RAL-".repeat(20)
                val overlongName = "Long Paint Name ".repeat(10)
                val json =
                    ExportStudioEngine.toBackupJson(
                        swatches =
                        listOf(
                            ExportSwatchItem(
                                name = "Trim Sage",
                                hex = "#6E8A72",
                                argb = 0,
                                ralCode = overlongCode,
                                ralName = overlongName,
                                deltaE = 1.1,
                                lab = LabColor(54.0, -10.0, 9.0),
                            ),
                        ),
                        boardName = "Import Test",
                    )
                val validJsonFile = File(context.cacheDir, "backup_valid.json").apply { writeText(json) }
                settingsVm.importJsonBackup(Uri.fromFile(validJsonFile))

                awaitMainAndIoCondition { container.swatchDao.getAllSwatchesSync().isNotEmpty() }
                val imported = container.swatchDao.getAllSwatchesSync()
                assertEquals(1, imported.size)
                assertTrue(imported.first().ralCode.length <= 32)
                assertTrue(imported.first().ralName.length <= 64)
                assertTrue((imported.first().calibratedArgb ushr 24) == 0xFF)
            } finally {
                store.clear()
                container.close()
                Shadows.shadowOf(Looper.getMainLooper()).idle()
            }

            val pngFile = File(context.cacheDir, "sample.png")
            val srcBitmap =
                Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).apply {
                    eraseColor(0xFF4B573E.toInt())
                }
            pngFile.outputStream().use { srcBitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            srcBitmap.recycle()

            val decoded = ChromaShareFileHelper.decodeOrientedBitmap(context, Uri.fromFile(pngFile))
            assertNotNull(decoded)
            decoded?.recycle()

            val missingImg = File(context.cacheDir, "missing.png")
            assertNull(ChromaShareFileHelper.decodeOrientedBitmap(context, Uri.fromFile(missingImg)))

            val corruptImg = File(context.cacheDir, "corrupt.png").apply { writeText("not-an-image") }
            ShadowBitmapFactory.setAllowInvalidImageData(false)
            try {
                assertNull(ChromaShareFileHelper.decodeOrientedBitmap(context, Uri.fromFile(corruptImg)))
            } finally {
                ShadowBitmapFactory.reset()
            }
        }
    }

    @Test
    fun boardsViewModelAndPdfPrinter_evictExtraPinsAndCreateFromUnboarded() = runBlocking {
        withTimeout(15_000L) {
            val container = AppContainer(context)
            val store = ViewModelStore()
            try {
                val boardsVm =
                    ViewModelProvider(store, BoardsViewModel.Factory(context, container))[BoardsViewModel::class.java]
                repeat(5) { idx ->
                    container.swatchDao.insertSwatch(
                        SwatchEntity(
                            label = "Pin $idx",
                            plainName = "Olive",
                            calibratedArgb = 0xFF4B573E.toInt(),
                            rawArgb = 0xFF4B573E.toInt(),
                            hex = "#4B573$idx",
                            labL = 35.0,
                            labA = -7.0,
                            labB = 11.0,
                            ralCode = "RAL 6003",
                            ralName = "Olive",
                            deltaE = 0.2,
                            cctKelvin = 6500,
                            isCalibrated = false,
                            createdAtMs = (idx + 1) * 1_000L,
                        ),
                    )
                }
                container.swatchDao.getAllSwatchesSync().forEachIndexed { idx, sw ->
                    boardsVm.toggleWidgetPin(sw)
                    val expectedPins = minOf(idx + 1, 4)
                    awaitMainAndIoCondition {
                        val pinned = container.swatchDao.getPinnedSwatchesSync(10)
                        pinned.any { it.id == sw.id } && pinned.size == expectedPins
                    }
                }
                assertEquals(4, container.swatchDao.getPinnedSwatchesSync(10).size)

                boardsVm.onSearchQueryChanged("NoMatchingHexXYZ")
                boardsVm.createBoardFromLatest("Full Search Test", "Desc")
                awaitMainAndIoCondition { container.boardDao.observeBoards().first().isNotEmpty() }
                val boards = container.boardDao.observeBoards().first()
                assertEquals(1, boards.size)
                assertTrue(boards.first().paletteHexesCsv.contains("#4B573"))

                val previewBitmap = Bitmap.createBitmap(595, 842, Bitmap.Config.ARGB_8888)
                val exportItems =
                    listOf(
                        ExportSwatchItem(
                            name = "Sage",
                            hex = "#6E8A72",
                            argb = 0xFF6E8A72.toInt(),
                            lab = LabColor(54.0, -10.0, 9.0),
                        ),
                    )
                PdfSwatchCardPrinter.drawBoardPage(Canvas(previewBitmap), "Trim Board", exportItems)
                previewBitmap.recycle()

                container.entitlementRepository.setPreviewTier(AppTier.PRO)
                awaitMainAndIoCondition { boardsVm.uiState.value.tier == AppTier.PRO }
                boardsVm.exportSwatches(ExportFormat.PDF_PRINT, boards.first())
                awaitMainAndIoCondition { boardsVm.uiState.value.statusMessage != null }
            } finally {
                store.clear()
                container.close()
                Shadows.shadowOf(Looper.getMainLooper()).idle()
            }
        }
    }

    @Test
    fun studioAndInspectorViewModels_preserveCvdAndComparePairs() = runBlocking {
        withTimeout(15_000L) {
            val container = AppContainer(context)
            val store = ViewModelStore()
            try {
                val studioVm =
                    ViewModelProvider(store, StudioViewModel.Factory(context, container))[StudioViewModel::class.java]
                val inspectorVm =
                    ViewModelProvider(store, InspectorViewModel.Factory(container))[InspectorViewModel::class.java]

                container.preferencesRepository.updateSettings {
                    it.copy(daltonizationMode = DaltonizationMode.PROTANOPIA)
                }
                studioVm.applyQuickLaunchMode("color_blind_eye")
                awaitMainAndIoCondition { container.preferencesRepository.getSettingsSync().ttsAutoSpeak }
                assertEquals(
                    DaltonizationMode.PROTANOPIA,
                    container.preferencesRepository.getSettingsSync().daltonizationMode,
                )

                inspectorVm.setSourceFilter(ColorCatalogSource.CSS_WEB)
                awaitMainAndIoCondition {
                    val filtered = inspectorVm.uiState.value.filteredMatches
                    filtered.isNotEmpty() && filtered.all { it.entry.source == ColorCatalogSource.CSS_WEB }
                }
                assertTrue(
                    inspectorVm.uiState.value.filteredMatches.all { it.entry.source == ColorCatalogSource.CSS_WEB },
                )
                container.entitlementRepository.setPreviewTier(AppTier.PRO)
                awaitMainAndIoCondition { inspectorVm.uiState.value.tier == AppTier.PRO }
                inspectorVm.lockLight(true)
                inspectorVm.lockLight(false)
                inspectorVm.saveMultiLightPair("Kitchen")
                awaitMainAndIoCondition { container.comparisonDao.observeComparisons().first().size == 1 }
                assertEquals(1, container.comparisonDao.observeComparisons().first().size)
            } finally {
                store.clear()
                container.close()
                Shadows.shadowOf(Looper.getMainLooper()).idle()
            }
        }
    }
}

private fun savedStateStudioFactory(
    context: Context,
    container: AppContainer,
    handle: SavedStateHandle,
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = StudioViewModel(context, container, handle) as T
}

private suspend fun awaitMainAndIoCondition(
    timeoutMs: Long = 3_000L,
    condition: suspend () -> Boolean,
) {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < deadline) {
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        if (condition()) return
        delay(20L)
    }
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertTrue("Timed out after ${timeoutMs}ms waiting for async ViewModel/DataStore condition", condition())
}
