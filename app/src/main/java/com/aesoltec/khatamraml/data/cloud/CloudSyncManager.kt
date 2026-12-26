package com.aesoltec.khatamraml.data.cloud

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.aesoltec.khatamraml.R
import com.aesoltec.khatamraml.data.db.BookmarkEntity
import com.aesoltec.khatamraml.data.db.CourseAnnotationEntity
import com.aesoltec.khatamraml.data.db.DuelCalibrationEntity
import com.aesoltec.khatamraml.data.db.LocalDataRepository
import com.aesoltec.khatamraml.data.db.SavedReadingEntity
import com.aesoltec.khatamraml.data.db.TasbihLogEntity
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val AUTH_TAG = "Auth"
private const val FIRESTORE_ERR_TAG = "FirestoreError"

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

data class CloudUserSummary(
    val uid: String,
    val displayName: String,
    val email: String
)

data class CloudSyncReport(
    val pushedCount: Int,
    val pulledCount: Int,
    val syncedAtMs: Long
) {
    fun summaryFr(): String =
        "$pushedCount envoyé(s) · $pulledCount récupéré(s)"
}

sealed interface CloudSyncUiState {
    data object Idle : CloudSyncUiState
    data object SigningIn : CloudSyncUiState
    data object Syncing : CloudSyncUiState
    data class Success(val report: CloudSyncReport) : CloudSyncUiState
    data class Error(val message: String) : CloudSyncUiState
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Structured JSON Firestore error logger complying with the Firebase observability contract.
 */
fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    val currentUser = auth?.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e(FIRESTORE_ERR_TAG, "Firestore Error: $jsonString")
    return jsonString
}

/**
 * Optional Google Sign-In (Jetpack Credential Manager) + Firebase Firestore sync manager.
 *
 * The application remains 100% functional offline without signing in. Every Firestore read
 * and write is strictly gated behind a verified Google Sign-In session and scoped under
 * `/users/{userId}/...` matching `firestore.rules`.
 */
class CloudSyncManager(context: Context) {

