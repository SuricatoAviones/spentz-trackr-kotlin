package io.github.suricatoaviones.spentztrackr.data.repository

import io.github.suricatoaviones.spentztrackr.data.local.SpentzDatabase
import io.github.suricatoaviones.spentztrackr.data.local.toDomain
import io.github.suricatoaviones.spentztrackr.data.local.toEntity
import io.github.suricatoaviones.spentztrackr.data.remote.SpentzApi
import io.github.suricatoaviones.spentztrackr.data.remote.dto.toDomain
import io.github.suricatoaviones.spentztrackr.data.remote.dto.toRequestDto
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.di.LocalSource
import io.github.suricatoaviones.spentztrackr.di.RemoteSource
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsContributionDraft
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsGoal
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsGoalDraft
import io.github.suricatoaviones.spentztrackr.domain.repository.SavingsGoalRepository
import io.github.suricatoaviones.spentztrackr.domain.service.ConversionService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalSavingsGoalRepository
    @Inject
    constructor(
        private val database: SpentzDatabase,
        private val conversion: ConversionService,
    ) : SavingsGoalRepository {
        override fun observeAll(): Flow<List<SavingsGoal>> =
            database.savingsGoalDao().observeAll().map { rows -> rows.map { it.toDomain() } }

        override suspend fun find(id: Long): SavingsGoal? = database.savingsGoalDao().findById(id)?.toDomain()

        override suspend fun save(draft: SavingsGoalDraft): Long {
            val target = conversion.convert(draft.currency, draft.targetAmount, null, draft.exchangeRate)
            return database.savingsGoalDao().insert(draft.toEntity(target, System.currentTimeMillis()))
        }

        override suspend fun update(
            id: Long,
            draft: SavingsGoalDraft,
        ) {
            val target = conversion.convert(draft.currency, draft.targetAmount, null, draft.exchangeRate)
            database.savingsGoalDao().update(draft.toEntity(target, System.currentTimeMillis(), id))
        }

        override suspend fun delete(id: Long) = database.savingsGoalDao().deleteById(id)

        override suspend fun addContribution(
            goalId: Long,
            draft: SavingsContributionDraft,
        ) {
            val frozen = conversion.convert(draft.currency, draft.amount, null, draft.exchangeRate)
            database.savingsGoalDao().insertContribution(
                draft.toEntity(goalId, frozen, System.currentTimeMillis()),
            )
        }

        override suspend fun deleteContribution(
            goalId: Long,
            contributionId: Long,
        ) = database.savingsGoalDao().deleteContribution(goalId, contributionId)
    }

@Singleton
class RemoteSavingsGoalRepository
    @Inject
    constructor(
        private val api: SpentzApi,
    ) : SavingsGoalRepository {
        override fun observeAll(): Flow<List<SavingsGoal>> =
            flow {
                emit(
                    api
                        .listSavingsGoals()
                        .data
                        ?.goals
                        .orEmpty()
                        .map { it.toDomain() },
                )
            }

        override suspend fun find(id: Long): SavingsGoal? =
            api
                .getSavingsGoal(id)
                .data
                ?.goal
                ?.toDomain()

        override suspend fun save(draft: SavingsGoalDraft): Long =
            api.createSavingsGoal(draft.toRequestDto()).data?.id ?: error("Respuesta sin id")

        override suspend fun update(
            id: Long,
            draft: SavingsGoalDraft,
        ) {
            api.updateSavingsGoal(id, draft.toRequestDto())
        }

        override suspend fun delete(id: Long) {
            api.deleteSavingsGoal(id)
        }

        override suspend fun addContribution(
            goalId: Long,
            draft: SavingsContributionDraft,
        ) {
            api.createSavingsContribution(goalId, draft.toRequestDto())
        }

        override suspend fun deleteContribution(
            goalId: Long,
            contributionId: Long,
        ) {
            api.deleteSavingsContribution(goalId, contributionId)
        }
    }

@Singleton
class DelegatingSavingsGoalRepository
    @Inject
    constructor(
        @LocalSource private val local: SavingsGoalRepository,
        @RemoteSource private val remote: SavingsGoalRepository,
        private val settings: SettingsStore,
    ) : SavingsGoalRepository {
        @OptIn(ExperimentalCoroutinesApi::class)
        override fun observeAll(): Flow<List<SavingsGoal>> =
            settings.settings
                .map { it.mode }
                .distinctUntilChanged()
                .flatMapLatest { mode -> if (mode == AppMode.REMOTE) remote.observeAll() else local.observeAll() }

        override suspend fun find(id: Long): SavingsGoal? = active().find(id)

        override suspend fun save(draft: SavingsGoalDraft): Long = active().save(draft)

        override suspend fun update(
            id: Long,
            draft: SavingsGoalDraft,
        ) = active().update(id, draft)

        override suspend fun delete(id: Long) = active().delete(id)

        override suspend fun addContribution(
            goalId: Long,
            draft: SavingsContributionDraft,
        ) = active().addContribution(goalId, draft)

        override suspend fun deleteContribution(
            goalId: Long,
            contributionId: Long,
        ) = active().deleteContribution(goalId, contributionId)

        private suspend fun active(): SavingsGoalRepository = if (settings.snapshot().mode == AppMode.REMOTE) remote else local
    }
