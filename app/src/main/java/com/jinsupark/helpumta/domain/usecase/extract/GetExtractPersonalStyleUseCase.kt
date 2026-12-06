package com.jinsupark.helpumta.domain.usecase.extract

import com.jinsupark.helpumta.domain.model.extract.ExtractPersonalStyle
import com.jinsupark.helpumta.domain.repository.ExtractPersonalStyleRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetExtractPersonalStyleUseCase @Inject constructor(
    private val repository: ExtractPersonalStyleRepository
) {
    operator fun invoke(): Flow<ExtractPersonalStyle> = repository.getStyle()
}