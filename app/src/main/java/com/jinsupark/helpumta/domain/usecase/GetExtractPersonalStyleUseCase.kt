package com.jinsupark.helpumta.domain.usecase

import com.jinsupark.helpumta.domain.model.ExtractPersonalStyle
import com.jinsupark.helpumta.domain.repository.ExtractPersonalStyleRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetExtractPersonalStyleUseCase @Inject constructor(
    private val repository: ExtractPersonalStyleRepository
) {
    operator fun invoke(): Flow<ExtractPersonalStyle> = repository.getStyle()
}