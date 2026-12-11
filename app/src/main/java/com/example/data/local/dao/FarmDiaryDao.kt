package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.FarmActivityLogEntity
import com.example.data.local.entity.FarmIncomeEntity
import com.example.data.local.entity.FarmPlotEntity
import com.example.data.local.entity.FarmingCalendarTaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FarmDiaryDao {
    // Farm Plots
    @Query("SELECT * FROM farm_plots WHERE userId = :userId ORDER BY updatedAtMillis DESC")
    fun observeFarmPlots(userId: String): Flow<List<FarmPlotEntity>>

    @Query("SELECT * FROM farm_plots WHERE userId = :userId ORDER BY updatedAtMillis DESC")
    suspend fun getFarmPlotsOnce(userId: String): List<FarmPlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFarmPlot(plot: FarmPlotEntity)

    @Query("DELETE FROM farm_plots WHERE id = :id AND userId = :userId")
    suspend fun deleteFarmPlot(id: String, userId: String)

    // Field Activity Logs
    @Query("SELECT * FROM farm_activity_logs WHERE userId = :userId ORDER BY activityDateMillis DESC")
    fun observeActivityLogs(userId: String): Flow<List<FarmActivityLogEntity>>

    @Query("SELECT * FROM farm_activity_logs WHERE userId = :userId ORDER BY activityDateMillis DESC")
    suspend fun getActivityLogsOnce(userId: String): List<FarmActivityLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivityLog(log: FarmActivityLogEntity)

    @Query("DELETE FROM farm_activity_logs WHERE id = :id AND userId = :userId")
    suspend fun deleteActivityLog(id: String, userId: String)

    // Farm Income Logs
    @Query("SELECT * FROM farm_income_logs WHERE userId = :userId ORDER BY incomeDateMillis DESC")
    fun observeIncomeLogs(userId: String): Flow<List<FarmIncomeEntity>>

    @Query("SELECT SUM(amount) FROM farm_income_logs WHERE userId = :userId")
    fun observeTotalIncome(userId: String): Flow<Double?>

    @Query("SELECT * FROM farm_income_logs WHERE userId = :userId ORDER BY incomeDateMillis DESC")
    suspend fun getIncomeLogsOnce(userId: String): List<FarmIncomeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIncomeLog(income: FarmIncomeEntity)

    @Query("DELETE FROM farm_income_logs WHERE id = :id AND userId = :userId")
    suspend fun deleteIncomeLog(id: String, userId: String)

    // Farming Calendar Tasks
    @Query("SELECT * FROM farming_calendar_tasks WHERE userId = :userId ORDER BY scheduledDateMillis ASC")
    fun observeCalendarTasks(userId: String): Flow<List<FarmingCalendarTaskEntity>>

    @Query("SELECT * FROM farming_calendar_tasks WHERE userId = :userId ORDER BY scheduledDateMillis ASC")
    suspend fun getCalendarTasksOnce(userId: String): List<FarmingCalendarTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalendarTasks(tasks: List<FarmingCalendarTaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalendarTask(task: FarmingCalendarTaskEntity)

    @Query("DELETE FROM farming_calendar_tasks WHERE id = :id AND userId = :userId")
    suspend fun deleteCalendarTask(id: String, userId: String)
}
