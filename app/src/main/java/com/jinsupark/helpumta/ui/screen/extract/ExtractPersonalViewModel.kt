package com.jinsupark.helpumta.ui.screen.extract

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jinsupark.helpumta.data.util.ImageSaver
import com.jinsupark.helpumta.domain.model.extract.ExtractPersonalStyle
import com.jinsupark.helpumta.domain.model.record.MonthActivity
import com.jinsupark.helpumta.domain.usecase.extract.GetExtractPersonalStyleUseCase
import com.jinsupark.helpumta.domain.usecase.record.GetMonthActivityUseCase
import com.jinsupark.helpumta.domain.usecase.extract.SaveExtractPersonalStyleUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class ExtractPersonalViewModel @Inject constructor(
    private val getMonthActivityUseCase: GetMonthActivityUseCase,
    private val getExtractPersonalStyleUseCase: GetExtractPersonalStyleUseCase,
    private val saveExtractPersonalStyleUseCase: SaveExtractPersonalStyleUseCase,
    private val imageSaver: ImageSaver
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExtractPersonalContract.UiState())
    val uiState = _uiState.asStateFlow()

    private val _sideEffect = MutableSharedFlow<ExtractPersonalContract.SideEffect>()
    val sideEffect = _sideEffect.asSharedFlow()

    private val cache = mutableMapOf<Long, MonthActivity>()

    init {
        observeStyle()
        load(startOfMonth(System.currentTimeMillis()))
    }

    fun handleIntent(intent: ExtractPersonalContract.Intent) {
        when (intent) {
            is ExtractPersonalContract.Intent.MoveMonth -> {
                val next = addMonths(_uiState.value.monthStart, intent.offset)
                if (next > startOfMonth(System.currentTimeMillis())) return
                load(next)
            }
            is ExtractPersonalContract.Intent.UpdateStyle -> updateStyle(intent.style)
            is ExtractPersonalContract.Intent.SelectPhoto -> selectPhoto(intent.url)
            is ExtractPersonalContract.Intent.Save -> save(intent.bitmap)
            is ExtractPersonalContract.Intent.Share -> share(intent.bitmap)
        }
    }

    // 저장소가 단일 진실 소스 — 바꾸면 저장되고, 저장된 값이 흘러와 화면에 반영된다
    private fun observeStyle() {
        viewModelScope.launch {
            getExtractPersonalStyleUseCase().collect { style ->
                _uiState.update { it.copy(style = style) }
            }
        }
    }

    private fun updateStyle(style: ExtractPersonalStyle) {
        viewModelScope.launch { saveExtractPersonalStyleUseCase(style) }
    }

    private fun load(month: Long) {
        val isCurrent = month == startOfMonth(System.currentTimeMillis())

        cache[month]?.let { cached ->
            _uiState.update { it.copy(
                monthStart = month,
                isCurrentMonth = isCurrent,
                activity = cached,
                selectedPhotoUrl = cached.photos.firstOrNull(),
                isLoading = false,
                errorMessage = null
            )}
            return
        }

        _uiState.update { it.copy(
            monthStart = month,
            isCurrentMonth = isCurrent,
            activity = null,
            selectedPhotoUrl = null,
            isLoading = true,
            errorMessage = null
        )}

        viewModelScope.launch {
            val result = getMonthActivityUseCase(month)
            result.onSuccess { cache[month] = it }

            // 빠르게 달을 넘기면 늦게 온 응답이 지금 보는 달을 덮어쓸 수 있다 → 같은 달일 때만 반영
            if (_uiState.value.monthStart != month) return@launch

            result.fold(
                onSuccess = { activity ->
                    _uiState.update { it.copy(
                        isLoading = false,
                        activity = activity,
                        selectedPhotoUrl = activity.photos.firstOrNull()
                    )}
                },
                onFailure = {
                    _uiState.update { it.copy(
                        isLoading = false,
                        errorMessage = "기록을 불러오지 못했어요"
                    )}
                }
            )
        }
    }

    private fun selectPhoto(url: String) {
        val photos = _uiState.value.activity?.photos ?: return
        if (url !in photos) return
        _uiState.update { it.copy(selectedPhotoUrl = url) }
    }

    private fun save(bitmap: Bitmap) {
        if (_uiState.value.isSaving || _uiState.value.isSharing) return
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            val fileName = "helpumta_card_${System.currentTimeMillis()}"
            imageSaver.saveToGallery(bitmap, fileName).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSaving = false) }
                    _sideEffect.emit(ExtractPersonalContract.SideEffect.ShowToast("갤러리에 저장했어요!"))
                    _sideEffect.emit(ExtractPersonalContract.SideEffect.NavigateBack)
                },
                onFailure = {
                    _uiState.update { it.copy(isSaving = false) }
                    _sideEffect.emit(ExtractPersonalContract.SideEffect.ShowToast("저장에 실패했어요. 다시 시도해주세요."))
                }
            )
        }
    }

    // 공유는 화면을 닫지 않는다 — 돌아와서 다른 앱으로 또 보낼 수 있어야 한다
    private fun share(bitmap: Bitmap) {
        if (_uiState.value.isSaving || _uiState.value.isSharing) return
        _uiState.update { it.copy(isSharing = true) }

        viewModelScope.launch {
            imageSaver.saveForShare(bitmap).fold(
                onSuccess = { uri ->
                    _uiState.update { it.copy(isSharing = false) }
                    _sideEffect.emit(ExtractPersonalContract.SideEffect.ShareImage(uri))
                },
                onFailure = {
                    _uiState.update { it.copy(isSharing = false) }
                    _sideEffect.emit(ExtractPersonalContract.SideEffect.ShowToast("공유할 이미지를 만들지 못했어요"))
                }
            )
        }
    }

    private fun startOfMonth(millis: Long): Long =
        Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun addMonths(monthStart: Long, offset: Int): Long =
        Calendar.getInstance().apply {
            timeInMillis = monthStart
            add(Calendar.MONTH, offset)
        }.timeInMillis
}