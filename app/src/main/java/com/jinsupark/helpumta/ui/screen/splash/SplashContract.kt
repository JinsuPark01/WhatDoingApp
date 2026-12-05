package com.jinsupark.helpumta.ui.screen.splash

object SplashContract {
    sealed interface UiState {
        data object Loading : UiState
        data object Authenticated : UiState
        data object NeedsAgeVerification : UiState
        data object Unauthenticated : UiState
    }
}