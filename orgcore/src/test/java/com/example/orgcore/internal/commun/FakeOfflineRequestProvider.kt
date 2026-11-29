package com.example.orgcore.internal.commun

import com.example.orgdatabase.internal.provider.OfflineRequestProvider
import com.example.orgdatabase.public.model.DBOfflineRequest

class FakeOfflineRequestProvider : OfflineRequestProvider {
    val requests = mutableListOf<DBOfflineRequest>()

    override suspend fun addRequest(request: DBOfflineRequest): Boolean {
        requests.add(request)
        return true
    }

    override suspend fun addRequests(requests: List<DBOfflineRequest>): Boolean {
        this.requests.addAll(requests)
        return true
    }

    override suspend fun getNextBatchToSync(limit: Int): List<DBOfflineRequest> = requests.take(limit)
    override suspend fun getNextBatchToSyncByType(requestType: String, limit: Int): List<DBOfflineRequest> = requests.filter { it.requestType == requestType }.take(limit)
    override suspend fun getByRequestUuid(requestUuid: String): DBOfflineRequest? = requests.find { it.requestUuid == requestUuid }
    override suspend fun deleteByRequestUuid(requestUuid: String): Boolean = requests.removeIf { it.requestUuid == requestUuid }
    override suspend fun getCount(): Int = requests.size
    override suspend fun deleteAll(): Boolean {
        requests.clear()
        return true
    }
}
