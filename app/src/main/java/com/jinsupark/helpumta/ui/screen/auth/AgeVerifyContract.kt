package com.jinsupark.helpumta.ui.screen.auth

import com.jinsupark.helpumta.domain.model.auth.BirthDate

object AgeVerifyContract {

    data class UiState(
        val birthDate: String = "",
        val isLoading: Boolean = false,
        val errorMessage: String? = null
    ) {
        val parsedBirthDate: BirthDate?
            get() = BirthDate.parse(birthDate)

        val isSubmitEnabled: Boolean
            get() = parsedBirthDate != null
    }

    sealed interface Intent {
        data class UpdateBirthDate(val birthDate: String) : Intent
        data object Submit : Intent
        data object Logout : Intent
    }

    sealed interface SideEffect {
        data object NavigateToHome : SideEffect
        data class NavigateToLogin(val message: String?) : SideEffect
    }
}