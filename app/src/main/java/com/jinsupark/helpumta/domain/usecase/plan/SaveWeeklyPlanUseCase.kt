package com.jinsupark.helpumta.domain.usecase.plan

import com.jinsupark.helpumta.domain.model.plan.PlanBlock
import com.jinsupark.helpumta.domain.model.plan.PlanItem
import com.jinsupark.helpumta.domain.model.plan.PlanPolicy
import com.jinsupark.helpumta.domain.model.plan.PlanTarget
import com.jinsupark.helpumta.domain.model.plan.WeeklyPlan
import com.jinsupark.helpumta.domain.repository.AuthRepository
import com.jinsupark.helpumta.domain.repository.PlanRepository
import javax.inject.Inject

/**
 * 규칙은 배열 안을 훑을 수 없어(반복문 없음) 항목 하나하나의 값은 여기서 정리한다.
 * 저장된 모양 그대로를 돌려줘서 화면이 서버와 같은 상태를 보게 한다.
 */
class SaveWeeklyPlanUseCase @Inject constructor(
    private val planRepository: PlanRepository,
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(plan: WeeklyPlan, target: PlanTarget): Result<WeeklyPlan> {
        val userId = authRepository.getCurrentUserId()
            ?: return Result.failure(Exception("로그인이 필요합니다"))

        val sanitized = WeeklyPlan(
            plan.days
                .filter { it.weekday in 0..6 }
                .distinctBy { it.weekday }
                .map { day ->
                    day.copy(
                        blocks = day.blocks
                            .distinctBy { it.id }
                            .map { it.sanitized() }
                            .filter { it.title.isNotBlank() || it.items.isNotEmpty() }
                            .take(PlanPolicy.MAX_BLOCKS_PER_DAY)
                    )
                }
                .filter { it.blocks.isNotEmpty() }
                .sortedBy { it.weekday }
        )

        return planRepository.savePlan(userId, target, sanitized).map { sanitized }
    }

    private fun PlanBlock.sanitized(): PlanBlock = copy(
        title = title.trim().take(PlanPolicy.MAX_TITLE_LENGTH),
        items = items.mapNotNull { it.sanitized() }.take(PlanPolicy.MAX_ITEMS_PER_BLOCK)
    )

    private fun PlanItem.sanitized(): PlanItem? {
        val trimmedName = name.trim().take(PlanPolicy.MAX_NAME_LENGTH)
        if (trimmedName.isBlank()) return null
        return copy(
            name = trimmedName,
            sets = sets?.takeIf { it > 0 }?.coerceAtMost(PlanPolicy.MAX_SETS),
            reps = reps?.trim()?.take(PlanPolicy.MAX_REPS_LENGTH)?.ifBlank { null },
            minutes = minutes?.takeIf { it > 0 }?.coerceAtMost(PlanPolicy.MAX_MINUTES),
            distanceKm = distanceKm?.takeIf { it > 0 }?.coerceAtMost(PlanPolicy.MAX_DISTANCE_KM),
            note = note.trim().take(PlanPolicy.MAX_NOTE_LENGTH)
        )
    }
}
