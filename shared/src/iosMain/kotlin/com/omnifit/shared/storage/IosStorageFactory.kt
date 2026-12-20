package com.omnifit.shared.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.omnifit.shared.storage.db.OMNIFIT_DB_NAME
import com.omnifit.shared.storage.db.OmniFitDatabase
import com.omnifit.shared.storage.db.buildOmniFitDatabase
import com.omnifit.shared.storage.preferences.OMNIFIT_PREFS_FILE
import com.omnifit.shared.storage.preferences.createPreferencesDataStore
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
private fun iosDocumentsDirectory(): String {
    val url = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null
    )
    return requireNotNull(url?.path) { "Unable to resolve iOS NSDocumentDirectory" }
}

fun createIosDatabase(): OmniFitDatabase {
    val dbFilePath = "${iosDocumentsDirectory()}/$OMNIFIT_DB_NAME"
    val builder = Room.databaseBuilder<OmniFitDatabase>(name = dbFilePath)
    return buildOmniFitDatabase(builder)
}

fun createIosPreferencesDataStore(): DataStore<Preferences> =
    createPreferencesDataStore {
        "${iosDocumentsDirectory()}/$OMNIFIT_PREFS_FILE"
    }
