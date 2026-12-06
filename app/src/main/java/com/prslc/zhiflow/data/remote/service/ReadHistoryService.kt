package com.prslc.zhiflow.data.remote.service

import com.prslc.zhiflow.core.network.ApiClient
import com.prslc.zhiflow.core.network.BASE_URL
import com.prslc.zhiflow.core.network.safeApiCall
import com.prslc.zhiflow.data.model.user.ReadHistoryResponse
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request

@SingleIn(AppScope::class)
@Inject
class ReadHistoryService(private val api: ApiClient) {

    /**
     * Fetches the user's read history from the unified consumption endpoint.
     *
     * @param offset Pagination offset.
     * @param limit Number of items per page.
     * @return A [Result] containing [ReadHistoryResponse] on success.
     */
    suspend fun getReadHistory(
        offset: Int = 0,
        limit: Int = 10,
    ): Result<ReadHistoryResponse> = api.safeApiCall {
        val url = "${BASE_URL}/unify-consumption/read_history"
            .toHttpUrl()
            .newBuilder()
            .addQueryParameter("offset", offset.toString())
            .addQueryParameter("limit", limit.toString())
            .build()

        Request.Builder()
            .url(url)
            .get()
            .build()
    }
}
