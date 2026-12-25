package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.remote.ActiveRoomSyncState
import com.example.data.remote.BoothRoom
import com.example.data.remote.PartyRoomRepository
import com.example.data.remote.RoomParticipant
import com.example.data.remote.RoomStatus
import com.example.model.BoothLayout
import com.example.model.GroupMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "PartyRoomVM"

data class PartyRoomUiState(
    val activeRoomCode: String? = null,
    val activeRoom: BoothRoom? = null,
    val participants: List<RoomParticipant> = emptyList(),
    val myRooms: List<BoothRoom> = emptyList(),
    val isBusy: Boolean = false,
    val errorKey: String? = null,
    val customErrorMessage: String? = null,
    val roomClosedNotice: Boolean = false,
    val lastLaunchedRound: Long = 0L,
    val pendingStartRound: Long? = null
) {
    val isHost: Boolean
        get() = activeRoom?.hostUid?.isNotBlank() == true && currentUserId == activeRoom.hostUid

    var currentUserId: String = ""
        internal set

    fun toSyncState(userId: String): ActiveRoomSyncState? {
        val room = activeRoom ?: return null
        val code = activeRoomCode ?: return null
        return ActiveRoomSyncState(
            roomCode = code,
            isHost = room.hostUid == userId,
            roundNumber = room.roundNumber,
            layout = room.boothLayout,
            groupMode = room.groupMode,
            countdownSeconds = room.countdownSeconds.toInt().coerceIn(3, 15),
            status = room.roomStatus,
            participants = participants
        )
    }
}

