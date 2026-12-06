package com.prslc.zhiflow.data.remote.service

import com.prslc.zhiflow.core.network.ApiClient
import com.prslc.zhiflow.core.network.apiUrl
import com.prslc.zhiflow.core.network.safeApiCall
import com.prslc.zhiflow.core.network.urlOrApiUrl
import com.prslc.zhiflow.data.model.content.QuestionDetail
import com.prslc.zhiflow.data.model.feed.QuestionFeedResponse
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import okhttp3.Request

/**
 * Service for fetching question details and their associated answer feeds.
 */
@SingleIn(AppScope::class)
@Inject
class QuestionService(private val api: ApiClient) {

    /**
     * Fetches detailed information about a specific question.
     *
     * @param id The unique identifier for the question.
     * @return A [Result] containing [QuestionDetail] on success.
     */
    suspend fun getQuestionDetail(id: String): Result<QuestionDetail> =
        api.safeApiCall {
            Request.Builder()
                .apiUrl("/questions/$id")
                .get()
                .build()
        }

    /**
     * Fetches the answers/feeds for a specific question.
     *
     * @param id The unique identifier for the question.
     * @param nextUrl The pagination URL for the next set of answers.
     * @return A [Result] containing [QuestionFeedResponse] on success.
     */
    suspend fun getQuestionFeed(id: String, nextUrl: String? = null): Result<QuestionFeedResponse> =
        api.safeApiCall {
            Request.Builder()
                .urlOrApiUrl(nextUrl, "/questions/$id/feeds")
                .get()
                .build()
        }
}
