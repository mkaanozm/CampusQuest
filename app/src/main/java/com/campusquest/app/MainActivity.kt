package com.campusquest.app

import android.content.Intent
import android.os.Bundle
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.campusquest.app.data.AppDatabase
import com.campusquest.app.data.Task
import com.campusquest.app.data.User
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private var totalPoints = 120
    private var completedTasks = 0

    private val completedTaskIds = mutableSetOf<Int>()

    private lateinit var tvPoints: TextView
    private lateinit var tvLevel: TextView
    private lateinit var progressLevel: ProgressBar
    private lateinit var tvCompletedTasks: TextView

    private lateinit var scrollView: ScrollView
    private lateinit var database: AppDatabase

    private var currentUser = User()
    private var isSaving = false
    private var isDataLoaded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        // Ana ScrollView
        scrollView = findViewById(R.id.main)

        // Sistem ekran boşlukları
        ViewCompat.setOnApplyWindowInsetsListener(
            scrollView
        ) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        // Arayüz elemanları
        tvPoints = findViewById(R.id.tvPoints)
        tvLevel = findViewById(R.id.tvLevel)
        progressLevel = findViewById(R.id.progressLevel)
        tvCompletedTasks = findViewById(R.id.tvCompletedTasks)

        // Veritabanı
        database = AppDatabase.getDatabase(this)

        setupNavigation()
        initializeDatabase()
    }

    // EKRANA GERİ DÖNÜLDÜĞÜNDE VERİLERİ YENİLE
    override fun onResume() {
        super.onResume()

        if (::database.isInitialized && isDataLoaded) {
            refreshHomeData()
        }
    }

    // ALT MENÜ
    private fun setupNavigation() {

        findViewById<TextView>(R.id.navHome).setOnClickListener {
            scrollView.smoothScrollTo(0, 0)
        }

        findViewById<TextView>(R.id.navTasks).setOnClickListener {
            startActivity(
                Intent(this, TasksActivity::class.java)
            )
        }

        findViewById<TextView>(R.id.navAchievements).setOnClickListener {
            Toast.makeText(
                this,
                "Başarılar ekranını sıradaki aşamada oluşturacağız!",
                Toast.LENGTH_SHORT
            ).show()
        }

        findViewById<TextView>(R.id.navProfile).setOnClickListener {
            Toast.makeText(
                this,
                "Profil ekranını sıradaki aşamada oluşturacağız!",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // VERİTABANI VE 8 GÖREVİ BAŞLAT
    private fun initializeDatabase() {

        lifecycleScope.launch {

            try {

                val userDao = database.userDao()
                val taskDao = database.taskDao()

                var user = userDao.getUser()

                if (user == null) {

                    user = User(
                        totalPoints = 120,
                        completedTasks = 0
                    )

                    userDao.insertUser(user)
                }

                // Varsayılan görevler
                val defaultTasks = listOf(

                    Task(
                        id = 1,
                        title = "Kütüphaneyi ziyaret et",
                        description = "Kampüs kütüphanesini keşfet",
                        points = 20
                    ),

                    Task(
                        id = 2,
                        title = "Bir öğrenci kulübünü keşfet",
                        description = "Yeni bir öğrenci kulübü tanı",
                        points = 30
                    ),

                    Task(
                        id = 3,
                        title = "Spor alanını keşfet",
                        description = "Kampüs spor alanlarını ziyaret et",
                        points = 20
                    ),

                    Task(
                        id = 4,
                        title = "Kampüs kafeteryasını keşfet",
                        description = "Kampüs kafeteryasını ziyaret et",
                        points = 15
                    ),

                    Task(
                        id = 5,
                        title = "Akademik etkinliğe katıl",
                        description = "Bir akademik etkinliği takip et",
                        points = 40
                    ),

                    Task(
                        id = 6,
                        title = "Laboratuvarı ziyaret et",
                        description = "Kampüs laboratuvarını keşfet",
                        points = 25
                    ),

                    Task(
                        id = 7,
                        title = "Yeni bir arkadaş edin",
                        description = "Kampüste yeni biriyle tanış",
                        points = 30
                    ),

                    Task(
                        id = 8,
                        title = "Kampüs etkinliğine katıl",
                        description = "Bir kampüs etkinliğine katıl",
                        points = 50
                    )
                )

                // Eksik görevleri ekle, mevcut kayıtları koru
                val existingTasks = taskDao.getAllTasks()
                val existingTaskIds = existingTasks.map { it.id }.toSet()

                val missingTasks = defaultTasks.filter {
                    it.id !in existingTaskIds
                }

                if (missingTasks.isNotEmpty()) {
                    taskDao.insertTasks(missingTasks)
                }

                // Güncel kullanıcı ve görevleri oku
                var updatedUser = userDao.getUser() ?: user
                val tasks = taskDao.getAllTasks()

                val actualCompletedCount = tasks.count {
                    it.isCompleted
                }

                // Önceki çift XP hatasından kalan 30 XP'yi
                // yalnızca bir kez düzelt.
                val preferences = getSharedPreferences(
                    "campusquest_settings",
                    MODE_PRIVATE
                )

                val xpCorrectionApplied = preferences.getBoolean(
                    "xp_correction_30_applied",
                    false
                )

                if (
                    !xpCorrectionApplied &&
                    updatedUser.totalPoints == 300 &&
                    actualCompletedCount == 6
                ) {

                    updatedUser = updatedUser.copy(
                        totalPoints = 270,
                        completedTasks = actualCompletedCount
                    )

                    userDao.updateUser(updatedUser)

                    preferences.edit()
                        .putBoolean("xp_correction_30_applied", true)
                        .apply()
                }

                currentUser = updatedUser
                totalPoints = updatedUser.totalPoints
                completedTasks = actualCompletedCount

                // Kullanıcı tablosundaki görev sayısını eşitle
                if (currentUser.completedTasks != completedTasks) {

                    currentUser = currentUser.copy(
                        completedTasks = completedTasks
                    )

                    userDao.updateUser(currentUser)
                }

                // Tamamlanan görevleri kaydet
                completedTaskIds.clear()

                tasks.filter { it.isCompleted }.forEach {
                    completedTaskIds.add(it.id)
                }

                updateHomeTaskCards(tasks)
                updateLevelUI()

                isDataLoaded = true

            } catch (e: Exception) {

                Toast.makeText(
                    this@MainActivity,
                    "Veritabanı hatası: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // ANA SAYFA VERİLERİNİ YENİLE
    private fun refreshHomeData() {

        lifecycleScope.launch {

            try {

                val user = database.userDao().getUser()
                val tasks = database.taskDao().getAllTasks()

                if (user != null) {
                    currentUser = user
                    totalPoints = user.totalPoints
                }

                completedTasks = tasks.count {
                    it.isCompleted
                }

                // Görev sayısını kullanıcı kaydıyla eşitle
                if (currentUser.completedTasks != completedTasks) {

                    currentUser = currentUser.copy(
                        completedTasks = completedTasks
                    )

                    database.userDao().updateUser(currentUser)
                }

                completedTaskIds.clear()

                tasks.filter { it.isCompleted }.forEach {
                    completedTaskIds.add(it.id)
                }

                updateHomeTaskCards(tasks)
                updateLevelUI()

            } catch (e: Exception) {

                Toast.makeText(
                    this@MainActivity,
                    "Güncelleme hatası: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // ANA SAYFA GÖREV KARTLARINI GÜNCELLE
    private fun updateHomeTaskCards(tasks: List<Task>) {

        tasks.firstOrNull { it.id == 1 }?.let {
            setupTask(findViewById(R.id.taskLibrary), it)
        }

        tasks.firstOrNull { it.id == 2 }?.let {
            setupTask(findViewById(R.id.taskClub), it)
        }

        tasks.firstOrNull { it.id == 3 }?.let {
            setupTask(findViewById(R.id.taskSports), it)
        }
    }

    // GÖREV TIKLAMA
    private fun setupTask(taskView: TextView, task: Task) {

        taskView.isClickable = true
        taskView.isFocusable = true

        if (task.isCompleted) {

            taskView.text = "✓ ${task.title} - Tamamlandı"

            taskView.setTextColor(
                getColor(R.color.success)
            )

        } else {

            taskView.text = "${task.title}   +${task.points} XP"

            taskView.setTextColor(
                getColor(R.color.text_primary)
            )
        }

        taskView.setOnClickListener {

            if (isSaving) {
                return@setOnClickListener
            }

            if (task.id in completedTaskIds) {

                Toast.makeText(
                    this,
                    "Bu görevi zaten tamamladın!",
                    Toast.LENGTH_SHORT
                ).show()

            } else {

                completeTask(taskView, task)
            }
        }
    }

    // GÖREV TAMAMLAMA VE XP KAZANMA
    private fun completeTask(taskView: TextView, task: Task) {

        if (isSaving) return

        isSaving = true

        lifecycleScope.launch {

            try {

                // Veritabanındaki güncel görevi kontrol et
                val currentTask = database.taskDao()
                    .getAllTasks()
                    .firstOrNull { it.id == task.id }

                if (currentTask == null) {
                    return@launch
                }

                // Önceden tamamlandıysa tekrar XP verme
                if (currentTask.isCompleted) {

                    completedTaskIds.add(currentTask.id)

                    taskView.text =
                        "✓ ${currentTask.title} - Tamamlandı"

                    taskView.setTextColor(
                        getColor(R.color.success)
                    )

                    Toast.makeText(
                        this@MainActivity,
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

                val tasks = database.taskDao().getAllTasks()

                completedTasks = tasks.count {
                    it.isCompleted
                }

                completedTaskIds.clear()

                tasks.filter { it.isCompleted }.forEach {
                    completedTaskIds.add(it.id)
                }

                // XP ekle
                totalPoints += currentTask.points

                currentUser = currentUser.copy(
                    totalPoints = totalPoints,
                    completedTasks = completedTasks
                )

                database.userDao().updateUser(currentUser)

                updateHomeTaskCards(tasks)
                updateLevelUI()

                Toast.makeText(
                    this@MainActivity,
                    "+${currentTask.points} XP kazandın!",
                    Toast.LENGTH_SHORT
                ).show()

            } catch (e: Exception) {

                Toast.makeText(
                    this@MainActivity,
                    "Kayıt sırasında hata oluştu: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()

            } finally {

                isSaving = false
            }
        }
    }

    // SEVİYE VE İLERLEME
    private fun updateLevelUI() {

        tvPoints.text = "$totalPoints XP ⭐"

        val levels = listOf(
            0 to "Yeni Öğrenci",
            100 to "Kaşif",
            250 to "Deneyimli",
            450 to "Kampüs Uzmanı",
            700 to "Efsane"
        )

        var currentLevelIndex = 0

        for (i in levels.indices) {

            if (totalPoints >= levels[i].first) {
                currentLevelIndex = i
            }
        }

        val currentLevel = levels[currentLevelIndex]

        tvLevel.text =
            "Seviye ${currentLevelIndex + 1} - ${currentLevel.second}"

        if (currentLevelIndex < levels.lastIndex) {

            val currentPoints = currentLevel.first
            val nextPoints = levels[currentLevelIndex + 1].first

            val requiredPoints = nextPoints - currentPoints
            val earnedPoints = totalPoints - currentPoints

            progressLevel.max = requiredPoints

            progressLevel.progress =
                earnedPoints.coerceIn(0, requiredPoints)

        } else {

            progressLevel.max = 100
            progressLevel.progress = 100
        }

        tvCompletedTasks.text = "$completedTasks / 8"
    }
}
