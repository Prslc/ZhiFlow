package com.prslc.zhiflow.ui.page.feed

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * What the feed is told when a card it is drawing is blocked on another page.
 *
 * The block-list page is a destination of its own, so it cannot reach the feed's ViewModel.
 */
@SingleIn(AppScope::class)
@Inject
class BlockedContent {

    private val _blocked = MutableSharedFlow<String>(extraBufferCapacity = 8)

    /** The ids of cards blocked elsewhere, in the order they were blocked. */
    val blocked: SharedFlow<String> = _blocked.asSharedFlow()

    fun block(contentId: String) {
        _blocked.tryEmit(contentId)
    }
}
