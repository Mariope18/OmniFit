package com.omnifit.shared.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.omnifit.shared.storage.db.OMNIFIT_DB_NAME
import com.omnifit.shared.storage.db.OmniFitDatabase
import com.omnifit.shared.storage.db.buildOmniFitDatabase
import com.omnifit.shared.storage.preferences.OMNIFIT_PREFS_FILE
import com.omnifit.shared.storage.preferences.createPreferencesDataStore

fun createAndroidDatabase(context: Context): OmniFitDatabase {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath(OMNIFIT_DB_NAME)
    val builder = Room.databaseBuilder<OmniFitDatabase>(
        context = appContext,
        name = dbFile.absolutePath
    )
    return buildOmniFitDatabase(builder)
}

fun createAndroidPreferencesDataStore(context: Context): DataStore<Preferences> {
    val appContext = context.applicationContext
    return createPreferencesDataStore {
        appContext.filesDir.resolve(OMNIFIT_PREFS_FILE).absolutePath
    }
}
