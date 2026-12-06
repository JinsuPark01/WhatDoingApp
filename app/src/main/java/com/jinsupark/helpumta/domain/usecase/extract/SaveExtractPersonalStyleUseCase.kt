package com.jinsupark.helpumta.domain.usecase.extract

import com.jinsupark.helpumta.domain.model.extract.ExtractPersonalStyle
import com.jinsupark.helpumta.domain.repository.ExtractPersonalStyleRepository
import javax.inject.Inject

class SaveExtractPersonalStyleUseCase @Inject constructor(
    private val repository: ExtractPersonalStyleRepository
) {
    suspend operator fun invoke(style: ExtractPersonalStyle) = repository.saveStyle(style)
}