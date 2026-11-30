package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "holidays",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["dateIso"])
    ]
)
data class HolidayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String = "",
    val dateIso: String, // YYYY-MM-DD
    val name: String
)

@Dao
interface HolidayDao {
    @Query("SELECT * FROM holidays WHERE userId = :userId ORDER BY dateIso ASC, name COLLATE NOCASE ASC")
    fun observeAllHolidays(userId: String): Flow<List<HolidayEntity>>

    @Query("SELECT * FROM holidays WHERE userId = :userId ORDER BY dateIso ASC")
    suspend fun getAllHolidaysSync(userId: String): List<HolidayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHoliday(holiday: HolidayEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHolidays(holidays: List<HolidayEntity>): List<Long>

    @Query("DELETE FROM holidays WHERE id = :id AND userId = :userId")
    suspend fun deleteHolidayById(id: Long, userId: String)

    @Query("DELETE FROM holidays WHERE userId = :userId")
    suspend fun clearAllForUser(userId: String)
}
