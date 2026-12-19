package com.campusquest.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "badges")
data class Badge(

    @PrimaryKey
    val id: Int,

    val title: String,

    val description: String,

    val isUnlocked: Boolean = false,

    val unlockedAt: Long? = null
)
