package io.appfactory.chromatruelab.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.chromatruelab.R
import io.appfactory.chromatruelab.platform.AuthProvider
import io.appfactory.chromatruelab.ui.theme.ChromaTabularMetricStyle
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    onContinueOffline: () -> Unit,
    onAuthSucceeded: () -> Unit,
    onAccountDeletedAfterReauth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.authCompleted, state.accountDeletedAfterReauth) {
        when {
            state.accountDeletedAfterReauth -> {
                viewModel.consumeCompletion()
                onAccountDeletedAfterReauth()
            }
            state.authCompleted -> {
                viewModel.consumeCompletion()
                onAuthSucceeded()
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AuthTopBar(isReauth = state.mode == AuthMode.REAUTH, onBack = onContinueOffline) },
    ) { innerPadding ->
        Box(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AuthBrandHero(mode = state.mode)
                AuthBanners(errorMessage = state.errorMessage, infoMessage = state.infoMessage)
                AuthActionCard(
                    state = state,
                    viewModel = viewModel,
                    onGoogleClick = { viewModel.continueWithGoogle(context) },
                )
                OutlinedButton(
                    onClick = onContinueOffline,
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("auth_continue_offline"),
                ) {
                    Text(
                        text =
                        stringResource(
                            if (state.mode == AuthMode.REAUTH) {
                                R.string.auth_btn_cancel_deletion
                            } else {
                                R.string.auth_btn_continue_offline
                            },
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthTopBar(
    isReauth: Boolean,
    onBack: () -> Unit,
) {
    TopAppBar(
        title = {
            Text(
                text =
                stringResource(
                    if (isReauth) R.string.auth_topbar_verify else R.string.auth_topbar_cloud_backup,
                ),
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
private fun AuthBrandHero(mode: AuthMode) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OpticalPrismEmblem(modifier = Modifier.size(96.dp))
        Text(
            text =
            stringResource(
                when (mode) {
                    AuthMode.SIGN_IN -> R.string.auth_hero_sign_in
                    AuthMode.CREATE_ACCOUNT -> R.string.auth_hero_create
                    AuthMode.REAUTH -> R.string.auth_hero_reauth
                },
            ),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text =
            stringResource(
                when (mode) {
                    AuthMode.REAUTH -> R.string.auth_hero_reauth_desc
                    else -> R.string.auth_hero_offline_desc
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun OpticalPrismEmblem(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surface = MaterialTheme.colorScheme.surfaceContainerHigh
    val outline = MaterialTheme.colorScheme.outline
    val emblemDesc = stringResource(R.string.auth_cd_prism_emblem)
    Box(
        modifier =
        modifier.semantics {
            contentDescription = emblemDesc
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.40f
            val c = center
            drawCircle(color = surface, radius = r + 10.dp.toPx(), center = c)
            drawCircle(color = outline, radius = r + 10.dp.toPx(), center = c, style = Stroke(width = 1.5.dp.toPx()))
            val arcRectTopLeft = Offset(c.x - r, c.y - r)
            val arcSize = Size(r * 2f, r * 2f)
            drawArc(
                color = primary,
                startAngle = 110f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = arcRectTopLeft,
                size = arcSize,
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = Color(0xFF15803D),
                startAngle = 265f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = arcRectTopLeft,
                size = arcSize,
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = tertiary,
                startAngle = 10f,
                sweepAngle = 85f,
                useCenter = false,
                topLeft = arcRectTopLeft,
                size = arcSize,
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
            )
            for (deg in 0 until 360 step 45) {
                val rad = Math.toRadians(deg.toDouble())
                val inner = r * 0.62f
                val outer = r * 0.78f
                drawLine(
                    color = outline,
                    start = Offset(c.x + (inner * cos(rad)).toFloat(), c.y + (inner * sin(rad)).toFloat()),
                    end = Offset(c.x + (outer * cos(rad)).toFloat(), c.y + (outer * sin(rad)).toFloat()),
                    strokeWidth = 1.5.dp.toPx(),
                )
            }
        }
        Icon(
            imageVector = Icons.Outlined.CloudDone,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun AuthBanners(
    errorMessage: String?,
    infoMessage: String?,
) {
    if (errorMessage != null) {
        Surface(
            modifier = Modifier.fillMaxWidth().testTag("auth_error_banner"),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = stringResource(R.string.auth_cd_alert),
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    text = "▲ $errorMessage",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
    if (infoMessage != null) {
        Surface(
            modifier = Modifier.fillMaxWidth().testTag("auth_info_banner"),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = infoMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun AuthActionCard(
    state: AuthUiState,
    viewModel: AuthViewModel,
    onGoogleClick: () -> Unit,
) {
    val isReauth = state.mode == AuthMode.REAUTH
    val showGoogleButton = !isReauth || state.reauthProvider == AuthProvider.GOOGLE_FIREBASE
    val showEmailForm = !isReauth || state.reauthProvider != AuthProvider.GOOGLE_FIREBASE

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (showGoogleButton) {
                Button(
                    onClick = onGoogleClick,
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("auth_google_button"),
                ) {
                    if (state.isLoading && !showEmailForm) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text =
                        stringResource(
                            if (isReauth) R.string.auth_btn_verify_google else R.string.auth_btn_continue_google,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (showGoogleButton && showEmailForm) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f))
                    Text(
                        text = stringResource(R.string.auth_divider_or),
                        style = ChromaTabularMetricStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f))
                }
            }
            if (showEmailForm) {
                EmailPasswordFormSection(state = state, viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun EmailPasswordFormSection(
    state: AuthUiState,
    viewModel: AuthViewModel,
) {
    val isReauth = state.mode == AuthMode.REAUTH
    val isCreate = state.mode == AuthMode.CREATE_ACCOUNT

    if (!isReauth) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = state.mode == AuthMode.SIGN_IN,
                onClick = { viewModel.switchSignInOrCreate(createAccount = false) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("auth_mode_sign_in"),
                label = {
                    Text(stringResource(R.string.action_sign_in), maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
            )
            FilterChip(
                selected = isCreate,
                onClick = { viewModel.switchSignInOrCreate(createAccount = true) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("auth_mode_create"),
                label = {
                    Text(
                        stringResource(R.string.auth_mode_create_account),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }

    EmailPasswordFields(state = state, viewModel = viewModel)
    EmailPasswordSubmitSection(state = state, viewModel = viewModel)
}

@Composable
private fun EmailPasswordFields(
    state: AuthUiState,
    viewModel: AuthViewModel,
) {
    val isReauth = state.mode == AuthMode.REAUTH
    val isCreate = state.mode == AuthMode.CREATE_ACCOUNT

    if (isCreate) {
        OutlinedTextField(
            value = state.displayName,
            onValueChange = viewModel::updateDisplayName,
            label = { Text(stringResource(R.string.auth_field_name_optional)) },
            singleLine = true,
            enabled = !state.isLoading,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth().testTag("auth_name_field"),
        )
    }

    OutlinedTextField(
        value = state.email,
        onValueChange = viewModel::updateEmail,
        label = { Text(stringResource(R.string.auth_field_email)) },
        singleLine = true,
        enabled = !state.isLoading && !isReauth,
        keyboardOptions =
        KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
        ),
        modifier = Modifier.fillMaxWidth().testTag("auth_email_field"),
    )

    OutlinedTextField(
        value = state.password,
        onValueChange = viewModel::updatePassword,
        label = { Text(stringResource(R.string.auth_field_password)) },
        singleLine = true,
        enabled = !state.isLoading,
        visualTransformation =
        if (state.isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = viewModel::togglePasswordVisibility, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector =
                    if (state.isPasswordVisible) {
                        Icons.Outlined.VisibilityOff
                    } else {
                        Icons.Outlined.Visibility
                    },
                    contentDescription =
                    stringResource(
                        if (state.isPasswordVisible) R.string.auth_cd_hide_password else R.string.auth_cd_show_password,
                    ),
                )
            }
        },
        keyboardOptions =
        KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { viewModel.submitEmailForm() }),
        modifier = Modifier.fillMaxWidth().testTag("auth_password_field"),
    )
}

@Composable
private fun EmailPasswordSubmitSection(
    state: AuthUiState,
    viewModel: AuthViewModel,
) {
    val isReauth = state.mode == AuthMode.REAUTH
    if (state.mode == AuthMode.SIGN_IN) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(
                onClick = viewModel::sendPasswordReset,
                enabled = !state.isLoading,
                modifier = Modifier.heightIn(min = 48.dp).testTag("auth_forgot_password"),
            ) {
                Text(stringResource(R.string.auth_btn_forgot_password), maxLines = 1)
            }
        }
    }

    val submitColors =
        if (isReauth) {
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            )
        } else {
            ButtonDefaults.buttonColors()
        }

    Button(
        onClick = viewModel::submitEmailForm,
        enabled = !state.isLoading,
        colors = submitColors,
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("auth_submit_button"),
    ) {
        if (state.isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
        } else if (isReauth) {
            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        val ctaLabel =
            stringResource(
                when (state.mode) {
                    AuthMode.SIGN_IN -> R.string.auth_btn_sign_in_email
                    AuthMode.CREATE_ACCOUNT -> R.string.auth_mode_create_account
                    AuthMode.REAUTH -> R.string.auth_btn_verify_delete
                },
            )
        Text(ctaLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }

    Row(
        modifier = Modifier.fillMaxWidth().background(Color.Transparent),
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.auth_footer_security),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
