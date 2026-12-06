package com.prslc.zhiflow.ui.page.question

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prslc.zhiflow.core.exception.ApiException
import com.prslc.zhiflow.core.exception.onApiFailure
import com.prslc.zhiflow.core.utils.compose.withPage
import com.prslc.zhiflow.data.dto.AnswerDto
import com.prslc.zhiflow.data.dto.QuestionAuthorDto
import com.prslc.zhiflow.data.mapper.toDto
import com.prslc.zhiflow.data.mapper.toQuestionAuthor
import com.prslc.zhiflow.data.model.content.QuestionDetail
import com.prslc.zhiflow.data.remote.parser.QuestionParser
import com.prslc.zhiflow.data.remote.parser.model.DetailElement
import com.prslc.zhiflow.data.repository.QuestionRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
sealed interface QuestionUiEvent {
    data class LoadMore(val id: String) : QuestionUiEvent
}

@ViewModelKey
@ContributesIntoMap(AppScope::class)
@Inject
class QuestionViewModel(private val repository: QuestionRepository) : ViewModel() {

    @Stable
    data class QuestionUiState(
        val isLoading: Boolean = false,
        val isNextLoading: Boolean = false,
        val question: QuestionDetail? = null,
        val asker: QuestionAuthorDto? = null,
        val elements: List<DetailElement> = emptyList(),
        val answers: List<AnswerDto> = emptyList(),
        val globalError: ApiException? = null,
        val loadMoreError: ApiException? = null,
        val hasMore: Boolean = false,
    )

    var uiState by mutableStateOf(QuestionUiState())
        private set

    private var nextPageUrl: String? = null
    private var loadJob: Job? = null

    fun loadQuestion(id: String) {
        if (uiState.question != null) return

        loadJob?.cancel()
        uiState = QuestionUiState(isLoading = true)

        loadJob = viewModelScope.launch {
            // Both go out together: the page needs both, and awaiting the second only after the
            // first had answered would add the slower request's latency to the faster one's.
            val detailDeferred = async { repository.getQuestion(id) }
            val feedDeferred = async { repository.getQuestionFeed(id) }

            val detailResult = detailDeferred.await()
            val feedResult = feedDeferred.await()

            // Either request failing is this page's failure, and the one that failed answers for
            // both, through the call every other load in the app answers a failure with.
            if (detailResult.isFailure || feedResult.isFailure) {
                val failed = if (detailResult.isFailure) detailResult else feedResult
                failed.onApiFailure { error ->
                    uiState = uiState.copy(isLoading = false, globalError = error)
                }
                return@launch
            }

            val detailData = detailResult.getOrNull()
            val feedResponse = feedResult.getOrNull()

            val elements = withContext(Dispatchers.Default) {
                QuestionParser.parse(detailData?.detail)
            }

            nextPageUrl = feedResponse?.paging?.next

            val page = feedResponse?.data
                ?.filter { it.targetType == "answer" }
                ?.map { it.target.toDto() }
                ?: emptyList()

            uiState = uiState.copy(
                isLoading = false,
                question = detailData,
                asker = detailData?.author?.toQuestionAuthor(),
                elements = elements,
                answers = uiState.answers.withPage(page, firstPage = true) { it.id },
                hasMore = feedResponse?.paging?.isEnd == false,
            )
        }
    }

    fun loadMore(id: String) {
        val url = nextPageUrl
        if (uiState.isNextLoading || url == null || !uiState.hasMore) return

        uiState = uiState.copy(isNextLoading = true, loadMoreError = null)

        viewModelScope.launch {
            repository.getQuestionFeed(id, nextUrl = url)
                .onSuccess { response ->
                    nextPageUrl = response.paging.next
                    val page = response.data
                        .filter { it.targetType == "answer" }
                        .map { it.target.toDto() }
                    uiState = uiState.copy(
                        isNextLoading = false,
                        answers = uiState.answers.withPage(page, firstPage = false) { it.id },
                        hasMore = !response.paging.isEnd,
                    )
                }
                .onApiFailure { error ->
                    uiState = uiState.copy(isNextLoading = false, loadMoreError = error)
                }
        }
    }
}
