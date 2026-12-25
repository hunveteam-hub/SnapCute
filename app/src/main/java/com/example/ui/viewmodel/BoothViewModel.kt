package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.PhotoboothAiRepository
import com.example.data.media.MediaRenderRepository
import com.example.data.preferences.UserSettings
import com.example.model.AppLanguage
import com.example.model.AsyncState
import com.example.model.BoothLayout
import com.example.model.GroupMode
import com.example.model.PoseMood
import com.example.model.PosePromptItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "BoothViewModel"

data class BoothUiState(
    val layout: BoothLayout = BoothLayout.STRIP_4,
    val groupMode: GroupMode = GroupMode.SQUAD,
    val countdownSeconds: Int = 5,
    val useFrontCamera: Boolean = true,
    val screenFlashEnabled: Boolean = true,
    val isCapturingSequence: Boolean = false,
    val activeCountdown: Int? = null,
    val flashOverlayVisible: Boolean = false,
    val capturedFrames: List<Bitmap> = emptyList(),
    val retakeSlotIndex: Int? = null,
    val selectedMood: PoseMood = PoseMood.BESTIES,
    val poseState: AsyncState<List<PosePromptItem>> = AsyncState.Idle,
    val showPoseSheet: Boolean = false,
    val sessionError: String? = null
) {
    val activePose: PosePromptItem?
        get() {
            val poses = (poseState as? AsyncState.Success)?.data ?: return null
            val targetIdx = retakeSlotIndex ?: capturedFrames.size
            return poses.getOrNull(targetIdx)
        }

    val isSessionComplete: Boolean
        get() = capturedFrames.size >= layout.shotCount && retakeSlotIndex == null
}

class BoothViewModel(
    private val aiRepository: PhotoboothAiRepository,
    val mediaRenderRepository: MediaRenderRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BoothUiState())
    val uiState: StateFlow<BoothUiState> = _uiState.asStateFlow()

    fun applySettingsDefaults(settings: UserSettings) {
        _uiState.update { state ->
            if (state.isCapturingSequence || state.capturedFrames.isNotEmpty()) {
                state
            } else {
                state.copy(
                    groupMode = settings.defaultGroupMode,
                    countdownSeconds = settings.effectiveCountdownSeconds,
                    screenFlashEnabled = settings.screenFlashDefault
                )
            }
        }
    }

    fun setLayout(layout: BoothLayout) {
        _uiState.update { state ->
            val trimmed = state.capturedFrames.take(layout.shotCount)
            state.copy(
                layout = layout,
                capturedFrames = trimmed,
                retakeSlotIndex = null
            )
        }
    }

    fun setGroupMode(mode: GroupMode, autoBoostTimer: Boolean) {
        _uiState.update { state ->
            val nextTimer = if (autoBoostTimer && (mode == GroupMode.SQUAD || mode == GroupMode.PARTY)) {
                maxOf(state.countdownSeconds, mode.recommendedCountdown)
            } else state.countdownSeconds
            state.copy(groupMode = mode, countdownSeconds = nextTimer)
        }
    }

    fun setCountdownSeconds(seconds: Int) {
        _uiState.update { it.copy(countdownSeconds = seconds) }
    }

    fun toggleCameraFacing() {
        _uiState.update { it.copy(useFrontCamera = !it.useFrontCamera) }
    }

    fun toggleScreenFlash() {
        _uiState.update { it.copy(screenFlashEnabled = !it.screenFlashEnabled) }
    }

    fun setPoseSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showPoseSheet = visible) }
    }

    fun selectMood(mood: PoseMood) {
        _uiState.update { it.copy(selectedMood = mood) }
    }

    fun clearSessionError() {
        _uiState.update { it.copy(sessionError = null) }
    }

    fun setSessionError(message: String) {
        _uiState.update { it.copy(sessionError = message, isCapturingSequence = false, activeCountdown = null) }
    }

    fun setCapturingSequence(active: Boolean) {
        _uiState.update { it.copy(isCapturingSequence = active) }
    }

    fun setActiveCountdown(value: Int?) {
        _uiState.update { it.copy(activeCountdown = value) }
    }

    fun setFlashOverlay(visible: Boolean) {
        _uiState.update { it.copy(flashOverlayVisible = visible) }
    }

    fun startRetakeSlot(index: Int) {
        _uiState.update { state ->
            if (index in state.capturedFrames.indices) {
                state.copy(retakeSlotIndex = index)
            } else state
        }
    }

    fun cancelRetake() {
        _uiState.update { it.copy(retakeSlotIndex = null) }
    }

    fun resetSession(
        layout: BoothLayout = _uiState.value.layout,
        groupMode: GroupMode = _uiState.value.groupMode,
        countdownSeconds: Int = _uiState.value.countdownSeconds,
        screenFlashEnabled: Boolean = _uiState.value.screenFlashEnabled
    ) {
        _uiState.update {
            it.copy(
                layout = layout,
                groupMode = groupMode,
                countdownSeconds = countdownSeconds,
                screenFlashEnabled = screenFlashEnabled,
                capturedFrames = emptyList(),
                retakeSlotIndex = null,
                isCapturingSequence = false,
                activeCountdown = null,
                flashOverlayVisible = false,
                sessionError = null
            )
        }
    }

    fun recordCapturedFrame(bitmap: Bitmap) {
        _uiState.update { state ->
            val retakeIdx = state.retakeSlotIndex
            val updated = state.capturedFrames.toMutableList()
            if (retakeIdx != null && retakeIdx in updated.indices) {
                updated[retakeIdx] = bitmap
                state.copy(
                    capturedFrames = updated,
                    retakeSlotIndex = null,
                    isCapturingSequence = false
                )
            } else if (updated.size < state.layout.shotCount) {
                updated.add(bitmap)
                state.copy(capturedFrames = updated)
            } else {
                state
            }
        }
    }

    fun generatePosePlan(language: AppLanguage) {
        val currentMood = _uiState.value.selectedMood
        val count = _uiState.value.layout.shotCount
        val mode = _uiState.value.groupMode
        viewModelScope.launch {
            _uiState.update { it.copy(poseState = AsyncState.Loading) }
            try {
                val poses = aiRepository.generatePosePlan(
                    mood = currentMood,
                    shotCount = count,
                    groupMode = mode,
                    language = language
                )
                _uiState.update { it.copy(poseState = AsyncState.Success(poses)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI pose plan timed out", e)
                _uiState.update {
                    it.copy(
                        poseState = AsyncState.Error(
                            if (language == AppLanguage.MALAY) {
                                "Permintaan AI tamat masa. Sila cuba sebentar lagi."
                            } else {
                                "AI request timed out. Please try again in a moment."
                            }
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate AI pose plan", e)
                _uiState.update {
                    it.copy(
                        poseState = AsyncState.Error(
                            e.localizedMessage ?: if (language == AppLanguage.MALAY) {
                                "Gagal menghubungi Jurulatih Pose AI."
                            } else {
                                "Could not reach AI Pose Coach."
                            }
                        )
                    )
                }
            }
        }
    }

    companion object {
        fun provideFactory(
            aiRepository: PhotoboothAiRepository,
            mediaRenderRepository: MediaRenderRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { BoothViewModel(aiRepository, mediaRenderRepository) }
        }
    }
}
