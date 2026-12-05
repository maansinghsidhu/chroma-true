package io.appfactory.chromatruelab.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.chromatruelab.BuildConfig
import io.appfactory.chromatruelab.R
import io.appfactory.chromatruelab.domain.model.ApertureSize
import io.appfactory.chromatruelab.domain.model.AppThemeMode
import io.appfactory.chromatruelab.platform.AccountState
import io.appfactory.chromatruelab.platform.AppLocaleManager
import io.appfactory.chromatruelab.platform.AppTier
import io.appfactory.chromatruelab.platform.AuthProvider
import io.appfactory.chromatruelab.platform.CloudSyncStatus
import io.appfactory.chromatruelab.ui.components.ProInstrumentBadge
import io.appfactory.chromatruelab.ui.theme.ChromaTabularMetricStyle
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    snackbarHostState: SnackbarHostState,
    onNavigateToAuth: () -> Unit = {},
    onNavigateToReauth: (AuthProvider, String) -> Unit = { _, _ -> },
    onNavigateToPlans: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteStep1 by rememberSaveable { mutableStateOf(false) }
    var showDeleteStep2 by rememberSaveable { mutableStateOf(false) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var activeLegalDoc by rememberSaveable { mutableStateOf<LegalDocType?>(null) }

    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.importJsonBackup(uri)
        }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatus()
        }
    }

    SettingsContentList(
        state = state,
        viewModel = viewModel,
        onNavigateToAuth = onNavigateToAuth,
        onNavigateToPlans = onNavigateToPlans,
        onRequestLogout = { showLogoutDialog = true },
        onRequestDeleteAccount = { showDeleteStep1 = true },
        onOpenLanguagePicker = { showLanguageDialog = true },
        onRequestClearCache = { showClearCacheDialog = true },
        onImportJson = {
            try {
                importLauncher.launch(arrayOf("application/json", "text/*"))
            } catch (_: ActivityNotFoundException) {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.settings_error_no_doc_picker))
                }
            }
        },
        onShowLegal = { doc -> activeLegalDoc = doc },
        onShowSnackbar = { msg -> coroutineScope.launch { snackbarHostState.showSnackbar(msg) } },
        modifier = modifier,
    )

    SettingsDialogsHost(
        isFoss = state.isFoss,
        showLogoutDialog = showLogoutDialog,
        showDeleteStep1 = showDeleteStep1,
        showDeleteStep2 = showDeleteStep2,
        showClearCacheDialog = showClearCacheDialog,
        showLanguageDialog = showLanguageDialog,
        activeLegalDoc = activeLegalDoc,
        onDismissLogout = { showLogoutDialog = false },
        onConfirmLogout = {
            showLogoutDialog = false
            viewModel.signOut()
        },
        onDismissDelete1 = { showDeleteStep1 = false },
        onContinueDelete1 = {
            showDeleteStep1 = false
            showDeleteStep2 = true
        },
        onDismissDelete2 = { showDeleteStep2 = false },
        onConfirmDelete2 = {
            showDeleteStep2 = false
            viewModel.deleteAccount(onNavigateToReauth)
        },
        onDismissClearCache = { showClearCacheDialog = false },
        onConfirmClearCache = {
            showClearCacheDialog = false
            viewModel.clearTemporaryCache()
        },
        onDismissLanguage = { showLanguageDialog = false },
        onDismissLegal = { activeLegalDoc = null },
    )
}

