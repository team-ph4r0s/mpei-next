package kekmech.ru.shared.bars

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_bars_shared.BarsUiState
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.bauth_action_sign_in
import kekmech.ru.res_strings_cmp.bauth_cd_hide_password
import kekmech.ru.res_strings_cmp.bauth_cd_show_password
import kekmech.ru.res_strings_cmp.bauth_login_brand_subtitle
import kekmech.ru.res_strings_cmp.bauth_login_brand_title
import kekmech.ru.res_strings_cmp.bauth_login_field_label
import kekmech.ru.res_strings_cmp.bauth_login_privacy_note
import kekmech.ru.res_strings_cmp.bauth_password_field_label
import kekmech.ru.res_strings_cmp.bauth_public_directory
import kekmech.ru.res_strings_cmp.bauth_public_employee_schedules
import kekmech.ru.res_strings_cmp.bauth_public_qr_checkin
import kekmech.ru.res_strings_cmp.bauth_public_section_title
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiPrimaryButton
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private val MaxContentWidth = 520.dp
private val ScreenHorizontalPadding = 16.dp
private val ScreenTopPadding = 20.dp
private val ScreenBottomPadding = 24.dp
private val SectionSpacing = 16.dp
private val FormSpacing = 12.dp
private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val CardPadding = 16.dp
private val FieldCornerRadius = 10.dp
private val HeaderBadgeSize = 44.dp
private val HeaderBadgeCornerRadius = 10.dp
private val HeaderBadgeIconSize = 22.dp
private val HeaderRowSpacing = 12.dp
private val InputIconSize = 20.dp
private val ErrorCornerRadius = 10.dp
private val ErrorPadding = 12.dp
private val ErrorIconSize = 18.dp
private val ErrorContentSpacing = 10.dp
private val ServiceRowMinHeight = 56.dp
private val ServiceIconTileSize = 32.dp
private val ServiceIconTileRadius = 8.dp
private val ServiceIconSize = 18.dp
private val ServiceRowSpacing = 12.dp
private val ServiceDividerStartPadding = 60.dp
private val ChevronSize = 18.dp
private const val ErrorBorderAlpha = 0.35f
private const val DisabledBorderAlpha = 0.5f
private const val DividerAlpha = 0.6f

/**
 * Engineering-minimalism sign-in view for BARS MPEI.
 *
 * Credentials remain strictly in ephemeral composition state and are never persisted.
 * Uses [imePadding] inside the vertical scroll container so the soft keyboard never
 * obscures the sign-in button.
 */
@Composable
public fun BarsLoginView(
    state: BarsUiState.SignIn,
    onSignIn: (login: String, password: String) -> Unit,
    onOpenEmployeeSchedules: () -> Unit = {},
    onOpenDirectory: () -> Unit = {},
    onOpenQrScanner: () -> Unit = {},
) {
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val passwordFocusRequester = remember { FocusRequester() }
    val canSignIn = login.isNotBlank() && password.isNotBlank() && !state.busy

    val submitIfReady = {
        if (canSignIn) {
            focusManager.clearFocus()
            keyboardController?.hide()
            onSignIn(login.trim(), password)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MpeixTheme.palette.background)
            .imePadding()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = MaxContentWidth)
                .padding(
                    start = ScreenHorizontalPadding,
                    end = ScreenHorizontalPadding,
                    top = ScreenTopPadding,
                    bottom = ScreenBottomPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(SectionSpacing),
        ) {
            BarsLoginHeaderCard()

            BarsLoginFormCard(
                login = login,
                password = password,
                passwordVisible = passwordVisible,
                busy = state.busy,
                error = state.error,
                canSignIn = canSignIn,
                passwordFocusRequester = passwordFocusRequester,
                onLoginChange = { login = it },
                onPasswordChange = { password = it },
                onTogglePasswordVisibility = { passwordVisible = !passwordVisible },
                onNextField = { passwordFocusRequester.requestFocus() },
                onSubmit = submitIfReady,
            )

            PublicServicesSection(
                onOpenEmployeeSchedules = onOpenEmployeeSchedules,
                onOpenDirectory = onOpenDirectory,
                onOpenQrScanner = onOpenQrScanner,
            )
        }
    }
}

