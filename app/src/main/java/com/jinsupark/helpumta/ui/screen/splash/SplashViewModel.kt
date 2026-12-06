package com.jinsupark.helpumta.ui.screen.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jinsupark.helpumta.domain.usecase.auth.CheckAgeVerifiedUseCase
import com.jinsupark.helpumta.domain.usecase.auth.CheckAuthStateUseCase
import com.jinsupark.helpumta.domain.usecase.user.SaveUserUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val checkAuthStateUseCase: CheckAuthStateUseCase,
    private val checkAgeVerifiedUseCase: CheckAgeVerifiedUseCase,
    private val saveUserUseCase: SaveUserUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<SplashContract.UiState>(SplashContract.UiState.Loading)
    val uiState = _uiState.asStateFlow()

    init {
        checkAuthState()
    }

    private fun checkAuthState() {
        if (!checkAuthStateUseCase()) {
            _uiState.value = SplashContract.UiState.Unauthenticated
            return
        }

        viewModelScope.launch {
            // 로그인 화면을 거치지 않는 경우(기존 사용자, 확인 화면에서 앱을 끈 사용자)를 여기서 잡는다.
            // 조회 실패는 막지 않는다 — 오프라인이라고 앱을 못 쓰게 하진 않고, 다음 실행 때 다시 확인한다
            val verified = checkAgeVerifiedUseCase().getOrDefault(true)
            if (!verified) {
                // 확인 전에는 users 문서를 만들지 않는다 — 만 14세 미만이면 계정째 지워야 해서
                _uiState.value = SplashContract.UiState.NeedsAgeVerification
                return@launch
            }

            saveUserUseCase()   // 기존 사용자 users 문서 없으면 생성
            _uiState.value = SplashContract.UiState.Authenticated
        }
    }
}