package com.campusquest.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey
    val id: Int = 1,

    val username: String = "Kaşif",

    val totalPoints: Int = 190,

    val completedTasks: Int = 6,

    val level: Int = 2
)
