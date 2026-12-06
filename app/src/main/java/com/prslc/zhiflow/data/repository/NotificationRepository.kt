package com.prslc.zhiflow.data.repository

import com.prslc.zhiflow.core.exception.mapOffMain
import com.prslc.zhiflow.data.dto.MessageThreadDto
import com.prslc.zhiflow.data.dto.NotificationCategoryDto
import com.prslc.zhiflow.data.dto.NotificationItemDto
import com.prslc.zhiflow.data.dto.UnreadSummaryDto
import com.prslc.zhiflow.data.mapper.toCategories
import com.prslc.zhiflow.data.mapper.toDto
import com.prslc.zhiflow.data.mapper.toItems
import com.prslc.zhiflow.data.mapper.toThreads
import com.prslc.zhiflow.data.remote.service.NotificationService
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/** The message page: what it offers a way into, and how much of it is unread. */
data class MessagePageResult(
    val categories: List<NotificationCategoryDto>,
    val threads: List<MessageThreadDto>,
    val unread: UnreadSummaryDto,
    val nextPageUrl: String?,
)

/** One page of a list of notifications. */
data class NotificationListResult(
    val items: List<NotificationItemDto>,
    val nextPageUrl: String?,
)

@SingleIn(AppScope::class)
@Inject
class NotificationRepository(private val service: NotificationService) {

    /**
     * Retrieves the message page, or the next page of its conversations.
     *
     * The unread counts and the entries arrive with every page; it is the conversations that are
     * paged.
     *
     * @param nextUrl The page to ask for, from a previous result's cursor; null asks for the first.
     * @return A [Result] holding the entries into each list, the conversations, the unread counts,
     *   and the cursor for the page after them when there is one.
     */
    suspend fun messagePage(nextUrl: String? = null): Result<MessagePageResult> =
        service.messagePage(nextUrl)
            .mapOffMain { page ->
                MessagePageResult(
                    categories = page.toCategories(),
                    threads = page.toThreads(),
                    unread = page.unread.toDto(),
                    nextPageUrl = page.paging.next?.takeIf { it.isNotBlank() },
                )
            }

    /**
     * Retrieves a page of one kind of notification.
     *
     * @param type Which list to read, in the spelling the message page names it by.
     * @param nextUrl The page to ask for, from a previous result's cursor; null asks for the first.
     * @return A [Result] holding the rows and the cursor for the page after them when there is one.
     */
    suspend fun notifications(
        type: String,
        nextUrl: String? = null,
    ): Result<NotificationListResult> = service.timeline(type, nextUrl)
        .mapOffMain { timeline ->
            NotificationListResult(
                items = timeline.toItems(),
                nextPageUrl = timeline.paging.next?.takeIf { it.isNotBlank() },
            )
        }

    /**
     * Marks everything unread as read.
     *
     * @return A [Result] carrying the failure when the server refused.
     */
    suspend fun markAllMessagesRead(): Result<Unit> = service.markAllMessagesRead()

    /**
     * Marks every notification of one kind as read.
     *
     * @param type Which list, as [notifications] takes it.
     * @return A [Result] carrying the failure when the server refused.
     */
    suspend fun markAllRead(type: String): Result<Unit> = service.markAllRead(type)

    /**
     * Reports that the reader has opened the message tab.
     *
     * @return A [Result] carrying the failure when the server refused.
     */
    suspend fun reportTabAccess(): Result<Unit> = service.reportTabAccess()
}
