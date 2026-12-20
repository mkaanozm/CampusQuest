package com.campusquest.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.campusquest.app.data.AppDatabase
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class ProfileActivity : AppCompatActivity() {

    private lateinit var database: AppDatabase
    private lateinit var auth: FirebaseAuth

    private lateinit var tvProfileName: TextView
    private lateinit var tvProfileLevel: TextView
    private lateinit var tvProfilePoints: TextView
    private lateinit var tvProfileTasks: TextView
    private lateinit var tvProfileBadges: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_profile)

        auth = FirebaseAuth.getInstance()
        database = AppDatabase.getDatabase(this)

        val profileScroll = findViewById<android.widget.ScrollView>(
            R.id.profileScroll
        )

        val initialLeft = profileScroll.paddingLeft
        val initialTop = profileScroll.paddingTop
        val initialRight = profileScroll.paddingRight
        val initialBottom = profileScroll.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(profileScroll) { view, insets ->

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

        tvProfileName = findViewById(R.id.tvProfileName)
        tvProfileLevel = findViewById(R.id.tvProfileLevel)
        tvProfilePoints = findViewById(R.id.tvProfilePoints)
        tvProfileTasks = findViewById(R.id.tvProfileTasks)
        tvProfileBadges = findViewById(R.id.tvProfileBadges)

        findViewById<TextView>(R.id.btnProfileBack)
            .setOnClickListener {
                finish()
            }

        findViewById<Button>(R.id.btnLogout)
            .setOnClickListener {
                logout()
            }

        loadProfile()
    }

    override fun onResume() {
        super.onResume()
        loadProfile()
    }

    private fun logout() {

        auth.signOut()

        Toast.makeText(
            this,
            "Başarıyla çıkış yapıldı.",
            Toast.LENGTH_SHORT
        ).show()

        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        finish()
    }

    private fun loadProfile() {

        lifecycleScope.launch {

            try {
                val user = database.userDao().getUser()
                val tasks = database.taskDao().getAllTasks()
                val badges = database.badgeDao().getAllBadges()

                val totalPoints = user?.totalPoints ?: 0

                val completedTasks = tasks.count {
                    it.isCompleted
                }

                val unlockedBadges = badges.count {
                    it.isUnlocked
                }

                tvProfileName.text =
                    user?.username ?: "Kaşif"

                tvProfilePoints.text =
                    "$totalPoints XP"

                tvProfileTasks.text =
                    "$completedTasks / 8"

                tvProfileBadges.text =
                    "$unlockedBadges / 6 Rozet"

                val levels = listOf(
                    0 to "Yeni Öğrenci",
                    100 to "Kaşif",
                    250 to "Deneyimli",
                    450 to "Kampüs Uzmanı",
                    700 to "Efsane"
                )

                val levelIndex = levels.indexOfLast {
                    totalPoints >= it.first
                }.coerceAtLeast(0)

                tvProfileLevel.text =
                    "Seviye ${levelIndex + 1} - ${levels[levelIndex].second}"

            } catch (e: Exception) {

                Toast.makeText(
                    this@ProfileActivity,
                    "Profil yüklenemedi: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
