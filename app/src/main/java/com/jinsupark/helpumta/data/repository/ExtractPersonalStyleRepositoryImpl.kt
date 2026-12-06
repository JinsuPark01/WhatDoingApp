package com.jinsupark.helpumta.data.repository

import com.jinsupark.helpumta.data.local.ExtractPersonalStyleDataStore
import com.jinsupark.helpumta.domain.model.extract.ExtractPersonalStyle
import com.jinsupark.helpumta.domain.repository.ExtractPersonalStyleRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ExtractPersonalStyleRepositoryImpl @Inject constructor(
    private val dataStore: ExtractPersonalStyleDataStore
) : ExtractPersonalStyleRepository {

    override fun getStyle(): Flow<ExtractPersonalStyle> = dataStore.style

    override suspend fun saveStyle(style: ExtractPersonalStyle) {
        dataStore.save(style)
    }
}