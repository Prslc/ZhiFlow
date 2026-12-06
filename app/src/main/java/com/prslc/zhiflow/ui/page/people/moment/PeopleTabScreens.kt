package com.prslc.zhiflow.ui.page.people.moment

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.prslc.zhiflow.core.utils.compose.shouldLoadMore
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun PeopleTabContent(
    urlToken: String,
    viewModel: MomentViewModel<*>,
    modifier: Modifier = Modifier,
) {
    val state = viewModel.uiState

    LaunchedEffect(urlToken) {
        viewModel.loadIfNeeded(urlToken)
    }

    val shouldLoadMore by remember { viewModel.listState.shouldLoadMore() }
    LaunchedEffect(shouldLoadMore, state.isLoading) {
        if (shouldLoadMore && !state.isLoading) {
            viewModel.loadMore()
        }
    }

    LazyColumn(
        state = viewModel.listState,
        modifier = modifier.fillMaxSize(),
    ) {
        momentsContent(
            urlToken = urlToken,
            state = state,
            viewModel = viewModel,
        )
    }
}

@Composable
@NonRestartableComposable
fun PeoplePostsTab(urlToken: String, vm: PostsViewModel = metroViewModel()) =
    PeopleTabContent(urlToken, vm)

@Composable
@NonRestartableComposable
fun PeopleActivitiesTab(urlToken: String, vm: ActivitiesViewModel = metroViewModel()) =
    PeopleTabContent(urlToken, vm)

@Composable
@NonRestartableComposable
fun PeopleUpvotesTab(urlToken: String, vm: UpvotesViewModel = metroViewModel()) =
    PeopleTabContent(urlToken, vm)