class PartyRoomViewModel(
    private val repository: PartyRoomRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PartyRoomUiState().also { it.currentUserId = currentUserId }
    )
    val uiState: StateFlow<PartyRoomUiState> = _uiState.asStateFlow()

    private var roomObserveJob: Job? = null
    private var myRoomsJob: Job? = null

    init {
        startObservingMyRooms()
    }

    private fun startObservingMyRooms() {
        myRoomsJob?.cancel()
        myRoomsJob = viewModelScope.launch {
            repository.observeMyRooms(currentUserId)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing my rooms", fsErr ?: error)
                }
                .collect { rooms ->
                    _uiState.update { state ->
                        state.copy(myRooms = rooms).also { it.currentUserId = currentUserId }
                    }
                }
        }
    }

    fun normalizeCode(raw: String): String = repository.normalizeRoomCode(raw)

    fun clearError() {
        _uiState.update { state ->
            state.copy(errorKey = null, customErrorMessage = null, roomClosedNotice = false)
                .also { it.currentUserId = currentUserId }
        }
    }

    fun createRoom(
        displayName: String,
        eventTitle: String,
        layout: BoothLayout,
        groupMode: GroupMode,
        countdownSeconds: Int
    ) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isBusy = true, errorKey = null, customErrorMessage = null, roomClosedNotice = false)
                    .also { s -> s.currentUserId = currentUserId }
            }
            val result = repository.createRoom(
                displayName = displayName,
                eventTitle = eventTitle,
                layout = layout,
                groupMode = groupMode,
                countdownSeconds = countdownSeconds
            )
            result.fold(
                onSuccess = { code ->
                    attachToRoom(code)
                    _uiState.update {
                        it.copy(isBusy = false, lastLaunchedRound = 0L, pendingStartRound = null)
                            .also { s -> s.currentUserId = currentUserId }
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            customErrorMessage = error.localizedMessage,
                            errorKey = "GENERIC"
                        ).also { s -> s.currentUserId = currentUserId }
                    }
                }
            )
        }
    }

    fun joinRoom(rawCode: String, displayName: String) {
        if (_uiState.value.isBusy) return
        val code = repository.normalizeRoomCode(rawCode)
        viewModelScope.launch {
            _uiState.update {
                it.copy(isBusy = true, errorKey = null, customErrorMessage = null, roomClosedNotice = false)
                    .also { s -> s.currentUserId = currentUserId }
            }
            val result = repository.joinRoom(code, displayName)
            result.fold(
                onSuccess = { joinedCode ->
                    attachToRoom(joinedCode)
                    _uiState.update {
                        it.copy(isBusy = false, lastLaunchedRound = 0L, pendingStartRound = null)
                            .also { s -> s.currentUserId = currentUserId }
                    }
                },
                onFailure = { error ->
                    val key = when (error.message) {
                        "INVALID_CODE", "ROOM_NOT_FOUND", "ROOM_ALREADY_STARTED", "ROOM_FULL" -> error.message
                        else -> "GENERIC"
                    }
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorKey = key,
                            customErrorMessage = if (key == "GENERIC") error.localizedMessage else null
                        ).also { s -> s.currentUserId = currentUserId }
                    }
                }
            )
        }
    }

    fun attachToRoom(roomCode: String) {
        val code = roomCode.uppercase()
        roomObserveJob?.cancel()
        _uiState.update {
            it.copy(
                activeRoomCode = code,
                errorKey = null,
                customErrorMessage = null,
                roomClosedNotice = false
            ).also { s -> s.currentUserId = currentUserId }
        }
        roomObserveJob = viewModelScope.launch {
            combine(
                repository.observeRoom(code),
                repository.observeParticipants(code)
            ) { room, participants ->
                room to participants
            }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing room $code", fsErr ?: error)
                    _uiState.update {
                        it.copy(
                            errorKey = "GENERIC",
                            customErrorMessage = (fsErr ?: error).localizedMessage
                        ).also { s -> s.currentUserId = currentUserId }
                    }
                }
                .collect { (room, participants) ->
                    _uiState.update { state ->
                        if (room == null) {
                            state.copy(
                                activeRoomCode = null,
                                activeRoom = null,
                                participants = emptyList(),
                                roomClosedNotice = true
                            ).also { s -> s.currentUserId = currentUserId }
                        } else if (room.roomStatus == RoomStatus.FINISHED) {
                            state.copy(
                                activeRoomCode = null,
                                activeRoom = null,
                                participants = emptyList(),
                                roomClosedNotice = true,
                                pendingStartRound = null
                            ).also { s -> s.currentUserId = currentUserId }
                        } else {
                            val shouldTriggerStart =
                                room.roomStatus == RoomStatus.COUNTDOWN &&
                                    room.roundNumber > state.lastLaunchedRound
                            state.copy(
                                activeRoom = room,
                                participants = participants,
                                pendingStartRound = if (shouldTriggerStart) room.roundNumber else state.pendingStartRound
                            ).also { s -> s.currentUserId = currentUserId }
                        }
                    }
                }
        }
    }

    fun consumePendingStart(round: Long) {
        _uiState.update { state ->
            state.copy(
                lastLaunchedRound = maxOf(state.lastLaunchedRound, round),
                pendingStartRound = null
            ).also { s -> s.currentUserId = currentUserId }
        }
        val code = _uiState.value.activeRoomCode ?: return
        viewModelScope.launch {
            repository.reportShotCompleted(code, 0)
        }
    }

    fun updateRoomSettings(
        layout: BoothLayout,
        groupMode: GroupMode,
        countdownSeconds: Int,
        eventTitle: String
    ) {
        val code = _uiState.value.activeRoomCode ?: return
        val room = _uiState.value.activeRoom ?: return
        if (room.hostUid != currentUserId) return
        viewModelScope.launch {
            repository.updateRoomSettings(code, layout, groupMode, countdownSeconds, eventTitle)
        }
    }

    fun triggerStartTogether() {
        val code = _uiState.value.activeRoomCode ?: return
        val room = _uiState.value.activeRoom ?: return
        if (room.hostUid != currentUserId || _uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true).also { s -> s.currentUserId = currentUserId } }
            val result = repository.triggerStartTogether(code, room.roundNumber + 1L)
            result.onFailure { error ->
                _uiState.update {
                    it.copy(
                        errorKey = "GENERIC",
                        customErrorMessage = error.localizedMessage
                    ).also { s -> s.currentUserId = currentUserId }
                }
            }
            _uiState.update { it.copy(isBusy = false).also { s -> s.currentUserId = currentUserId } }
        }
    }

    fun prepareNewRound() {
        val code = _uiState.value.activeRoomCode ?: return
        val room = _uiState.value.activeRoom ?: return
        if (room.hostUid != currentUserId) return
        viewModelScope.launch {
            repository.returnRoomToWaiting(code)
            repository.reportShotCompleted(code, 0)
        }
    }

    fun toggleReady() {
        val code = _uiState.value.activeRoomCode ?: return
        val me = _uiState.value.participants.firstOrNull { it.userId == currentUserId } ?: return
        viewModelScope.launch {
            repository.setReady(code, !me.ready)
        }
    }

    fun reportShotCompleted(count: Int) {
        val code = _uiState.value.activeRoomCode ?: return
        viewModelScope.launch {
            repository.reportShotCompleted(code, count)
        }
    }

    fun leaveOrCloseRoom() {
        val code = _uiState.value.activeRoomCode ?: return
        val isHost = _uiState.value.activeRoom?.hostUid == currentUserId
        roomObserveJob?.cancel()
        viewModelScope.launch {
            repository.leaveRoom(code, isHost)
            _uiState.update {
                it.copy(
                    activeRoomCode = null,
                    activeRoom = null,
                    participants = emptyList(),
                    pendingStartRound = null,
                    lastLaunchedRound = 0L
                ).also { s -> s.currentUserId = currentUserId }
            }
        }
    }

    fun detachListenersForSignOut() {
        roomObserveJob?.cancel()
        myRoomsJob?.cancel()
    }

    override fun onCleared() {
        super.onCleared()
        roomObserveJob?.cancel()
        myRoomsJob?.cancel()
    }

    companion object {
        fun provideFactory(
            repository: PartyRoomRepository,
            currentUserId: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { PartyRoomViewModel(repository, currentUserId) }
        }
    }
}
