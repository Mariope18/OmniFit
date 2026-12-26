package com.omnifit.app.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import com.omnifit.shared.storage.OmniFitLocalRepository
import com.omnifit.shared.storage.preferences.UserSettingsRepository

class OmniFitAppDependencies(
    val repository: OmniFitLocalRepository,
    val settings: UserSettingsRepository
)

@Composable
expect fun rememberOmniFitDependencies(): OmniFitAppDependencies

@Composable
expect fun rememberAvatarPickerLauncher(onAvatarPicked: (String?) -> Unit): () -> Unit

@Composable
expect fun rememberLocalImageBitmap(path: String?): ImageBitmap?

@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)

@Composable
expect fun rememberHtmlPrinter(): (jobName: String, html: String) -> Boolean
