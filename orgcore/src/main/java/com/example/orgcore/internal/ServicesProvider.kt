package com.example.orgcore.internal

import android.content.Context
import com.example.orgcore.SDKComponent
import com.example.orgcore.internal.account.AccountEventHandler
import com.example.orgcore.internal.account.AccountManager
import com.example.orgcore.internal.account.AccountProvider
import com.example.orgcore.internal.account.AccountSettings
import com.example.orgcore.internal.account.AccountSettingsImpl
import com.example.orgcore.internal.account.Authentication.provider.AuthenticationProvider
import com.example.orgcore.internal.account.Authentication.provider.AuthenticationProviderDefault
import com.example.orgcore.internal.account.Authentication.service.AuthenticationService
import com.example.orgcore.internal.account.Authentication.service.DefaultAuthenticationService
import com.example.orgcore.internal.account.cache.RelatedUserAccountCache
import com.example.orgcore.internal.account.cache.UserAccountCache
import com.example.orgcore.internal.account.request.FakeAccountOwnerRequest
import com.example.orgcore.internal.account.request.FakeRequestRelatedUserAccount
import com.example.orgcore.internal.account.service.AccountService
import com.example.orgcore.internal.account.service.AccountServiceImpl
import com.example.orgcore.internal.account.sync.RelatedAccountsSynchronizer
import com.example.orgcore.internal.account.sync.UserAccountSynchronizer
import com.example.orgcore.internal.attendance.AttendanceEventHandler
import com.example.orgcore.internal.attendance.AttendanceProvider
import com.example.orgcore.internal.attendance.AttendanceProviderDefault
import com.example.orgcore.internal.attendance.AttendanceSettings
import com.example.orgcore.internal.attendance.AttendanceSettingsImpl
import com.example.orgcore.internal.attendance.cache.UserAttendanceConfigurationCache
import com.example.orgcore.internal.attendance.cache.UserAttendanceRapportCache
import com.example.orgcore.internal.attendance.decoder.AttendanceConfigCodecs
import com.example.orgcore.internal.attendance.model.AttendanceActionType
import com.example.orgcore.internal.attendance.model.AttendanceConfigOperation
import com.example.orgcore.internal.attendance.request.FakeUserAttendanceConfigurationRequest
import com.example.orgcore.internal.attendance.request.FakeUserAttendanceRapportRequest
import com.example.orgcore.internal.attendance.sync.UserAttendanceConfigurationSynchronizer
import com.example.orgcore.internal.attendance.sync.UserAttendanceRapportSynchronizer
import com.example.orgcore.internal.commun.event.OrgEventListener
import com.example.orgcore.internal.commun.event.OrgEventNotifier
import com.example.orgcore.internal.commun.sync.CompositeSynchronizer
import com.example.orgcore.internal.commun.sync.SequentialSynchronizer
import com.example.orgcore.internal.commun.sync.Synchronizer
import com.example.orgcore.internal.network.ConnectivityManagerNetworkMonitor
import com.example.orgcore.internal.network.NetworkMonitor
import com.example.orgdatabase.public.api.AccountDataApi
import com.example.orgdatabase.public.api.OfflineRequestDataApi
import com.youssefmkh.core.internal.commun.datastore.DataStoreFactory

internal object ServicesProvider {

    fun getNetworkMonitor(): NetworkMonitor =
        ConnectivityManagerNetworkMonitor(SDKComponent.SDKContext.getContext())

    fun getDataStoreServices() = DataStoreFactory

    fun getAuthenticationProvider(context: Context): AuthenticationProvider =
        AuthenticationProviderDefault(
            stringDataStoreProvider = getDataStoreServices().getStringDataStoreProvider(context),
            intDataStoreProvider = getDataStoreServices().getIntegerDataStoreProvider(context)
        )

    fun getAuthenticationService(context: Context): AuthenticationService =
        DefaultAuthenticationService(
            authenticationProvider = getAuthenticationProvider(context),
            networkMonitor = getNetworkMonitor(),
            offlineRequestDataApi = OfflineRequestDataApi(context),
            accountDataApi = AccountDataApi(context)
        )

