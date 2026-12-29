package com.example.data

import android.content.Context
import com.example.R
import com.example.game.ChronicleEntry
import com.example.game.GameRun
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

class SacredScalesRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeRuns(userId: String): Flow<List<GameRun>> = flow {
        val path = "users/$userId/runs"
        emitAll(
            db.collection("users").document(userId).collection("runs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GameRun::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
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

    fun observeChronicle(userId: String): Flow<List<ChronicleEntry>> = flow {
        val path = "users/$userId/chronicle"
        emitAll(
            db.collection("users").document(userId).collection("chronicle")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChronicleEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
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

    suspend fun createRun(run: GameRun): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/runs"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("runs").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "pantheonId" to run.pantheonId,
                "chapterIndex" to run.chapterIndex.coerceIn(0L, 10L),
                "nodeId" to run.nodeId.take(80),
                "phase" to run.phase,
                "worldFate" to run.worldFate.coerceIn(-100L, 100L),
                "hp" to run.hp.coerceIn(0L, 300L),
                "maxHp" to run.maxHp.coerceIn(1L, 300L),
                "faith" to run.faith.coerceIn(0L, 200L),
                "maxFaith" to run.maxFaith.coerceIn(1L, 200L),
                "mana" to run.mana.coerceIn(0L, 200L),
                "maxMana" to run.maxMana.coerceIn(1L, 200L),
                "scriptureBonus" to run.scriptureBonus.coerceIn(0L, 100L),
                "magicBonus" to run.magicBonus.coerceIn(0L, 100L),
                "battlesWon" to run.battlesWon.coerceIn(0L, 20L),
                "battlesLost" to run.battlesLost.coerceIn(0L, 20L),
                "scriptureUses" to run.scriptureUses.coerceIn(0L, 500L),
                "magicUses" to run.magicUses.coerceIn(0L, 500L),
                "goodChoices" to run.goodChoices.coerceIn(0L, 50L),
                "darkChoices" to run.darkChoices.coerceIn(0L, 50L),
                "status" to "ACTIVE",
                "endingId" to run.endingId?.take(60),
                "lastChoiceSummary" to run.lastChoiceSummary?.take(240),
                "enemyId" to run.enemyId?.take(60),
                "enemyHp" to run.enemyHp.coerceIn(0L, 500L),
                "enemyShield" to run.enemyShield.coerceIn(0L, 200L),
                "turnNumber" to run.turnNumber.coerceIn(0L, 200L),
                "dilemmaUsed" to run.dilemmaUsed,
                "signatureCooldown" to run.signatureCooldown.coerceIn(0L, 10L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRun(run: GameRun): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/runs/${run.id}"
        return try {
            val uid = requireUserId()
            require(run.id.isNotBlank()) { "Run ID must not be blank for update" }
            val docRef = db.collection("users").document(uid).collection("runs").document(run.id)
            docPath = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "chapterIndex" to run.chapterIndex.coerceIn(0L, 10L),
                "nodeId" to run.nodeId.take(80),
                "phase" to run.phase,
                "worldFate" to run.worldFate.coerceIn(-100L, 100L),
                "hp" to run.hp.coerceIn(0L, 300L),
                "maxHp" to run.maxHp.coerceIn(1L, 300L),
                "faith" to run.faith.coerceIn(0L, 200L),
                "maxFaith" to run.maxFaith.coerceIn(1L, 200L),
                "mana" to run.mana.coerceIn(0L, 200L),
                "maxMana" to run.maxMana.coerceIn(1L, 200L),
                "scriptureBonus" to run.scriptureBonus.coerceIn(0L, 100L),
                "magicBonus" to run.magicBonus.coerceIn(0L, 100L),
                "battlesWon" to run.battlesWon.coerceIn(0L, 20L),
                "battlesLost" to run.battlesLost.coerceIn(0L, 20L),
                "scriptureUses" to run.scriptureUses.coerceIn(0L, 500L),
                "magicUses" to run.magicUses.coerceIn(0L, 500L),
                "goodChoices" to run.goodChoices.coerceIn(0L, 50L),
                "darkChoices" to run.darkChoices.coerceIn(0L, 50L),
                "status" to run.status,
                "endingId" to run.endingId?.take(60),
                "lastChoiceSummary" to run.lastChoiceSummary?.take(240),
                "enemyId" to run.enemyId?.take(60),
                "enemyHp" to run.enemyHp.coerceIn(0L, 500L),
                "enemyShield" to run.enemyShield.coerceIn(0L, 200L),
                "turnNumber" to run.turnNumber.coerceIn(0L, 200L),
                "dilemmaUsed" to run.dilemmaUsed,
                "signatureCooldown" to run.signatureCooldown.coerceIn(0L, 10L),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>

            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun appendChronicle(entry: ChronicleEntry): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/chronicle"
        return try {
            val uid = requireUserId()
            require(entry.runId.isNotBlank()) { "Run ID must not be blank for chronicle entry" }
            val docRef = db.collection("users").document(uid).collection("chronicle").document()
            docPath = docRef.path
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "runId" to entry.runId.take(128),
                "pantheonId" to entry.pantheonId,
                "entryType" to entry.entryType,
                "chapterLabel" to entry.chapterLabel.take(40).ifBlank { "Chapter" },
                "title" to entry.title.take(120).ifBlank { "Record" },
                "detail" to entry.detail.take(400).ifBlank { "Recorded on the Sacred Scales." },
                "fateDelta" to entry.fateDelta.coerceIn(-100L, 100L),
                "pathTag" to entry.pathTag,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRun(runId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/runs/$runId"
        return try {
            val uid = requireUserId()
            require(runId.isNotBlank()) { "Run ID must not be blank for delete" }
            val docRef = db.collection("users").document(uid).collection("runs").document(runId)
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