@Composable
private fun BarsLoginHeaderCard() {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        border = BorderStroke(CardBorderWidth, palette.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(FormSpacing),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HeaderRowSpacing),
            ) {
                Box(
                    modifier = Modifier
                        .size(HeaderBadgeSize)
                        .background(
                            color = palette.primaryContainer,
                            shape = RoundedCornerShape(HeaderBadgeCornerRadius),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MpeiIcons.Bars,
                        contentDescription = null,
                        tint = palette.onPrimaryContainer,
                        modifier = Modifier.size(HeaderBadgeIconSize),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.bauth_login_brand_title),
                        style = typography.header3,
                        color = palette.content,
                    )
                    Text(
                        text = stringResource(Res.string.bauth_login_brand_subtitle),
                        style = typography.paragraphNormal,
                        color = palette.contentVariant,
                    )
                }
            }
            HorizontalDivider(
                thickness = CardBorderWidth,
                color = palette.outline.copy(alpha = DividerAlpha),
            )
            Text(
                text = stringResource(Res.string.bauth_login_privacy_note),
                style = typography.labelNormal,
                color = palette.contentVariant,
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun BarsLoginFormCard(
    login: String,
    password: String,
    passwordVisible: Boolean,
    busy: Boolean,
    error: String?,
    canSignIn: Boolean,
    passwordFocusRequester: FocusRequester,
    onLoginChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onNextField: () -> Unit,
    onSubmit: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val fieldColors = barsLoginTextFieldColors()
    val fieldShape = RoundedCornerShape(FieldCornerRadius)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        border = BorderStroke(CardBorderWidth, palette.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(FormSpacing),
        ) {
            OutlinedTextField(
                value = login,
                onValueChange = onLoginChange,
                label = { Text(stringResource(Res.string.bauth_login_field_label)) },
                singleLine = true,
                enabled = !busy,
                shape = fieldShape,
                leadingIcon = {
                    Icon(
                        imageVector = MpeiIcons.Person,
                        contentDescription = null,
                        modifier = Modifier.size(InputIconSize),
                    )
                },
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(
                    onNext = { onNextField() },
                ),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                label = { Text(stringResource(Res.string.bauth_password_field_label)) },
                singleLine = true,
                enabled = !busy,
                shape = fieldShape,
                leadingIcon = {
                    Icon(
                        imageVector = MpeiIcons.Key,
                        contentDescription = null,
                        modifier = Modifier.size(InputIconSize),
                    )
                },
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(
                        onClick = onTogglePasswordVisibility,
                        enabled = !busy,
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) {
                                MpeiIcons.VisibilityOff
                            } else {
                                MpeiIcons.Visibility
                            },
                            contentDescription = if (passwordVisible) {
                                stringResource(Res.string.bauth_cd_hide_password)
                            } else {
                                stringResource(Res.string.bauth_cd_show_password)
                            },
                            modifier = Modifier.size(InputIconSize),
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { onSubmit() },
                ),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(passwordFocusRequester),
            )

            if (error != null) {
                BarsErrorBanner(message = localizedBarsError(error))
            }

            Spacer(modifier = Modifier.height(2.dp))

            MpeiPrimaryButton(
                text = stringResource(Res.string.bauth_action_sign_in),
                onClick = onSubmit,
                enabled = canSignIn,
                isLoading = busy,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun BarsErrorBanner(message: String) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(ErrorCornerRadius),
        color = palette.errorContainer,
        border = BorderStroke(CardBorderWidth, palette.error.copy(alpha = ErrorBorderAlpha)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ErrorPadding),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(ErrorContentSpacing),
        ) {
            Icon(
                imageVector = MpeiIcons.Error,
                contentDescription = null,
                tint = palette.onErrorContainer,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(ErrorIconSize),
            )
            Text(
                text = message,
                style = typography.paragraphNormal,
                color = palette.onErrorContainer,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PublicServicesSection(
    onOpenEmployeeSchedules: () -> Unit,
    onOpenDirectory: () -> Unit,
    onOpenQrScanner: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.bauth_public_section_title),
            style = typography.labelBig,
            color = palette.contentVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(CardCornerRadius),
            color = palette.surface,
            border = BorderStroke(CardBorderWidth, palette.outline),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                PublicServiceRow(
                    title = stringResource(Res.string.bauth_public_employee_schedules),
                    icon = MpeiIcons.Calendar,
                    onClick = onOpenEmployeeSchedules,
                )
                HorizontalDivider(
                    thickness = CardBorderWidth,
                    color = palette.outline.copy(alpha = DividerAlpha),
                    modifier = Modifier.padding(start = ServiceDividerStartPadding),
                )
                PublicServiceRow(
                    title = stringResource(Res.string.bauth_public_directory),
                    icon = MpeiIcons.Group,
                    onClick = onOpenDirectory,
                )
                HorizontalDivider(
                    thickness = CardBorderWidth,
                    color = palette.outline.copy(alpha = DividerAlpha),
                    modifier = Modifier.padding(start = ServiceDividerStartPadding),
                )
                PublicServiceRow(
                    title = stringResource(Res.string.bauth_public_qr_checkin),
                    icon = MpeiIcons.QrCode,
                    onClick = onOpenQrScanner,
                )
            }
        }
    }
}

@Composable
private fun PublicServiceRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ServiceRowMinHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = CardPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ServiceRowSpacing),
    ) {
        Box(
            modifier = Modifier
                .size(ServiceIconTileSize)
                .background(
                    color = palette.surfacePlus2,
                    shape = RoundedCornerShape(ServiceIconTileRadius),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(ServiceIconSize),
            )
        }
        Text(
            text = title,
            style = typography.paragraphNormalAccent,
            color = palette.content,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = MpeiIcons.ChevronRight,
            contentDescription = null,
            tint = palette.contentVariant,
            modifier = Modifier.size(ChevronSize),
        )
    }
}

@Composable
private fun barsLoginTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MpeixTheme.palette.content,
    unfocusedTextColor = MpeixTheme.palette.content,
    disabledTextColor = MpeixTheme.palette.contentDisabled,
    focusedContainerColor = MpeixTheme.palette.surfacePlus1,
    unfocusedContainerColor = MpeixTheme.palette.surfacePlus1,
    disabledContainerColor = MpeixTheme.palette.surfacePlus2,
    cursorColor = MpeixTheme.palette.primary,
    focusedBorderColor = MpeixTheme.palette.primary,
    unfocusedBorderColor = MpeixTheme.palette.outline,
    disabledBorderColor = MpeixTheme.palette.outline.copy(alpha = DisabledBorderAlpha),
    focusedLabelColor = MpeixTheme.palette.primary,
    unfocusedLabelColor = MpeixTheme.palette.contentVariant,
    disabledLabelColor = MpeixTheme.palette.contentDisabled,
    focusedLeadingIconColor = MpeixTheme.palette.primary,
    unfocusedLeadingIconColor = MpeixTheme.palette.contentVariant,
    disabledLeadingIconColor = MpeixTheme.palette.contentDisabled,
    focusedTrailingIconColor = MpeixTheme.palette.contentVariant,
    unfocusedTrailingIconColor = MpeixTheme.palette.contentVariant,
    disabledTrailingIconColor = MpeixTheme.palette.contentDisabled,
)
