package com.jinsupark.helpumta.domain.usecase.group

import com.jinsupark.helpumta.domain.model.group.GroupPolicy
import com.jinsupark.helpumta.domain.repository.AuthRepository
import com.jinsupark.helpumta.domain.repository.GroupRepository
import javax.inject.Inject

class SetWeeklyGoalUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val groupRepository: GroupRepository
) {
    /** goal == null 이면 목표를 끈다 */
    suspend operator fun invoke(groupId: String, goal: Int?): Result<Unit> {
        val userId = authRepository.getCurrentUserId()
            ?: return Result.failure(Exception("로그인이 필요합니다"))

        // 규칙에서도 막지만, 잘못된 값은 서버에 보내기 전에 거른다
        if (goal != null &&
            goal !in GroupPolicy.MIN_WEEKLY_GOAL..GroupPolicy.MAX_WEEKLY_GOAL
        ) {
            return Result.failure(Exception("목표는 주 ${GroupPolicy.MIN_WEEKLY_GOAL}~${GroupPolicy.MAX_WEEKLY_GOAL}일이에요"))
        }

        return groupRepository.setWeeklyGoal(groupId, userId, goal)
    }
}