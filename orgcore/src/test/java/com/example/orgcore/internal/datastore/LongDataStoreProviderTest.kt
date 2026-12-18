package com.example.orgcore.internal.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LongDataStoreProviderTest {

    private class InMemoryDataStore : DataStore<Preferences> {
        private val _data = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = _data

        override suspend fun updateData(
            transform: suspend (Preferences) -> Preferences
        ): Preferences {
            val newData = transform(_data.value)
            _data.value = newData
            return newData
        }
    }

    private lateinit var longDataStoreProvider: LongDataStoreProvider

    @Before
    fun setup() {
        longDataStoreProvider = LongDataStoreProvider(InMemoryDataStore())
    }

    @Test
    fun `put then observe returns stored long and contains is true`() = runTest {
        longDataStoreProvider.put("key", 28_800_000L)

        assertEquals(28_800_000L, longDataStoreProvider.observe("key", 0L).first())
        assertTrue(longDataStoreProvider.contains("key"))
    }

    @Test
    fun `observe missing key returns default and contains is false`() = runTest {
        assertEquals(0L, longDataStoreProvider.observe("missing", 0L).first())
        assertFalse(longDataStoreProvider.contains("missing"))
    }

    @Test
    fun `remove returns previous value and clears key`() = runTest {
        longDataStoreProvider.put("key", 1000L)

        assertEquals(1000L, longDataStoreProvider.remove("key"))
        assertFalse(longDataStoreProvider.contains("key"))
        assertNull(longDataStoreProvider.remove("missing"))
    }

    @Test
    fun `getAll returns stored entries and clear removes them`() = runTest {
        longDataStoreProvider.put("first", 1L)
        longDataStoreProvider.put("second", 2L)

        val all = longDataStoreProvider.getAll().first()
        assertEquals(2, all.size)
        assertEquals(1L, all["first"])
        assertEquals(2L, all["second"])

        longDataStoreProvider.clear()
        assertTrue(longDataStoreProvider.getAll().first().isEmpty())
    }
}
