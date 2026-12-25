package com.example.data.remote

import androidx.annotation.Keep
import com.example.model.BoothLayout
import com.example.model.GroupMode
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RoomStatus {
    WAITING,
    COUNTDOWN,
    CAPTURING,
    FINISHED;

    companion object {
        fun fromRaw(raw: String?): RoomStatus =
            entries.firstOrNull { it.name == raw } ?: WAITING
    }
}

enum class ParticipantRole {
    HOST,
    CLIENT;

    companion object {
        fun fromRaw(raw: String?): ParticipantRole =
            entries.firstOrNull { it.name == raw } ?: CLIENT
    }
}

@Keep
@IgnoreExtraProperties
data class BoothRoom(
    @DocumentId val id: String = "",
    val code: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val eventTitle: String = "",
    val status: String = RoomStatus.WAITING.name,
    val layoutId: String = BoothLayout.STRIP_4.id,
    val groupModeId: String = GroupMode.SQUAD.id,
    val countdownSeconds: Long = 5L,
    val shotCount: Long = 4L,
    val roundNumber: Long = 0L,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val startTriggerAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roomStatus: RoomStatus get() = RoomStatus.fromRaw(status)
    val boothLayout: BoothLayout get() = BoothLayout.fromId(layoutId)
    val groupMode: GroupMode get() = GroupMode.fromId(groupModeId)
    val displayCode: String get() = code.ifBlank { id }
}

@Keep
@IgnoreExtraProperties
data class RoomParticipant(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: String = ParticipantRole.CLIENT.name,
    val ready: Boolean = false,
    val shotsCompleted: Long = 0L,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val participantRole: ParticipantRole get() = ParticipantRole.fromRaw(role)
}

data class ActiveRoomSyncState(
    val roomCode: String,
    val isHost: Boolean,
    val roundNumber: Long,
    val layout: BoothLayout,
    val groupMode: GroupMode,
    val countdownSeconds: Int,
    val status: RoomStatus,
    val participants: List<RoomParticipant>
) {
    val totalParticipants: Int get() = participants.size
    val completedCount: Int
        get() = participants.count { it.shotsCompleted.toInt() >= layout.shotCount }
}