@Suppress("LongParameterList")
@Composable
private fun SettingsContentList(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    onNavigateToAuth: () -> Unit,
    onNavigateToPlans: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onRequestClearCache: () -> Unit,
    onImportJson: () -> Unit,
    onShowLegal: (LegalDocType) -> Unit,
    onShowSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AccountAndCloudSection(
            state = state,
            onSignInClick = onNavigateToAuth,
            onSyncNow = viewModel::syncCloudNow,
            onRequestLogout = onRequestLogout,
            onRequestDeleteAccount = onRequestDeleteAccount,
        )
        PlanSummarySection(tier = state.tier, onOpenPlans = onNavigateToPlans)
        OpticalAndThemeSection(state = state, viewModel = viewModel)
        LanguageSectionCard(onOpenLanguagePicker = onOpenLanguagePicker)
        DataAndPrivacySection(
            savedCount = state.savedSwatchCount,
            isFoss = state.isFoss,
            onExportJson = viewModel::exportJsonBackup,
            onImportJson = onImportJson,
            onRequestClearCache = onRequestClearCache,
            onOpenPrivacy = { onShowLegal(LegalDocType.PRIVACY_POLICY) },
            onOpenTerms = { onShowLegal(LegalDocType.TERMS_OF_SERVICE) },
        )
        AboutAndGrowthSection(
            isFoss = state.isFoss,
            onRateApp = { openRateApp(context, state.isFoss, onShowSnackbar) },
            onShareApp = { shareChromaTrueApp(context, onShowSnackbar) },
            onSendFeedback = { sendFeedbackEmail(context, onShowSnackbar) },
            onOpenLicenses = { onShowLegal(LegalDocType.OPEN_SOURCE_LICENSES) },
        )
        if (BuildConfig.DEBUG || BuildConfig.FLAVOR == "foss") {
            DeveloperPreviewAccordion(
                tier = state.tier,
                onTogglePreview = { enablePro ->
                    viewModel.setPreviewTier(if (enablePro) AppTier.PRO else AppTier.FREE)
                },
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun SettingsDialogsHost(
    isFoss: Boolean,
    showLogoutDialog: Boolean,
    showDeleteStep1: Boolean,
    showDeleteStep2: Boolean,
    showClearCacheDialog: Boolean,
    showLanguageDialog: Boolean,
    activeLegalDoc: LegalDocType?,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onDismissDelete1: () -> Unit,
    onContinueDelete1: () -> Unit,
    onDismissDelete2: () -> Unit,
    onConfirmDelete2: () -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
    onDismissLanguage: () -> Unit,
    onDismissLegal: () -> Unit,
) {
    if (showLogoutDialog) {
        LogoutConfirmationDialog(onConfirm = onConfirmLogout, onDismiss = onDismissLogout)
    }
    if (showDeleteStep1) {
        DeleteAccountStep1Dialog(onContinue = onContinueDelete1, onDismiss = onDismissDelete1)
    }
    if (showDeleteStep2) {
        DeleteAccountStep2Dialog(onConfirmPermanentDelete = onConfirmDelete2, onDismiss = onDismissDelete2)
    }
    if (showClearCacheDialog) {
        ClearCacheConfirmationDialog(onConfirm = onConfirmClearCache, onDismiss = onDismissClearCache)
    }
    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = onDismissLanguage)
    }
    activeLegalDoc?.let { doc ->
        LegalDocumentSheet(docType = doc, isFoss = isFoss, onDismiss = onDismissLegal)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountAndCloudSection(
    state: SettingsUiState,
    onSignInClick: () -> Unit,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("settings_account_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!state.authCapabilities.isSignInSupported) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        stringResource(R.string.settings_account_foss_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Text(
                    text = stringResource(R.string.settings_account_foss_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Outlined.AccountCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        stringResource(R.string.settings_account_cloud_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                when (val account = state.accountState) {
                    AccountState.SignedOut -> {
                        Text(
                            text = stringResource(R.string.settings_account_cloud_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilledTonalButton(
                            onClick = onSignInClick,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_sign_in_cta"),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.settings_btn_sign_in_create),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    is AccountState.SignedIn -> {
                        SignedInAccountBody(
                            account = account,
                            state = state,
                            onSyncNow = onSyncNow,
                            onRequestLogout = onRequestLogout,
                            onRequestDeleteAccount = onRequestDeleteAccount,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SignedInAccountBody(
    account: AccountState.SignedIn,
    state: SettingsUiState,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    val syncLabel = formatSyncLabel(state.syncState.status, state.syncState.lastSyncedAtMs)
    SignedInIdentityHeader(account = account, syncLabel = syncLabel)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val syncing = state.syncState.status == CloudSyncStatus.SYNCING
        FilledTonalButton(
            onClick = onSyncNow,
            enabled = !syncing && !state.isBusy,
            modifier = Modifier.heightIn(min = 48.dp).testTag("settings_sync_now_button"),
        ) {
            Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(if (syncing) R.string.boards_syncing else R.string.boards_btn_sync_now),
                maxLines = 1,
            )
        }
        OutlinedButton(
            onClick = onRequestLogout,
            enabled = !state.isBusy,
            modifier = Modifier.heightIn(min = 48.dp).testTag("settings_logout_button"),
        ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.action_log_out), maxLines = 1)
        }
    }
    OutlinedButton(
        onClick = onRequestDeleteAccount,
        enabled = !state.isBusy,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_delete_account_button"),
    ) {
        Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            stringResource(R.string.settings_btn_delete_account),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SignedInIdentityHeader(
    account: AccountState.SignedIn,
    syncLabel: String,
) {
    val initials =
        account.displayName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "CT" }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = account.displayName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (account.email.isNotBlank()) {
                Text(
                    text = account.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "${stringResource(account.provider.labelRes)} · $syncLabel",
                style = ChromaTabularMetricStyle,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PlanSummarySection(
    tier: AppTier,
    onOpenPlans: () -> Unit,
) {
    val isPro = tier == AppTier.PRO
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.settings_plan_title), style = MaterialTheme.typography.titleMedium)
                ProInstrumentBadge(isProActive = isPro)
            }
            Text(
                text =
                stringResource(
                    if (isPro) R.string.settings_plan_pro_desc else R.string.settings_plan_free_desc,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onOpenPlans,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_manage_plan_button"),
            ) {
                Text(
                    text =
                    stringResource(
                        if (isPro) R.string.settings_btn_manage_plan else R.string.settings_btn_compare_plans,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OpticalAndThemeSection(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
) {
    val s = state.settings
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.settings_prefs_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_theme_label), style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AppThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = s.themeMode == mode,
                        onClick = { viewModel.updateSettings { it.copy(themeMode = mode) } },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("theme_chip_${mode.name.lowercase()}"),
                        label = {
                            Text(stringResource(mode.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                    )
                }
            }
            Text(stringResource(R.string.settings_aperture_label), style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ApertureSize.entries.forEach { ap ->
                    FilterChip(
                        selected = s.aperture == ap,
                        onClick = { viewModel.updateSettings { it.copy(aperture = ap) } },
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = { Text(ap.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
            OpticalAudioAndCalibrationControls(
                settings = s,
                viewModel = viewModel,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OpticalAudioAndCalibrationControls(
    settings: io.appfactory.chromatruelab.data.preferences.ChromaUserSettings,
    viewModel: SettingsViewModel,
) {
    val deltaEStr = "%.1f".format(settings.deltaEAlertThreshold)
    val deltaECd = stringResource(R.string.settings_cd_delta_e_threshold_format, deltaEStr)
    Column {
        Text(
            text = stringResource(R.string.settings_delta_e_threshold_format, deltaEStr),
            style = ChromaTabularMetricStyle,
        )
        Slider(
            value = settings.deltaEAlertThreshold.toFloat(),
            onValueChange = { next ->
                viewModel.updateSettings { it.copy(deltaEAlertThreshold = next.toDouble()) }
            },
            valueRange = 1.5f..7.0f,
            modifier =
            Modifier.semantics {
                contentDescription = deltaECd
            },
        )
    }
    SettingSwitchRow(
        title = stringResource(R.string.settings_haptics_title),
        subtitle = stringResource(R.string.settings_haptics_subtitle),
        checked = settings.hapticsEnabled,
        onCheckedChange = { enabled -> viewModel.updateSettings { it.copy(hapticsEnabled = enabled) } },
    )
    SettingSwitchRow(
        title = stringResource(R.string.settings_tts_title),
        subtitle = stringResource(R.string.settings_tts_subtitle),
        checked = settings.ttsAutoSpeak,
        onCheckedChange = { enabled -> viewModel.updateSettings { it.copy(ttsAutoSpeak = enabled) } },
    )
    val rateStr = "%.1f".format(settings.ttsSpeechRate)
    val rateCd = stringResource(R.string.settings_cd_speech_rate_format, rateStr)
    Column {
        Text(stringResource(R.string.settings_speech_rate_format, rateStr), style = ChromaTabularMetricStyle)
        Slider(
            value = settings.ttsSpeechRate,
            onValueChange = { rate -> viewModel.updateSettings { it.copy(ttsSpeechRate = rate) } },
            valueRange = 0.6f..1.6f,
            modifier =
            Modifier.semantics {
                contentDescription = rateCd
            },
        )
    }
    SettingSwitchRow(
        title = stringResource(R.string.settings_dynamic_color_title),
        subtitle = stringResource(R.string.settings_dynamic_color_subtitle),
        checked = settings.dynamicColorEnabled,
        onCheckedChange = { enabled -> viewModel.updateSettings { it.copy(dynamicColorEnabled = enabled) } },
    )
    val roomCalLabel =
        if (settings.calibration.isCalibrated) {
            stringResource(R.string.cal_d65_format, settings.calibration.estimatedCctKelvin)
        } else {
            stringResource(R.string.cal_auto_awb)
        }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_room_cal_format, roomCalLabel),
            style = ChromaTabularMetricStyle,
            modifier = Modifier.align(Alignment.CenterVertically).padding(end = 8.dp),
        )
        OutlinedButton(
            onClick = viewModel::clearCalibration,
            modifier = Modifier.align(Alignment.CenterVertically).heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.settings_btn_reset_awb), maxLines = 1)
        }
    }
}

@Composable
private fun LanguageSectionCard(
    onOpenLanguagePicker: () -> Unit,
) {
    val context = LocalContext.current
    val currentLanguage =
        AppLocaleManager.displayNameForTag(
            AppLocaleManager.getSelectedLocaleTag(context),
            stringResource(R.string.language_system_default),
        )
    Surface(
        onClick = onOpenLanguagePicker,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("settings_language_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = currentLanguage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.settings_language_change),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DataAndPrivacySection(
    savedCount: Int,
    isFoss: Boolean,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onRequestClearCache: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.settings_data_privacy_title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.settings_swatches_stored_format, savedCount),
                style = ChromaTabularMetricStyle,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(onClick = onExportJson, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Download, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.settings_btn_export_json),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(onClick = onImportJson, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Upload, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.settings_btn_restore_json),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            SettingsActionRow(
                icon = Icons.Outlined.CleaningServices,
                title = stringResource(R.string.settings_clear_cache_row_title),
                subtitle = stringResource(R.string.settings_clear_cache_row_subtitle),
                onClick = onRequestClearCache,
                testTag = "settings_clear_cache_row",
            )
            HorizontalDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Policy,
                title = stringResource(R.string.legal_privacy_title),
                subtitle =
                stringResource(
                    if (isFoss) R.string.settings_privacy_subtitle_foss else R.string.settings_privacy_subtitle_play,
                ),
                onClick = onOpenPrivacy,
                testTag = "settings_privacy_row",
            )
            SettingsActionRow(
                icon = Icons.Outlined.Description,
                title = stringResource(R.string.legal_terms_title),
                subtitle = stringResource(R.string.settings_terms_subtitle),
                onClick = onOpenTerms,
                testTag = "settings_terms_row",
            )
        }
    }
}

@Composable
private fun AboutAndGrowthSection(
    isFoss: Boolean,
    onRateApp: () -> Unit,
    onShareApp: () -> Unit,
    onSendFeedback: () -> Unit,
    onOpenLicenses: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.settings_about_title), style = MaterialTheme.typography.titleMedium)
            SettingsActionRow(
                icon = Icons.Outlined.StarOutline,
                title =
                stringResource(
                    if (isFoss) R.string.settings_rate_foss_title else R.string.settings_rate_play_title,
                ),
                subtitle =
                stringResource(
                    if (isFoss) R.string.settings_rate_foss_subtitle else R.string.settings_rate_play_subtitle,
                ),
                onClick = onRateApp,
            )
            SettingsActionRow(
                icon = Icons.Outlined.Share,
                title = stringResource(R.string.settings_share_title),
                subtitle = stringResource(R.string.settings_share_subtitle),
                onClick = onShareApp,
            )
            SettingsActionRow(
                icon = Icons.Outlined.Feedback,
                title = stringResource(R.string.settings_feedback_title),
                subtitle = stringResource(R.string.settings_feedback_subtitle),
                onClick = onSendFeedback,
            )
            HorizontalDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Code,
                title = stringResource(R.string.legal_licenses_title),
                subtitle = stringResource(R.string.settings_licenses_subtitle_format, BuildConfig.VERSION_NAME),
                onClick = onOpenLicenses,
                testTag = "settings_licenses_row",
            )
        }
    }
}

@Composable
private fun DeveloperPreviewAccordion(
    tier: AppTier,
    onTogglePreview: (Boolean) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val isPro = tier == AppTier.PRO
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { expanded = !expanded }
                    .testTag("settings_developer_preview_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_dev_title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text =
                        stringResource(
                            if (isPro) R.string.settings_dev_pro_desc else R.string.settings_dev_free_desc,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription =
                    stringResource(
                        if (expanded) R.string.settings_cd_dev_collapse else R.string.settings_cd_dev_expand,
                    ),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_dev_switch_title),
                        subtitle = stringResource(R.string.settings_dev_switch_subtitle),
                        checked = isPro,
                        onCheckedChange = onTogglePreview,
                        modifier = Modifier.testTag("developer_pro_preview_switch"),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .let { mod -> if (testTag != null) mod.testTag(testTag) else mod }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun formatSyncLabel(
    status: CloudSyncStatus,
    lastSyncedAtMs: Long?,
): String {
    val label = stringResource(status.labelRes)
    if (lastSyncedAtMs == null || lastSyncedAtMs <= 0L) return label
    val timeStr = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(lastSyncedAtMs))
    return "$label ($timeStr)"
}

private fun openRateApp(
    context: Context,
    isFoss: Boolean,
    onError: (String) -> Unit,
) {
    val uri =
        if (isFoss) {
            Uri.parse("https://github.com/maansinghsidhu/chroma-true")
        } else {
            Uri.parse("market://details?id=${context.packageName}")
        }
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        val fallback = Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, fallback).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            onError(context.getString(R.string.settings_error_no_browser))
        }
    }
}

private fun shareChromaTrueApp(
    context: Context,
    onError: (String) -> Unit,
) {
    val shareIntent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                context.getString(R.string.settings_share_text),
            )
        }
    try {
        val chooser =
            Intent
                .createChooser(shareIntent, context.getString(R.string.settings_share_title))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    } catch (_: ActivityNotFoundException) {
        onError(context.getString(R.string.settings_error_no_share_app))
    }
}

private fun sendFeedbackEmail(
    context: Context,
    onError: (String) -> Unit,
) {
    val mailIntent =
        Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:maanindersinghsidhu@gmail.com")
            putExtra(
                Intent.EXTRA_SUBJECT,
                context.getString(R.string.settings_feedback_subject_format, BuildConfig.VERSION_NAME),
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    try {
        context.startActivity(mailIntent)
    } catch (_: ActivityNotFoundException) {
        onError(context.getString(R.string.settings_error_no_email))
    }
}
