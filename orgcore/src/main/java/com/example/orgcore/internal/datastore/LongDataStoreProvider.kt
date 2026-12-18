package com.example.orgcore.internal.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import com.example.orgcore.internal.internal.datastore.DataStoreProviderDefault

internal class LongDataStoreProvider(
    dataStore: DataStore<Preferences>
) : DataStoreProviderDefault<Long>(dataStore) {

    override fun getPreferenceKey(key: String): Preferences.Key<Long> {
        return longPreferencesKey(key)
    }
}
