package com.nuvio.app.features.backup

import androidx.compose.runtime.Composable

internal const val MaxBackupBytes = 64 * 1024 * 1024

/** Opens the system file picker for a backup, or null where this isn't supported. */
@Composable
internal expect fun rememberBackupFilePicker(onResult: (Result<String>) -> Unit): (() -> Unit)?
