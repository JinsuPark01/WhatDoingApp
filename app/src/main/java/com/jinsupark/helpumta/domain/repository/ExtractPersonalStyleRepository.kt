package com.jinsupark.helpumta.domain.repository

import com.jinsupark.helpumta.domain.model.ExtractPersonalStyle
import kotlinx.coroutines.flow.Flow

interface ExtractPersonalStyleRepository {
    fun getStyle(): Flow<ExtractPersonalStyle>
    suspend fun saveStyle(style: ExtractPersonalStyle)
}