package com.prslc.zhiflow.data.remote.service

import com.prslc.zhiflow.core.network.ApiClient
import com.prslc.zhiflow.core.network.BASE_URL
import com.prslc.zhiflow.core.network.apiUrl
import com.prslc.zhiflow.core.network.safeApiCall
import com.prslc.zhiflow.core.network.safeExecute
import com.prslc.zhiflow.data.model.content.ContentType
import com.prslc.zhiflow.data.model.user.CollectionContentsResponse
import com.prslc.zhiflow.data.model.user.CollectionResponse
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request

/**
 * Service managing user collections (folders) and content categorization.
 */
@SingleIn(AppScope::class)
@Inject
class CollectionService(private val api: ApiClient) {

    /**
     * Retrieves the list of collections associated with a specific piece of content.
     *
     * @param id The ID of the content.
     * @param contentType The [ContentType] of the target item.
     * @return A [Result] containing [CollectionResponse] on success.
     */
    suspend fun getCollectionsForContent(id: String, contentType: ContentType): Result<CollectionResponse> =
        api.safeApiCall {
            val url = "${BASE_URL}/collections/contents/${contentType.type}/$id"
                .toHttpUrl()
                .newBuilder()
                .addQueryParameter("ever_top", "1")
                .build()

            Request.Builder()
                .url(url)
                .get()
                .build()
        }

    /**
     * Retrieves the first page of contents (answers) saved in a user's collections.
     *
     * @param uid The target user's ID.
     * @param limit Page size (default 20).
     */
    suspend fun getCollectionContents(
        uid: String,
        limit: Int = 20,
    ): Result<CollectionContentsResponse> = api.safeApiCall {
        val url = "${BASE_URL}/people/$uid/collection_contents"
            .toHttpUrl()
            .newBuilder()
            .addQueryParameter("offset", "0")
            .addQueryParameter("limit", limit.toString())
            .build()

        Request.Builder()
            .url(url)
            .get()
            .build()
    }

    /**
     * Retrieves a subsequent page of collection contents.
     *
     * @param nextUrl Absolute URL from the previous response's `paging.next`.
     */
    suspend fun getCollectionContentsByUrl(
        nextUrl: String,
    ): Result<CollectionContentsResponse> = api.safeApiCall {
        Request.Builder()
            .url(nextUrl.toHttpUrl())
            .get()
            .build()
    }

    /**
     * Updates the collections for a specific content item by adding or removing it from folders.
     *
     * @param id The ID of the content.
     * @param contentType The [ContentType] of the target item.
     * @param addIds List of collection IDs to add the content to.
     * @param removeIds List of collection IDs to remove the content from.
     * @return A [Result] containing true if the update was successful.
     */
    suspend fun updateContentCollections(
        id: String,
        contentType: ContentType,
        addIds: List<Long>,
        removeIds: List<Long>,
    ): Result<Unit> = api.safeExecute {
        val formBuilder = FormBody.Builder()

        if (addIds.isNotEmpty()) {
            formBuilder.add("add_collections", addIds.joinToString(","))
        }
        if (removeIds.isNotEmpty()) {
            formBuilder.add("remove_collections", removeIds.joinToString(","))
        }

        Request.Builder()
            .apiUrl("/v2/collections/contents/${contentType.type}/$id")
            .put(formBuilder.build())
            .build()
    }
}
