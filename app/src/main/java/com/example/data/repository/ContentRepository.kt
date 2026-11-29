package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.ContentProject
import com.example.data.model.GeneratedContentPack
import com.example.data.model.ProjectStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ContentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")

    fun observeProjects(userId: String): Flow<List<ContentProject>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/projects"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("projects")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ContentProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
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

    suspend fun createProjectFromPack(
        topic: String,
        platform: String,
        tone: String,
        targetDuration: String,
        language: String,
        pack: GeneratedContentPack
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects"
        return try {
            val uid = requireUserId()
            val cleanTitle = pack.title.trim().ifBlank { topic.trim() }.take(120)
            val cleanTopic = topic.trim().ifBlank { cleanTitle }.take(500)
            val hooks = pack.hooks.map { it.trim().take(300) }.filter { it.isNotEmpty() }.take(10)
            val selectedHook = hooks.firstOrNull().orEmpty().take(300)
            val shotList = pack.shotList.map { it.trim() }.filter { it.isNotEmpty() }.take(25)
            val hashtags = pack.hashtags.map { it.trim() }.filter { it.isNotEmpty() }.take(30)

            val docRef = db.collection("users").document(uid).collection("projects").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "topic" to cleanTopic,
                "platform" to platform.trim().ifBlank { "TikTok / Reels" }.take(40),
                "tone" to tone.trim().ifBlank { "Viral" }.take(40),
                "targetDuration" to targetDuration.trim().ifBlank { "60s" }.take(20),
                "language" to language.trim().ifBlank { "Darija / Arabic" }.take(40),
                "status" to ProjectStatus.SCRIPTED.name,
                "hooks" to hooks,
                "selectedHook" to selectedHook,
                "scriptText" to pack.scriptText.trim().take(12000),
                "shotList" to shotList,
                "caption" to pack.caption.trim().take(3000),
                "hashtags" to hashtags,
                "coverPrompt" to pack.coverPrompt.trim().take(1000),
                "editingNotes" to pack.editingNotes.trim().take(5000),
                "checklistMask" to if (selectedHook.isNotEmpty()) 1L else 0L,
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

    suspend fun updateProjectFields(
        projectId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path

            val allowedKeys = setOf(
                "title", "topic", "platform", "tone", "targetDuration",
                "language", "status", "hooks", "selectedHook", "scriptText",
                "shotList", "caption", "hashtags", "coverPrompt",
                "editingNotes", "checklistMask"
            )
            val sanitized = updates.filterKeys { it in allowedKeys }.toMutableMap()
            sanitized["updatedAt"] = FieldValue.serverTimestamp()

            docRef.update(sanitized).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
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
