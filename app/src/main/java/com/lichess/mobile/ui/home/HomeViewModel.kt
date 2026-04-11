package com.lichess.mobile.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lichess.mobile.data.model.*
import com.lichess.mobile.data.repository.GameRepository
import kotlinx.coroutines.launch

data class HomeUiState(
    val user: LichessUser? = null,
    val ongoingGames: List<GameInfo> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val newGameId: String? = null,
    val newGameColor: String? = null
)

class HomeViewModel(private val repository: GameRepository) : ViewModel() {

    private val _uiState = MutableLiveData(HomeUiState(isLoading = true))
    val uiState: LiveData<HomeUiState> = _uiState

    init {
        loadProfile()
    }

    fun loadProfile() {
        viewModelScope.launch {
            _uiState.value = _uiState.value?.copy(isLoading = true, error = null)
            repository.getAccount()
                .onSuccess { user ->
                    _uiState.value = _uiState.value?.copy(user = user, isLoading = false)
                }
                .onFailure { e ->
                    _uiState.value = _uiState.value?.copy(
                        error = "Failed to load profile: ${e.message}",
                        isLoading = false
                    )
                }
        }
    }

    fun playVsAi(level: Int, preset: TimeControlPreset, color: String, variant: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value?.copy(isLoading = true, error = null)
            repository.challengeAi(level, preset.time, preset.increment, color, variant)
                .onSuccess { gameId ->
                    _uiState.value = _uiState.value?.copy(
                        newGameId = gameId,
                        newGameColor = color,
                        isLoading = false
                    )
                }
                .onFailure { e ->
                    _uiState.value = _uiState.value?.copy(
                        error = "Failed to start game: ${e.message}",
                        isLoading = false
                    )
                }
        }
    }

    fun playVsPlayer(username: String, rated: Boolean, preset: TimeControlPreset, color: String, variant: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value?.copy(isLoading = true, error = null)
            repository.challengeUser(username, rated, preset.time, preset.increment, color, variant)
                .onSuccess { challengeId ->
                    _uiState.value = _uiState.value?.copy(
                        newGameId = challengeId,
                        newGameColor = color,
                        isLoading = false
                    )
                }
                .onFailure { e ->
                    _uiState.value = _uiState.value?.copy(
                        error = "Failed to challenge: ${e.message}",
                        isLoading = false
                    )
                }
        }
    }

    fun clearNewGame() {
        _uiState.value = _uiState.value?.copy(newGameId = null, newGameColor = null)
    }

    fun clearError() {
        _uiState.value = _uiState.value?.copy(error = null)
    }
}
