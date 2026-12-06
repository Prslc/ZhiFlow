package com.prslc.zhiflow.ui.page.people.moment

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
import com.prslc.zhiflow.data.dto.MomentDto
import com.prslc.zhiflow.data.mapper.toDto
import com.prslc.zhiflow.data.model.moment.ComponentCard
import com.prslc.zhiflow.data.model.moment.MomentsFeedItem
import com.prslc.zhiflow.data.model.moment.MomentsPage
import com.prslc.zhiflow.data.repository.MomentRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.launch

open class MomentViewModel<T>(
    val tabKeyPrefix: String,
    private val repository: MomentRepository,
    private val fetchSource: suspend (MomentRepository, String, String?) -> Result<MomentsPage<T>>,
    private val toItemState: (T) -> MomentDto,
) : ViewModel() {

    @Immutable
    data class MomentUiState(
        val isLoading: Boolean = false,
        val isNextLoading: Boolean = false,
        val moments: List<MomentDto> = emptyList(),
        val globalError: ApiException? = null,
    )

    var uiState by mutableStateOf(MomentUiState(isLoading = true))
        private set

    val listState = LazyListState()

    private var nextUrl: String? = null
    private var isEnd: Boolean = false
    private var currentUrlToken: String? = null
    private var lastLoadedToken: String? = null

    fun loadIfNeeded(urlToken: String) {
        if (lastLoadedToken == urlToken) return
        lastLoadedToken = urlToken
        loadMoment(urlToken)
    }

    fun loadMoment(urlToken: String) {
        currentUrlToken = urlToken
        nextUrl = null
        isEnd = false
        uiState = MomentUiState(isLoading = true, globalError = null)

        viewModelScope.launch {
            fetchSource(repository, urlToken, null)
                .onSuccess { response ->
                    nextUrl = response.paging.next
                    isEnd = response.paging.isEnd

                    val cleanMoments = response.data.mapNotNull { item ->
                        runCatching { toItemState(item) }.getOrNull()
                    }
                    uiState = uiState.copy(
                        moments = uiState.moments.withPage(cleanMoments, firstPage = true) {
                            it.id
                        },
                        isLoading = false,
                    )
                }
                .onApiFailure { error ->
                    uiState = uiState.copy(globalError = error, isLoading = false)
                }
        }
    }

    fun loadMore() {
        val token = currentUrlToken ?: return
        if (isEnd || uiState.isNextLoading) return

        uiState = uiState.copy(isNextLoading = true)

        viewModelScope.launch {
            fetchSource(repository, token, nextUrl)
                .onSuccess { response ->
                    nextUrl = response.paging.next
                    isEnd = response.paging.isEnd

                    val moreCleanMoments = response.data.mapNotNull { item ->
                        runCatching { toItemState(item) }.getOrNull()
                    }
                    uiState = uiState.copy(
                        moments = uiState.moments.withPage(moreCleanMoments, firstPage = false) {
                            it.id
                        },
                        isNextLoading = false,
                        globalError = null,
                    )
                }
                .onApiFailure { error ->
                    uiState = uiState.copy(
                        globalError = error,
                        isNextLoading = false,
                    )
                }
        }
    }
}

@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
@Inject
class PostsViewModel(repository: MomentRepository) :
    MomentViewModel<ComponentCard>(
        tabKeyPrefix = "post",
        repository = repository,
        fetchSource = { repo, token, nextUrl -> repo.getUserPost(token, nextUrl) },
        toItemState = { it.toDto() },
    )

@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
@Inject
class ActivitiesViewModel(repository: MomentRepository) :
    MomentViewModel<MomentsFeedItem>(
        tabKeyPrefix = "activity",
        repository = repository,
        fetchSource = { repo, token, nextUrl -> repo.getUserActivities(token, nextUrl) },
        toItemState = { it.toDto() },
    )

@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
@Inject
class UpvotesViewModel(repository: MomentRepository) :
    MomentViewModel<MomentsFeedItem>(
        tabKeyPrefix = "upvote",
        repository = repository,
        fetchSource = { repo, token, nextUrl -> repo.getUserVote(token, nextUrl) },
        toItemState = { it.toDto() },
    )
