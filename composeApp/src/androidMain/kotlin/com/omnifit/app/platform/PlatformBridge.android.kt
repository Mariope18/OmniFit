package com.omnifit.app.platform

import android.content.Context
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.omnifit.shared.storage.OmniFitLocalRepository
import com.omnifit.shared.storage.createAndroidDatabase
import com.omnifit.shared.storage.createAndroidPreferencesDataStore
import com.omnifit.shared.storage.preferences.UserSettingsRepository
import java.io.File

private object AndroidSingletonStore {
    @Volatile
    private var instance: OmniFitAppDependencies? = null

    fun get(context: Context): OmniFitAppDependencies {
        return instance ?: synchronized(this) {
            instance ?: run {
                val appContext = context.applicationContext
                val db = createAndroidDatabase(appContext)
                val settings = UserSettingsRepository(createAndroidPreferencesDataStore(appContext))
                val repository = OmniFitLocalRepository(db, settings)
                OmniFitAppDependencies(repository = repository, settings = settings)
                    .also { instance = it }
            }
        }
    }
}

@Composable
actual fun rememberOmniFitDependencies(): OmniFitAppDependencies {
    val context = LocalContext.current.applicationContext
    return remember(context) { AndroidSingletonStore.get(context) }
}

@Composable
actual fun rememberAvatarPickerLauncher(onAvatarPicked: (String?) -> Unit): () -> Unit {
    val context = LocalContext.current.applicationContext
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val savedPath = runCatching {
            val avatarsDir = File(context.filesDir, "avatars").apply { mkdirs() }
            val dest = File(avatarsDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
            avatarsDir.listFiles()?.forEach { old -> if (old != dest) old.delete() }
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
        }.getOrNull()
        if (savedPath != null) {
            onAvatarPicked(savedPath)
        }
    }

    return remember(launcher) {
        {
            launcher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }
}

@Composable
actual fun rememberLocalImageBitmap(path: String?): ImageBitmap? {
    return remember(path) {
        if (path.isNullOrBlank()) return@remember null
        val file = File(path)
        if (!file.exists()) return@remember null
        runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

@Composable
actual fun rememberHtmlPrinter(): (jobName: String, html: String) -> Boolean {
    val context = LocalContext.current
    return remember(context) {
        var activeWebView: android.webkit.WebView? = null
        { jobName: String, html: String ->
            runCatching {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? android.print.PrintManager
                    ?: return@runCatching false
                val safeName = jobName.replace(Regex("[^a-zA-Z0-9 _.-]"), "_").ifBlank { "OmniFit_Archivio" }
                val webView = android.webkit.WebView(context)
                activeWebView = webView
                webView.webViewClient = object : android.webkit.WebViewClient() {
                    override fun onPageFinished(view: android.webkit.WebView?, url: String?) {
                        if (view == null) return
                        val adapter = view.createPrintDocumentAdapter(safeName)
                        printManager.print(
                            safeName,
                            adapter,
                            android.print.PrintAttributes.Builder().build()
                        )
                        activeWebView = null
                    }
                }
                webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
                true
            }.getOrDefault(false)
        }
    }
}
