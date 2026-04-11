package com.lichess.mobile.ui.game

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.lichess.mobile.auth.TokenManager
import com.lichess.mobile.data.repository.GameRepository
import com.lichess.mobile.databinding.ActivityGameBinding
import java.util.concurrent.TimeUnit

class GameActivity : AppCompatActivity() {

    companion object {
        private const val EXTRA_GAME_ID = "game_id"
        private const val EXTRA_MY_COLOR = "my_color"
        private const val EXTRA_OPPONENT_NAME = "opponent_name"
        private const val EXTRA_OPPONENT_RATING = "opponent_rating"
        private const val EXTRA_PLAYER_RATING = "player_rating"
        private const val EXTRA_IS_RATED = "is_rated"
        private const val EXTRA_VARIANT = "variant"
        private const val EXTRA_SPEED = "speed"
        private const val EXTRA_INITIAL_TIME_MS = "initial_time_ms"

        fun newIntent(
            context: Context,
            gameId: String,
            myColor: String = "white",
            opponentName: String = "Opponent",
            opponentRating: Int? = null,
            playerRating: Int? = null,
            isRated: Boolean = false,
            variant: String = "Standard",
            speed: String = "blitz",
            initialTimeMs: Long = 300000
        ) = Intent(context, GameActivity::class.java).apply {
            putExtra(EXTRA_GAME_ID, gameId)
            putExtra(EXTRA_MY_COLOR, myColor)
            putExtra(EXTRA_OPPONENT_NAME, opponentName)
            opponentRating?.let { putExtra(EXTRA_OPPONENT_RATING, it) }
            playerRating?.let { putExtra(EXTRA_PLAYER_RATING, it) }
            putExtra(EXTRA_IS_RATED, isRated)
            putExtra(EXTRA_VARIANT, variant)
            putExtra(EXTRA_SPEED, speed)
            putExtra(EXTRA_INITIAL_TIME_MS, initialTimeMs)
        }
    }

    private lateinit var binding: ActivityGameBinding
    private lateinit var viewModel: GameViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val tokenManager = TokenManager(this)
        val repository = GameRepository(tokenManager)
        viewModel = ViewModelProvider(
            this,
            GameViewModelFactory(repository)
        )[GameViewModel::class.java]

        val gameId = intent.getStringExtra(EXTRA_GAME_ID) ?: run { finish(); return }
        val myColor = intent.getStringExtra(EXTRA_MY_COLOR) ?: "white"
        val opponentName = intent.getStringExtra(EXTRA_OPPONENT_NAME) ?: "Opponent"
        val opponentRating = if (intent.hasExtra(EXTRA_OPPONENT_RATING)) intent.getIntExtra(EXTRA_OPPONENT_RATING, 0) else null
        val playerRating = if (intent.hasExtra(EXTRA_PLAYER_RATING)) intent.getIntExtra(EXTRA_PLAYER_RATING, 0) else null
        val isRated = intent.getBooleanExtra(EXTRA_IS_RATED, false)
        val variant = intent.getStringExtra(EXTRA_VARIANT) ?: "Standard"
        val speed = intent.getStringExtra(EXTRA_SPEED) ?: "blitz"
        val initialTimeMs = intent.getLongExtra(EXTRA_INITIAL_TIME_MS, 300000L)

        setupToolbar(myColor, opponentName)
        setupBoard(myColor)
        setupButtons()
        setupChat()

