package com.dealblink.business.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealblink.shared.core.data.model.User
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

data class RegisterUiState(
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun register(name: String, email: String, phone: String, password: String) {
        val trimmedName = name.trim()
        val trimmedEmail = email.trim()
        val trimmedPhone = phone.trim()

        val validationError = when {
            trimmedName.length < 2 -> "Please enter your name (at least 2 characters)."
            !EMAIL_REGEX.matches(trimmedEmail) -> "Please enter a valid email address."
            !PHONE_REGEX.matches(trimmedPhone) -> "Please enter a valid phone number."
            password.length < 6 -> "Password must be at least 6 characters."
            else -> null
        }

        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val user = User(
                name = trimmedName,
                email = trimmedEmail,
                phone = trimmedPhone,
                userType = UserType.BUSINESS
            )

            authRepository.signUp(trimmedEmail, password, user)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSuccess = true
                        )
                    }
                }
                .onFailure { exception ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = exception.userFacingMessage(
                                "Your account could not be created right now. Please try again."
                            )
                        )
                    }
                }
        }
    }

    private companion object {
        val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        val PHONE_REGEX = Regex("^[+]?[0-9\\s\\-()]{7,18}$")
    }
}
