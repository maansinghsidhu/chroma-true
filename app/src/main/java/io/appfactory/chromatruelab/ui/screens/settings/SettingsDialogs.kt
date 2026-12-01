package io.appfactory.chromatruelab.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun LogoutConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sign Out of Cloud Backup?") },
        text = {
            Text(
                "Your saved swatches, project boards, and calibration settings stay safely on this device. " +
                    "Cloud sync will pause until you sign back in.",
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp).testTag("dialog_confirm_sign_out"),
            ) {
                Text("Sign Out")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun DeleteAccountStep1Dialog(
    onContinue: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Cloud Account?") },
        text = {
            Text(
                "This removes your ChromaTrue cloud account and permanently deletes your synced cloud backups " +
                    "and cloud preferences. Local on-device swatches remain on your phone unless you clear app data.",
            )
        },
        confirmButton = {
            Button(
                onClick = onContinue,
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.heightIn(min = 48.dp).testTag("dialog_delete_step1_continue"),
            ) {
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Keep Account")
            }
        },
    )
}

@Composable
fun DeleteAccountStep2Dialog(
    onConfirmPermanentDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Permanently Delete Account?") },
        text = {
            Text(
                "This action cannot be undone. Your cloud authentication profile and all synced backups will be " +
                    "permanently erased.",
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmPermanentDelete,
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.heightIn(min = 48.dp).testTag("dialog_delete_step2_confirm"),
            ) {
                Text("Delete Permanently")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun ClearCacheConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear Temporary Cache?") },
        text = {
            Text(
                "Removes temporary exported files and cached thumbnails to free storage. " +
                    "Your saved swatches, project boards, and calibration stay safe.",
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp).testTag("dialog_confirm_clear_cache"),
            ) {
                Text("Clear Cache")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocumentSheet(
    docType: LegalDocType,
    isFoss: Boolean,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = docType.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            legalParagraphs(docType, isFoss).forEach { paragraph ->
                Text(
                    text = paragraph,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(4.dp))
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Close")
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun legalParagraphs(
    docType: LegalDocType,
    isFoss: Boolean,
): List<String> = when (docType) {
    LegalDocType.PRIVACY_POLICY ->
        if (isFoss) {
            listOf(
                "ChromaTrue (FOSS Edition) operates 100% offline. Camera frames, sampled colors, white-paper " +
                    "calibrations, and surface segmentation stay exclusively on your device.",
                "This build requests no INTERNET permission, collects zero analytics, contains zero advertising " +
                    "SDKs, and never transmits photos or swatches to any remote server.",
                "JSON, SVG, CSS/Kotlin, ASE, and PDF exports are created locally and shared only when you " +
                    "explicitly choose an export target via Android's share sheet.",
            )
        } else {
            listOf(
                "Camera processing, CIELAB math, daltonization shaders, and surface segmentation run 100% " +
                    "on-device. Camera frames are never uploaded or stored externally.",
                "ChromaTrue contains zero ads and disables Advertising ID permissions. Account sign-in " +
                    "(Google or Email) is completely optional and used solely to back up your swatches and " +
                    "preferences to your isolated ChromaTrue cloud database.",
                "You can export your data as JSON or permanently delete your cloud account and all synced " +
                    "documents anytime from Settings → Account.",
            )
        }
    LegalDocType.TERMS_OF_SERVICE ->
        listOf(
            "ChromaTrue is provided as an optical color inspection and accessibility assistant under the " +
                "Apache License 2.0. Ambient lighting, display gamma, and camera sensor white balance affect " +
                "digital readings; verify critical paint or industrial matches with physical swatch standards.",
            "Optional Pro Studio features run on-device. Subscriptions managed through Google Play can be " +
                "canceled or adjusted anytime via Google Play Store account settings.",
        )
    LegalDocType.OPEN_SOURCE_LICENSES ->
        listOf(
            "• ChromaTrue Source Code — Apache License 2.0",
            "• TensorFlow DeepLab v3 MobileNetV2 — Apache License 2.0",
            "• Atkinson Hyperlegible (Braille Institute) — SIL Open Font License 1.1",
            "• Space Grotesk & JetBrains Mono — SIL Open Font License 1.1",
            "• AndroidX Jetpack Compose, CameraX, Room, DataStore & Glance — Apache License 2.0",
            "• RAL Classic & CSS/Web reference color tables — Open colorimetry definitions",
        )
}
