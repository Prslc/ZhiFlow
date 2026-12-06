package com.prslc.zhiflow.data.repository

import com.prslc.zhiflow.data.model.content.ZhihuAnswer
import com.prslc.zhiflow.data.model.content.ZhihuArticle
import com.prslc.zhiflow.data.model.content.ZhihuPin
import com.prslc.zhiflow.data.remote.service.ContentService
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

@SingleIn(AppScope::class)
@Inject
class ContentRepository(private val service: ContentService) {

    /**
     * Fetch answer detail by ID.
     *
     * @param id The unique identifier of the answer
     * @return A [Result] containing [ZhihuAnswer] on success
     */
    suspend fun getAnswer(id: String) = service.getAnswerDetail(id)

    /**
     * Fetch article detail by ID.
     *
     * @param id The unique identifier of the article
     * @return A [Result] containing [ZhihuArticle] on success
     */
    suspend fun getArticle(id: String) = service.getArticleDetail(id)

    /**
     * Fetch pin (thought) detail by ID.
     *
     * @param id The unique identifier of the pin
     * @return A [Result] containing [ZhihuPin] on success
     */
    suspend fun getPin(id: String) = service.getPinDetail(id)
}
