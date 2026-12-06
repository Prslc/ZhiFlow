package com.prslc.zhiflow.ui.page.collection

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prslc.zhiflow.core.exception.ApiException
import com.prslc.zhiflow.core.exception.onApiFailure
import com.prslc.zhiflow.core.utils.compose.withPage
import com.prslc.zhiflow.data.dto.CollectionItemDto
import com.prslc.zhiflow.data.repository.CollectionRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.launch

@ViewModelKey
@ContributesIntoMap(AppScope::class)
@Inject
class CollectionContentsViewModel(
    private val repository: CollectionRepository,
) : ViewModel() {

    @Immutable
    data class CollectionContentsUiState(
        val items: List<CollectionItemDto> = emptyList(),
        val isRefreshing: Boolean = false,
        val isNextLoading: Boolean = false,
        val globalError: ApiException? = null,
        val loadMoreError: ApiException? = null,
    )

    var uiState by mutableStateOf(CollectionContentsUiState())
        private set

    val listState = LazyListState()
    private var nextPageUrl: String? = null

    fun loadIfEmpty() {
        if (uiState.items.isEmpty()) refresh()
    }

    fun refresh() {
        if (uiState.isRefreshing) return

        viewModelScope.launch {
            uiState = uiState.copy(isRefreshing = true, globalError = null)

            repository.getCollectionContents()
                .onSuccess { result ->
                    nextPageUrl = result.nextPageUrl
                    uiState = uiState.copy(
                        items = result.items.distinctBy { it.collectionKey },
                        isRefreshing = false,
                        loadMoreError = null,
                    )
                }
                .onApiFailure { error ->
                    uiState = uiState.copy(globalError = error, isRefreshing = false)
                }
        }
    }

    fun loadMore() {
        val nextUrl = nextPageUrl ?: return
        if (uiState.isNextLoading || uiState.isRefreshing) return

        viewModelScope.launch {
            uiState = uiState.copy(isNextLoading = true, loadMoreError = null)

            repository.getCollectionContents(nextUrl = nextUrl)
                .onSuccess { result ->
                    nextPageUrl = result.nextPageUrl
                    uiState = uiState.copy(
                        items = uiState.items.withPage(result.items, firstPage = false) {
                            it.collectionKey
                        },
                        isNextLoading = false,
                    )
                }
                .onApiFailure { error ->
                    uiState = uiState.copy(loadMoreError = error, isNextLoading = false)
                }
        }
    }
}

/** The identity a collected row is drawn under: a content id is only unique within its own type. */
internal val CollectionItemDto.collectionKey: String
    get() = "${type}_$id"
