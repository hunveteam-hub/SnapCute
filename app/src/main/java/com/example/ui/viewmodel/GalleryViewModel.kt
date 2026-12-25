package com.example.ui.viewmodel

import android.content.Intent
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.SavedStripEntity
import com.example.data.local.StripLocalRepository
import com.example.data.media.MediaRenderRepository
import com.example.model.FilmDateColor
import com.example.model.FlipbookSpeed
import com.example.model.FrameTheme
import com.example.model.PhotoFilter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GalleryUiState(
    val selectedLayoutFilter: String = "all",
    val activeDetailStrip: SavedStripEntity? = null,
    val detailFrames: List<Bitmap> = emptyList(),
    val showFlipbookMode: Boolean = false,
    val deleteTarget: SavedStripEntity? = null,
    val isBusy: Boolean = false,
    val feedbackMessage: String? = null
)

class GalleryViewModel(
    private val localRepository: StripLocalRepository,
    private val mediaRenderRepository: MediaRenderRepository
) : ViewModel() {

    val allStrips: StateFlow<List<SavedStripEntity>> = localRepository.allStrips
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _uiState = MutableStateFlow(GalleryUiState())
    val uiState: StateFlow<GalleryUiState> = _uiState.asStateFlow()

    fun setLayoutFilter(filterId: String) {
        _uiState.update { it.copy(selectedLayoutFilter = filterId) }
    }

    fun openDetail(entity: SavedStripEntity) {
        _uiState.update {
            it.copy(
                activeDetailStrip = entity,
                detailFrames = emptyList(),
                showFlipbookMode = false
            )
        }
        viewModelScope.launch {
            val frames = entity.framePaths.mapNotNull { localRepository.loadBitmap(it) }
            _uiState.update { it.copy(detailFrames = frames) }
        }
    }

    fun closeDetail() {
        _uiState.update {
            it.copy(activeDetailStrip = null, detailFrames = emptyList(), showFlipbookMode = false)
        }
    }

    fun toggleFlipbookMode(enabled: Boolean) {
        _uiState.update { it.copy(showFlipbookMode = enabled) }
    }

    fun requestDelete(entity: SavedStripEntity) {
        _uiState.update { it.copy(deleteTarget = entity) }
    }

    fun dismissDelete() {
        _uiState.update { it.copy(deleteTarget = null) }
    }

    fun confirmDelete() {
        val target = _uiState.value.deleteTarget ?: return
        viewModelScope.launch {
            localRepository.deleteStrip(target)
            _uiState.update {
                it.copy(
                    deleteTarget = null,
                    activeDetailStrip = if (it.activeDetailStrip?.id == target.id) null else it.activeDetailStrip,
                    feedbackMessage = "Strip telah dipadam dari album."
                )
            }
        }
    }

    fun saveStripToPhone(entity: SavedStripEntity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = localRepository.exportImageToGallery(
                filePath = entity.stripImagePath,
                mimeType = "image/png",
                displayName = "SnapComel_${entity.id}_${System.currentTimeMillis()}.png"
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    feedbackMessage = if (result.isSuccess) {
                        "Berjaya disimpan ke album telefon (Pictures/SnapComel)!"
                    } else {
                        result.exceptionOrNull()?.localizedMessage ?: "Gagal menyimpan ke telefon."
                    }
                )
            }
        }
    }

    fun shareStrip(entity: SavedStripEntity, onIntent: (Intent) -> Unit) {
        localRepository.buildShareIntent(
            filePath = entity.stripImagePath,
            mimeType = "image/png",
            chooserTitle = "Kongsi Strip SnapComel"
        )?.let(onIntent)
    }

    fun shareOrExportGif(entity: SavedStripEntity, onIntent: (Intent) -> Unit) {
        val existingGif = entity.gifPath
        if (!existingGif.isNullOrBlank() && java.io.File(existingGif).exists()) {
            localRepository.buildShareIntent(existingGif, "image/gif", "Kongsi Flipbook GIF")?.let(onIntent)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val frames = entity.framePaths.mapNotNull { localRepository.loadBitmap(it) }
            if (frames.isEmpty()) {
                _uiState.update { it.copy(isBusy = false, feedbackMessage = "Bingkai asal tidak ditemui.") }
                return@launch
            }
            val gifBytes = mediaRenderRepository.renderFlipbookGif(
                frames = frames,
                frameTheme = FrameTheme.fromId(entity.frameThemeId),
                filter = PhotoFilter.fromId(entity.filterId),
                dateStampEnabled = entity.dateStampEnabled,
                dateStampColor = FilmDateColor.AMBER,
                speed = FlipbookSpeed.NORMAL,
                boomerang = true,
                caption = entity.caption
            )
            val updated = localRepository.updateStripGif(entity, gifBytes)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    activeDetailStrip = updated,
                    feedbackMessage = "Flipbook GIF dijana!"
                )
            }
            updated.gifPath?.let { path ->
                localRepository.buildShareIntent(path, "image/gif", "Kongsi Flipbook GIF")?.let(onIntent)
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    companion object {
        fun provideFactory(
            localRepository: StripLocalRepository,
            mediaRenderRepository: MediaRenderRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { GalleryViewModel(localRepository, mediaRenderRepository) }
        }
    }
}
