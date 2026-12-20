package com.omnifit.shared.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.omnifit.shared.storage.db.OmniFitDatabase
import com.omnifit.shared.storage.db.buildOmniFitDatabase
import com.omnifit.shared.storage.preferences.createPreferencesDataStore

fun createInMemoryJvmDatabase(): OmniFitDatabase {
    val builder = Room.inMemoryDatabaseBuilder<OmniFitDatabase>()
    return buildOmniFitDatabase(builder)
}

fun createJvmPreferencesDataStore(filePath: String): DataStore<Preferences> =
    createPreferencesDataStore { filePath }
