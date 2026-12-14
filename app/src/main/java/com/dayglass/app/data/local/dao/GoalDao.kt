package com.dayglass.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.dayglass.app.data.local.entity.GoalEntity
import com.dayglass.app.data.local.entity.MilestoneEntity
import com.dayglass.app.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

data class GoalWithDetails(
    @Embedded val goal: GoalEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "goalId"
    )
    val milestones: List<MilestoneEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "goalId"
    )
    val tasks: List<TaskEntity>
)

@Dao
interface GoalDao {
    @Transaction
    @Query("SELECT * FROM goals ORDER BY createdAtMillis DESC")
    fun observeAllGoalsWithDetails(): Flow<List<GoalWithDetails>>

    @Transaction
    @Query("SELECT * FROM goals WHERE id = :goalId")
    fun observeGoalWithDetails(goalId: Long): Flow<GoalWithDetails?>

    @Transaction
    @Query("SELECT * FROM goals WHERE id = :goalId")
    suspend fun getGoalWithDetails(goalId: Long): GoalWithDetails?

    @Query("SELECT * FROM goals ORDER BY createdAtMillis DESC")
    suspend fun getAllGoals(): List<GoalEntity>

    @Query("SELECT * FROM goals WHERE status = :status ORDER BY targetDateEpochDay ASC, createdAtMillis DESC")
    fun observeGoalsByStatus(status: String): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals WHERE targetDateEpochDay IS NOT NULL AND targetDateEpochDay >= :fromEpochDay AND status IN ('ACTIVE', 'UPCOMING') ORDER BY targetDateEpochDay ASC")
    fun observeUpcomingGoalDeadlines(fromEpochDay: Long): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' OR notes LIKE '%' || :query || '%'")
    suspend fun searchGoals(query: String): List<GoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: GoalEntity): Long

    @Update
    suspend fun updateGoal(goal: GoalEntity)

    @Delete
    suspend fun deleteGoal(goal: GoalEntity)

    @Query("DELETE FROM goals WHERE id = :goalId")
    suspend fun deleteGoalById(goalId: Long)

    // Milestones
    @Query("SELECT * FROM milestones WHERE goalId = :goalId ORDER BY sortOrder ASC, id ASC")
    suspend fun getMilestonesForGoal(goalId: Long): List<MilestoneEntity>

    @Query("SELECT * FROM milestones ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllMilestones(): List<MilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestone(milestone: MilestoneEntity): Long

    @Update
    suspend fun updateMilestone(milestone: MilestoneEntity)

    @Delete
    suspend fun deleteMilestone(milestone: MilestoneEntity)

    @Query("DELETE FROM goals")
    suspend fun deleteAllGoals()

    @Query("DELETE FROM milestones")
    suspend fun deleteAllMilestones()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoals(goals: List<GoalEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestones(milestones: List<MilestoneEntity>)
}
