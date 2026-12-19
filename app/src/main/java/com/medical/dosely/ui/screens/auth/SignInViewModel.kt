package com.medical.dosely.ui.Screens.ViewModels

import android.util.Log
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medical.dosely.data.repository.AuthRepository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Declare all data variables & its default state used in the SignIn screen
data class SignInUiState(
    val email : String = "",
    val password : String = "",
    val rememberMe : Boolean = false,
    val isLoading : Boolean = false,
    val emailError: String ? = null,
    val passwordError : String ? = null,
    val errorMessage : String? = null,
    val isSuccess : Boolean = false
)

class SignInViewModel(private val repository: AuthRepository = AuthRepository()) : ViewModel() {
    // Modifiable ui STATE, changes state when user inputs
    private val _uiState = MutableStateFlow(SignInUiState())
    // EXPOSE STATE to the ui, notices (not change) the state changes
    val uiState: StateFlow<SignInUiState> = _uiState

    // How _uiState (Modifiable State) updates when there's changes
    fun onEmailChange(value : String) = _uiState.update { it.copy(email = value, emailError = null, passwordError = null, errorMessage = null) }
    fun onPasswordChange(value : String) = _uiState.update { it.copy(password = value, emailError = null, passwordError = null, errorMessage = null) }
    fun onRememberMeChange(value: Boolean) = _uiState.update { it.copy(rememberMe = value) }

    // When SignIn Button is clicked
    fun signIn() {
        // checks if run
        Log.d("SignIn", "signIn() called")

        if (_uiState.value.isLoading) return // disables button
        val state = _uiState.value // gets current state (info entered)

        // check input locally
        val emailError = when {
            state.email.isBlank() -> "Email is required"
            !Patterns.EMAIL_ADDRESS.matcher(state.email).matches() -> "Enter a valid email"
            else -> null
        }

        val passwordError = if (state.password.isBlank()) {
            "Password is required"
        } else null

        // changes error state
        if (emailError != null || passwordError != null) {
            _uiState.update {
                it.copy(
                    emailError = emailError,
                    passwordError = passwordError)
            }
            return
        }

        // changes UI state into "loading" state
        _uiState.update {
            it.copy(
                isLoading = true,
                emailError = null,
                errorMessage = null,
                passwordError = null,
            )
        }

        // create coroutine (so ui don't freeze, more like pause)
        viewModelScope.launch {
            // sends inputed data to supabase (login request)
            repository.signIn(state.email, state.password)
                .onSuccess {
                    Log.d("SignIn", "Success")

                    // if login request's successful
                    _uiState.update { it.copy(
                        isLoading = false,
                        isSuccess = true) }
                    // NEXT UPDATE: navigate to home
                }
                .onFailure { e ->
                    Log.d("SignIn", "Failed: ${e::class.simpleName} - ${e.message}", e)

                    val msg = e.message.orEmpty()
                    _uiState.update {
                        when {
                            msg.contains("Invalid login credentials", ignoreCase = true) ->
                                it.copy(
                                    isLoading = false,
                                    emailError = "Incorrect email or password",
                                    passwordError = "Incorrect email or password"
                                )

                            msg.contains("Email not confirmed", ignoreCase = true) ->
                                it.copy(
                                    isLoading = false,
                                    emailError = "Please confirm your email first"
                                )

                            else ->
                                it.copy(
                                    isLoading = false,
                                    errorMessage = "Sign in failed. Check your connection and try again."
                                )
                        }
                    }
                }
        }
    }
}