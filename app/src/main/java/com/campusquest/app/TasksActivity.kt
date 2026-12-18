package com.campusquest.app

import android.os.Bundle
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.campusquest.app.data.AppDatabase
import com.campusquest.app.data.User
import com.campusquest.app.data.Task
import kotlinx.coroutines.launch

class TasksActivity : AppCompatActivity() {

    private lateinit var database: AppDatabase
    private lateinit var tvTaskProgress: TextView
    private lateinit var taskProgressBar: ProgressBar

    private var isSaving = false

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tasks)

        val tasksScroll = findViewById<ScrollView>(R.id.tasksScroll)

        val initialLeft = tasksScroll.paddingLeft
        val initialTop = tasksScroll.paddingTop
        val initialRight = tasksScroll.paddingRight
        val initialBottom = tasksScroll.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(tasksScroll) { view, insets ->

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

        // Ana sayfaya dönüş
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

    private fun updateProgress(tasks: List<Task>) {

        val completedCount = tasks.count { it.isCompleted }

        tvTaskProgress.text = "$completedCount / 8 Görev"

        taskProgressBar.max = 8
        taskProgressBar.progress = completedCount.coerceIn(0, 8)
    }

    private fun setupTaskCard(task: Task) {

        val cardId = taskCardIds[task.id] ?: return
        val statusId = taskStatusIds[task.id] ?: return

        val card = findViewById<android.view.View>(cardId)
        val statusView = findViewById<TextView>(statusId)

        updateTaskStatus(statusView, task)

        card.isClickable = true
        card.isFocusable = true

        card.setOnClickListener {

            if (isSaving) {
                return@setOnClickListener
            }

            if (task.isCompleted) {

                Toast.makeText(
                    this,
                    "Bu görevi zaten tamamladın!",
                    Toast.LENGTH_SHORT
                ).show()

            } else {

                completeTask(task.id, statusView)
            }
        }
    }

    private fun updateTaskStatus(
        statusView: TextView,
        task: Task
    ) {

        if (task.isCompleted) {

            statusView.text = "✓ Tamamlandı"
            statusView.setTextColor(getColor(R.color.success))

        } else {

            statusView.text = "+${task.points} XP"
            statusView.setTextColor(getColor(R.color.accent))
        }
    }

    private fun completeTask(
        taskId: Int,
        statusView: TextView
    ) {

        // Coroutine başlamadan kilitle
        if (isSaving) return
        isSaving = true

        lifecycleScope.launch {

            try {

                // ÖNEMLİ: Eski kart bilgisini değil,
                // veritabanındaki güncel görevi oku.
                val tasksBefore = database.taskDao().getAllTasks()
                val currentTask = tasksBefore.firstOrNull {
                    it.id == taskId
                }

                if (currentTask == null) {
                    Toast.makeText(
                        this@TasksActivity,
                        "Görev bulunamadı.",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@launch
                }

                // Görev daha önce tamamlanmışsa XP verme
                if (currentTask.isCompleted) {

                    updateTaskStatus(statusView, currentTask)

                    Toast.makeText(
                        this@TasksActivity,
                        "Bu görevi zaten tamamladın!",
                        Toast.LENGTH_SHORT
                    ).show()

                    return@launch
                }

                // Görevi tamamla
                val updatedTask = currentTask.copy(
                    isCompleted = true
                )

                database.taskDao().updateTask(updatedTask)

                // Güncel görevleri yeniden oku
                val updatedTasks = database.taskDao().getAllTasks()

                val completedCount = updatedTasks.count {
                    it.isCompleted
                }

                // Kullanıcı bilgilerini oku
                val userDao = database.userDao()

                val user = userDao.getUser() ?: User(
                    totalPoints = 120,
                    completedTasks = 0
                )

                // XP yalnızca ilk tamamlamada eklenir
                val updatedUser = user.copy(
                    totalPoints = user.totalPoints + currentTask.points,
                    completedTasks = completedCount
                )

                userDao.updateUser(updatedUser)

                // Ekranı güncelle
                updateTaskStatus(statusView, updatedTask)
                updateProgress(updatedTasks)

                Toast.makeText(
                    this@TasksActivity,
                    "+${currentTask.points} XP kazandın!",
                    Toast.LENGTH_SHORT
                ).show()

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
