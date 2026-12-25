package com.example.ui.viewmodel

import android.content.Intent
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.PhotoboothAiRepository
import com.example.data.local.SavedStripEntity
import com.example.data.local.StripLocalRepository
import com.example.data.media.MediaRenderRepository
import com.example.model.AsyncState
import com.example.model.BoothLayout
import com.example.model.DoodleBrushType
import com.example.model.DoodleColors
import com.example.model.DoodleStroke
import com.example.model.FilmDateColor
import com.example.model.FlipbookSpeed
import com.example.model.FrameTheme
import com.example.model.PhotoFilter
import com.example.model.RestyleStyle
import com.example.model.StickerItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "StudioViewModel"

enum class StudioTab(val label: String) {
    FILTER("Filter"),
    FRAME("Bingkai"),
    STICKER("Pelekat"),
    DOODLE("Coretan"),
    CAPTION("Kapsyen"),
    AI_MAGIC("AI Magik"),
    FLIPBOOK("Flipbook")
}

data class StudioUiState(
    val frames: List<Bitmap> = emptyList(),
    val originalFrames: List<Bitmap> = emptyList(),
    val layout: BoothLayout = BoothLayout.STRIP_4,
    val activeTab: StudioTab = StudioTab.FILTER,
    val selectedFilter: PhotoFilter = PhotoFilter.ORIGINAL,
    val selectedFrame: FrameTheme = FrameTheme.GINGHAM_PINK,
    val dateStampEnabled: Boolean = true,
    val dateStampColor: FilmDateColor = FilmDateColor.AMBER,
    val caption: String = "SnapComel Memories",
    val subtitle: String = "",
    val captionColorArgb: Int = FrameTheme.GINGHAM_PINK.textColor,
    val stickers: List<StickerItem> = emptyList(),
    val selectedStickerId: String? = null,
    val strokes: List<DoodleStroke> = emptyList(),
    val activeBrush: DoodleBrushType = DoodleBrushType.SOLID,
    val activeBrushColor: Int = DoodleColors[1],
    val activeBrushWidth: Float = 0.014f,
    // AI Portrait Restyle
    val aiSlotIndex: Int = 0,
    val aiStyle: RestyleStyle = RestyleStyle.COTTON_CLOUD,
    val aiRestyleState: AsyncState<Bitmap> = AsyncState.Idle,
    val showBeforeAfterOriginal: Boolean = false,
    // Flipbook
    val flipbookSpeed: FlipbookSpeed = FlipbookSpeed.NORMAL,
    val flipbookBoomerang: Boolean = true,
    val gifExportState: AsyncState<String> = AsyncState.Idle,
    val latestGifBytes: ByteArray? = null,
    // Save / Export
    val isSaving: Boolean = false,
    val lastSavedEntity: SavedStripEntity? = null,
    val feedbackMessage: String? = null
)

