package io.appfactory.chromatruelab.ui.screens.subscription

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.chromatruelab.R
import io.appfactory.chromatruelab.platform.AppTier
import io.appfactory.chromatruelab.platform.BillingPlan
import io.appfactory.chromatruelab.ui.components.ProInstrumentBadge
import io.appfactory.chromatruelab.ui.screens.settings.LegalDocType
import io.appfactory.chromatruelab.ui.screens.settings.LegalDocumentSheet
import io.appfactory.chromatruelab.ui.theme.ChromaTabularMetricStyle
import kotlinx.coroutines.launch

private const val PLAY_SUBSCRIPTIONS_URL = "https://play.google.com/store/account/subscriptions"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    viewModel: SubscriptionViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeLegalDoc by remember { mutableStateOf<LegalDocType?>(null) }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatus()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = { SubscriptionTopBar(onBack = onBack) },
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                PlanStatusHeroCard(tier = state.tier, isFoss = state.isFoss)
                FeatureComparisonMatrix()
                if (!state.isFoss) {
                    PlayBillingPlansSection(
                        state = state,
                        onSelectPlan = viewModel::selectPlan,
                        onUpgrade = { viewModel.requestUpgrade(context.findActivity()) },
                        onRestore = viewModel::restorePurchases,
                        onManageSubscription = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_SUBSCRIPTIONS_URL))
                            try {
                                context.startActivity(intent)
                            } catch (_: ActivityNotFoundException) {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(context.getString(R.string.sub_msg_open_play_manage))
                                }
                            }
                        },
                    )
                } else {
                    FossOpenSourceNoteCard()
                }
                LegalFooterRow(
                    onOpenPrivacy = { activeLegalDoc = LegalDocType.PRIVACY_POLICY },
                    onOpenTerms = { activeLegalDoc = LegalDocType.TERMS_OF_SERVICE },
                )
            }
        }
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentSheet(
            docType = doc,
            isFoss = state.isFoss,
            onDismiss = { activeLegalDoc = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubscriptionTopBar(onBack: () -> Unit) {
    TopAppBar(
        title = {
            Text(
                stringResource(R.string.sub_topbar_title),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                )
            }
        },
        colors =
        TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
        ),
    )
}

@Composable
private fun PlanStatusHeroCard(
    tier: AppTier,
    isFoss: Boolean,
) {
    val isPro = tier == AppTier.PRO
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("subscription_status_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                    stringResource(
                        if (isPro) R.string.sub_hero_pro_active else R.string.sub_hero_free_active,
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                ProInstrumentBadge(isProActive = isPro)
            }
            Text(
                text =
                stringResource(
                    when {
                        isPro -> R.string.sub_hero_desc_pro
                        isFoss -> R.string.sub_hero_desc_foss
                        else -> R.string.sub_hero_desc_play
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FeatureComparisonMatrix() {
    val rows =
        listOf(
            FeatureComparisonItem(stringResource(R.string.sub_cap_loupe), freeIncluded = true),
            FeatureComparisonItem(stringResource(R.string.sub_cap_white_cal), freeIncluded = true),
            FeatureComparisonItem(stringResource(R.string.sub_cap_dalton_tts), freeIncluded = true),
            FeatureComparisonItem(stringResource(R.string.sub_cap_cielab), freeIncluded = true),
            FeatureComparisonItem(stringResource(R.string.sub_cap_resistor), freeIncluded = true),
            FeatureComparisonItem(stringResource(R.string.sub_cap_surface_ai), freeIncluded = false),
            FeatureComparisonItem(stringResource(R.string.sub_cap_kmeans), freeIncluded = false),
            FeatureComparisonItem(stringResource(R.string.sub_cap_multilight), freeIncluded = false),
            FeatureComparisonItem(stringResource(R.string.sub_cap_export), freeIncluded = false),
        )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.sub_matrix_title), style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    stringResource(R.string.sub_matrix_col_capability),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(R.string.sub_matrix_col_free),
                    style = ChromaTabularMetricStyle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(54.dp),
                )
                Text(
                    stringResource(R.string.sub_matrix_col_pro),
                    style = ChromaTabularMetricStyle,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            HorizontalDivider()
            rows.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (item.freeIncluded) "●" else "—",
                        style = ChromaTabularMetricStyle,
                        color =
                        if (item.freeIncluded) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.width(54.dp),
                    )
                    Text(
                        text = "◆",
                        style = ChromaTabularMetricStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayBillingPlansSection(
    state: SubscriptionUiState,
    onSelectPlan: (BillingPlan) -> Unit,
    onUpgrade: () -> Unit,
    onRestore: () -> Unit,
    onManageSubscription: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.sub_choose_plan_title), style = MaterialTheme.typography.titleMedium)
            BillingPlan.entries.forEach { plan ->
                val priceLabel =
                    state.billingCatalog.offers[plan]?.formattedPrice ?: plan.priceLabel
                BillingPlanOptionCard(
                    plan = plan,
                    priceLabel = priceLabel,
                    selected = state.selectedPlan == plan,
                    onSelect = { onSelectPlan(plan) },
                )
            }
            val selectedTitle = stringResource(state.selectedPlan.titleRes)
            Button(
                onClick = onUpgrade,
                enabled = !state.isProcessing,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("subscription_upgrade_button"),
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.sub_btn_upgrade_format, selectedTitle),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            PlayBillingSecondaryActionsRow(
                isProcessing = state.isProcessing,
                onRestore = onRestore,
                onManageSubscription = onManageSubscription,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayBillingSecondaryActionsRow(
    isProcessing: Boolean,
    onRestore: () -> Unit,
    onManageSubscription: () -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = onRestore,
            enabled = !isProcessing,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("subscription_restore_button"),
        ) {
            Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.sub_btn_restore), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onManageSubscription,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("subscription_manage_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.sub_btn_manage), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BillingPlanOptionCard(
    plan: BillingPlan,
    priceLabel: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Surface(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.RadioButton, onClick = onSelect),
        shape = RoundedCornerShape(14.dp),
        color =
        if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border =
        BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color =
            if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RadioButton(selected = selected, onClick = null)
            Column(modifier = Modifier.weight(1f)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(stringResource(plan.titleRes), style = MaterialTheme.typography.titleSmall)
                    plan.highlightBadgeRes?.let { badgeRes ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = stringResource(badgeRes),
                                style = ChromaTabularMetricStyle.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.sub_plan_subtitle_format, stringResource(plan.cadenceRes)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = priceLabel,
                style = ChromaTabularMetricStyle.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun FossOpenSourceNoteCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.sub_foss_title), style = MaterialTheme.typography.titleSmall)
                Text(
                    text = stringResource(R.string.sub_foss_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LegalFooterRow(
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TextButton(onClick = onOpenTerms, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.legal_terms_title))
        }
        TextButton(onClick = onOpenPrivacy, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.legal_privacy_title))
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private data class FeatureComparisonItem(
    val label: String,
    val freeIncluded: Boolean,
)
