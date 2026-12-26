package com.omnifit.app.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import com.omnifit.shared.storage.OmniFitLocalRepository
import com.omnifit.shared.storage.createIosDatabase
import com.omnifit.shared.storage.createIosPreferencesDataStore
import com.omnifit.shared.storage.preferences.UserSettingsRepository

private object IosSingletonStore {
    val instance: OmniFitAppDependencies by lazy {
        val db = createIosDatabase()
        val settings = UserSettingsRepository(createIosPreferencesDataStore())
        val repository = OmniFitLocalRepository(db, settings)
        OmniFitAppDependencies(repository = repository, settings = settings)
    }
}

@Composable
actual fun rememberOmniFitDependencies(): OmniFitAppDependencies =
    remember { IosSingletonStore.instance }

@Composable
actual fun rememberAvatarPickerLauncher(onAvatarPicked: (String?) -> Unit): () -> Unit =
    remember { {} }

@Composable
actual fun rememberLocalImageBitmap(path: String?): ImageBitmap? = null

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit

@Composable
actual fun rememberHtmlPrinter(): (jobName: String, html: String) -> Boolean =
    remember { { _, _ -> false } }
