package com.jinsupark.helpumta.ui.screen.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jinsupark.helpumta.domain.model.auth.AgePolicy
import com.jinsupark.helpumta.domain.usecase.auth.LogoutUseCase
import com.jinsupark.helpumta.domain.usecase.auth.MarkAgeVerifiedUseCase
import com.jinsupark.helpumta.domain.usecase.user.SaveUserUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AgeVerifyViewModel @Inject constructor(
    private val markAgeVerifiedUseCase: MarkAgeVerifiedUseCase,
    private val saveUserUseCase: SaveUserUseCase,
    private val logoutUseCase: LogoutUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AgeVerifyContract.UiState())
    val uiState = _uiState.asStateFlow()

    private val _sideEffect = MutableSharedFlow<AgeVerifyContract.SideEffect>()
    val sideEffect = _sideEffect.asSharedFlow()

    fun handleIntent(intent: AgeVerifyContract.Intent) {
        when (intent) {
            is AgeVerifyContract.Intent.UpdateBirthDate -> {
                _uiState.update { it.copy(birthDate = intent.birthDate, errorMessage = null) }
            }
            AgeVerifyContract.Intent.Submit -> submit()
            AgeVerifyContract.Intent.Logout -> logout()
        }
    }

    private fun submit() {
        if (_uiState.value.isLoading) return
        val birthDate = _uiState.value.parsedBirthDate ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            if (AgePolicy.isEligible(birthDate)) pass() else reject()
        }
    }

    private suspend fun pass() {
        if (markAgeVerifiedUseCase().isFailure) {
            _uiState.update { it.copy(isLoading = false, errorMessage = "잠시 후 다시 시도해주세요") }
            return
        }
        saveUserUseCase()
        _sideEffect.emit(AgeVerifyContract.SideEffect.NavigateToHome)
    }

    // 계정은 지우지 않는다 — 날짜를 잘못 넣은 기존 사용자가 기록을 잃으면 안 된다.
    // 확인 기록이 없는 채로 로그아웃되니 다시 로그인하면 이 화면으로 돌아온다.
    private suspend fun reject() {
        logoutUseCase()
        _sideEffect.emit(AgeVerifyContract.SideEffect.NavigateToLogin(UNDER_AGE_MESSAGE))
    }

    private fun logout() {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            logoutUseCase()
            _sideEffect.emit(AgeVerifyContract.SideEffect.NavigateToLogin(null))
        }
    }

    private companion object {
        const val UNDER_AGE_MESSAGE = "만 14세 미만은 보호자 동의가 필요해 지금은 이용할 수 없어요"
    }
}