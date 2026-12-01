package io.github.suricatoaviones.spentztrackr.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import io.github.suricatoaviones.spentztrackr.data.local.entity.SavingsContributionEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.SavingsGoalEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.SavingsGoalWithContributions
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsGoalDao {
    @Transaction
    @Query("SELECT * FROM savings_goals ORDER BY created_at DESC")
    fun observeAll(): Flow<List<SavingsGoalWithContributions>>

    @Transaction
    @Query("SELECT * FROM savings_goals WHERE id = :id")
    suspend fun findById(id: Long): SavingsGoalWithContributions?

    @Transaction
    @Query("SELECT * FROM savings_goals ORDER BY id")
    suspend fun allWithContributions(): List<SavingsGoalWithContributions>

    @Insert
    suspend fun insert(goal: SavingsGoalEntity): Long

    @Update
    suspend fun update(goal: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM savings_contributions WHERE savings_goal_id = :goalId ORDER BY contributed_at DESC, id DESC")
    fun observeContributions(goalId: Long): Flow<List<SavingsContributionEntity>>

    @Insert
    suspend fun insertContribution(contribution: SavingsContributionEntity): Long

    @Query("DELETE FROM savings_contributions WHERE savings_goal_id = :goalId AND id = :contributionId")
    suspend fun deleteContribution(
        goalId: Long,
        contributionId: Long,
    )

    @Query("DELETE FROM savings_goals")
    suspend fun deleteAll()
}