class StudioViewModel(
    private val aiRepository: PhotoboothAiRepository,
    private val localRepository: StripLocalRepository,
    private val mediaRenderRepository: MediaRenderRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    fun loadSession(
        frames: List<Bitmap>,
        layout: BoothLayout,
        defaultCaption: String = ""
    ) {
        _uiState.value = StudioUiState(
            frames = frames,
            originalFrames = frames,
            layout = layout,
            caption = defaultCaption.ifBlank { "SnapComel Memories" },
            captionColorArgb = FrameTheme.GINGHAM_PINK.textColor
        )
    }

    fun loadFromSavedEntity(entity: SavedStripEntity) {
        viewModelScope.launch {
            val loaded = entity.framePaths.mapNotNull { localRepository.loadBitmap(it) }
            if (loaded.isNotEmpty()) {
                val frameTheme = FrameTheme.fromId(entity.frameThemeId)
                _uiState.value = StudioUiState(
                    frames = loaded,
                    originalFrames = loaded,
                    layout = BoothLayout.fromId(entity.layoutId),
                    selectedFrame = frameTheme,
                    selectedFilter = PhotoFilter.fromId(entity.filterId),
                    caption = entity.caption.ifBlank { "SnapComel Memories" },
                    subtitle = entity.subtitle,
                    captionColorArgb = frameTheme.textColor,
                    dateStampEnabled = entity.dateStampEnabled
                )
            }
        }
    }

    fun selectTab(tab: StudioTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectFilter(filter: PhotoFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun selectFrame(frame: FrameTheme) {
        _uiState.update { it.copy(selectedFrame = frame, captionColorArgb = frame.textColor) }
    }

    fun selectLayout(layout: BoothLayout) {
        _uiState.update { it.copy(layout = layout) }
    }

    fun toggleDateStamp(enabled: Boolean) {
        _uiState.update { it.copy(dateStampEnabled = enabled) }
    }

    fun selectDateStampColor(color: FilmDateColor) {
        _uiState.update { it.copy(dateStampColor = color) }
    }

    fun updateCaption(text: String) {
        _uiState.update { it.copy(caption = text.take(28)) }
    }

    fun updateSubtitle(text: String) {
        _uiState.update { it.copy(subtitle = text.take(36)) }
    }

    fun selectCaptionColor(colorArgb: Int) {
        _uiState.update { it.copy(captionColorArgb = colorArgb) }
    }

    // Pelekat
    fun addSticker(glyph: String) {
        val offset = (_uiState.value.stickers.size % 5) * 0.05f - 0.1f
        val newItem = StickerItem(
            glyph = glyph,
            normX = (0.5f + offset).coerceIn(0.15f, 0.85f),
            normY = (0.42f + offset).coerceIn(0.15f, 0.85f),
            scale = 1.0f,
            rotationDeg = 0f
        )
        _uiState.update {
            it.copy(
                stickers = it.stickers + newItem,
                selectedStickerId = newItem.id
            )
        }
    }

    fun selectSticker(id: String?) {
        _uiState.update { it.copy(selectedStickerId = id) }
    }

    fun moveSticker(id: String, deltaNormX: Float, deltaNormY: Float) {
        _uiState.update { state ->
            state.copy(
                stickers = state.stickers.map { item ->
                    if (item.id == id) {
                        item.copy(
                            normX = (item.normX + deltaNormX).coerceIn(0.05f, 0.95f),
                            normY = (item.normY + deltaNormY).coerceIn(0.05f, 0.95f)
                        )
                    } else item
                }
            )
        }
    }

    fun updateSelectedStickerScale(scale: Float) {
        val targetId = _uiState.value.selectedStickerId ?: return
        _uiState.update { state ->
            state.copy(
                stickers = state.stickers.map {
                    if (it.id == targetId) it.copy(scale = scale.coerceIn(0.45f, 2.2f)) else it
                }
            )
        }
    }

    fun updateSelectedStickerRotation(rotationDeg: Float) {
        val targetId = _uiState.value.selectedStickerId ?: return
        _uiState.update { state ->
            state.copy(
                stickers = state.stickers.map {
                    if (it.id == targetId) it.copy(rotationDeg = rotationDeg) else it
                }
            )
        }
    }

    fun removeSelectedSticker() {
        val targetId = _uiState.value.selectedStickerId ?: return
        _uiState.update { state ->
            state.copy(
                stickers = state.stickers.filterNot { it.id == targetId },
                selectedStickerId = null
            )
        }
    }

    // Coretan tangan
    fun selectBrush(brush: DoodleBrushType) {
        _uiState.update { it.copy(activeBrush = brush) }
    }

    fun selectBrushColor(colorArgb: Int) {
        _uiState.update { it.copy(activeBrushColor = colorArgb) }
    }

    fun selectBrushWidth(ratio: Float) {
        _uiState.update { it.copy(activeBrushWidth = ratio) }
    }

    fun addStroke(stroke: DoodleStroke) {
        _uiState.update { it.copy(strokes = it.strokes + stroke) }
    }

    fun undoStroke() {
        _uiState.update {
            if (it.strokes.isNotEmpty()) it.copy(strokes = it.strokes.dropLast(1)) else it
        }
    }

    fun clearStrokes() {
        _uiState.update { it.copy(strokes = emptyList()) }
    }

    // AI Portrait Restyle
    fun selectAiSlot(index: Int) {
        _uiState.update {
            it.copy(
                aiSlotIndex = index.coerceIn(0, (it.frames.size - 1).coerceAtLeast(0)),
                showBeforeAfterOriginal = false,
                aiRestyleState = AsyncState.Idle
            )
        }
    }

    fun selectAiStyle(style: RestyleStyle) {
        _uiState.update { it.copy(aiStyle = style) }
    }

    fun toggleBeforeAfter(showOriginal: Boolean) {
        _uiState.update { it.copy(showBeforeAfterOriginal = showOriginal) }
    }

    fun runAiRestyle() {
        val state = _uiState.value
        val source = state.originalFrames.getOrNull(state.aiSlotIndex) ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(aiRestyleState = AsyncState.Loading) }
            try {
                val styled = aiRepository.restylePortrait(source, state.aiStyle)
                _uiState.update { current ->
                    val updatedFrames = current.frames.toMutableList()
                    if (state.aiSlotIndex in updatedFrames.indices) {
                        updatedFrames[state.aiSlotIndex] = styled
                    }
                    current.copy(
                        frames = updatedFrames,
                        aiRestyleState = AsyncState.Success(styled),
                        showBeforeAfterOriginal = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Ralat gaya semula potret AI", e)
                _uiState.update {
                    it.copy(
                        aiRestyleState = AsyncState.Error(
                            e.localizedMessage ?: "Gagal memproses gaya semula potret AI."
                        )
                    )
                }
            }
        }
    }

    fun restoreOriginalSlot() {
        _uiState.update { current ->
            val orig = current.originalFrames.getOrNull(current.aiSlotIndex) ?: return@update current
            val updated = current.frames.toMutableList()
            updated[current.aiSlotIndex] = orig
            current.copy(
                frames = updated,
                aiRestyleState = AsyncState.Idle,
                showBeforeAfterOriginal = false
            )
        }
    }

    // Flipbook
    fun selectFlipbookSpeed(speed: FlipbookSpeed) {
        _uiState.update { it.copy(flipbookSpeed = speed) }
    }

    fun toggleBoomerang(enabled: Boolean) {
        _uiState.update { it.copy(flipbookBoomerang = enabled) }
    }

    fun exportFlipbookGif(saveToPhoneGallery: Boolean = true) {
        val state = _uiState.value
        if (state.frames.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(gifExportState = AsyncState.Loading) }
            try {
                val gifBytes = mediaRenderRepository.renderFlipbookGif(
                    frames = state.frames.take(state.layout.shotCount),
                    frameTheme = state.selectedFrame,
                    filter = state.selectedFilter,
                    dateStampEnabled = state.dateStampEnabled,
                    dateStampColor = state.dateStampColor,
                    speed = state.flipbookSpeed,
                    boomerang = state.flipbookBoomerang,
                    caption = state.caption
                )
                val internalPath = localRepository.saveBytesToInternal(gifBytes, "flipbook", "gif")
                state.lastSavedEntity?.let { existing ->
                    localRepository.updateStripGif(existing, gifBytes)
                }
                if (saveToPhoneGallery) {
                    localRepository.exportImageToGallery(
                        filePath = internalPath,
                        mimeType = "image/gif",
                        displayName = "SnapComel_Flipbook_${System.currentTimeMillis()}.gif"
                    )
                }
                _uiState.update {
                    it.copy(
                        latestGifBytes = gifBytes,
                        gifExportState = AsyncState.Success(internalPath),
                        feedbackMessage = "GIF Flipbook berjaya dieksport & disimpan!"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gagal mengeksport GIF Flipbook", e)
                _uiState.update {
                    it.copy(
                        gifExportState = AsyncState.Error(
                            e.localizedMessage ?: "Gagal mengeksport animasi GIF."
                        )
                    )
                }
            }
        }
    }

    // Simpan & Kongsi Strip PNG
    fun saveStrip(exportToPhone: Boolean = true, onSaved: ((SavedStripEntity) -> Unit)? = null) {
        val state = _uiState.value
        if (state.frames.isEmpty() || state.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val rendered = mediaRenderRepository.renderStripBitmap(
                    frames = state.frames,
                    layout = state.layout,
                    frameTheme = state.selectedFrame,
                    filter = state.selectedFilter,
                    dateStampEnabled = state.dateStampEnabled,
                    dateStampColor = state.dateStampColor,
                    caption = state.caption,
                    subtitle = state.subtitle,
                    stickers = state.stickers,
                    strokes = state.strokes,
                    captionColorArgb = state.captionColorArgb
                )
                val saved = localRepository.saveStripRecord(
                    stripBitmap = rendered,
                    frameBitmaps = state.frames,
                    layoutId = state.layout.id,
                    frameThemeId = state.selectedFrame.id,
                    filterId = state.selectedFilter.id,
                    caption = state.caption,
                    subtitle = state.subtitle,
                    dateStampEnabled = state.dateStampEnabled,
                    gifBytes = state.latestGifBytes
                )
                rendered.recycle()

                if (exportToPhone) {
                    localRepository.exportImageToGallery(
                        filePath = saved.stripImagePath,
                        mimeType = "image/png",
                        displayName = "SnapComel_${System.currentTimeMillis()}.png"
                    )
                }
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        lastSavedEntity = saved,
                        feedbackMessage = if (exportToPhone) {
                            "Strip berjaya disimpan ke album & telefon!"
                        } else {
                            "Strip berjaya disimpan ke galeri SnapComel!"
                        }
                    )
                }
                onSaved?.invoke(saved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gagal menyimpan strip", e)
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        feedbackMessage = "Gagal menyimpan strip: ${e.localizedMessage ?: "Ralat tidak diketahui"}"
                    )
                }
            }
        }
    }

    fun prepareShareIntent(onIntentReady: (Intent) -> Unit) {
        val state = _uiState.value
        val existing = state.lastSavedEntity
        if (existing != null) {
            localRepository.buildShareIntent(
                existing.stripImagePath,
                "image/png",
                "Kongsi Strip SnapComel"
            )?.let(onIntentReady)
            return
        }
        saveStrip(exportToPhone = false) { saved ->
            localRepository.buildShareIntent(
                saved.stripImagePath,
                "image/png",
                "Kongsi Strip SnapComel"
            )?.let(onIntentReady)
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    companion object {
        fun provideFactory(
            aiRepository: PhotoboothAiRepository,
            localRepository: StripLocalRepository,
            mediaRenderRepository: MediaRenderRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { StudioViewModel(aiRepository, localRepository, mediaRenderRepository) }
        }
    }
}
