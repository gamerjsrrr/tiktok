package com.example.nachrichten

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NewsUiState(
    val sources: List<NewsSource> = NewsSources.all,
    val selectedSource: NewsSource? = null,
    val videos: List<NewsVideo> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val selectedVideo: NewsVideo? = null,
)

class NewsViewModel : ViewModel() {
    private val repository = NewsRepository()
    private val _uiState = MutableStateFlow(NewsUiState(isLoading = true))
    val uiState = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        load(null)
    }

    fun selectSource(source: NewsSource?) {
        val state = _uiState.value
        if (state.selectedSource?.id == source?.id && (state.videos.isNotEmpty() || state.isLoading)) {
            return
        }
        load(source)
    }

    fun refresh() {
        load(_uiState.value.selectedSource)
    }

    fun openVideo(video: NewsVideo) {
        _uiState.update { it.copy(selectedVideo = video) }
    }

    fun closeVideo() {
        _uiState.update { it.copy(selectedVideo = null) }
    }

    private fun load(source: NewsSource?) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedSource = source,
                    videos = emptyList(),
                    isLoading = true,
                    errorMessage = null,
                    selectedVideo = null,
                )
            }
            try {
                val videos = repository.loadVideos(source)
                _uiState.update { it.copy(videos = videos, isLoading = false) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Videos konnten nicht geladen werden. Bitte prüfe deine Internetverbindung.",
                    )
                }
            }
        }
    }
}
