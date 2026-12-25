package com.dealblink.customer.ui.screens.auth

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

    fun login(email: String, password: String) {
        val cleanEmail = email.trim()
        if (!isValidEmail(cleanEmail)) {
            _uiState.update {
                it.copy(errorMessage = "Please enter a valid email address.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null)
            }

            authRepository.signIn(cleanEmail, password)
                .onSuccess { user ->
                    if (user.userType == UserType.CUSTOMER) {
                        _uiState.update { it.copy(isLoading = false, isSuccess = true) }
                    } else {
                        authRepository.signOut()
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "This email is linked to a business account. Please use the ${AppConfig.PARTNER_BRAND_NAME} app or sign in with a different email."
                            )
                        }
                    }
                }
                .onFailure { exception ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = exception.userFacingMessage(
                                "Sign-in is temporarily unavailable. Please check your details and try again."
                            )
                        )
                    }
                }
        }
    }

    fun resetPassword(email: String) {
        val cleanEmail = email.trim()
        if (!isValidEmail(cleanEmail)) {
            _uiState.update {
                it.copy(
                    resetPasswordLoading = false,
                    resetPasswordError = "Please enter a valid email address.",
                    resetPasswordSent = false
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
            authRepository.resetPassword(cleanEmail)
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
                            resetPasswordError = exception.userFacingMessage(
                                "The password reset email could not be sent. Please try again."
                            ),
                            resetPasswordSent = false
                        )
                    }
                }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearResetPasswordError() {
        _uiState.update { it.copy(resetPasswordError = null) }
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

    private fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        val at = trimmed.indexOf('@')
        val dot = trimmed.lastIndexOf('.')
        return at > 0 && dot > at + 1 && dot < trimmed.lastIndex && !trimmed.contains(' ')
    }
}