        viewModel.initGame(gameId, myColor, opponentName, opponentRating, playerRating, isRated, variant, speed, initialTimeMs)
        observeGameState()
    }

    private fun setupToolbar(myColor: String, opponentName: String) {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { showLeaveDialog() }
    }

    private fun setupBoard(myColor: String) {
        binding.chessBoardView.isFlipped = myColor == "black"
        binding.chessBoardView.onMoveListener = object : ChessBoardView.OnMoveListener {
            override fun onMove(from: String, to: String) {
                val state = viewModel.uiState.value
                if (state?.isMyTurn == true && state.status == "started") {
                    viewModel.makeMove(from, to)
                }
            }
        }
    }

    private fun setupButtons() {
        binding.btnResign.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Resign Game")
                .setMessage("Are you sure you want to resign?")
                .setPositiveButton("Resign") { _, _ -> viewModel.resign() }
                .setNegativeButton("Cancel", null)
                .show()
        }

        binding.btnAbort.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Abort Game")
                .setMessage("Abort this game?")
                .setPositiveButton("Abort") { _, _ -> viewModel.abort() }
                .setNegativeButton("Cancel", null)
                .show()
        }

        binding.btnFlipBoard.setOnClickListener {
            binding.chessBoardView.isFlipped = !binding.chessBoardView.isFlipped
            binding.chessBoardView.invalidate()
        }
    }

    private fun setupChat() {
        binding.btnSendChat.setOnClickListener {
            val msg = binding.etChatInput.text.toString().trim()
            if (msg.isNotEmpty()) {
                viewModel.sendChatMessage(msg)
                binding.etChatInput.text?.clear()
            }
        }
    }

    private fun observeGameState() {
        viewModel.uiState.observe(this) { state ->
            // Update board
            binding.chessBoardView.setPosition(state.fen)
            state.lastMove?.let { binding.chessBoardView.setLastMove(it.first, it.second) }
            binding.chessBoardView.isInteractive = state.isMyTurn && state.status == "started"

            // Update clocks
            updateClock(state.whiteTimeMs, state.myColor == "white", state.isMyTurn && state.myColor == "white")
            updateClock(state.blackTimeMs, state.myColor == "black", state.isMyTurn && state.myColor == "black")

            // Update turn indicator
            binding.tvTurnIndicator.text = when {
                state.status != "started" && state.status != "created" -> getResultText(state)
                state.isMyTurn -> "Your turn"
                else -> "${state.opponentName}'s turn"
            }

            // Update player info
            val myRatingStr = state.playerRating?.let { " ($it)" } ?: ""
            val oppRatingStr = state.opponentRating?.let { " ($it)" } ?: ""
            if (state.myColor == "white") {
                binding.tvPlayerWhite.text = "You$myRatingStr"
                binding.tvPlayerBlack.text = "${state.opponentName}$oppRatingStr"
            } else {
                binding.tvPlayerWhite.text = "${state.opponentName}$oppRatingStr"
                binding.tvPlayerBlack.text = "You$myRatingStr"
            }

            // Game status
            if (state.status != "started" && state.status != "created") {
                binding.btnResign.visibility = View.GONE
                binding.btnAbort.visibility = View.GONE
                binding.tvGameResult.visibility = View.VISIBLE
                binding.tvGameResult.text = getResultText(state)
            }

            // Error handling
            state.error?.let {
                binding.tvError.text = it
                binding.tvError.visibility = View.VISIBLE
                viewModel.clearError()
            }
        }
    }

    private fun updateClock(timeMs: Long, isMyColor: Boolean, isActive: Boolean) {
        val minutes = TimeUnit.MILLISECONDS.toMinutes(timeMs)
        val seconds = TimeUnit.MILLISECONDS.toSeconds(timeMs) % 60
        val timeStr = String.format("%d:%02d", minutes, seconds)

        if (isMyColor) {
            binding.tvMyTime.text = timeStr
            binding.tvMyTime.setTextColor(if (isActive) getColor(android.R.color.holo_green_light) else getColor(android.R.color.white))
        } else {
            binding.tvOpponentTime.text = timeStr
            binding.tvOpponentTime.setTextColor(if (isActive) getColor(android.R.color.holo_green_light) else getColor(android.R.color.white))
        }
    }

    private fun getResultText(state: GameUiState): String {
        return when {
            state.winner == state.myColor -> "You won! 🎉"
            state.winner != null -> "You lost"
            state.status == "draw" -> "Draw"
            state.status == "stalemate" -> "Stalemate"
            state.status == "aborted" -> "Game aborted"
            state.status == "resign" -> if (state.winner == state.myColor) "Opponent resigned" else "You resigned"
            state.status == "outoftime" -> "Time out"
            state.status == "checkmate" -> if (state.winner == state.myColor) "Checkmate - You win!" else "Checkmate - You lose"
            else -> state.status.replaceFirstChar { it.uppercase() }
        }
    }

    private fun showLeaveDialog() {
        val state = viewModel.uiState.value
        if (state?.status == "started") {
            AlertDialog.Builder(this)
                .setTitle("Leave Game")
                .setMessage("Do you want to resign this game?")
                .setPositiveButton("Resign & Leave") { _, _ ->
                    viewModel.resign()
                    finish()
                }
                .setNegativeButton("Stay", null)
                .setNeutralButton("Leave Without Resigning") { _, _ -> finish() }
                .show()
        } else {
            finish()
        }
    }

    override fun onBackPressed() {
        showLeaveDialog()
    }
}

class GameViewModelFactory(private val repository: GameRepository) :
    ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(GameViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return GameViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
