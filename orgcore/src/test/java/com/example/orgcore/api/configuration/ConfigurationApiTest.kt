package com.example.orgcore.api.configuration

import android.content.Context
import com.example.orgcore.SDKComponent
import com.example.orgcore.internal.ServicesProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ConfigurationApiTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication().applicationContext
        SDKComponent.SDKContext.initialize(context)
    }

    @Test
    fun `getters return cached attendance setting values`() = runTest {
        val settings = ServicesProvider.getAttendanceSettings(context)
        settings.minPartialDayDurationMillis.updateData(900_000L)
        settings.maxPartialDayDurationMillis.updateData(14_400_000L)
        settings.workStartMillisOfDay.updateData(28_800_000L)
        settings.workEndMillisOfDay.updateData(61_200_000L)

        assertEquals(900_000L, ConfigurationApi.getMinPartialDayDurationMillis())
        assertEquals(14_400_000L, ConfigurationApi.getMaxPartialDayDurationMillis())
        assertEquals(28_800_000L, ConfigurationApi.getWorkStartMillisOfDay())
        assertEquals(61_200_000L, ConfigurationApi.getWorkEndMillisOfDay())
    }

    @Test
    fun `observers emit cached attendance setting values`() = runTest {
        val settings = ServicesProvider.getAttendanceSettings(context)
        settings.minPartialDayDurationMillis.updateData(1_800_000L)
        settings.maxPartialDayDurationMillis.updateData(21_600_000L)
        settings.workStartMillisOfDay.updateData(32_400_000L)
        settings.workEndMillisOfDay.updateData(64_800_000L)

        assertEquals(1_800_000L, ConfigurationApi.observeMinPartialDayDurationMillis().first())
        assertEquals(21_600_000L, ConfigurationApi.observeMaxPartialDayDurationMillis().first())
        assertEquals(32_400_000L, ConfigurationApi.observeWorkStartMillisOfDay().first())
        assertEquals(64_800_000L, ConfigurationApi.observeWorkEndMillisOfDay().first())
    }

    @Test
    fun `absent settings return zero defaults`() = runTest {
        val settings = ServicesProvider.getAttendanceSettings(context)
        settings.minPartialDayDurationMillis.remove()
        settings.maxPartialDayDurationMillis.remove()
        settings.workStartMillisOfDay.remove()
        settings.workEndMillisOfDay.remove()

        assertEquals(0L, ConfigurationApi.getMinPartialDayDurationMillis())
        assertEquals(0L, ConfigurationApi.getMaxPartialDayDurationMillis())
        assertEquals(0L, ConfigurationApi.getWorkStartMillisOfDay())
        assertEquals(0L, ConfigurationApi.getWorkEndMillisOfDay())
    }
}
