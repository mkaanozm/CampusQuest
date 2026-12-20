package com.campusquest.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface BadgeDao {

    @Query("SELECT * FROM badges ORDER BY id ASC")
    suspend fun getAllBadges(): List<Badge>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBadges(badges: List<Badge>)

    @Update
    suspend fun updateBadge(badge: Badge)

    @Query("SELECT * FROM badges WHERE id = :badgeId")
    suspend fun getBadge(badgeId: Int): Badge?

    @Query("DELETE FROM badges")
    suspend fun deleteAllBadges()
}
