package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.model.BoothLayout
import com.example.model.GroupMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

class PartyRoomRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val random = SecureRandom()

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to use Party Rooms.")
    }

    private fun sanitizedDisplayName(rawName: String?): String {
        val fallback = auth.currentUser?.displayName?.trim().orEmpty()
            .ifBlank { auth.currentUser?.email?.substringBefore("@")?.trim().orEmpty() }
            .ifBlank { "Guest" }
        return (rawName?.trim().takeUnless { it.isNullOrBlank() } ?: fallback)
            .take(50)
    }

    private fun generateRoomCode(): String {
        return buildString(ROOM_CODE_LENGTH) {
            repeat(ROOM_CODE_LENGTH) {
                append(ROOM_CODE_ALPHABET[random.nextInt(ROOM_CODE_ALPHABET.length)])
            }
        }
    }

    fun normalizeRoomCode(input: String): String {
        return input.uppercase().filter { it in ROOM_CODE_ALPHABET }.take(ROOM_CODE_LENGTH)
    }

    fun isValidRoomCode(code: String): Boolean = ROOM_CODE_REGEX.matches(code)

    /**
     * Real-time stream for a single room document.
     * Uses ServerTimestampBehavior.ESTIMATE so pending server timestamps never resolve null locally.
     */
    fun observeRoom(roomCode: String): Flow<BoothRoom?> = flow {
        val uid = requireUserId()
        val normalized = roomCode.uppercase()
        val path = "$COLLECTION_ROOMS/$normalized"
        emitAll(
            db.collection(COLLECTION_ROOMS).document(normalized)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        BoothRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Real-time stream for participants inside a room.
     */
    fun observeParticipants(roomCode: String): Flow<List<RoomParticipant>> = flow {
        val uid = requireUserId()
        val normalized = roomCode.uppercase()
        val path = "$COLLECTION_ROOMS/$normalized/$SUBCOLLECTION_PARTICIPANTS"
        emitAll(
            db.collection(COLLECTION_ROOMS)
                .document(normalized)
                .collection(SUBCOLLECTION_PARTICIPANTS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RoomParticipant::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<RoomParticipant> { if (it.participantRole == ParticipantRole.HOST) 0 else 1 }
                            .thenBy { it.joinedAt?.seconds ?: Long.MAX_VALUE }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Lists active rooms that the current user already belongs to (query aligns with allow list rule).
     */
    fun observeMyRooms(userId: String): Flow<List<BoothRoom>> = flow {
        val path = COLLECTION_ROOMS
        emitAll(
            db.collection(COLLECTION_ROOMS)
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BoothRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.roomStatus != RoomStatus.FINISHED }
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Host creates a room with a unique 6-char special code and atomically adds their HOST participant doc.
     */
    suspend fun createRoom(
        displayName: String?,
        eventTitle: String,
        layout: BoothLayout,
        groupMode: GroupMode,
        countdownSeconds: Int
    ): Result<String> {
        var attemptPath = COLLECTION_ROOMS
        return try {
            val uid = requireUserId()
            val safeName = sanitizedDisplayName(displayName)
            val safeEvent = eventTitle.trim().take(60)
            val safeCountdown = countdownSeconds.coerceIn(3, 15).toLong()

            var chosenCode: String? = null
            repeat(MAX_CODE_RETRIES) {
                val candidate = generateRoomCode()
                val existingDoc = db.collection(COLLECTION_ROOMS).document(candidate).get().await()
                if (!existingDoc.exists()) {
                    chosenCode = candidate
                    return@repeat
                }
            }
            val code = chosenCode ?: error("Could not generate a unique room code. Please retry.")
            val roomRef = db.collection(COLLECTION_ROOMS).document(code)
            val hostParticipantRef = roomRef.collection(SUBCOLLECTION_PARTICIPANTS).document(uid)
            attemptPath = roomRef.path

            val roomPayload = mapOf(
                "code" to code,
                "hostUid" to uid,
                "hostName" to safeName,
                "eventTitle" to safeEvent,
                "status" to RoomStatus.WAITING.name,
                "layoutId" to layout.id,
                "groupModeId" to groupMode.id,
                "countdownSeconds" to safeCountdown,
                "shotCount" to layout.shotCount.toLong(),
                "roundNumber" to 0L,
                "memberUids" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val hostPayload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "role" to ParticipantRole.HOST.name,
                "ready" to true,
                "shotsCompleted" to 0L,
                "joinedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.batch()
                .set(roomRef, roomPayload)
                .set(hostParticipantRef, hostPayload)
                .commit()
                .await()

            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, attemptPath)
            Result.failure(e)
        }
    }

    /**
     * Client enters the 6-char room code to join a WAITING room atomically.
     */
    suspend fun joinRoom(rawCode: String, displayName: String?): Result<String> {
        val code = rawCode.trim().uppercase()
        if (!isValidRoomCode(code)) {
            return Result.failure(IllegalArgumentException("INVALID_CODE"))
        }
        val roomRef = db.collection(COLLECTION_ROOMS).document(code)
        return try {
            val uid = requireUserId()
            val safeName = sanitizedDisplayName(displayName)
            val snapshot = roomRef.get().await()
            if (!snapshot.exists()) {
                return Result.failure(IllegalStateException("ROOM_NOT_FOUND"))
            }
            val room = snapshot.toObject(
                BoothRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("ROOM_NOT_FOUND"))

            if (uid in room.memberUids) {
                return Result.success(code)
            }
            if (room.roomStatus != RoomStatus.WAITING) {
                return Result.failure(IllegalStateException("ROOM_ALREADY_STARTED"))
            }
            if (room.memberUids.size >= MAX_MEMBERS) {
                return Result.failure(IllegalStateException("ROOM_FULL"))
            }

            val updatedMembers = room.memberUids + uid
            val participantRef = roomRef.collection(SUBCOLLECTION_PARTICIPANTS).document(uid)
            val participantPayload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "role" to ParticipantRole.CLIENT.name,
                "ready" to false,
                "shotsCompleted" to 0L,
                "joinedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.batch()
                .update(
                    roomRef,
                    mapOf(
                        "memberUids" to updatedMembers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .set(participantRef, participantPayload)
                .commit()
                .await()

            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateRoomSettings(
        roomCode: String,
        layout: BoothLayout,
        groupMode: GroupMode,
        countdownSeconds: Int,
        eventTitle: String
    ): Result<Unit> {
        val code = roomCode.uppercase()
        val roomRef = db.collection(COLLECTION_ROOMS).document(code)
        return try {
            requireUserId()
            roomRef.update(
                mapOf(
                    "layoutId" to layout.id,
                    "groupModeId" to groupMode.id,
                    "countdownSeconds" to countdownSeconds.coerceIn(3, 15).toLong(),
                    "shotCount" to layout.shotCount.toLong(),
                    "eventTitle" to eventTitle.trim().take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    /**
     * Host triggers synchronized countdown across all connected devices!
     */
    suspend fun triggerStartTogether(roomCode: String, nextRoundNumber: Long): Result<Unit> {
        val code = roomCode.uppercase()
        val roomRef = db.collection(COLLECTION_ROOMS).document(code)
        return try {
            val uid = requireUserId()
            val myPartRef = roomRef.collection(SUBCOLLECTION_PARTICIPANTS).document(uid)
            db.batch()
                .update(
                    roomRef,
                    mapOf(
                        "status" to RoomStatus.COUNTDOWN.name,
                        "roundNumber" to nextRoundNumber,
                        "startTriggerAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .update(
                    myPartRef,
                    mapOf(
                        "ready" to true,
                        "shotsCompleted" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .commit()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun returnRoomToWaiting(roomCode: String): Result<Unit> {
        val code = roomCode.uppercase()
        val roomRef = db.collection(COLLECTION_ROOMS).document(code)
        return try {
            requireUserId()
            roomRef.update(
                mapOf(
                    "status" to RoomStatus.WAITING.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun finishRoom(roomCode: String): Result<Unit> {
        val code = roomCode.uppercase()
        val roomRef = db.collection(COLLECTION_ROOMS).document(code)
        return try {
            requireUserId()
            roomRef.update(
                mapOf(
                    "status" to RoomStatus.FINISHED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun setReady(roomCode: String, ready: Boolean): Result<Unit> {
        val code = roomCode.uppercase()
        var path = "$COLLECTION_ROOMS/$code/$SUBCOLLECTION_PARTICIPANTS"
        return try {
            val uid = requireUserId()
            val ref = db.collection(COLLECTION_ROOMS)
                .document(code)
                .collection(SUBCOLLECTION_PARTICIPANTS)
                .document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "ready" to ready,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reportShotCompleted(roomCode: String, shotsCompleted: Int): Result<Unit> {
        val code = roomCode.uppercase()
        var path = "$COLLECTION_ROOMS/$code/$SUBCOLLECTION_PARTICIPANTS"
        return try {
            val uid = requireUserId()
            val ref = db.collection(COLLECTION_ROOMS)
                .document(code)
                .collection(SUBCOLLECTION_PARTICIPANTS)
                .document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "shotsCompleted" to shotsCompleted.coerceIn(0, 4).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(roomCode: String, isHost: Boolean): Result<Unit> {
        val code = roomCode.uppercase()
        val roomRef = db.collection(COLLECTION_ROOMS).document(code)
        return try {
            val uid = requireUserId()
            if (isHost) {
                roomRef.update(
                    mapOf(
                        "status" to RoomStatus.FINISHED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val participantRef = roomRef.collection(SUBCOLLECTION_PARTICIPANTS).document(uid)
                db.batch()
                    .update(
                        roomRef,
                        mapOf(
                            "memberUids" to FieldValue.arrayRemove(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .delete(participantRef)
                    .commit()
                    .await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_ROOMS = "boothRooms"
        const val SUBCOLLECTION_PARTICIPANTS = "participants"
        const val ROOM_CODE_LENGTH = 6
        const val MAX_MEMBERS = 12
        private const val MAX_CODE_RETRIES = 6
        private const val ROOM_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val ROOM_CODE_REGEX = Regex("^[A-Z2-9]{6}$")
    }
}
