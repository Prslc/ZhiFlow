package com.prslc.zhiflow.ui.component.widget

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prslc.zhiflow.core.exception.ApiException
import com.prslc.zhiflow.core.exception.onApiFailure
import com.prslc.zhiflow.data.model.content.ContentType
import com.prslc.zhiflow.data.model.user.ZhihuCollection
import com.prslc.zhiflow.data.repository.CollectionRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.launch

@ViewModelKey
@ContributesIntoMap(AppScope::class)
@Inject
class CollectionDialogViewModel(private val repository: CollectionRepository) : ViewModel() {

    @Immutable
    data class CollectionUiState(
        val collections: List<ZhihuCollection> = emptyList(),
        val selectedIds: Map<Long, Boolean> = emptyMap(),
        val isLoading: Boolean = false,
        val globalError: ApiException? = null,
    )

    var uiState by mutableStateOf(CollectionUiState())
        private set

    val selectedIds: Set<Long> get() = uiState.selectedIds.filterValues { it }.keys

    /**
     * Check if the user has modified the collection selection.
     *
     * Compares the current selected IDs against the initial favorited state.
     */
    fun hasChanges(): Boolean {
        val initialIds = uiState.collections.filter { it.isFavorited }.map { it.id }.toSet()
        return initialIds != selectedIds
    }

    fun toggleSelection(id: Long) {
        val current = uiState.selectedIds[id] ?: false
        uiState = uiState.copy(
            selectedIds = uiState.selectedIds + (id to !current),
        )
    }

    fun loadCollections(contentId: String, contentType: ContentType) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, globalError = null)
            repository.getCollections(contentId, contentType)
                .onSuccess { response ->
                    uiState = uiState.copy(
                        collections = response.data,
                        selectedIds = response.data.associate { it.id to it.isFavorited },
                        isLoading = false,
                    )
                }
                .onApiFailure { error ->
                    uiState = uiState.copy(isLoading = false, globalError = error)
                }
        }
    }

    /**
     * Sync selection changes to the server.
     *
     * Computes the diff between initial and current selections, then adds/removes
     * collections accordingly. Calls [onComplete] with the final favorite state.
     */
    fun updateCollectionStatus(
        contentId: String,
        contentType: ContentType,
        onComplete: (isFavorite: Boolean) -> Unit,
    ) {
        val initialIds = uiState.collections.filter { it.isFavorited }.map { it.id }.toSet()
        val currentIds = selectedIds

        val addIds = (currentIds - initialIds).toList()
        val removeIds = (initialIds - currentIds).toList()

        if (addIds.isEmpty() && removeIds.isEmpty()) {
            onComplete(currentIds.isNotEmpty())
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, globalError = null)
            repository.updateCollections(contentId, contentType, addIds, removeIds)
                .onSuccess {
                    onComplete(currentIds.isNotEmpty())
                    loadCollections(contentId, contentType)
                }
                .onApiFailure { error ->
                    uiState = uiState.copy(isLoading = false, globalError = error)
                }
        }
    }
}
