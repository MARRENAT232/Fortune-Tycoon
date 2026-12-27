package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class UserAccountDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "",
    val email: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudSaveSnapshotDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val backupPayload: String = "",
    val avatarBase64: String? = null,
    val nickname: String = "",
    val level: Long = 1L,
    val balance: Long = 0L,
    val prestigeLevel: Long = 0L,
    val appVersion: String = "2.2",
    val updatedTimestampMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class CloudSaveRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val PRIMARY_SAVE_ID = "primary"
        const val APP_VERSION_STRING = "2.2"
        const val MAX_BACKUP_PAYLOAD_CHARS = 600_000
        const val MAX_AVATAR_BASE64_CHARS = 262_144
    }

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Требуется авторизация через Google для работы с облачными сохранениями.")
    }

    fun observePrimarySave(): Flow<CloudSaveSnapshotDoc?> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(null)
            return@flow
        }
        val docRef = db.collection("users").document(uid)
            .collection("cloud_saves").document(PRIMARY_SAVE_ID)
        val path = docRef.path
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(CloudSaveSnapshotDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserAccount(nickname: String, email: String?): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanNickname = nickname.trim().ifBlank { "Игрок" }.take(64)
            val cleanEmail = email?.trim()?.takeIf { it.isNotEmpty() }?.take(160)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (!existing.exists()) {
                val createMap = buildMap<String, Any> {
                    put("userId", uid)
                    put("nickname", cleanNickname)
                    if (cleanEmail != null) put("email", cleanEmail)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createMap).await()
            } else {
                val updateMap = buildMap<String, Any> {
                    put("nickname", cleanNickname)
                    if (cleanEmail != null) put("email", cleanEmail)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun uploadPrimarySave(
        backupPayload: String,
        avatarBase64: String?,
        nickname: String,
        level: Int,
        balance: Long,
        prestigeLevel: Int,
        email: String?,
        updatedTimestampMs: Long = System.currentTimeMillis()
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cloud_saves/$PRIMARY_SAVE_ID"
        return try {
            val uid = requireUserId()
            require(backupPayload.isNotBlank() && backupPayload.length <= MAX_BACKUP_PAYLOAD_CHARS) {
                "Размер резервной копии превышает лимит облака."
            }
            val safeAvatarBase64 = avatarBase64?.takeIf { it.isNotBlank() && it.length <= MAX_AVATAR_BASE64_CHARS }
            val cleanNickname = nickname.trim().ifBlank { "Игрок" }.take(64)
            val safeLevel = level.coerceIn(1, 10_000).toLong()
            val safeBalance = balance.coerceAtLeast(0L)
            val safePrestige = prestigeLevel.coerceIn(0, 1_000).toLong()
            val safeTimestamp = updatedTimestampMs.coerceAtLeast(0L)

            val accountRes = ensureUserAccount(cleanNickname, email)
            if (accountRes.isFailure) {
                return Result.failure(accountRes.exceptionOrNull() ?: IllegalStateException("Не удалось проверить аккаунт в облаке."))
            }

            val docRef = db.collection("users").document(uid)
                .collection("cloud_saves").document(PRIMARY_SAVE_ID)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (!existing.exists()) {
                val createPayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("backupPayload", backupPayload)
                    if (safeAvatarBase64 != null) put("avatarBase64", safeAvatarBase64)
                    put("nickname", cleanNickname)
                    put("level", safeLevel)
                    put("balance", safeBalance)
                    put("prestigeLevel", safePrestige)
                    put("appVersion", APP_VERSION_STRING)
                    put("updatedTimestampMs", safeTimestamp)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = buildMap<String, Any> {
                    put("backupPayload", backupPayload)
                    if (safeAvatarBase64 != null) {
                        put("avatarBase64", safeAvatarBase64)
                    } else if (existing.contains("avatarBase64")) {
                        put("avatarBase64", FieldValue.delete())
                    }
                    put("nickname", cleanNickname)
                    put("level", safeLevel)
                    put("balance", safeBalance)
                    put("prestigeLevel", safePrestige)
                    put("appVersion", APP_VERSION_STRING)
                    put("updatedTimestampMs", safeTimestamp)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchPrimarySave(): Result<CloudSaveSnapshotDoc?> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cloud_saves/$PRIMARY_SAVE_ID"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("cloud_saves").document(PRIMARY_SAVE_ID)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                Result.success(null)
            } else {
                val parsed = snapshot.toObject(
                    CloudSaveSnapshotDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                Result.success(parsed)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }
}
