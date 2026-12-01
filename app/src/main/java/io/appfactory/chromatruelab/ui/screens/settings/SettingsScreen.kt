package io.appfactory.chromatruelab.ui.screens.settings

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.chromatruelab.domain.model.ApertureSize
import io.appfactory.chromatruelab.platform.AccountState
import io.appfactory.chromatruelab.platform.AppTier
import io.appfactory.chromatruelab.platform.AuthCapabilities
import io.appfactory.chromatruelab.platform.DistributionInfo
import io.appfactory.chromatruelab.ui.components.ProFeatureListCard
import io.appfactory.chromatruelab.ui.components.ProInstrumentBadge
import io.appfactory.chromatruelab.ui.theme.ChromaTabularMetricStyle
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TierPreviewCard(state = state, onSwitchTier = viewModel::setPreviewTier)
        OptionalAccountSyncCard(
            accountState = state.accountState,
            capabilities = state.authCapabilities,
            onSignIn = { viewModel.signInWithGoogle(context) },
            onSignOut = viewModel::signOut,
        )
        OpticalControlsCard(
            state = state,
            onSelectAperture = { ap -> viewModel.updateSettings { it.copy(aperture = ap) } },
            onToggleTts = { enabled -> viewModel.updateSettings { it.copy(ttsAutoSpeak = enabled) } },
            onSpeechRateChange = { rate -> viewModel.updateSettings { it.copy(ttsSpeechRate = rate) } },
            onDynamicColorChange = { enabled -> viewModel.updateSettings { it.copy(dynamicColorEnabled = enabled) } },
            onClearCalibration = viewModel::clearCalibration,
        )
        BackupAndPrivacyCard(
            savedCount = state.savedSwatchCount,
            onExportJson = viewModel::exportJsonBackup,
            onImportJson = {
                try {
                    importLauncher.launch(arrayOf("application/json", "text/*"))
                } catch (_: ActivityNotFoundException) {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("No document picker app available on this device")
                    }
                }
            },
        )
    }
}

@Composable
fun OptionalAccountSyncCard(
    accountState: AccountState,
    capabilities: AuthCapabilities,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Optional Account & Sync Readiness", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = "Provider: ${capabilities.providerLabel}",
                style = ChromaTabularMetricStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (accountState) {
                AccountState.SignedOut -> {
                    val signInDesc =
                        if (DistributionInfo.IS_FOSS) {
                            "FOSS builds stay 100% offline with zero Google Play Services or Firebase. " +
                                "Activate a local offline profile preview below if desired."
                        } else {
                            "Optional Google Sign-In for future cloud swatch sync. Core scanning works 100% offline."
                        }
                    val buttonLabel =
                        when {
                            DistributionInfo.IS_FOSS -> "Enable Local Profile Preview"
                            capabilities.isLiveFirebaseConfigured -> "Sign in with Google"
                            else -> "Sign in (Google OAuth Preview)"
                        }
                    Text(
                        text = signInDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FilledTonalButton(
                        onClick = onSignIn,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("account_sign_in_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(buttonLabel)
                    }
                }
                is AccountState.SignedIn -> {
                    Text(
                        text = "${accountState.displayName} (${accountState.email})",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "Mode: ${accountState.provider.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }
        }
    }
}

@Composable
private fun TierPreviewCard(
    state: SettingsUiState,
    onSwitchTier: (AppTier) -> Unit,
) {
    val isPro = state.tier == AppTier.PRO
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
                Text("Plan & Tier Preview", style = MaterialTheme.typography.titleMedium)
                ProInstrumentBadge(isProActive = isPro)
            }
            Text(
                text =
                "Current tier: ${state.tier.name} (${state.entitlementSource.name}) · " +
                    if (state.isBillingLive) "Play Billing Live" else "Billing Off (Free ↔ Pro Preview Ready)",
                style = ChromaTabularMetricStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ProFeatureListCard()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isPro) {
                    OutlinedButton(
                        onClick = { onSwitchTier(AppTier.FREE) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Text("Switch to Free Tier")
                    }
                } else {
                    Button(
                        onClick = { onSwitchTier(AppTier.PRO) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Preview Pro (Free Until Play Launch)")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OpticalControlsCard(
    state: SettingsUiState,
    onSelectAperture: (ApertureSize) -> Unit,
    onToggleTts: (Boolean) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onClearCalibration: () -> Unit,
) {
    val s = state.settings
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Optical & Accessibility Controls", style = MaterialTheme.typography.titleMedium)
            Text("Default Sample Aperture", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ApertureSize.entries.forEach { ap ->
                    FilterChip(
                        selected = s.aperture == ap,
                        onClick = { onSelectAperture(ap) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = { Text(ap.label) },
                    )
                }
            }
            SettingSwitchRow(
                title = "Auto-Speak Color Readouts (TTS)",
                subtitle = "Announces plain-English names when color changes",
                checked = s.ttsAutoSpeak,
                onCheckedChange = onToggleTts,
            )
            Column {
                Text("Voice Speech Rate: ${"%.1f".format(s.ttsSpeechRate)}x", style = ChromaTabularMetricStyle)
                Slider(
                    value = s.ttsSpeechRate,
                    onValueChange = onSpeechRateChange,
                    valueRange = 0.6f..1.6f,
                    modifier =
                    Modifier.semantics {
                        contentDescription = "Voice speech rate ${"%.1f".format(s.ttsSpeechRate)}x"
                    },
                )
            }
            SettingSwitchRow(
                title = "Material You Chrome (Tinted UI)",
                subtitle = "Opt-in wallpaper accent; Studio keeps neutral 18% grey so color judgement stays unbiased.",
                checked = s.dynamicColorEnabled,
                onCheckedChange = onDynamicColorChange,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Room Cal: ${s.calibration.label}",
                    style = ChromaTabularMetricStyle,
                    modifier = Modifier.align(Alignment.CenterVertically).padding(end = 8.dp),
                )
                OutlinedButton(
                    onClick = onClearCalibration,
                    modifier = Modifier.align(Alignment.CenterVertically).heightIn(min = 48.dp),
                ) {
                    Text("Reset AWB")
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
        Modifier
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
private fun BackupAndPrivacyCard(
    savedCount: Int,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Local Backup & Privacy Guarantee", style = MaterialTheme.typography.titleMedium)
            Text("Swatches stored offline: $savedCount", style = ChromaTabularMetricStyle)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onExportJson, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Download, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Export JSON")
                }
                OutlinedButton(onClick = onImportJson, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Upload, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Restore JSON")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                val privacyText =
                    if (DistributionInfo.IS_FOSS) {
                        "Channel: ${DistributionInfo.CHANNEL} · Zero Internet permission · Zero ads · Zero telemetry."
                    } else {
                        "Channel: ${DistributionInfo.CHANNEL} · Core scanning runs 100% offline · " +
                            "Sign-in is strictly optional."
                    }
                Text(
                    text = privacyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
