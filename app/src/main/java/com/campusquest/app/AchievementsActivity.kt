package com.campusquest.app

import android.os.Bundle
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.campusquest.app.data.AppDatabase
import com.campusquest.app.data.Badge
import kotlinx.coroutines.launch

class AchievementsActivity : AppCompatActivity() {

    private lateinit var database: AppDatabase

    private lateinit var tvAchievementProgress: TextView
    private lateinit var achievementProgressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_achievements)

        database = AppDatabase.getDatabase(this)

        tvAchievementProgress =
            findViewById(R.id.tvAchievementProgress)

        achievementProgressBar =
            findViewById(R.id.achievementProgressBar)

        findViewById<TextView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        loadAchievements()
    }

    override fun onResume() {
        super.onResume()

        if (::database.isInitialized) {
            loadAchievements()
        }
    }

    private fun loadAchievements() {

        lifecycleScope.launch {

            try {
                val user = database.userDao().getUser()
                val tasks = database.taskDao().getAllTasks()

                val totalPoints = user?.totalPoints ?: 0
                val completedTasks = tasks.count {
                    it.isCompleted
                }

                val badgeDao = database.badgeDao()

                // Rozetleri ilk kez veritabanına ekle.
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

                // Her rozetin kazanılma koşulu.
                val conditions = mapOf(
                    1 to (completedTasks >= 1),
                    2 to (completedTasks >= 3),
                    3 to (completedTasks >= 5),
                    4 to (totalPoints >= 250),
                    5 to (completedTasks >= 8),
                    6 to (totalPoints >= 450)
                )

                val savedBadges = badgeDao.getAllBadges()

                // Kazanılan rozetleri kalıcı olarak kaydet.
                savedBadges.forEach { badge ->

                    val shouldUnlock =
                        conditions[badge.id] == true

                    if (shouldUnlock && !badge.isUnlocked) {

                        badgeDao.updateBadge(
                            badge.copy(
                                isUnlocked = true,
                                unlockedAt = System.currentTimeMillis()
                            )
                        )
                    }
                }

                // Güncel rozetleri tekrar oku.
                val updatedBadges = badgeDao.getAllBadges()

                val badgeViews = mapOf(
                    1 to R.id.tvBadgeExplorerStatus,
                    2 to R.id.tvBadgeExplorer3Status,
                    3 to R.id.tvBadgeExplorer5Status,
                    4 to R.id.tvBadgeCollectorStatus,
                    5 to R.id.tvBadgeMasterStatus,
                    6 to R.id.tvBadgeVeteranStatus
                )

                var earnedBadges = 0

                updatedBadges.forEach { badge ->

                    val viewId = badgeViews[badge.id]
                        ?: return@forEach

                    val statusView =
                        findViewById<TextView>(viewId)

                    if (badge.isUnlocked) {

                        earnedBadges++

                        statusView.text = "✓ Rozet kazanıldı!"

                        statusView.setTextColor(
                            getColor(R.color.success)
                        )

                    } else {

                        statusView.text = "🔒 Henüz kazanılmadı"

                        statusView.setTextColor(
                            getColor(R.color.text_secondary)
                        )
                    }
                }

                tvAchievementProgress.text =
                    "$earnedBadges / 6 Rozet"

                achievementProgressBar.max = 6
                achievementProgressBar.progress = earnedBadges

            } catch (e: Exception) {

                Toast.makeText(
                    this@AchievementsActivity,
                    "Rozetler yüklenemedi: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
