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
    indices = [Index(value = ["dateIso"])]
)
data class HolidayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String, // YYYY-MM-DD
    val name: String
)

@Dao
interface HolidayDao {
    @Query("SELECT * FROM holidays ORDER BY dateIso ASC, name COLLATE NOCASE ASC")
    fun observeAllHolidays(): Flow<List<HolidayEntity>>

    @Query("SELECT * FROM holidays ORDER BY dateIso ASC")
    suspend fun getAllHolidaysSync(): List<HolidayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHoliday(holiday: HolidayEntity): Long

    @Query("DELETE FROM holidays WHERE id = :id")
    suspend fun deleteHolidayById(id: Long)
}
