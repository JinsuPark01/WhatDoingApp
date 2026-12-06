package com.jinsupark.helpumta.ui.screen.extract

import android.graphics.Bitmap
import android.net.Uri
import com.jinsupark.helpumta.domain.model.extract.ExtractPersonalStyle
import com.jinsupark.helpumta.domain.model.record.MonthActivity

object ExtractPersonalContract {

    data class UiState(
        val monthStart: Long = 0L,
        val isCurrentMonth: Boolean = true,
        val activity: MonthActivity? = null,
        val selectedPhotoUrl: String? = null,   // 달을 바꾸면 그 달의 최근 사진으로 초기화
        val style: ExtractPersonalStyle = ExtractPersonalStyle(),
        val isLoading: Boolean = false,
        val isSaving: Boolean = false,
        val isSharing: Boolean = false,
        val errorMessage: String? = null
    )

    sealed interface Intent {
        data class MoveMonth(val offset: Int) : Intent
        data class UpdateStyle(val style: ExtractPersonalStyle) : Intent
        data class SelectPhoto(val url: String) : Intent
        data class Save(val bitmap: Bitmap) : Intent
        data class Share(val bitmap: Bitmap) : Intent
    }

    sealed interface SideEffect {
        data class ShowToast(val message: String) : SideEffect
        data class ShareImage(val uri: Uri) : SideEffect
        data object NavigateBack : SideEffect
    }
}