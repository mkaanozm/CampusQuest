package com.campusquest.app

import com.campusquest.app.data.AppDatabase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object FirestoreSync {

    private val firestore = FirebaseFirestore.getInstance()


    suspend fun uploadLocalDataIfCloudMissing(
        database: AppDatabase,
        uid: String
    ): Boolean {

        require(uid.isNotBlank()) {
            "Firebase kullanıcı kimliği bulunamadı."
        }

        val document = firestore
            .collection("users")
            .document(uid)

        val cloudSnapshot = document.get().awaitResult()


        if (cloudSnapshot.exists()) {
            return false
        }


        val user = database.userDao().getUser()
            ?: throw IllegalStateException(
                "Yerel kullanıcı verisi bulunamadı."
            )

        val tasks = database.taskDao().getAllTasks()
        val badges = database.badgeDao().getAllBadges()


        require(tasks.size == 8) {
            "Görev verileri eksik. Bulut aktarımı yapılmadı."
        }

        require(badges.size == 6) {
            "Rozet verileri eksik. Bulut aktarımı yapılmadı."
        }

        val profileData = mapOf(
            "username" to user.username,
            "totalPoints" to user.totalPoints,
            "completedTasks" to user.completedTasks,
            "level" to user.level
        )

        val taskData = tasks.map { task ->
            mapOf(
                "id" to task.id,
                "title" to task.title,
                "description" to task.description,
                "points" to task.points,
                "isCompleted" to task.isCompleted
            )
        }

        val badgeData = badges.map { badge ->
            mapOf(
                "id" to badge.id,
                "title" to badge.title,
                "description" to badge.description,
                "isUnlocked" to badge.isUnlocked,
                "unlockedAt" to badge.unlockedAt
            )
        }

        val cloudData = mapOf(
            "profile" to profileData,
            "tasks" to taskData,
            "badges" to badgeData,
            "createdAt" to System.currentTimeMillis(),
            "updatedAt" to System.currentTimeMillis()
        )

        document.set(cloudData).awaitResult()

        return true
    }


    private suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitResult(): T =
        suspendCancellableCoroutine { continuation ->

            addOnSuccessListener { result ->
                if (continuation.isActive) {
                    continuation.resume(result)
                }
            }

            addOnFailureListener { exception ->
                if (continuation.isActive) {
                    continuation.resumeWithException(exception)
                }
            }

            addOnCanceledListener {
                continuation.cancel()
            }
        }
}
