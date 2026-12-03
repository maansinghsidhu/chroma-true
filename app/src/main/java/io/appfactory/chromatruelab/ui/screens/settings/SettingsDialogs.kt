package io.appfactory.chromatruelab.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.appfactory.chromatruelab.R
import io.appfactory.chromatruelab.platform.AppLocaleManager

@Composable
fun LogoutConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_logout_title)) },
        text = { Text(stringResource(R.string.settings_logout_body)) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp).testTag("dialog_confirm_sign_out"),
            ) {
                Text(stringResource(R.string.action_sign_out))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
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
        title = { Text(stringResource(R.string.settings_delete_step1_title)) },
        text = { Text(stringResource(R.string.settings_delete_step1_body)) },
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
                Text(stringResource(R.string.action_continue))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_btn_keep_account))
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
        title = { Text(stringResource(R.string.settings_delete_step2_title)) },
        text = { Text(stringResource(R.string.settings_delete_step2_body)) },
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
                Text(stringResource(R.string.settings_btn_delete_permanently))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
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
        title = { Text(stringResource(R.string.settings_clear_cache_title)) },
        text = { Text(stringResource(R.string.settings_clear_cache_body)) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp).testTag("dialog_confirm_clear_cache"),
            ) {
                Text(stringResource(R.string.settings_btn_clear_cache))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
fun LanguagePickerDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val currentTag = AppLocaleManager.getSelectedLocaleTag(context)
    val options =
        listOf(AppLocaleManager.SYSTEM_DEFAULT_TAG to stringResource(R.string.language_system_default)) +
            AppLocaleManager.supportedLocales.map { it.languageTag to it.nativeName }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_language_dialog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for ((tag, label) in options) {
                    val selected = currentTag.equals(tag, ignoreCase = true)
                    Row(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onDismiss()
                                    context.findActivity()?.let { activity ->
                                        AppLocaleManager.setApplicationLocale(activity, tag)
                                    }
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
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
                text = stringResource(docType.titleRes),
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
                Text(stringResource(R.string.action_close))
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun legalParagraphs(
    docType: LegalDocType,
    isFoss: Boolean,
): List<String> = when (docType) {
    LegalDocType.PRIVACY_POLICY ->
        if (isFoss) {
            listOf(
                stringResource(R.string.legal_privacy_foss_p1),
                stringResource(R.string.legal_privacy_foss_p2),
                stringResource(R.string.legal_privacy_foss_p3),
            )
        } else {
            listOf(
                stringResource(R.string.legal_privacy_play_p1),
                stringResource(R.string.legal_privacy_play_p2),
                stringResource(R.string.legal_privacy_play_p3),
            )
        }
    LegalDocType.TERMS_OF_SERVICE ->
        listOf(
            stringResource(R.string.legal_terms_p1),
            stringResource(R.string.legal_terms_p2),
        )
    LegalDocType.OPEN_SOURCE_LICENSES ->
        listOf(
            stringResource(R.string.legal_licenses_p1),
            stringResource(R.string.legal_licenses_p2),
            stringResource(R.string.legal_licenses_p3),
            stringResource(R.string.legal_licenses_p4),
            stringResource(R.string.legal_licenses_p5),
            stringResource(R.string.legal_licenses_p6),
        )
}
