package com.example.orgcore.internal.commun.sync

import android.content.Context
import com.example.orgcore.api.account.model.AccountUserType
import com.example.orgcore.api.model.SyncResult
import com.example.orgcore.internal.FakeDataStoreProvider
import com.example.orgcore.internal.account.AccountSettingsImpl
import com.example.orgcore.internal.account.Authentication.mapper.toDBAccount
import com.example.orgcore.internal.account.Authentication.provider.AuthenticationProvider
import com.example.orgcore.internal.account.Authentication.provider.FakeAuthenticationProvider
import com.example.orgcore.internal.account.FakeAccountProvider
import com.example.orgcore.internal.account.FakeFailingAccountProvider
import com.example.orgcore.internal.account.cache.RelatedUserAccountCache
import com.example.orgcore.internal.account.cache.UserAccountCache
import com.example.orgcore.internal.account.model.Account
import com.example.orgcore.internal.account.request.FakeAccountOwnerRequest
import com.example.orgcore.internal.account.request.FakeRequestRelatedUserAccount
import com.example.orgcore.internal.account.sync.RelatedAccountsSynchronizer
import com.example.orgcore.internal.account.sync.UserAccountSynchronizer
import com.example.orgcore.internal.attendance.FakeAttendanceSettings
import com.example.orgcore.internal.attendance.ThrowingDataStoreItemProvider
import com.example.orgcore.internal.attendance.cache.UserAttendanceConfigurationCache
import com.example.orgcore.internal.attendance.cache.UserAttendanceRapportCache
import com.example.orgcore.internal.attendance.request.FakeUserAttendanceConfigurationRequest
import com.example.orgcore.internal.attendance.request.FakeUserAttendanceRapportRequest
import com.example.orgcore.internal.attendance.sync.UserAttendanceConfigurationSynchronizer
import com.example.orgcore.internal.attendance.sync.UserAttendanceRapportSynchronizer
import com.example.orgcore.internal.commun.FakeData
import com.example.orgdatabase.public.api.AccountDataApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class FullSyncPipelineIntegrationTest {

    private lateinit var context: Context
    private lateinit var authenticationProvider: AuthenticationProvider
    private lateinit var fakeAccountProvider: FakeAccountProvider
    private lateinit var accountDataApi: AccountDataApi
    private lateinit var userAccountCache: UserAccountCache
    private lateinit var relatedUserAccountCache: RelatedUserAccountCache
    private lateinit var attendanceCache: UserAttendanceRapportCache
    private lateinit var accountSettings: AccountSettingsImpl
    private lateinit var attendanceSettings: FakeAttendanceSettings
    private lateinit var dataStoreProvider: FakeDataStoreProvider<Boolean>
    private lateinit var userRequest: FakeAccountOwnerRequest
    private lateinit var relatedRequest: FakeRequestRelatedUserAccount
    private lateinit var attendanceRequest: FakeUserAttendanceRapportRequest
    private lateinit var attendanceConfigurationRequest: FakeUserAttendanceConfigurationRequest
    private lateinit var userSynchronizer: UserAccountSynchronizer
    private lateinit var relatedSynchronizer: RelatedAccountsSynchronizer
    private lateinit var configurationSynchronizer: UserAttendanceConfigurationSynchronizer
    private lateinit var attendanceSynchronizer: UserAttendanceRapportSynchronizer
    private lateinit var accountCompositeSynchronizer: CompositeSynchronizer
    private lateinit var attendanceCompositeSynchronizer: CompositeSynchronizer
    private lateinit var sequentialSynchronizer: SequentialSynchronizer

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication().applicationContext
        authenticationProvider = FakeAuthenticationProvider()
        fakeAccountProvider = FakeAccountProvider()
        accountDataApi = AccountDataApi(context, fakeAccountProvider)
        userAccountCache = UserAccountCache(accountDataApi)
        relatedUserAccountCache = RelatedUserAccountCache(accountDataApi)
        attendanceCache = UserAttendanceRapportCache(accountDataApi)
        dataStoreProvider = FakeDataStoreProvider()
        accountSettings = AccountSettingsImpl(dataStoreProvider)
        attendanceSettings = FakeAttendanceSettings()

        userRequest = FakeAccountOwnerRequest(authenticationProvider)
        relatedRequest = FakeRequestRelatedUserAccount(authenticationProvider)
        attendanceRequest = FakeUserAttendanceRapportRequest(authenticationProvider)
        attendanceConfigurationRequest = FakeUserAttendanceConfigurationRequest(authenticationProvider)

        userSynchronizer = UserAccountSynchronizer(userRequest, userAccountCache, accountSettings)
        relatedSynchronizer = RelatedAccountsSynchronizer(relatedRequest, relatedUserAccountCache, accountSettings)
        configurationSynchronizer = UserAttendanceConfigurationSynchronizer(
            attendanceConfigurationRequest,
            UserAttendanceConfigurationCache(attendanceSettings),
            attendanceSettings
        )
        attendanceSynchronizer = UserAttendanceRapportSynchronizer(attendanceRequest, attendanceCache, accountSettings)

        accountCompositeSynchronizer = CompositeSynchronizer(listOf(userSynchronizer, relatedSynchronizer))
        attendanceCompositeSynchronizer = CompositeSynchronizer(
            listOf(configurationSynchronizer, attendanceSynchronizer)
        )
        sequentialSynchronizer = SequentialSynchronizer(
            listOf(accountCompositeSynchronizer, attendanceCompositeSynchronizer)
        )
    }

    @Test
    fun `full sequential and composite sync pipeline successfully synchronizes all subsystems`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        val mockAccount = FakeData.Employee.account.toDBAccount(isUser = true).copy(id = 1L, serverId = "3")
        fakeAccountProvider.addFakeAccount(mockAccount)

        relatedRequest.accountsOverride = listOf(
            Account(id = "10", name = "Worker 1", email = "w1@example.com", phoneNumber = "123", image = null, type = AccountUserType.WORKER)
        )

        val result = sequentialSynchronizer.synchronize()

        assertEquals(SyncResult.Success, result)
        assertTrue(sequentialSynchronizer.isSynchronized())
        assertTrue(accountCompositeSynchronizer.isSynchronized())
        assertTrue(attendanceCompositeSynchronizer.isSynchronized())
        assertTrue(userSynchronizer.isSynchronized())
        assertTrue(relatedSynchronizer.isSynchronized())
        assertTrue(configurationSynchronizer.isSynchronized())
        assertTrue(attendanceSynchronizer.isSynchronized())

        val expectedConfiguration = FakeData.getFakeData(AccountUserType.WORKER).attendanceConfiguration
        assertEquals(
            expectedConfiguration.weekendDays,
            attendanceSettings.weekendDays.getData(emptySet())
        )
        assertEquals(
            expectedConfiguration.staticHolidays,
            attendanceSettings.staticHolidays.getData(emptyList())
        )
        assertEquals(
            expectedConfiguration.dynamicHolidays,
            attendanceSettings.dynamicHolidays.getData(emptyMap())
        )
        assertEquals(
            expectedConfiguration.minPartialDayDurationMillis,
            attendanceSettings.minPartialDayDurationMillis.getData(0L)
        )
        assertEquals(
            expectedConfiguration.maxPartialDayDurationMillis,
            attendanceSettings.maxPartialDayDurationMillis.getData(0L)
        )
        assertEquals(
            expectedConfiguration.workStartMillisOfDay,
            attendanceSettings.workStartMillisOfDay.getData(0L)
        )
        assertEquals(
            expectedConfiguration.workEndMillisOfDay,
            attendanceSettings.workEndMillisOfDay.getData(0L)
        )
        assertTrue(attendanceSettings.isUserAttendanceConfigurationSynchronized.getData(false))

        // Verify exact database persistence across user account, related accounts, and attendance records
        assertNotNull(fakeAccountProvider.getUserAccount())
        assertEquals(2, fakeAccountProvider.accounts.size)
        assertEquals(FakeData.getFakeData(AccountUserType.WORKER).attendance.size, fakeAccountProvider.attendanceRecords.size)
    }

    @Test
    fun `full sync pipeline handles partial failure when attendance synchronization fails`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        val mockAccount = FakeData.Employee.account.toDBAccount(isUser = true).copy(id = 1L, serverId = "3")
        fakeAccountProvider.addFakeAccount(mockAccount)

        relatedRequest.accountsOverride = listOf(
            Account(id = "10", name = "Worker 1", email = "w1@example.com", phoneNumber = "123", image = null, type = AccountUserType.WORKER)
        )

        // Force attendance sync failure using failing provider for attendances
        val failingProvider = FakeFailingAccountProvider(failAttendanceSave = true)
        failingProvider.addFakeAccount(mockAccount)
        val failingApi = AccountDataApi(context, failingProvider)
        val failingUserCache = UserAccountCache(failingApi)
        val failingRelatedCache = RelatedUserAccountCache(failingApi)
        val failingAttendanceCache = UserAttendanceRapportCache(failingApi)

        val failingUserSync = UserAccountSynchronizer(userRequest, failingUserCache, accountSettings)
        val failingRelatedSync = RelatedAccountsSynchronizer(relatedRequest, failingRelatedCache, accountSettings)
        val failingAttendanceSync = UserAttendanceRapportSynchronizer(attendanceRequest, failingAttendanceCache, accountSettings)

        val failingAccountComposite = CompositeSynchronizer(listOf(failingUserSync, failingRelatedSync))
        val failingAttendanceComposite = CompositeSynchronizer(
            listOf(configurationSynchronizer, failingAttendanceSync)
        )
        val failingSequential = SequentialSynchronizer(
            listOf(failingAccountComposite, failingAttendanceComposite)
        )

        val result = failingSequential.synchronize()

        assertTrue(result is SyncResult.PartialSuccess)
        assertTrue(!failingSequential.isSynchronized())
        // Verify account and configuration sync succeeded while attendance rapport failed (no attendance records)
        assertNotNull(failingProvider.getUserAccount())
        assertEquals(2, failingProvider.accounts.size)
        assertTrue(attendanceSettings.isUserAttendanceConfigurationSynchronized.getData(false))
        assertTrue(failingProvider.attendanceRecords.isEmpty())
    }

    @Test
    fun `full sync pipeline handles total failure when all synchronizers fail`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        // Force complete failure across account sync and attendance sync
        val failingProvider = FakeFailingAccountProvider(failAccountSave = true, failAttendanceSave = true)
        val failingApi = AccountDataApi(context, failingProvider)
        val failingUserCache = UserAccountCache(failingApi)
        val failingRelatedCache = RelatedUserAccountCache(failingApi)
        val failingAttendanceCache = UserAttendanceRapportCache(failingApi)

        val failingUserSync = UserAccountSynchronizer(userRequest, failingUserCache, accountSettings)
        val failingRelatedSync = RelatedAccountsSynchronizer(relatedRequest, failingRelatedCache, accountSettings)
        val failingAttendanceSync = UserAttendanceRapportSynchronizer(attendanceRequest, failingAttendanceCache, accountSettings)

        val failingAccountComposite = CompositeSynchronizer(listOf(failingUserSync, failingRelatedSync))
        val failingAttendanceComposite = CompositeSynchronizer(
            listOf(configurationSynchronizer, failingAttendanceSync)
        )
        val failingSequential = SequentialSynchronizer(
            listOf(failingAccountComposite, failingAttendanceComposite)
        )

        relatedRequest.accountsOverride = listOf(
            Account(id = "10", name = "Worker 1", email = "w1@example.com", phoneNumber = "123", image = null, type = AccountUserType.WORKER)
        )

        val result = failingSequential.synchronize()

        assertTrue(result is SyncResult.Error)
        assertTrue(!failingSequential.isSynchronized())
        // Verify zero data persisted on total failure
        assertNull(failingProvider.getUserAccount())
        assertTrue(failingProvider.accounts.isEmpty())
        assertFalse(attendanceSettings.isUserAttendanceConfigurationSynchronized.getData(false))
        assertTrue(failingProvider.attendanceRecords.isEmpty())
    }

    @Test
    fun `attendance configuration failure does not stop attendance rapport sync`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        val mockAccount = FakeData.Employee.account.toDBAccount(isUser = true).copy(id = 1L, serverId = "3")
        fakeAccountProvider.addFakeAccount(mockAccount)

        relatedRequest.accountsOverride = listOf(
            Account(id = "10", name = "Worker 1", email = "w1@example.com", phoneNumber = "123", image = null, type = AccountUserType.WORKER)
        )

        val failingAttendanceSettings = FakeAttendanceSettings(
            maxPartialDayDurationMillis = ThrowingDataStoreItemProvider()
        )
        val failingConfigurationSynchronizer = UserAttendanceConfigurationSynchronizer(
            attendanceConfigurationRequest,
            UserAttendanceConfigurationCache(failingAttendanceSettings),
            failingAttendanceSettings
        )
        val attendanceComposite = CompositeSynchronizer(
            listOf(failingConfigurationSynchronizer, attendanceSynchronizer)
        )
        val pipeline = SequentialSynchronizer(listOf(accountCompositeSynchronizer, attendanceComposite))

        val result = pipeline.synchronize()

        assertTrue(result is SyncResult.PartialSuccess)
        assertFalse(pipeline.isSynchronized())
        assertTrue(accountCompositeSynchronizer.isSynchronized())
        assertFalse(attendanceComposite.isSynchronized())
        assertFalse(failingConfigurationSynchronizer.isSynchronized())
        assertFalse(
            failingAttendanceSettings.isUserAttendanceConfigurationSynchronized.getData(false)
        )
        assertTrue(accountSettings.isUserAttendanceRapportSynchronized.getData(false))
        assertTrue(attendanceSynchronizer.isSynchronized())
        assertEquals(
            FakeData.getFakeData(AccountUserType.WORKER).attendance.size,
            fakeAccountProvider.attendanceRecords.size
        )
    }
}
