package com.example.data

import android.content.Context
import com.example.R
import com.example.model.GameLevel
import com.example.model.LevelTile
import com.example.model.UserProfile
import com.example.model.WorldConstants
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("El usuario debe iniciar sesión con Google antes de acceder a Firestore.")
    }

    fun observeUserLevels(userId: String): Flow<List<GameLevel>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/levels"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("levels")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GameLevel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users")
                .document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(displayName: String): Result<Unit> {
        val currentUid = auth.currentUser?.uid
        val path = "users/${currentUid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = displayName.trim().ifBlank { "Creador" }.take(50)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "totalWins" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishLevel(
        name: String,
        authorName: String,
        tiles: List<LevelTile>
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/levels"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().ifBlank { "Juego sin título" }.take(WorldConstants.MAX_LEVEL_NAME_LENGTH)
            val cleanAuthor = authorName.trim().ifBlank { "Usuario" }.take(40)
            require(tiles.isNotEmpty() && tiles.size <= WorldConstants.MAX_TILES) {
                "El nivel debe tener entre 1 y ${WorldConstants.MAX_TILES} objetos."
            }

            val docRef = db.collection("users").document(uid).collection("levels").document()
            docPath = docRef.path
            val tileMaps = tiles.map { tile ->
                mapOf(
                    "x" to tile.x,
                    "y" to tile.y,
                    "type" to tile.tileType().wireName
                )
            }
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "authorName" to cleanAuthor,
                "tiles" to tileMaps,
                "playsCount" to 0L,
                "winsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLevel(
        levelId: String,
        name: String,
        tiles: List<LevelTile>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/levels/$levelId"
        return try {
            val uid = requireUserId()
            require(levelId.isNotBlank()) { "El ID del nivel es obligatorio" }
            val cleanName = name.trim().ifBlank { "Juego sin título" }.take(WorldConstants.MAX_LEVEL_NAME_LENGTH)
            require(tiles.isNotEmpty() && tiles.size <= WorldConstants.MAX_TILES) {
                "El nivel debe tener entre 1 y ${WorldConstants.MAX_TILES} objetos."
            }
            val docRef = db.collection("users").document(uid).collection("levels").document(levelId)
            docPath = docRef.path
            val tileMaps = tiles.map { tile ->
                mapOf(
                    "x" to tile.x,
                    "y" to tile.y,
                    "type" to tile.tileType().wireName
                )
            }
            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "tiles" to tileMaps,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordLevelPlay(levelId: String, won: Boolean): Result<Unit> {
        val currentUid = auth.currentUser?.uid
        val docPath = "users/${currentUid ?: "unauthenticated"}/levels/$levelId"
        return try {
            val uid = requireUserId()
            if (levelId.startsWith("starter_")) {
                if (won) {
                    val userRef = db.collection("users").document(uid)
                    if (userRef.get().await().exists()) {
                        userRef.update(
                            mapOf(
                                "totalWins" to FieldValue.increment(1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                return Result.success(Unit)
            }

            val docRef = db.collection("users").document(uid).collection("levels").document(levelId)
            docRef.update(
                mapOf(
                    "playsCount" to FieldValue.increment(1L),
                    "winsCount" to FieldValue.increment(if (won) 1L else 0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (won) {
                val userRef = db.collection("users").document(uid)
                if (userRef.get().await().exists()) {
                    userRef.update(
                        mapOf(
                            "totalWins" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLevel(levelId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/levels/$levelId"
        return try {
            val uid = requireUserId()
            require(levelId.isNotBlank()) { "El ID del nivel es obligatorio" }
            val docRef = db.collection("users").document(uid).collection("levels").document(levelId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
