package com.example.orgcore.internal.commun.task

import com.example.orgcore.internal.attendance.model.AttendanceActionType
import com.example.orgcore.internal.attendance.model.CancelAttendanceRequestOperation
import com.example.orgcore.internal.commun.executor.RequestExecutor
import com.example.orgcore.internal.commun.model.DecoderOperation
import com.example.orgcore.internal.commun.model.FeatureType
import com.example.orgcore.internal.commun.model.JsonOperation
import com.example.orgcore.internal.commun.model.RequestOperation
import com.example.orgcore.internal.commun.model.RequestPriority
import com.example.orgcore.internal.commun.model.RequestResult
import com.example.orgcore.internal.commun.processor.JsonCodec
import com.example.orgdatabase.public.api.OfflineRequestDataApi
import com.example.orgdatabase.public.model.DBOfflineRequest
import com.example.orgdatabase.public.model.OfflineRequestType
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OfflineQueueSyncTaskTest {

    @Mock
    private lateinit var offlineRequestDataApi: OfflineRequestDataApi

    private lateinit var task: OfflineQueueSyncTask

    private lateinit var jsonCodec: JsonCodec<Any>

    private lateinit var requestExecutor: RequestExecutor<Any, RequestOperation>

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        jsonCodec = object : JsonCodec<Any> {
            override suspend fun decode(operation: JsonOperation, json: JSONObject): Any {
                throw UnsupportedOperationException("Not used in this test")
            }

            override suspend fun encode(operation: DecoderOperation, data: Any): JSONObject {
                throw UnsupportedOperationException("Not used in this test")
            }
        }
        requestExecutor = object : RequestExecutor<Any, RequestOperation> {
            override suspend fun execute(constraint: RequestOperation): RequestResult<Any> {
                throw UnsupportedOperationException("Not used in this test")
            }
        }
        task = OfflineQueueSyncTask(
            offlineRequestDataApi = offlineRequestDataApi,
            jsonCodec = jsonCodec,
            requestExecutor = { requestExecutor }
        )
    }

    @Test
    fun `defaultConstraints have requireNetwork true and OneTime trigger`() {
        val constraints = task.defaultConstraints
        assertTrue(constraints.requireNetwork)
        assertEquals(TaskTrigger.OneTime, constraints.trigger)
    }

    @Test
    fun `execute returns Success when queue is empty`() = runTest {
        `when`(offlineRequestDataApi.getNextBatchToSync(anyInt())).thenReturn(emptyList())

        val result = task.execute()

        assertEquals(TaskResult.Success, result)
    }

    @Test
    fun `execute decodes payload with RequestRoute built from legacy keys and record priority`() = runTest {
        val record = DBOfflineRequest(
            requestUuid = "uuid-1",
            requestType = OfflineRequestType.ATTENDANCE,
            priority = RequestPriority.PRIORITY_HIGH,
            payloadJson = "{\"requestType\":\"attendance\",\"businessType\":\"cancel_attendance_request\",\"accountId\":\"acc-1\",\"date\":1000}",
            createdAt = 0L
        )
        `when`(offlineRequestDataApi.getNextBatchToSync(anyInt()))
            .thenReturn(listOf(record), emptyList())

        var capturedOperation: RequestOperation? = null
        val recordingCodec = object : JsonCodec<Any> {
            override suspend fun decode(operation: JsonOperation, json: JSONObject): Any {
                capturedOperation = operation as RequestOperation
                return CancelAttendanceRequestOperation(accountId = "acc-1", date = 1000L)
            }

            override suspend fun encode(operation: DecoderOperation, data: Any): JSONObject =
                throw UnsupportedOperationException("Not used in this test")
        }
        val successExecutor = object : RequestExecutor<Any, RequestOperation> {
            override suspend fun execute(constraint: RequestOperation): RequestResult<Any> =
                RequestResult.Success("ok")
        }
        val recordingTask = OfflineQueueSyncTask(
            offlineRequestDataApi = offlineRequestDataApi,
            jsonCodec = recordingCodec,
            requestExecutor = { successExecutor }
        )

        val result = recordingTask.execute()

        assertEquals(TaskResult.Success, result)
        assertEquals(FeatureType.ATTENDANCE, capturedOperation?.featureType)
        assertEquals(AttendanceActionType.CANCEL_ATTENDANCE_REQUEST, capturedOperation?.actionType)
        assertEquals(RequestPriority.PRIORITY_HIGH, capturedOperation?.priority)
    }
}
