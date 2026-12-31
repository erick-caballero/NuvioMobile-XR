package com.nuvio.app.core.ui

import androidx.compose.runtime.Composable

@Composable
expect fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
)

/** Goes back like the system gesture does, to whatever is open. Null where the system offers no such thing. */
@Composable
expect fun rememberPlatformBack(): (() -> Unit)?
