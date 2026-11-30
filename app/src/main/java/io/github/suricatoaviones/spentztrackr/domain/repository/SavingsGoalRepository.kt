package io.github.suricatoaviones.spentztrackr.domain.repository

import io.github.suricatoaviones.spentztrackr.domain.model.SavingsContributionDraft
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsGoal
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsGoalDraft
import kotlinx.coroutines.flow.Flow

/**
 * Metas de ahorro en cualquier modo. El objetivo y cada aporte se congelan en
 * USD al escribir; la meta se marca cumplida sola al llegar al objetivo.
 */
interface SavingsGoalRepository {
    fun observeAll(): Flow<List<SavingsGoal>>

    suspend fun find(id: Long): SavingsGoal?

    suspend fun save(draft: SavingsGoalDraft): Long

    suspend fun update(
        id: Long,
        draft: SavingsGoalDraft,
    )

    suspend fun delete(id: Long)

    suspend fun addContribution(
        goalId: Long,
        draft: SavingsContributionDraft,
    )

    suspend fun deleteContribution(
        goalId: Long,
        contributionId: Long,
    )
}
