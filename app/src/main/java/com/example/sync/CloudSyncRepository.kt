package com.example.sync

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.annotation.Keep
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.local.FocusDatabase
import com.example.data.local.TaskEntity
import com.example.data.local.DailyLogEntity
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = Firebase.auth.currentUser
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
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Keep
@IgnoreExtraProperties
data class SyncedTaskDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localId: Long = 0L,
    val title: String = "",
    val category: String = "",
    val priority: String = "",
    val status: String = "",
    val mandatory: Boolean = false,
    val deadlineMillis: Long = 0L,
    val estimatedMinutes: Int = 45,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SyncedDailyLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val completedToday: String = "",
    val failedToComplete: String = "",
    val socialMediaWastedMinutes: Int = 0,
    val focusedWorkMinutes: Int = 0,
    val improveTomorrow: String = "",
    val focusScoreSnapshot: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun currentUser(): FirebaseUser? = auth.currentUser

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In is required for Cloud Sync.")

    suspend fun attemptSilentSignIn(context: Context): FirebaseUser? {
        auth.currentUser?.let { return it }
        val activity = context.findActivity() ?: return null
        val clientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull() ?: return null
        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        return try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                auth.currentUser
            } else null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun interactiveSignIn(context: Context): Result<FirebaseUser> {
        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("Unable to launch Google Sign-In without Activity context"))
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return Result.failure(IllegalStateException("Google Sign-In configuration missing: default_web_client_id"))
        }
        val credentialManager = CredentialManager.create(context)
        val option = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                val user = auth.currentUser ?: return Result.failure(IllegalStateException("Signed-in user unavailable"))
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("Unexpected credential type"))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            Result.failure(e)
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            val cm = CredentialManager.create(context)
            runCatching { cm.clearCredentialState(ClearCredentialStateRequest()) }
                .onFailure { Log.w("Auth", "Failed to clear credential state: ${it.message}") }
            auth.signOut()
        }
    }

    suspend fun backupLocalDataToCloud(localDb: FocusDatabase): Result<Int> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val tasks = localDb.taskDao().getAllTasksOnce()
            val logs = localDb.dailyLogAndScheduleDao().getAllDailyLogsOnce()
            var syncedCount = 0

            tasks.forEach { task ->
                val docId = "task_${task.id}"
                val docRef = db.collection("users").document(uid).collection("tasks").document(docId)
                val existingSnap = docRef.get().await()
                val existingCreatedAt = existingSnap.getTimestamp("createdAt")
                val payload = mapOf(
                    "userId" to uid,
                    "localId" to task.id,
                    "title" to task.title.take(160),
                    "category" to task.category,
                    "priority" to task.priority,
                    "status" to task.status,
                    "mandatory" to task.isMandatory,
                    "deadlineMillis" to task.deadlineMillis,
                    "estimatedMinutes" to task.estimatedMinutes,
                    "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                syncedCount++
            }

            logs.forEach { log ->
                val docRef = db.collection("users").document(uid).collection("daily_logs").document(log.dateKey)
                val existing = docRef.get().await()
                val existingCreatedAt = existing.getTimestamp("createdAt")
                val payload = mapOf(
                    "userId" to uid,
                    "dateKey" to log.dateKey,
                    "completedToday" to log.completedToday.take(2000),
                    "failedToComplete" to log.failedToComplete.take(2000),
                    "socialMediaWastedMinutes" to log.socialMediaWastedMinutes,
                    "focusedWorkMinutes" to log.focusedWorkMinutes,
                    "improveTomorrow" to log.improveTomorrow.take(2000),
                    "focusScoreSnapshot" to log.focusScoreSnapshot,
                    "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }

            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/tasks")
            Result.failure(e)
        }
    }

    suspend fun restoreTasksFromCloud(localDb: FocusDatabase): Result<Int> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/tasks"
        return try {
            val snap = db.collection("users").document(uid).collection("tasks").get().await()
            val docs = snap.toObjects(SyncedTaskDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val existingLocal = localDb.taskDao().getAllTasksOnce().associateBy { it.id }
            var restored = 0
            docs.forEach { doc ->
                if (!existingLocal.containsKey(doc.localId)) {
                    localDb.taskDao().insertTask(
                        TaskEntity(
                            title = doc.title,
                            category = doc.category,
                            priority = doc.priority,
                            status = doc.status,
                            deadlineMillis = doc.deadlineMillis,
                            estimatedMinutes = doc.estimatedMinutes,
                            isMandatory = doc.mandatory
                        )
                    )
                    restored++
                }
            }
            Result.success(restored)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun backupDailyLogToCloud(log: DailyLogEntity): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/daily_logs/${log.dateKey}"
        return try {
            val docRef = db.collection("users").document(uid).collection("daily_logs").document(log.dateKey)
            val existing = docRef.get().await()
            val existingCreatedAt = existing.getTimestamp("createdAt")
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to log.dateKey,
                "completedToday" to log.completedToday.take(2000),
                "failedToComplete" to log.failedToComplete.take(2000),
                "socialMediaWastedMinutes" to log.socialMediaWastedMinutes,
                "focusedWorkMinutes" to log.focusedWorkMinutes,
                "improveTomorrow" to log.improveTomorrow.take(2000),
                "focusScoreSnapshot" to log.focusScoreSnapshot,
                "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
