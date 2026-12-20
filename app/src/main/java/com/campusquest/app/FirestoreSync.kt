package com.campusquest.app

import com.campusquest.app.data.AppDatabase
import com.campusquest.app.data.Badge
import com.campusquest.app.data.Task
import com.campusquest.app.data.User
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object FirestoreSync {

    private val firestore = FirebaseFirestore.getInstance()

    // Buluttaki kullanıcı verilerini Room'a geri yükle.
    // Belge yoksa false döndürür.
    suspend fun restoreCloudData(
        database: AppDatabase,
        uid: String
    ): Boolean {

        require(uid.isNotBlank()) {
            "Firebase kullanıcı kimliği bulunamadı."
        }

        val snapshot = firestore
            .collection("users")
            .document(uid)
            .get()
            .awaitResult()

        if (!snapshot.exists()) {
            return false
        }

        // Önce bütün bulut verilerini oku ve doğrula.
        // Doğrulama tamamlanmadan Room verilerine dokunma.
        val profile = snapshot.get("profile") as? Map<*, *>
            ?: throw IllegalStateException("Bulut profil verisi bulunamadı.")

        val username = profile["username"] as? String
            ?: throw IllegalStateException("Kullanıcı adı geçersiz.")

        val totalPoints = (profile["totalPoints"] as? Number)?.toInt()
            ?: throw IllegalStateException("XP bilgisi geçersiz.")

        val completedTasks =
            (profile["completedTasks"] as? Number)?.toInt()
                ?: throw IllegalStateException("Görev sayısı geçersiz.")

        val level = (profile["level"] as? Number)?.toInt()
            ?: throw IllegalStateException("Seviye bilgisi geçersiz.")

        require(totalPoints >= 0 && completedTasks in 0..8 && level >= 1) {
            "Bulut profil verileri geçersiz."
        }

        val taskList = snapshot.get("tasks") as? List<*>
            ?: throw IllegalStateException("Bulut görev verileri bulunamadı.")

        val restoredTasks = taskList.map { item ->
            val data = item as? Map<*, *>
                ?: throw IllegalStateException("Görev kaydı geçersiz.")

            Task(
                id = (data["id"] as? Number)?.toInt()
                    ?: throw IllegalStateException("Görev ID bilgisi geçersiz."),
                title = data["title"] as? String
                    ?: throw IllegalStateException("Görev başlığı geçersiz."),
                description = data["description"] as? String
                    ?: throw IllegalStateException("Görev açıklaması geçersiz."),
                points = (data["points"] as? Number)?.toInt()
                    ?: throw IllegalStateException("Görev puanı geçersiz."),
                isCompleted = data["isCompleted"] as? Boolean
                    ?: throw IllegalStateException("Görev durumu geçersiz.")
            )
        }

        require(
            restoredTasks.size == 8 &&
                    restoredTasks.map { it.id }.toSet() == (1..8).toSet()
        ) {
            "Bulut görev listesi eksik veya hatalı."
        }

        val badgeList = snapshot.get("badges") as? List<*>
            ?: throw IllegalStateException("Bulut rozet verileri bulunamadı.")

        val restoredBadges = badgeList.map { item ->
            val data = item as? Map<*, *>
                ?: throw IllegalStateException("Rozet kaydı geçersiz.")

            Badge(
                id = (data["id"] as? Number)?.toInt()
                    ?: throw IllegalStateException("Rozet ID bilgisi geçersiz."),
                title = data["title"] as? String
                    ?: throw IllegalStateException("Rozet başlığı geçersiz."),
                description = data["description"] as? String
                    ?: throw IllegalStateException("Rozet açıklaması geçersiz."),
                isUnlocked = data["isUnlocked"] as? Boolean
                    ?: throw IllegalStateException("Rozet durumu geçersiz."),
                unlockedAt = (data["unlockedAt"] as? Number)?.toLong()
            )
        }

        require(
            restoredBadges.size == 6 &&
                    restoredBadges.map { it.id }.toSet() == (1..6).toSet()
        ) {
            "Bulut rozet listesi eksik veya hatalı."
        }

        val restoredUser = User(
            id = 1,
            username = username,
            totalPoints = totalPoints,
            completedTasks = completedTasks,
            level = level
        )

        // Bütün veriler doğrulandı. Şimdi Room'u güncelle.
        database.taskDao().deleteAllTasks()
        database.taskDao().insertTasks(restoredTasks)

        database.badgeDao().deleteAllBadges()
        database.badgeDao().insertBadges(restoredBadges)

        database.userDao().insertUser(restoredUser)

        return true
    }

    // İlk aktarım: Bulut belgesi yoksa Room verilerini yükle.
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

        syncCurrentData(database, uid)

        return true
    }

    // Güncel Room verilerini Firestore'a aktar.
    suspend fun syncCurrentData(
        database: AppDatabase,
        uid: String
    ) {

        require(uid.isNotBlank()) {
            "Firebase kullanıcı kimliği bulunamadı."
        }

        val user = database.userDao().getUser()
            ?: throw IllegalStateException("Yerel kullanıcı bulunamadı.")

        val tasks = database.taskDao().getAllTasks()
        val badges = database.badgeDao().getAllBadges()

        require(tasks.size == 8) {
            "Görev verileri eksik."
        }

        require(badges.size == 6) {
            "Rozet verileri eksik."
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
            "updatedAt" to System.currentTimeMillis()
        )

        firestore.collection("users")
            .document(uid)
            .set(cloudData, SetOptions.merge())
            .awaitResult()
    }

    private suspend fun <T>
            com.google.android.gms.tasks.Task<T>.awaitResult(): T =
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
