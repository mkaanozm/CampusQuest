package com.campusquest.app

import android.content.Intent
import android.os.Bundle
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.campusquest.app.data.AppDatabase
import com.campusquest.app.data.Badge
import com.campusquest.app.data.User
import com.campusquest.app.data.Task
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class TasksActivity : AppCompatActivity() {

    private lateinit var database: AppDatabase
    private lateinit var tvTaskProgress: TextView
    private lateinit var taskProgressBar: ProgressBar

    private var isSaving = false
    private var selectedTaskId: Int? = null

    private val taskCardIds = mapOf(
        1 to R.id.taskCard1,
        2 to R.id.taskCard2,
        3 to R.id.taskCard3,
        4 to R.id.taskCard4,
        5 to R.id.taskCard5,
        6 to R.id.taskCard6,
        7 to R.id.taskCard7,
        8 to R.id.taskCard8
    )

    private val taskStatusIds = mapOf(
        1 to R.id.tvTask1Status,
        2 to R.id.tvTask2Status,
        3 to R.id.tvTask3Status,
        4 to R.id.tvTask4Status,
        5 to R.id.tvTask5Status,
        6 to R.id.tvTask6Status,
        7 to R.id.tvTask7Status,
        8 to R.id.tvTask8Status
    )

    // QR tarayıcı sonucu
    private val qrScannerLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            val taskId = selectedTaskId
            selectedTaskId = null

            if (result.resultCode == RESULT_OK && taskId != null) {

                val qrContent = result.data
                    ?.getStringExtra("QR_CONTENT")

                if (qrContent != null) {
                    validateQrCode(taskId, qrContent)
                } else {
                    Toast.makeText(
                        this,
                        "QR kod okunamadı.",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } else {
                Toast.makeText(
                    this,
                    "QR taraması iptal edildi.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_tasks)

        val tasksScroll = findViewById<ScrollView>(
            R.id.tasksScroll
        )

        val initialLeft = tasksScroll.paddingLeft
        val initialTop = tasksScroll.paddingTop
        val initialRight = tasksScroll.paddingRight
        val initialBottom = tasksScroll.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(
            tasksScroll
        ) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                initialLeft + systemBars.left,
                initialTop + systemBars.top,
                initialRight + systemBars.right,
                initialBottom + systemBars.bottom
            )

            insets
        }

        database = AppDatabase.getDatabase(this)

        tvTaskProgress = findViewById(R.id.tvTaskProgress)
        taskProgressBar = findViewById(R.id.taskProgressBar)

        findViewById<TextView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        loadTasks()
    }

    override fun onResume() {
        super.onResume()

        if (::database.isInitialized) {
            loadTasks()
        }
    }

    // GÖREVLERİ YÜKLE
    private fun loadTasks() {

        lifecycleScope.launch {

            try {
                val tasks = database.taskDao().getAllTasks()

                updateProgress(tasks)

                tasks.forEach { task ->
                    setupTaskCard(task)
                }

            } catch (e: Exception) {

                Toast.makeText(
                    this@TasksActivity,
                    "Görevler yüklenemedi: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // İLERLEME DURUMU
    private fun updateProgress(tasks: List<Task>) {

        val completedCount = tasks.count {
            it.isCompleted
        }

        tvTaskProgress.text = "$completedCount / 8 Görev"

        taskProgressBar.max = 8
        taskProgressBar.progress = completedCount.coerceIn(0, 8)
    }

    // GÖREV KARTLARINI AYARLA
    private fun setupTaskCard(task: Task) {

        val cardId = taskCardIds[task.id] ?: return
        val statusId = taskStatusIds[task.id] ?: return

        val card = findViewById<android.view.View>(cardId)
        val statusView = findViewById<TextView>(statusId)

        updateTaskStatus(statusView, task)

        card.isClickable = true
        card.isFocusable = true

        card.setOnClickListener {

            if (isSaving || selectedTaskId != null) {
                return@setOnClickListener
            }

            if (task.isCompleted) {

                Toast.makeText(
                    this,
                    "Bu görevi zaten tamamladın!",
                    Toast.LENGTH_SHORT
                ).show()

            } else {
                openQrScanner(task.id)
            }
        }

        // TEST MODU: Uzun basınca QR tarayıcı açılır.
        card.setOnLongClickListener {

            if (!isSaving && selectedTaskId == null) {
                openQrScanner(task.id)
            }

            true
        }
    }

    // QR TARAYICIYI AÇ
    private fun openQrScanner(taskId: Int) {

        selectedTaskId = taskId

        val intent = Intent(
            this,
            QrScannerActivity::class.java
        )

        qrScannerLauncher.launch(intent)
    }

    // QR KODUNU DOĞRULA
    private fun validateQrCode(
        taskId: Int,
        scannedCode: String
    ) {

        val expectedCode = "CAMPUSQUEST_TASK_$taskId"

        if (scannedCode.trim() == expectedCode) {

            Toast.makeText(
                this,
                "QR kod doğrulandı!",
                Toast.LENGTH_SHORT
            ).show()

            completeTask(taskId)

        } else {

            Toast.makeText(
                this,
                "Yanlış QR kod! Bu görev için geçerli değil.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // GÖREV DURUMUNU GÜNCELLE
    private fun updateTaskStatus(
        statusView: TextView,
        task: Task
    ) {

        if (task.isCompleted) {

            statusView.text = "✓ Tamamlandı"
            statusView.setTextColor(
                getColor(R.color.success)
            )

        } else {

            statusView.text = "+${task.points} XP"
            statusView.setTextColor(
                getColor(R.color.accent)
            )
        }
    }

    // ROZETLERİ KONTROL ET
    private suspend fun updateBadges(
        completedCount: Int,
        totalPoints: Int
    ) {

        val badgeDao = database.badgeDao()

        val defaultBadges = listOf(
            Badge(
                id = 1,
                title = "İlk Adım",
                description = "İlk kampüs görevini tamamla."
            ),
            Badge(
                id = 2,
                title = "Kampüs Kaşifi",
                description = "3 kampüs görevini tamamla."
            ),
            Badge(
                id = 3,
                title = "Usta Kaşif",
                description = "5 kampüs görevini tamamla."
            ),
            Badge(
                id = 4,
                title = "XP Avcısı",
                description = "250 XP kazan."
            ),
            Badge(
                id = 5,
                title = "Kampüs Ustası",
                description = "8 görevin tamamını bitir."
            ),
            Badge(
                id = 6,
                title = "Efsane Kaşif",
                description = "450 XP kazan."
            )
        )

        badgeDao.insertBadges(defaultBadges)

        val conditions = mapOf(
            1 to (completedCount >= 1),
            2 to (completedCount >= 3),
            3 to (completedCount >= 5),
            4 to (totalPoints >= 250),
            5 to (completedCount >= 8),
            6 to (totalPoints >= 450)
        )

        val savedBadges = badgeDao.getAllBadges()

        savedBadges.forEach { badge ->

            val shouldUnlock = conditions[badge.id] == true

            if (shouldUnlock && !badge.isUnlocked) {

                badgeDao.updateBadge(
                    badge.copy(
                        isUnlocked = true,
                        unlockedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    // SEVİYE HESAPLA
    private fun calculateLevel(totalPoints: Int): Int {

        return when {
            totalPoints >= 700 -> 5
            totalPoints >= 450 -> 4
            totalPoints >= 250 -> 3
            totalPoints >= 100 -> 2
            else -> 1
        }
    }

    // GÖREVİ TAMAMLA, XP VER VE BULUTA AKTAR
    private fun completeTask(taskId: Int) {

        if (isSaving) return

        isSaving = true

        lifecycleScope.launch {

            try {

                val currentTask = database.taskDao()
                    .getAllTasks()
                    .firstOrNull { it.id == taskId }

                if (currentTask == null) {

                    Toast.makeText(
                        this@TasksActivity,
                        "Görev bulunamadı.",
                        Toast.LENGTH_SHORT
                    ).show()

                    return@launch
                }

                // Tamamlanmış görevden tekrar XP kazanılamaz.
                if (currentTask.isCompleted) {

                    Toast.makeText(
                        this@TasksActivity,
                        "Bu görev zaten tamamlanmış. XP tekrar verilmedi.",
                        Toast.LENGTH_LONG
                    ).show()

                    return@launch
                }

                // 1. Görevi yerel veritabanında tamamla.
                val updatedTask = currentTask.copy(
                    isCompleted = true
                )

                database.taskDao().updateTask(updatedTask)

                val updatedTasks = database.taskDao()
                    .getAllTasks()

                val completedCount = updatedTasks.count {
                    it.isCompleted
                }

                // 2. Kullanıcı XP bilgisini güncelle.
                val userDao = database.userDao()

                val user = userDao.getUser() ?: User(
                    totalPoints = 120,
                    completedTasks = 0
                )

                val newTotalPoints =
                    user.totalPoints + currentTask.points

                val updatedUser = user.copy(
                    totalPoints = newTotalPoints,
                    completedTasks = completedCount,
                    level = calculateLevel(newTotalPoints)
                )

                userDao.insertUser(updatedUser)

                // 3. Rozetleri kontrol et ve Room'a kaydet.
                updateBadges(
                    completedCount = completedCount,
                    totalPoints = newTotalPoints
                )

                // 4. Ekranı güncelle.
                updateProgress(updatedTasks)

                val statusId = taskStatusIds[taskId]

                if (statusId != null) {
                    val statusView = findViewById<TextView>(statusId)
                    updateTaskStatus(statusView, updatedTask)
                }

                // 5. XP kazanımını bildir.
                Toast.makeText(
                    this@TasksActivity,
                    "+${currentTask.points} XP kazandın!",
                    Toast.LENGTH_LONG
                ).show()

                // 6. Güncel verileri Firebase'e gönder.
                val firebaseUser =
                    FirebaseAuth.getInstance().currentUser

                if (firebaseUser != null) {

                    try {

                        FirestoreSync.syncCurrentData(
                            database = database,
                            uid = firebaseUser.uid
                        )

                        Toast.makeText(
                            this@TasksActivity,
                            "İlerlemen buluta kaydedildi!",
                            Toast.LENGTH_SHORT
                        ).show()

                    } catch (syncError: Exception) {

                        // Yerel XP korunur.
                        Toast.makeText(
                            this@TasksActivity,
                            "XP kaydedildi ancak bulut eşitlemesi başarısız: ${syncError.localizedMessage}",
                            Toast.LENGTH_LONG
                        ).show()
                    }

                } else {

                    Toast.makeText(
                        this@TasksActivity,
                        "Yerel ilerlemen kaydedildi. Bulut için giriş yapmalısın.",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } catch (e: Exception) {

                Toast.makeText(
                    this@TasksActivity,
                    "Görev kaydedilemedi: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()

            } finally {

                isSaving = false
            }
        }
    }
}
