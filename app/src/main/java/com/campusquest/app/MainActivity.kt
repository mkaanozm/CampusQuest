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
import com.campusquest.app.data.Badge
import com.campusquest.app.data.Task
import com.campusquest.app.data.User
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private var totalPoints = 0
    private var completedTasks = 0

    private lateinit var tvGreeting: TextView
    private lateinit var tvPoints: TextView
    private lateinit var tvLevel: TextView
    private lateinit var progressLevel: ProgressBar
    private lateinit var tvCompletedTasks: TextView

    private lateinit var scrollView: ScrollView
    private lateinit var database: AppDatabase

    private var currentUser = User(
        totalPoints = 0,
        completedTasks = 0,
        level = 1
    )

    private var isDataLoaded = false

    private val auth by lazy {
        FirebaseAuth.getInstance()
    }

    private val preferences by lazy {
        getSharedPreferences("campusquest_account", MODE_PRIVATE)
    }

    private val ownerKey = "room_owner_uid"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser == null) {
            openLoginActivity()
            return
        }

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        scrollView = findViewById(R.id.main)

        val initialLeft = scrollView.paddingLeft
        val initialTop = scrollView.paddingTop
        val initialRight = scrollView.paddingRight
        val initialBottom = scrollView.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(
            scrollView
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

        tvGreeting = findViewById(R.id.tvGreeting)
        tvPoints = findViewById(R.id.tvPoints)
        tvLevel = findViewById(R.id.tvLevel)
        progressLevel = findViewById(R.id.progressLevel)
        tvCompletedTasks = findViewById(R.id.tvCompletedTasks)

        database = AppDatabase.getDatabase(this)

        setupNavigation()
        initializeDatabase()
    }

    private fun openLoginActivity() {
        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        finish()
    }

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
            startActivity(
                Intent(this, AchievementsActivity::class.java)
            )
        }

        findViewById<TextView>(R.id.navProfile).setOnClickListener {
            startActivity(
                Intent(this, ProfileActivity::class.java)
            )
        }
    }

    // HESAP BAZLI VERİTABANI BAŞLATMA
    private fun initializeDatabase() {

        lifecycleScope.launch {

            try {

                val firebaseUser = auth.currentUser

                if (firebaseUser == null) {
                    openLoginActivity()
                    return@launch
                }

                val uid = firebaseUser.uid

                val userDao = database.userDao()
                val taskDao = database.taskDao()
                val badgeDao = database.badgeDao()

                val previousUid = preferences.getString(
                    ownerKey,
                    null
                )

                // Önce buluttaki hesabın verilerini kontrol et.
                val cloudRestored = FirestoreSync.restoreCloudData(
                    database = database,
                    uid = uid
                )

                if (!cloudRestored) {

                    if (previousUid != uid) {

                        taskDao.deleteAllTasks()
                        badgeDao.deleteAllBadges()

                        userDao.insertUser(
                            User(
                                id = 1,
                                username = firebaseUser.displayName ?: "Kaşif",
                                totalPoints = 0,
                                completedTasks = 0,
                                level = 1
                            )
                        )
                    }
                }

                // Kullanıcı kaydı yoksa başlangıç oluştur.
                var user = userDao.getUser()

                if (user == null) {

                    user = User(
                        id = 1,
                        username = firebaseUser.displayName ?: "Kaşif",
                        totalPoints = 0,
                        completedTasks = 0,
                        level = 1
                    )

                    userDao.insertUser(user)
                }

                // Eksik görevleri tamamla.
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

                val existingTasks = taskDao.getAllTasks()
                val existingIds = existingTasks.map { it.id }.toSet()

                val missingTasks = defaultTasks.filter {
                    it.id !in existingIds
                }

                if (missingTasks.isNotEmpty()) {
                    taskDao.insertTasks(missingTasks)
                }

                val tasks = taskDao.getAllTasks()

                completedTasks = tasks.count {
                    it.isCompleted
                }

                currentUser = user.copy(
                    completedTasks = completedTasks
                )

                totalPoints = currentUser.totalPoints

                // Ana sayfadaki kişisel karşılama mesajı.
                updateGreeting()

                userDao.insertUser(currentUser)

                syncBadges()

                // Bu cihazdaki Room verisinin sahibini kaydet.
                preferences.edit()
                    .putString(ownerKey, uid)
                    .apply()

                if (!cloudRestored) {
                    uploadInitialCloudData(uid)
                } else {
                    Toast.makeText(
                        this@MainActivity,
                        "Bulut hesabındaki ilerlemen geri yüklendi!",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                updateHomeTaskCards(tasks)
                updateLevelUI()

                isDataLoaded = true

            } catch (e: Exception) {

                Toast.makeText(
                    this@MainActivity,
                    "Veri yükleme hatası: ${e.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // KULLANICI ADIYLA KARŞILAMA MESAJI
    private fun updateGreeting() {

        val firstNames = currentUser.username
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)

        val displayName = firstNames.joinToString(" ")

        tvGreeting.text = if (displayName.isNotEmpty()) {
            "Merhaba, $displayName! 👋"
        } else {
            "Merhaba! 👋"
        }
    }

    // İLK BULUT AKTARIMI
    private suspend fun uploadInitialCloudData(uid: String) {

        try {

            val uploaded = FirestoreSync.uploadLocalDataIfCloudMissing(
                database = database,
                uid = uid
            )

            if (uploaded) {
                Toast.makeText(
                    this,
                    "İlerlemen Firebase bulutuna aktarıldı!",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "Bulut hesabındaki mevcut veriler korundu.",
                    Toast.LENGTH_LONG
                ).show()
            }

        } catch (e: Exception) {

            Toast.makeText(
                this,
                "Bulut aktarımı yapılamadı. Yerel verilerin korunuyor: ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // ROZETLERİ SENKRONİZE ET
    private suspend fun syncBadges() {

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
            1 to (completedTasks >= 1),
            2 to (completedTasks >= 3),
            3 to (completedTasks >= 5),
            4 to (totalPoints >= 250),
            5 to (completedTasks >= 8),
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

    // ANA SAYFAYI YENİLE
    private fun refreshHomeData() {

        lifecycleScope.launch {

            try {

                val user = database.userDao().getUser()
                val tasks = database.taskDao().getAllTasks()

                if (user != null) {
                    currentUser = user
                    totalPoints = user.totalPoints
                    updateGreeting()
                }

                completedTasks = tasks.count {
                    it.isCompleted
                }

                currentUser = currentUser.copy(
                    completedTasks = completedTasks
                )

                database.userDao().insertUser(currentUser)

                syncBadges()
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

    // ANA SAYFA GÖREV KARTLARI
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

    // GÖREV KARTINA TIKLAMA
    private fun setupTask(taskView: TextView, task: Task) {

        taskView.isClickable = true
        taskView.isFocusable = true

        if (task.isCompleted) {

            taskView.text = "✓ ${task.title} - Tamamlandı"
            taskView.setTextColor(getColor(R.color.success))

        } else {

            taskView.text = "${task.title}   +${task.points} XP"
            taskView.setTextColor(getColor(R.color.text_primary))
        }

        taskView.setOnClickListener {

            startActivity(
                Intent(this, TasksActivity::class.java)
            )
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

            val currentPoints = levels[currentLevelIndex].first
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
