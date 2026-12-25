package com.dealblink.customer.ui.screens.auth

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

    fun register(name: String, email: String, phone: String, password: String) {
        val cleanEmail = email.trim()
        val cleanPhone = phone.trim()
        val digitsCount = cleanPhone.count { it.isDigit() }
        val at = cleanEmail.indexOf('@')
        val dot = cleanEmail.lastIndexOf('.')

        val validationError = when {
            name.trim().length < 2 -> "Please enter your full name."
            at <= 0 || dot <= at + 1 || dot >= cleanEmail.lastIndex || cleanEmail.contains(' ') ->
                "Please enter a valid email address."
            digitsCount < 7 -> "Please enter a valid phone number."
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
                name = name.trim(),
                email = cleanEmail,
                phone = cleanPhone,
                userType = UserType.CUSTOMER
            )

            authRepository.signUp(cleanEmail, password, user)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, isSuccess = true) }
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

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
