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
import com.example.orgcore.internal.attendance.cache.UserAttendanceRapportCache
import com.example.orgcore.internal.attendance.request.FakeUserAttendanceRapportRequest
import com.example.orgcore.internal.attendance.sync.UserAttendanceRapportSynchronizer
import com.example.orgcore.internal.commun.FakeData
import com.example.orgdatabase.public.api.AccountDataApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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
    private lateinit var dataStoreProvider: FakeDataStoreProvider<Boolean>
    private lateinit var userRequest: FakeAccountOwnerRequest
    private lateinit var relatedRequest: FakeRequestRelatedUserAccount
    private lateinit var attendanceRequest: FakeUserAttendanceRapportRequest
    private lateinit var userSynchronizer: UserAccountSynchronizer
    private lateinit var relatedSynchronizer: RelatedAccountsSynchronizer
    private lateinit var attendanceSynchronizer: UserAttendanceRapportSynchronizer
    private lateinit var accountCompositeSynchronizer: AccountCompositeSynchronizer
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

        userRequest = FakeAccountOwnerRequest(authenticationProvider)
        relatedRequest = FakeRequestRelatedUserAccount(authenticationProvider)
        attendanceRequest = FakeUserAttendanceRapportRequest(authenticationProvider)

        userSynchronizer = UserAccountSynchronizer(userRequest, userAccountCache, accountSettings)
        relatedSynchronizer = RelatedAccountsSynchronizer(relatedRequest, relatedUserAccountCache, accountSettings)
        attendanceSynchronizer = UserAttendanceRapportSynchronizer(attendanceRequest, attendanceCache, accountSettings)

        accountCompositeSynchronizer = AccountCompositeSynchronizer(listOf(userSynchronizer, relatedSynchronizer))
        sequentialSynchronizer = SequentialSynchronizer(listOf(accountCompositeSynchronizer, attendanceSynchronizer))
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
        assertTrue(userSynchronizer.isSynchronized())
        assertTrue(relatedSynchronizer.isSynchronized())
        assertTrue(attendanceSynchronizer.isSynchronized())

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

        val failingComposite = AccountCompositeSynchronizer(listOf(failingUserSync, failingRelatedSync))
        val failingSequential = SequentialSynchronizer(listOf(failingComposite, failingAttendanceSync))

        val result = failingSequential.synchronize()

        assertTrue(result is SyncResult.Error || result is SyncResult.PartialSuccess)
        assertTrue(!failingSequential.isSynchronized())
        // Verify account sync succeeded (persisted user account + 1 related account = 2), but attendance sync failed (no attendance records)
        assertNotNull(failingProvider.getUserAccount())
        assertEquals(2, failingProvider.accounts.size)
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

        val failingComposite = AccountCompositeSynchronizer(listOf(failingUserSync, failingRelatedSync))
        val failingSequential = SequentialSynchronizer(listOf(failingComposite, failingAttendanceSync))

        relatedRequest.accountsOverride = listOf(
            Account(id = "10", name = "Worker 1", email = "w1@example.com", phoneNumber = "123", image = null, type = AccountUserType.WORKER)
        )

        val result = failingSequential.synchronize()

        assertTrue(result is SyncResult.Error)
        assertTrue(!failingSequential.isSynchronized())
        // Verify zero data persisted on total failure
        assertNull(failingProvider.getUserAccount())
        assertTrue(failingProvider.accounts.isEmpty())
        assertTrue(failingProvider.attendanceRecords.isEmpty())
    }
}
