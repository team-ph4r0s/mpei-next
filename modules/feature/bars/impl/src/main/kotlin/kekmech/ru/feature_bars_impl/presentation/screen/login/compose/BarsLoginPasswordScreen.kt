package kekmech.ru.feature_bars_impl.presentation.screen.login.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kekmech.ru.feature_bars_impl.domain.ExceptionWithId
import kekmech.ru.feature_bars_impl.presentation.screen.login.elm.BarsLoginEffect
import kekmech.ru.feature_bars_impl.presentation.screen.login.elm.BarsLoginEvent
import kekmech.ru.feature_bars_impl.presentation.screen.login.elm.BarsLoginEvent.Ui
import kekmech.ru.feature_bars_impl.presentation.screen.login.elm.BarsLoginPasswordState
import kekmech.ru.lib_elm_compose.EffectHandler
import kekmech.ru.ui_kit_buttons.LegacyButton
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

private const val PRIVACY_POLICY_URL =
    "https://github.com/team-ph4r0s/mpei-next/blob/main/docs/PRIVACY_POLICY.md"

private val VisibilityIcon: ImageVector by lazy {
    buildIcon(
        name = "Visibility",
        pathData = "M12,4.5C7,4.5 2.73,7.61 1,12c1.73,4.39 6,7.5 11,7.5s9.27,-3.11 11,-7.5" +
            "c-1.73,-4.39 -6,-7.5 -11,-7.5zM12,17c-2.76,0 -5,-2.24 -5,-5s2.24,-5 5,-5 " +
            "5,2.24 5,5 -2.24,5 -5,5zM12,9c-1.66,0 -3,1.34 -3,3s1.34,3 3,3 3,-1.34 3,-3 " +
            "-1.34,-3 -3,-3z",
    )
}

private val VisibilityOffIcon: ImageVector by lazy {
    buildIcon(
        name = "VisibilityOff",
        pathData = "M12,7c2.76,0 5,2.24 5,5 0,0.65 -0.13,1.26 -0.36,1.83l2.92,2.92" +
            "c1.51,-1.26 2.7,-2.89 3.43,-4.75 -1.73,-4.39 -6,-7.5 -11,-7.5 " +
            "-1.4,0 -2.74,0.25 -3.98,0.7l2.16,2.16C10.74,7.13 11.35,7 12,7z" +
            "M2,4.27l2.28,2.28 0.46,0.46C3.08,8.3 1.78,10.02 1,12c1.73,4.39 6,7.5 11,7.5 " +
            "1.55,0 3.03,-0.3 4.38,-0.84l0.42,0.42L19.73,22 21,20.73 3.27,3 2,4.27z" +
            "M7.53,9.8l1.55,1.55c-0.05,0.21 -0.08,0.43 -0.08,0.65 0,1.66 1.34,3 3,3 " +
            "0.22,0 0.44,-0.03 0.65,-0.08l1.55,1.55c-0.67,0.33 -1.41,0.53 -2.2,0.53 " +
            "-2.76,0 -5,-2.24 -5,-5 0,-0.79 0.2,-1.53 0.53,-2.2z" +
            "M11.84,9.02l3.15,3.15 0.02,-0.16c0,-1.66 -1.34,-3 -3,-3l-0.17,0.01z",
    )
}

private fun buildIcon(name: String, pathData: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(
        pathData = addPathNodes(pathData),
        fill = SolidColor(Color.Black),
    ).build()

@Composable
internal fun BarsLoginPasswordScreen(
    onAccept: (BarsLoginEvent) -> Unit,
    state: BarsLoginPasswordState,
    effects: Flow<BarsLoginEffect>,
) {
    var login by rememberSaveable { mutableStateOf(state.login) }
    var password by remember { mutableStateOf(state.password) }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var wrongCredentialsAlert by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = "Вход в БАРС МЭИ",
                navigationIcon = { BackIconButton { onAccept(Ui.Click.Back) } },
            )
        },
        bottomBar = {
            val isContinueEnabled by remember {
                derivedStateOf { login.isNotEmpty() && password.isNotEmpty() }
            }
            LegacyButton(
                text = "Продолжить",
                onClick = { onAccept(Ui.Click.SubmitLoginPassword(login, password)) },
                enabled = isContinueEnabled,
                loading = state.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
        },
        containerColor = MpeixTheme.palette.background,
        contentColor = MpeixTheme.palette.content,
        modifier = Modifier
            .navigationBarsPadding()
            .imePadding(),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            val shape = RoundedCornerShape(8.dp)
            OutlinedTextField(
                value = login,
                onValueChange = {
                    wrongCredentialsAlert = false
                    login = it
                },
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                label = { Text("Логин") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                singleLine = true,
            )
            OutlinedTextField(
                value = password,
                onValueChange = {
                    wrongCredentialsAlert = false
                    password = it
                },
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                label = { Text("Пароль") },
                visualTransformation = if (isPasswordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(
                        onClick = { isPasswordVisible = !isPasswordVisible },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                        Icon(
                            imageVector = if (isPasswordVisible) VisibilityOffIcon else VisibilityIcon,
                            contentDescription = if (isPasswordVisible) {
                                "Скрыть пароль"
                            } else {
                                "Показать пароль"
                            },
                            tint = MpeixTheme.palette.contentVariant,
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        val isContinueEnabled = login.isNotEmpty() && password.isNotEmpty()
                        if (isContinueEnabled) {
                            onAccept(Ui.Click.SubmitLoginPassword(login, password))
                        }
                    }
                ),
                singleLine = true,
                textStyle = if (isPasswordVisible) {
                    LocalTextStyle.current
                } else {
                    LocalTextStyle.current.copy(
                        letterSpacing = 6.sp,
                        fontWeight = FontWeight.Bold,
                    )
                },
                supportingText = {
                    if (wrongCredentialsAlert) {
                        Text(
                            text = "Неверный логин или пароль",
                            color = MpeixTheme.palette.redMarkColor,
                        )
                    }
                }
            )
            Text(
                text = buildAnnotatedString {
                    append("Нажимая «Продолжить» вы соглашаетесь с ")
                    withLink(
                        LinkAnnotation.Url(
                            url = PRIVACY_POLICY_URL,
                            styles = TextLinkStyles(style = SpanStyle(color = MpeixTheme.palette.primary)),
                        )
                    ) {
                        append("политикой конфиденциальности")
                    }
                },
                style = MpeixTheme.typography.paragraphNormal,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            )
            if (state.failure != null) {
                ErrorBlock(state.failure)
            }
        }
    }

    EffectHandler(effects) { effect ->
        when (effect) {
            is BarsLoginEffect.ShowInvalidCredsText -> wrongCredentialsAlert = true
            else -> Unit
        }
    }
}

@Preview
@Composable
private fun BarsLoginPasswordScreenPreview() {
    MpeixTheme {
        BarsLoginPasswordScreen(
            onAccept = { /* no-op */ },
            state = BarsLoginPasswordState(
                failure = ExceptionWithId(RuntimeException()),
            ),
            effects = emptyFlow(),
        )
    }
}