    private val appContext: Context = context.applicationContext
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        appContext.getString(R.string.firestore_database_id)
    )
    private val credentialManager: CredentialManager = CredentialManager.create(appContext)

    fun currentUserSummary(): CloudUserSummary? = auth.currentUser?.toSummary()

    private fun FirebaseUser.toSummary(): CloudUserSummary = CloudUserSummary(
        uid = uid,
        displayName = displayName?.takeIf { it.isNotBlank() } ?: "Utilisateur Google",
        email = email.orEmpty()
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Connexion Google requise avant toute synchronisation Cloud.")
        }
        return uid
    }

    private fun sanitizeDocId(raw: String, fallbackPrefix: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "${fallbackPrefix}_${System.currentTimeMillis()}" }
    }

    /**
     * Interactive Google Sign-In using Credential Manager with a single
     * `GetSignInWithGoogleOption` per request.
     */
    suspend fun signInWithGoogle(uiContext: Context): Result<CloudUserSummary?> {
        val activity = uiContext.findActivity()
            ?: return Result.failure(IllegalStateException("Contexte Activity requis pour Google Sign-In."))

        val clientId = try {
            appContext.getString(R.string.default_web_client_id)
        } catch (e: Exception) {
            return Result.failure(IllegalStateException("Configuration OAuth Google manquante."))
        }

        val option = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()

        return try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
                val authResult = auth.signInWithCredential(firebaseCredential).await()
                val user = authResult.user
                    ?: return Result.failure(IllegalStateException("Compte Google introuvable après authentification."))
                Result.success(user.toSummary())
            } else {
                Result.failure(IllegalStateException("Type d'identifiant Google inattendu."))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
            Result.success(null) // User dismissed sheet cleanly
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            Result.failure(e)
        }
    }

    suspend fun signOut() {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                auth.signOut()
            }
        }
    }

    /**
     * Two-way merge sync between local Room DB and user-scoped Firestore subcollections.
     * Existing documents are updated without mutating `createdAt` (immutable rule compliance).
     */
    suspend fun syncWithRoom(localRepo: LocalDataRepository): Result<CloudSyncReport> {
        var activePath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            var pushed = 0
            var pulled = 0

            // 1. Saved Readings
            val readingsCol = userDoc.collection("readings")
            activePath = readingsCol.path
            val remoteReadingsSnap = readingsCol.get().await()
            val remoteReadingsById = remoteReadingsSnap.documents.associateBy { it.id }
            val localReadings = localRepo.getAllReadingsForSync()
            val localReadingsById = localReadings.associateBy { sanitizeDocId(it.id, "raml") }

            val readingsToPull = mutableListOf<SavedReadingEntity>()
            for (doc in remoteReadingsSnap.documents) {
                val data = doc.data ?: continue
                val remoteUpdated = (data["updatedAtMs"] as? Number)?.toLong() ?: 0L
                val local = localReadingsById[doc.id]
                if (local == null || remoteUpdated > local.updatedAtMs) {
                    readingsToPull.add(
                        SavedReadingEntity(
                            id = doc.id,
                            timestampMs = (data["timestampMs"] as? Number)?.toLong() ?: 0L,
                            titleFr = (data["titleFr"] as? String).orEmpty(),
                            titleAr = (data["titleAr"] as? String).orEmpty(),
                            question = (data["question"] as? String).orEmpty(),
                            houseIdsCsv = (data["houseIdsCsv"] as? String).orEmpty(),
                            overriddenCsv = (data["overriddenCsv"] as? String).orEmpty(),
                            interpretationText = (data["interpretationText"] as? String).orEmpty(),
                            readingType = ((data["readingType"] as? String) ?: "RAML")
                                .takeIf { it in setOf("RAML", "ORACLE", "DUEL") } ?: "RAML",
                            taskinId = (data["taskinId"] as? String).orEmpty(),
                            updatedAtMs = remoteUpdated,
                            isDeleted = (data["deleted"] as? Boolean) ?: false
                        )
                    )
                }
            }
            if (readingsToPull.isNotEmpty()) {
                localRepo.mergeReadingsFromCloud(readingsToPull)
                pulled += readingsToPull.size
            }

            for (item in localReadings) {
                val docId = sanitizeDocId(item.id, "raml")
                val existing = remoteReadingsById[docId]
                val remoteUpdated = (existing?.data?.get("updatedAtMs") as? Number)?.toLong() ?: -1L
                if (existing == null || item.updatedAtMs > remoteUpdated) {
                    val base = mapOf(
                        "timestampMs" to item.timestampMs.coerceAtLeast(0L),
                        "titleFr" to item.titleFr.take(300),
                        "titleAr" to item.titleAr.take(300),
                        "question" to item.question.take(2000),
                        "houseIdsCsv" to item.houseIdsCsv.take(200),
                        "overriddenCsv" to item.overriddenCsv.take(100),
                        "interpretationText" to item.interpretationText.take(40000),
                        "readingType" to (item.readingType.takeIf { it in setOf("RAML", "ORACLE", "DUEL") } ?: "RAML"),
                        "taskinId" to item.taskinId.take(100),
                        "updatedAtMs" to item.updatedAtMs.coerceAtLeast(0L),
                        "deleted" to item.isDeleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (existing == null) {
                        val createMap = base + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())
                        readingsCol.document(docId).set(createMap).await()
                    } else {
                        readingsCol.document(docId).update(base).await()
                    }
                    pushed++
                }
            }

            // 2. Duel Calibrations
            val duelsCol = userDoc.collection("duel_calibrations")
            activePath = duelsCol.path
            val remoteDuelsSnap = duelsCol.get().await()
            val remoteDuelsById = remoteDuelsSnap.documents.associateBy { it.id }
            val localDuels = localRepo.getAllDuelCalibrationsForSync()
            val localDuelIds = localDuels.map { sanitizeDocId(it.id, "duel") }.toSet()

            val duelsToPull = remoteDuelsSnap.documents.mapNotNull { doc ->
                if (doc.id in localDuelIds) return@mapNotNull null
                val data = doc.data ?: return@mapNotNull null
                DuelCalibrationEntity(
                    id = doc.id,
                    timestampMs = (data["timestampMs"] as? Number)?.toLong() ?: 0L,
                    taskinId = (data["taskinId"] as? String).orEmpty(),
                    taskinName = (data["taskinName"] as? String).orEmpty(),
                    camp1Name = (data["camp1Name"] as? String).orEmpty(),
                    camp2Name = (data["camp2Name"] as? String).orEmpty(),
                    predictedWinner = validVictor(data["predictedWinner"]),
                    actualOutcome = validVictor(data["actualOutcome"]),
                    certaintyPct = ((data["certaintyPct"] as? Number)?.toInt() ?: 0).coerceIn(0, 100),
                    ruleDirectWinner = validVictor(data["ruleDirectWinner"]),
                    ruleArmiesWinner = validVictor(data["ruleArmiesWinner"]),
                    ruleMod9Winner = validVictor(data["ruleMod9Winner"]),
                    ruleM3M9Winner = validVictor(data["ruleM3M9Winner"]),
                    houseIdsCsv = (data["houseIdsCsv"] as? String).orEmpty(),
                    notes = (data["notes"] as? String).orEmpty()
                )
            }
            if (duelsToPull.isNotEmpty()) {
                localRepo.mergeDuelCalibrationsFromCloud(duelsToPull)
                pulled += duelsToPull.size
            }
            for (item in localDuels) {
                val docId = sanitizeDocId(item.id, "duel")
                if (docId !in remoteDuelsById) {
                    val payload = mapOf(
                        "userId" to uid,
                        "timestampMs" to item.timestampMs.coerceAtLeast(0L),
                        "taskinId" to item.taskinId.take(100),
                        "taskinName" to item.taskinName.take(200),
                        "camp1Name" to item.camp1Name.take(200),
                        "camp2Name" to item.camp2Name.take(200),
                        "predictedWinner" to validVictor(item.predictedWinner),
                        "actualOutcome" to validVictor(item.actualOutcome),
                        "certaintyPct" to item.certaintyPct.coerceIn(0, 100),
                        "ruleDirectWinner" to validVictor(item.ruleDirectWinner),
                        "ruleArmiesWinner" to validVictor(item.ruleArmiesWinner),
                        "ruleMod9Winner" to validVictor(item.ruleMod9Winner),
                        "ruleM3M9Winner" to validVictor(item.ruleM3M9Winner),
                        "houseIdsCsv" to item.houseIdsCsv.take(200),
                        "notes" to item.notes.take(2000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    duelsCol.document(docId).set(payload).await()
                    pushed++
                }
            }

            // 3. Tasbih Logs
            val tasbihCol = userDoc.collection("tasbih_logs")
            activePath = tasbihCol.path
            val dateRegex = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
            val remoteTasbihSnap = tasbihCol.get().await()
            val remoteTasbihByKey = remoteTasbihSnap.documents.associateBy { it.id }
            val localTasbih = localRepo.getAllTasbihLogsForSync().filter { dateRegex.matches(it.dateKey) }
            val localTasbihByKey = localTasbih.associateBy { it.dateKey }

            val tasbihToPull = remoteTasbihSnap.documents.mapNotNull { doc ->
                if (!dateRegex.matches(doc.id)) return@mapNotNull null
                val data = doc.data ?: return@mapNotNull null
                val remoteUpdated = (data["updatedAtMs"] as? Number)?.toLong() ?: 0L
                val local = localTasbihByKey[doc.id]
                if (local != null && remoteUpdated <= local.updatedAtMs) return@mapNotNull null
                TasbihLogEntity(
                    dateKey = doc.id,
                    dayLabelFr = (data["dayLabelFr"] as? String).orEmpty(),
                    verseTarget = ((data["verseTarget"] as? Number)?.toInt() ?: 100).coerceIn(0, 100000),
                    verseCount = ((data["verseCount"] as? Number)?.toInt() ?: 0).coerceIn(0, 1000000),
                    nameTarget = ((data["nameTarget"] as? Number)?.toInt() ?: 100).coerceIn(0, 100000),
                    nameCount = ((data["nameCount"] as? Number)?.toInt() ?: 0).coerceIn(0, 1000000),
                    secretTarget = ((data["secretTarget"] as? Number)?.toInt() ?: 100).coerceIn(0, 100000),
                    secretCount = ((data["secretCount"] as? Number)?.toInt() ?: 0).coerceIn(0, 1000000),
                    totalCount = ((data["totalCount"] as? Number)?.toInt() ?: 0).coerceIn(0, 3000000),
                    updatedAtMs = remoteUpdated
                )
            }
            if (tasbihToPull.isNotEmpty()) {
                localRepo.mergeTasbihLogsFromCloud(tasbihToPull)
                pulled += tasbihToPull.size
            }
            for (log in localTasbih) {
                val existing = remoteTasbihByKey[log.dateKey]
                val remoteUpdated = (existing?.data?.get("updatedAtMs") as? Number)?.toLong() ?: -1L
                if (existing == null || log.updatedAtMs > remoteUpdated) {
                    val base = mapOf(
                        "dayLabelFr" to log.dayLabelFr.take(80),
                        "verseTarget" to log.verseTarget.coerceIn(0, 100000),
                        "verseCount" to log.verseCount.coerceIn(0, 1000000),
                        "nameTarget" to log.nameTarget.coerceIn(0, 100000),
                        "nameCount" to log.nameCount.coerceIn(0, 1000000),
                        "secretTarget" to log.secretTarget.coerceIn(0, 100000),
                        "secretCount" to log.secretCount.coerceIn(0, 1000000),
                        "totalCount" to log.totalCount.coerceIn(0, 3000000),
                        "updatedAtMs" to log.updatedAtMs.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (existing == null) {
                        val createMap = base + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())
                        tasbihCol.document(log.dateKey).set(createMap).await()
                    } else {
                        tasbihCol.document(log.dateKey).update(base).await()
                    }
                    pushed++
                }
            }

            // 4. Course Annotations
            val annCol = userDoc.collection("annotations")
            activePath = annCol.path
            val remoteAnnSnap = annCol.get().await()
            val remoteAnnById = remoteAnnSnap.documents.associateBy { it.id }
            val localAnn = localRepo.getAllAnnotationsForSync()
            val localAnnIds = localAnn.map { sanitizeDocId(it.id, "ann") }.toSet()

            val annToPull = remoteAnnSnap.documents.mapNotNull { doc ->
                if (doc.id in localAnnIds) return@mapNotNull null
                val data = doc.data ?: return@mapNotNull null
                val manuscriptId = (data["manuscriptId"] as? String).orEmpty()
                if (manuscriptId.isBlank()) return@mapNotNull null
                CourseAnnotationEntity(
                    id = doc.id,
                    manuscriptId = manuscriptId,
                    pdfPage = ((data["pdfPage"] as? Number)?.toInt() ?: 1).coerceIn(1, 2000),
                    printedPage = (data["printedPage"] as? String).orEmpty(),
                    highlightText = (data["highlightText"] as? String).orEmpty(),
                    noteText = (data["noteText"] as? String).orEmpty(),
                    colorTag = (data["colorTag"] as? String)?.ifBlank { "GOLD" } ?: "GOLD",
                    createdAtMs = (data["createdAtMs"] as? Number)?.toLong() ?: 0L
                )
            }
            if (annToPull.isNotEmpty()) {
                localRepo.mergeAnnotationsFromCloud(annToPull)
                pulled += annToPull.size
            }
            for (ann in localAnn) {
                val docId = sanitizeDocId(ann.id, "ann")
                if (docId !in remoteAnnById && ann.manuscriptId.isNotBlank()) {
                    val payload = mapOf(
                        "userId" to uid,
                        "manuscriptId" to ann.manuscriptId.take(64),
                        "pdfPage" to ann.pdfPage.coerceIn(1, 2000),
                        "printedPage" to ann.printedPage.take(64),
                        "highlightText" to ann.highlightText.take(5000),
                        "noteText" to ann.noteText.take(10000),
                        "colorTag" to ann.colorTag.take(32),
                        "createdAtMs" to ann.createdAtMs.coerceAtLeast(0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    annCol.document(docId).set(payload).await()
                    pushed++
                }
            }

            // 5. Bookmarks
            val bmCol = userDoc.collection("bookmarks")
            activePath = bmCol.path
            val remoteBmSnap = bmCol.get().await()
            val remoteBmById = remoteBmSnap.documents.associateBy { it.id }
            val localBm = localRepo.getAllBookmarksForSync()
            val localBmIds = localBm.map { sanitizeDocId(it.id, "bm") }.toSet()

            val bmToPull = remoteBmSnap.documents.mapNotNull { doc ->
                if (doc.id in localBmIds) return@mapNotNull null
                val data = doc.data ?: return@mapNotNull null
                val itemKey = (data["itemKey"] as? String).orEmpty()
                if (itemKey.isBlank()) return@mapNotNull null
                val rawType = (data["itemType"] as? String) ?: "PAGE"
                BookmarkEntity(
                    id = doc.id,
                    itemType = rawType.takeIf { it in setOf("PAGE", "FIGURE", "TASKIN", "THEME") } ?: "PAGE",
                    itemKey = itemKey,
                    titleFr = (data["titleFr"] as? String).orEmpty(),
                    subtitle = (data["subtitle"] as? String).orEmpty(),
                    manuscriptId = (data["manuscriptId"] as? String).orEmpty(),
                    pdfPage = ((data["pdfPage"] as? Number)?.toInt() ?: 1).coerceIn(1, 2000),
                    createdAtMs = (data["createdAtMs"] as? Number)?.toLong() ?: 0L
                )
            }
            if (bmToPull.isNotEmpty()) {
                localRepo.mergeBookmarksFromCloud(bmToPull)
                pulled += bmToPull.size
            }
            for (bm in localBm) {
                val docId = sanitizeDocId(bm.id, "bm")
                if (docId !in remoteBmById && bm.itemKey.isNotBlank()) {
                    val payload = mapOf(
                        "userId" to uid,
                        "itemType" to (bm.itemType.takeIf { it in setOf("PAGE", "FIGURE", "TASKIN", "THEME") } ?: "PAGE"),
                        "itemKey" to bm.itemKey.take(200),
                        "titleFr" to bm.titleFr.take(300),
                        "subtitle" to bm.subtitle.take(500),
                        "manuscriptId" to bm.manuscriptId.take(64),
                        "pdfPage" to bm.pdfPage.coerceIn(1, 2000),
                        "createdAtMs" to bm.createdAtMs.coerceAtLeast(0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    bmCol.document(docId).set(payload).await()
                    pushed++
                }
            }

            Result.success(
                CloudSyncReport(
                    pushedCount = pushed,
                    pulledCount = pulled,
                    syncedAtMs = System.currentTimeMillis()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, activePath)
            Result.failure(e)
        }
    }

    private fun validVictor(raw: Any?): String {
        val value = raw as? String
        return if (value in setOf("CAMP1", "CAMP2", "DRAW")) value!! else "DRAW"
    }
}
