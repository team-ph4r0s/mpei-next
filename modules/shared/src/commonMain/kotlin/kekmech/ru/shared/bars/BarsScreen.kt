package kekmech.ru.shared.bars

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_bars_shared.BarsController
import kekmech.ru.feature_bars_shared.BarsUiState
import kekmech.ru.lib_bars_client.BarsPortalCategory
import kekmech.ru.lib_bars_client.BarsPortalRouter
import kekmech.ru.lib_bars_parser.BarsRole
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.action_retry
import kekmech.ru.res_strings_cmp.bauth_err_empty_code
import kekmech.ru.res_strings_cmp.bauth_err_empty_credentials
import kekmech.ru.res_strings_cmp.bauth_err_multi_student
import kekmech.ru.res_strings_cmp.bauth_err_network
import kekmech.ru.res_strings_cmp.bauth_err_resend_failed
import kekmech.ru.res_strings_cmp.bauth_err_session_expired
import kekmech.ru.res_strings_cmp.bauth_err_unexpected_response
import kekmech.ru.res_strings_cmp.bauth_failed_title
import kekmech.ru.res_strings_cmp.loading
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_shimmer.MpeiErrorState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private val ScreenHorizontalPadding = 16.dp
private val ScreenVerticalPadding = 16.dp
private val SectionSpacing = 12.dp
private val BannerTopPadding = 8.dp
private val LoadingIndicatorSize = 20.dp
private val LoadingIndicatorStrokeWidth = 2.dp
private val LoadingIndicatorSpacing = 12.dp
private val ErrorIconSize = 32.dp
private const val HeaderSkeletonLines = 2
private const val BodySkeletonLines = 3
private const val BodySkeletonCount = 2

/** The BARS section: draws what [controller] says and reports the taps to it. */
@Composable
public fun BarsScreen(
    controller: BarsController,
    onOpenPortal: (url: String, title: String) -> Unit = { _, _ -> },
    onOpenEmployeeSchedules: () -> Unit = {},
    onOpenDirectory: () -> Unit = {},
    onOpenQrScanner: () -> Unit = {},
    onOpenQrPresenter: () -> Unit = {},
    onOpenTeacherSchedule: (String) -> Unit = {},
    onOpenDisciplineNotes: (String) -> Unit = {},
) {
    val state by controller.state.collectAsState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MpeixTheme.palette.background),
    ) {
        when (val current = state) {
            BarsUiState.Starting -> StartingView()
            is BarsUiState.Failed -> Centered {
                MpeiErrorState(
                    title = stringResource(Res.string.bauth_failed_title),
                    message = localizedBarsError(current.message),
                    retryLabel = stringResource(Res.string.action_retry),
                    onRetry = { controller.start() },
                    icon = {
                        Icon(
                            imageVector = MpeiIcons.Error,
                            contentDescription = null,
                            modifier = Modifier.size(ErrorIconSize),
                            tint = MpeixTheme.palette.error,
                        )
                    },
                )
            }
            is BarsUiState.SignIn -> BarsLoginView(
                state = current,
                onSignIn = { login, password -> controller.signIn(login, password) },
                onOpenEmployeeSchedules = onOpenEmployeeSchedules,
                onOpenDirectory = onOpenDirectory,
                onOpenQrScanner = onOpenQrScanner,
            )
            is BarsUiState.Code -> BarsTwoFactorView(
                state = current,
                onSubmit = { controller.submitCode(it) },
                onResend = { controller.resendCode(it) },
                onBack = { controller.backToSignIn() },
            )
            is BarsUiState.Content -> {
                var showCheatsheet by remember { mutableStateOf(false) }
                Column(modifier = Modifier.fillMaxSize()) {
                    BarsRoleSwitcher(
                        activeRole = current.activeRole,
                        availableRoles = current.availableRoles,
                        onSelectRole = controller::selectRole,
                        modifier = Modifier.padding(top = BannerTopPadding),
                    )
                    if (current.activeRole != BarsRole.STUDENT) {
                        BarsSessionBanner(
                            offline = current.offline,
                            error = current.error?.let { localizedBarsError(it) },
                            onRetry = controller::refresh,
                            modifier = Modifier.padding(horizontal = ScreenHorizontalPadding, vertical = BannerTopPadding),
                        )
                    }
                    if (current.activeRole == BarsRole.STUDENT) {
                        ContentView(
                            state = current,
                            onSemester = { controller.selectSemester(it) },
                            onTab = { controller.selectTab(it) },
                            onRefresh = { controller.refresh() },
                            onSignOut = { controller.signOut() },
                            onOpenQrScanner = onOpenQrScanner,
                            onOpenTeacherSchedule = onOpenTeacherSchedule,
                            onOpenDisciplineNotes = onOpenDisciplineNotes,
                            onOpenPortalServices = {
                                val entry = BarsPortalRouter.entriesFor(BarsPortalCategory.COMMON).firstOrNull()
                                if (entry != null) {
                                    onOpenPortal(entry.url, entry.title)
                                }
                            },
                        )
                    } else {
                        BarsWorkspaceHubScreen(
                            activeRole = current.activeRole,
                            userName = current.studentName,
                            onOpenPortal = onOpenPortal,
                            onOpenEmployeeSchedules = onOpenEmployeeSchedules,
                            onOpenDirectory = onOpenDirectory,
                            onOpenQrPresenter = onOpenQrPresenter,
                            onOpenQrScanner = onOpenQrScanner,
                            onOpenCheatsheet = { showCheatsheet = true },
                            onSignOut = { controller.signOut() },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (showCheatsheet) {
                    BarsCheatsheetSheet(
                        initialRole = current.activeRole,
                        onDismiss = { showCheatsheet = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun StartingView() {
    val palette = MpeixTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = ScreenHorizontalPadding, vertical = ScreenVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LoadingIndicatorSpacing),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(LoadingIndicatorSize),
                color = palette.primary,
                trackColor = palette.surfacePlus3,
                strokeWidth = LoadingIndicatorStrokeWidth,
            )
            Text(
                text = stringResource(Res.string.loading),
                style = MpeixTheme.typography.paragraphNormal,
                color = palette.contentVariant,
            )
        }
        MpeiSkeletonCard(lines = HeaderSkeletonLines)
        repeat(BodySkeletonCount) {
            MpeiSkeletonCard(lines = BodySkeletonLines)
        }
    }
}

@Composable
internal fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

@Composable
internal fun ErrorText(message: String?) {
    if (message != null) {
        Text(
            text = localizedBarsError(message),
            color = MpeixTheme.palette.error,
            style = MpeixTheme.typography.paragraphNormal,
        )
    }
}

@Composable
internal fun localizedBarsError(raw: String): String = when (raw) {
    BarsController.ERROR_EMPTY_CREDENTIALS -> stringResource(Res.string.bauth_err_empty_credentials)
    BarsController.ERROR_EMPTY_CODE -> stringResource(Res.string.bauth_err_empty_code)
    BarsController.ERROR_RESEND_FAILED -> stringResource(Res.string.bauth_err_resend_failed)
    BarsController.ERROR_MULTI_STUDENT -> stringResource(Res.string.bauth_err_multi_student)
    BarsController.ERROR_SESSION_EXPIRED -> stringResource(Res.string.bauth_err_session_expired)
    BarsController.ERROR_UNEXPECTED_RESPONSE -> stringResource(Res.string.bauth_err_unexpected_response)
    BarsController.ERROR_NETWORK -> stringResource(Res.string.bauth_err_network)
    else -> raw
}
