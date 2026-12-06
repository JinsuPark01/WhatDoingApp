package com.jinsupark.helpumta.domain.usecase.auth

import com.jinsupark.helpumta.domain.repository.AuthRepository
import com.jinsupark.helpumta.domain.repository.UserRepository
import javax.inject.Inject

class MarkAgeVerifiedUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        val uid = authRepository.getCurrentUserId()
            ?: return Result.failure(Exception("로그인 상태가 아닙니다"))
        return userRepository.markAgeVerified(uid)
    }
}