package com.prslc.zhiflow.data.remote.service

import com.prslc.zhiflow.core.network.ApiClient
import com.prslc.zhiflow.core.network.apiUrl
import com.prslc.zhiflow.core.network.safeApiCall
import com.prslc.zhiflow.data.model.content.ZhihuAnswer
import com.prslc.zhiflow.data.model.content.ZhihuArticle
import com.prslc.zhiflow.data.model.content.ZhihuContent
import com.prslc.zhiflow.data.model.content.ZhihuPin
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import okhttp3.Request

/**
 * Service for fetching detailed information for various types of Zhihu content.
 *
 * This service leverages reified generics to handle polymorphic content types
 * like Answers, Articles, and Pins within a unified fetch logic.
 */
@SingleIn(AppScope::class)
@Inject
class ContentService(private val api: ApiClient) {

    /**
     * Generic internal helper to fetch content by its ID and path.
     *
     * @param T The content model extending [ZhihuContent].
     * @param path The API endpoint prefix (e.g., "answers").
     * @param id The unique identifier of the content.
     * @return A [Result] containing the deserialized content object on success.
     */
    private suspend inline fun <reified T : ZhihuContent> fetchContent(
        path: String,
        id: String,
    ): Result<T> = api.safeApiCall {
        Request.Builder()
            .apiUrl("/$path/v2/$id")
            .get()
            .build()
    }

    /** Fetches details for a Zhihu Answer. */
    suspend fun getAnswerDetail(id: String) = fetchContent<ZhihuAnswer>("answers", id)

    /** Fetches details for a Zhihu Article. */
    suspend fun getArticleDetail(id: String) = fetchContent<ZhihuArticle>("articles", id)

    /** Fetches details for a Zhihu Pin (Thought). */
    suspend fun getPinDetail(id: String) = fetchContent<ZhihuPin>("pins", id)
}
