package com.jinsupark.helpumta.ui.screen.extract

import android.graphics.Bitmap
import android.net.Uri
import com.jinsupark.helpumta.domain.model.extract.ExtractSlot
import com.jinsupark.helpumta.domain.model.extract.ExtractStyle

object ExtractContract {

    data class UiState(
        val slots: List<ExtractSlot> = emptyList(),   // 이 순서대로 그려지고 저장된다
        val groupName: String = "",                   // 못 불러오면 빈 문자열 → 날짜만 표시
        val selectedDate: Long = 0L,
        val style: ExtractStyle = ExtractStyle(),
        val isLoading: Boolean = false,
        val isSaving: Boolean = false,
        val isSharing: Boolean = false,
        val errorMessage: String? = null
    )

    sealed interface Intent {
        data class Load(val groupId: String, val dateMillis: Long) : Intent
        data class UpdateStyle(val style: ExtractStyle) : Intent
        data class UpdateSlotOrder(val slots: List<ExtractSlot>) : Intent
        data class Save(val bitmap: Bitmap) : Intent
        data class Share(val bitmap: Bitmap) : Intent
    }

    sealed interface SideEffect {
        data class ShowToast(val message: String) : SideEffect
        data class ShareImage(val uri: Uri) : SideEffect
        data object NavigateBack : SideEffect
    }
}