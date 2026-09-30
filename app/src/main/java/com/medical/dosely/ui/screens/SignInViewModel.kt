package com.medical.dosely.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medical.dosely.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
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
    val errorMessage : String? = null
)

class SignInViewModel : ViewModel() {
    // Modifiable ui STATE, changes state when user inputs
    private val _uiState = MutableStateFlow(SignInUiState())
    // EXPOSE STATE to the ui, notices (not change) the state changes
    val uiState: StateFlow<SignInUiState> = _uiState

    // How _uiState (Modifiable State) updates when there's changes
    fun onEmailChange(value : String) = _uiState.update { it.copy(email = value) }
    fun onPasswordChange(value : String) = _uiState.update { it.copy(password = value) }
    fun onRememberMeChange(value: Boolean) = _uiState.update { it.copy(rememberMe = value) }

    // When SignIn Button is clicked
    fun signIn() {
        val state = _uiState.value // gets current state (info entered)
        // changes UI state into "loading" state
        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null
            )
        }

        // create coroutine (so ui don't freeze, more like pause)
        viewModelScope.launch {
            try {
                // sends inputed data to supabase (login request)
                SupabaseClientProvider.client.auth.signInWith(Email) {
                    email = state.email
                    password = state.password
                }

                // if login request's successful
                _uiState.update { it.copy(isLoading = false) }
                // NEXT UPDATE: Navigate to home screen once successful
            } catch (e : Exception) {
                _uiState.update { it.copy(
                    isLoading = false,
                    errorMessage = "Sign in failed: ${e.message}"
                ) }
            }
        }
    }
}