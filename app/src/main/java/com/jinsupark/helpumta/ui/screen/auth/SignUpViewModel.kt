package com.jinsupark.helpumta.ui.screen.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jinsupark.helpumta.domain.model.auth.AgePolicy
import com.jinsupark.helpumta.domain.model.auth.AuthException
import com.jinsupark.helpumta.domain.usecase.auth.MarkAgeVerifiedUseCase
import com.jinsupark.helpumta.domain.usecase.user.SaveUserUseCase
import com.jinsupark.helpumta.domain.usecase.auth.SignUpUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SignUpViewModel @Inject constructor(
    private val signUpUseCase: SignUpUseCase,
    private val saveUserUseCase: SaveUserUseCase,
    private val markAgeVerifiedUseCase: MarkAgeVerifiedUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignUpContract.UiState())
    val uiState = _uiState.asStateFlow()

    private val _sideEffect = MutableSharedFlow<SignUpContract.SideEffect>()
    val sideEffect = _sideEffect.asSharedFlow()

    fun handleIntent(intent: SignUpContract.Intent) {
        when (intent) {
            is SignUpContract.Intent.UpdateEmail -> {
                _uiState.update { it.copy(email = intent.email, errorMessage = null) }
            }
            is SignUpContract.Intent.UpdatePassword -> {
                _uiState.update { it.copy(password = intent.password, errorMessage = null) }
            }
            is SignUpContract.Intent.UpdatePasswordConfirm -> {
                _uiState.update { it.copy(passwordConfirm = intent.passwordConfirm, errorMessage = null) }
            }
            is SignUpContract.Intent.UpdateNickname -> {
                _uiState.update { it.copy(nickname = intent.nickname, errorMessage = null) }
            }
            is SignUpContract.Intent.UpdateBirthDate -> {
                _uiState.update { it.copy(birthDate = intent.birthDate, errorMessage = null) }
            }
            SignUpContract.Intent.SubmitSignUp -> signUp()
        }
    }

    private fun signUp() {
        if (_uiState.value.isLoading) return
        val birthDate = _uiState.value.parsedBirthDate ?: return

        // 계정을 만들기 전에 막는다 — 만 14세 미만의 정보는 처음부터 받지 않는다
        if (!AgePolicy.isEligible(birthDate)) {
            _uiState.update { it.copy(errorMessage = UNDER_AGE_MESSAGE) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val state = _uiState.value
            val result = signUpUseCase(
                email = state.email.trim(),
                password = state.password,
                nickname = state.nickname.trim()
            )

            result.fold(
                onSuccess = {
                    // 기록에 실패해도 가입은 진행 — 다음 실행 때 나이 확인 화면이 다시 묻는다
                    markAgeVerifiedUseCase()
                    saveUserUseCase()
                    _uiState.update { it.copy(isLoading = false) }
                    _sideEffect.emit(SignUpContract.SideEffect.ShowToast("회원가입이 완료됐어요!"))
                    _sideEffect.emit(SignUpContract.SideEffect.NavigateToHome)
                },
                onFailure = { e ->
                    val msg = (e as? AuthException)?.error?.toMessage()
                        ?: "잠시 후 다시 시도해주세요"
                    _uiState.update { it.copy(isLoading = false, errorMessage = msg) }
                }
            )
        }
    }

    private companion object {
        const val UNDER_AGE_MESSAGE = "만 14세 미만은 보호자 동의가 필요해 지금은 가입할 수 없어요"
    }
}