package com.nuvio.app.features.backup

import androidx.compose.runtime.Composable

@Composable
internal actual fun rememberBackupFilePicker(onResult: (Result<String>) -> Unit): (() -> Unit)? = null
