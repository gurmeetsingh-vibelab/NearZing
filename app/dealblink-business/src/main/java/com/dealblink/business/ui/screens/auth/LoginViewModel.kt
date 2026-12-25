package com.dealblink.business.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealblink.shared.core.config.AppConfig
import com.dealblink.shared.core.data.model.UserType
import com.dealblink.shared.core.error.userFacingMessage
import com.dealblink.shared.firebase.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null,
    val resetPasswordLoading: Boolean = false,
    val resetPasswordError: String? = null,
    val resetPasswordSent: Boolean = false
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearResetPasswordState() {
        _uiState.update {
            it.copy(
                resetPasswordLoading = false,
                resetPasswordError = null,
                resetPasswordSent = false
            )
        }
    }

    fun clearResetPasswordError() {
        _uiState.update { it.copy(resetPasswordError = null) }
    }

    fun login(email: String, password: String) {
        val trimmedEmail = email.trim()
        if (!EMAIL_REGEX.matches(trimmedEmail)) {
            _uiState.update {
                it.copy(errorMessage = "Please enter a valid email address.")
            }
            return
        }
        if (password.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Please enter your password.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            authRepository.signIn(trimmedEmail, password)
                .onSuccess { user ->
                    if (user.userType == UserType.BUSINESS) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isSuccess = true
                            )
                        }
                    } else {
                        authRepository.signOut()
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "This email is linked to a customer account. Please use the ${AppConfig.APP_BRAND_NAME} Customer app or sign in with a different email."
                            )
                        }
                    }
                }
                .onFailure { exception ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = exception.userFacingMessage(
                                "Sign-in is temporarily unavailable. Please try again."
                            )
                        )
                    }
                }
        }
    }

    fun resetPassword(email: String) {
        val trimmedEmail = email.trim()
        if (!EMAIL_REGEX.matches(trimmedEmail)) {
            _uiState.update {
                it.copy(
                    resetPasswordLoading = false,
                    resetPasswordSent = false,
                    resetPasswordError = "Please enter a valid email address."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    resetPasswordLoading = true,
                    resetPasswordError = null,
                    resetPasswordSent = false
                )
            }
            authRepository.resetPassword(trimmedEmail)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            resetPasswordLoading = false,
                            resetPasswordError = null,
                            resetPasswordSent = true
                        )
                    }
                }
                .onFailure { exception ->
                    _uiState.update {
                        it.copy(
                            resetPasswordLoading = false,
                            resetPasswordSent = false,
                            resetPasswordError = exception.userFacingMessage(
                                "We couldn't send the reset email right now. Please try again."
                            )
                        )
                    }
                }
        }
    }

    private companion object {
        val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}
