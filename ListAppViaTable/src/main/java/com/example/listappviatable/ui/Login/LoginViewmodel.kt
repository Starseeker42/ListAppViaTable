package com.example.listappviatable.ui.Login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.listappviatable.data.DataClasses.LoginUiState
import com.example.listappviatable.data.LoginRepositoryInterface
import com.example.listappviatable.ui.AuthActionException
import com.example.listappviatable.ui.SessionViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LoginViewmodel(
    private val repositoryInterface: LoginRepositoryInterface,
    val sessionViewModel: SessionViewModel
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState = _uiState.asStateFlow()

    fun login(
        benutzer: String,
        kennwort: String,
        onLoggedIn: () -> Unit
    ) {
        if (_uiState.value.isLoading) return

        _uiState.value = LoginUiState(isLoading = true)

        viewModelScope.launch {
            try {
                val result = repositoryInterface.login(benutzer, kennwort)

                if (!result.angemeldet) {
                    throw AuthActionException(
                        "Benutzername oder Kennwort falsch."
                    )
                }

                if (result.token.isBlank()) {
                    throw AuthActionException(
                        "Die API hat kein gültiges Anmeldetoken geliefert."
                    )
                }

                sessionViewModel.anmelden(
                    benutzer = result.benutzer,
                    token = result.token
                )

                _uiState.value = LoginUiState()
                onLoggedIn()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.value = LoginUiState(
                    errorMessage = if (error is AuthActionException) {
                        error.message
                    } else {
                        "Anmeldung fehlgeschlagen."
                    }
                )
            }
        }
    }

    companion object {
        fun factory(
            repositoryInterface: LoginRepositoryInterface,
            sessionViewModel: SessionViewModel
        ) = viewModelFactory {
            initializer {
                LoginViewmodel(repositoryInterface, sessionViewModel)
            }
        }
    }
}