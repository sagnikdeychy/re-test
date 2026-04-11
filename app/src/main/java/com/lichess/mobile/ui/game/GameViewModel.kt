package com.lichess.mobile.ui.game

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lichess.mobile.data.model.GameStateEvent
import com.lichess.mobile.data.repository.GameRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

data class GameUiState(
    val gameId: String = "",
    val fen: String = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
    val lastMove: Pair<String, String>? = null,
    val myColor: String = "white",
    val isMyTurn: Boolean = false,
    val whiteTimeMs: Long = 0,
    val blackTimeMs: Long = 0,
    val status: String = "started",
    val winner: String? = null,
    val opponentName: String = "Opponent",
    val opponentRating: Int? = null,
    val playerRating: Int? = null,
    val isRated: Boolean = false,
    val variant: String = "Standard",
    val speed: String = "",
    val chatMessages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

data class ChatMessage(
    val username: String,
    val text: String,
    val room: String = "player"
)

class GameViewModel(private val repository: GameRepository) : ViewModel() {

    private val TAG = "GameViewModel"

    private val _uiState = MutableLiveData(GameUiState())
    val uiState: LiveData<GameUiState> = _uiState

    private var streamJob: Job? = null

    fun initGame(
        gameId: String,
        myColor: String,
        opponentName: String,
        opponentRating: Int?,
        playerRating: Int?,
        isRated: Boolean,
        variant: String,
        speed: String,
        initialTimeMs: Long
    ) {
        _uiState.value = GameUiState(
            gameId = gameId,
            myColor = myColor,
            isMyTurn = myColor == "white",
            opponentName = opponentName,
            opponentRating = opponentRating,
            playerRating = playerRating,
            isRated = isRated,
            variant = variant,
            speed = speed,
            whiteTimeMs = initialTimeMs,
            blackTimeMs = initialTimeMs
        )
        startStreaming(gameId)
    }

    private fun startStreaming(gameId: String) {
        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            try {
                repository.streamGameEvents(gameId).collect { event ->
                    handleGameEvent(event)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Streaming error", e)
                _uiState.value = _uiState.value?.copy(error = "Connection lost: ${e.message}")
            }
        }
    }

    private fun handleGameEvent(event: GameStateEvent) {
        val current = _uiState.value ?: return
        when (event.type) {
            "gameFull" -> {
                val state = event.state ?: return
                val moves = state.moves.trim()
                val moveCount = if (moves.isEmpty()) 0 else moves.split(" ").size
                val isWhiteTurn = moveCount % 2 == 0

                _uiState.postValue(
                    current.copy(
                        fen = reconstructFen(moves),
                        lastMove = extractLastMove(moves),
                        isMyTurn = (current.myColor == "white") == isWhiteTurn,
                        whiteTimeMs = state.wtime,
                        blackTimeMs = state.btime,
                        status = state.status,
                        winner = state.winner
                    )
                )
            }

            "gameState" -> {
                val moves = event.moves?.trim() ?: return
                val moveCount = if (moves.isEmpty()) 0 else moves.split(" ").size
                val isWhiteTurn = moveCount % 2 == 0

                _uiState.postValue(
                    current.copy(
                        fen = reconstructFen(moves),
                        lastMove = extractLastMove(moves),
                        isMyTurn = (current.myColor == "white") == isWhiteTurn,
                        whiteTimeMs = event.wtime ?: current.whiteTimeMs,
                        blackTimeMs = event.btime ?: current.blackTimeMs,
                        status = event.status ?: current.status,
                        winner = event.winner ?: current.winner
                    )
                )
            }

            "chatLine" -> {
                val username = event.username ?: return
                val text = event.text ?: return
                if (username == "lichess") return
                val newMsg = ChatMessage(username, text, event.room ?: "player")
                _uiState.postValue(
                    current.copy(chatMessages = current.chatMessages + newMsg)
                )
            }
        }
    }

    fun makeMove(from: String, to: String, promotion: String = "") {
        val gameId = _uiState.value?.gameId ?: return
        val moveStr = "$from$to$promotion"

        viewModelScope.launch {
            val result = repository.makeMove(gameId, moveStr)
            result.onFailure { e ->
                Log.e(TAG, "Move error", e)
                _uiState.postValue(_uiState.value?.copy(error = "Invalid move"))
            }
        }
    }

    fun resign() {
        val gameId = _uiState.value?.gameId ?: return
        viewModelScope.launch {
            repository.resignGame(gameId)
        }
    }

    fun abort() {
        val gameId = _uiState.value?.gameId ?: return
        viewModelScope.launch {
            repository.abortGame(gameId)
        }
    }

    fun sendChatMessage(message: String) {
        val gameId = _uiState.value?.gameId ?: return
        viewModelScope.launch {
            repository.sendChatMessage(gameId, message)
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value?.copy(error = null)
    }

    // Simplified FEN reconstruction from move list
    // In production, use a proper chess library like bhlangonijr/chesslib
    private fun reconstructFen(moves: String): String {
        if (moves.isBlank()) {
            return "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
        }
        // Return a placeholder - in real app, use chess engine
        return "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
    }

    private fun extractLastMove(moves: String): Pair<String, String>? {
        if (moves.isBlank()) return null
        val moveList = moves.split(" ")
        val last = moveList.lastOrNull() ?: return null
        if (last.length < 4) return null
        return Pair(last.substring(0, 2), last.substring(2, 4))
    }

    override fun onCleared() {
        super.onCleared()
        streamJob?.cancel()
    }
}