    fun accountService(context: Context): AccountService =
        AccountServiceImpl.getInstance(context = context)

    fun getAccountEventsDispatcher(): OrgEventNotifier = AccountEventHandler

    fun getAccountEventsListener(): OrgEventListener = AccountEventHandler

    fun getAccountProvider(context: Context): AccountProvider= AccountManager.getInstance(context)

    fun getAccountSettings(context: Context): AccountSettings = AccountSettingsImpl(
        booleanDataStoreProvider = DataStoreFactory.getBooleanDataStoreProvider(context)
    )

    fun getAccountSynchronizer(context: Context): Synchronizer {
        val authProvider = getAuthenticationProvider(context)
        val accountDataApi = AccountDataApi(context)
        val accountSettings = getAccountSettings(context = context)

        val userSync = UserAccountSynchronizer(
            userAccountServerRequest = FakeAccountOwnerRequest(authProvider),
            userAccountCache = UserAccountCache(accountDataApi),
            accountSettings = accountSettings
        )

        val relatedSync = RelatedAccountsSynchronizer(
            relatedUserAccountsServerRequest = FakeRequestRelatedUserAccount(authProvider),
            relatedUserAccountOfflineCache = RelatedUserAccountCache(accountDataApi),
            accountSettings = accountSettings
        )

        val userAttendanceRapport = UserAttendanceRapportSynchronizer(
            userAttendanceRapportRequest = FakeUserAttendanceRapportRequest(authProvider),
            userAttendanceRapportCache = UserAttendanceRapportCache(accountDataApi),
            accountSettings = accountSettings
        )

        val accountComposite = CompositeSynchronizer(listOf(userSync, relatedSync))

        val attendanceSettings = getAttendanceSettings(context)
        val attendanceConfig = UserAttendanceConfigurationSynchronizer(
            userAttendanceConfigurationRequest = FakeUserAttendanceConfigurationRequest(authProvider),
            userAttendanceConfigurationCache = UserAttendanceConfigurationCache(attendanceSettings),
            attendanceSettings = attendanceSettings
        )

        val attendanceComposite = CompositeSynchronizer(
            listOf(attendanceConfig, userAttendanceRapport)
        )

        return SequentialSynchronizer(
            listOf(accountComposite, attendanceComposite)
        )
    }

    fun getAttendanceProvider(context: Context): AttendanceProvider =
        AttendanceProviderDefault(
            context = context,
            attendanceSettings = getAttendanceSettings(context),
            authenticationProvider = getAuthenticationProvider(context)
        )

    fun getAttendanceSettings(context: Context): AttendanceSettings {
        val dataStore = getDataStoreServices()
        return AttendanceSettingsImpl(
            weekendDaysProvider = dataStore.getJsonDataStoreProvider(
                context = context,
                jsonCodec = AttendanceConfigCodecs.weekendDays(),
                operation = AttendanceConfigOperation(AttendanceActionType.WEEKEND_DAYS)
            ),
            staticHolidaysProvider = dataStore.getJsonDataStoreProvider(
                context = context,
                jsonCodec = AttendanceConfigCodecs.staticHolidays(),
                operation = AttendanceConfigOperation(AttendanceActionType.STATIC_HOLIDAYS)
            ),
            dynamicHolidaysProvider = dataStore.getJsonDataStoreProvider(
                context = context,
                jsonCodec = AttendanceConfigCodecs.dynamicHolidays(),
                operation = AttendanceConfigOperation(AttendanceActionType.DYNAMIC_HOLIDAYS)
            ),
            longDataStoreProvider = dataStore.getLongDataStoreProvider(context),
            booleanDataStoreProvider = dataStore.getBooleanDataStoreProvider(context)
        )
    }

    fun getAttendanceEventsDispatcher(): OrgEventNotifier = AttendanceEventHandler

    fun getAttendanceEventsListener(): OrgEventListener = AttendanceEventHandler



}
