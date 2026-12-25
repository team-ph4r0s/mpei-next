package kekmech.ru.shared.navigation

import androidx.compose.runtime.Composable

/** Intercepts platform back navigation when [enabled] is true. */
@Composable
public expect fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
)
