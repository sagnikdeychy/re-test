package com.lichess.mobile.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.lichess.mobile.auth.TokenManager
import com.lichess.mobile.data.model.GameVariant
import com.lichess.mobile.data.model.TimeControlPreset
import com.lichess.mobile.data.repository.GameRepository
import com.lichess.mobile.databinding.FragmentHomeBinding
import com.lichess.mobile.ui.game.GameActivity

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: HomeViewModel

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tokenManager = TokenManager(requireContext())
        val repository = GameRepository(tokenManager)
        viewModel = ViewModelProvider(
            this,
            HomeViewModelFactory(repository)
        )[HomeViewModel::class.java]

        setupButtons()
        observeState()
    }

    private fun setupButtons() {
        binding.btnPlayAi.setOnClickListener { showPlayAiDialog() }
        binding.btnPlayOnline.setOnClickListener { showPlayOnlineDialog() }
        binding.btnRefresh.setOnClickListener { viewModel.loadProfile() }
    }

    private fun showPlayAiDialog() {
        val builder = AlertDialog.Builder(requireContext())
        val dialogView = layoutInflater.inflate(com.lichess.mobile.R.layout.dialog_play_ai, null)
        builder.setView(dialogView)
        builder.setTitle("Play vs Computer")

        val spinnerLevel = dialogView.findViewById<android.widget.Spinner>(com.lichess.mobile.R.id.spinnerAiLevel)
        val spinnerTime = dialogView.findViewById<android.widget.Spinner>(com.lichess.mobile.R.id.spinnerTimeControl)
        val spinnerColor = dialogView.findViewById<android.widget.Spinner>(com.lichess.mobile.R.id.spinnerColor)
        val spinnerVariant = dialogView.findViewById<android.widget.Spinner>(com.lichess.mobile.R.id.spinnerVariant)

        ArrayAdapter.createFromResource(
            requireContext(),
            com.lichess.mobile.R.array.ai_levels,
            android.R.layout.simple_spinner_item
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); spinnerLevel.adapter = it }

        val presets = TimeControlPreset.values()
        ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, presets.map { it.displayName }).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerTime.adapter = it
        }
        spinnerTime.setSelection(4) // Default 5+0

        ArrayAdapter.createFromResource(
            requireContext(),
            com.lichess.mobile.R.array.color_options,
            android.R.layout.simple_spinner_item
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); spinnerColor.adapter = it }

        val variants = GameVariant.values()
        ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, variants.map { it.displayName }).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerVariant.adapter = it
        }

        builder.setPositiveButton("Play") { _, _ ->
            val level = spinnerLevel.selectedItemPosition + 1
            val preset = presets[spinnerTime.selectedItemPosition]
            val color = when (spinnerColor.selectedItemPosition) {
                0 -> "white"
                1 -> "black"
                else -> "random"
            }
            val variant = variants[spinnerVariant.selectedItemPosition].key
            viewModel.playVsAi(level, preset, color, variant)
        }
        builder.setNegativeButton("Cancel", null)
        builder.show()
    }

    private fun showPlayOnlineDialog() {
        val builder = AlertDialog.Builder(requireContext())
        val dialogView = layoutInflater.inflate(com.lichess.mobile.R.layout.dialog_play_online, null)
        builder.setView(dialogView)
        builder.setTitle("Challenge a Player")

        val etUsername = dialogView.findViewById<android.widget.EditText>(com.lichess.mobile.R.id.etUsername)
        val spinnerTime = dialogView.findViewById<android.widget.Spinner>(com.lichess.mobile.R.id.spinnerTimeControl)
        val spinnerColor = dialogView.findViewById<android.widget.Spinner>(com.lichess.mobile.R.id.spinnerColor)
        val spinnerVariant = dialogView.findViewById<android.widget.Spinner>(com.lichess.mobile.R.id.spinnerVariant)
        val switchRated = dialogView.findViewById<android.widget.Switch>(com.lichess.mobile.R.id.switchRated)

        val presets = TimeControlPreset.values()
        ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, presets.map { it.displayName }).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerTime.adapter = it
        }
        spinnerTime.setSelection(4)

        ArrayAdapter.createFromResource(
            requireContext(),
            com.lichess.mobile.R.array.color_options,
            android.R.layout.simple_spinner_item
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); spinnerColor.adapter = it }

        val variants = GameVariant.values()
        ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, variants.map { it.displayName }).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerVariant.adapter = it
        }

        builder.setPositiveButton("Challenge") { _, _ ->
            val username = etUsername.text.toString().trim()
            if (username.isEmpty()) {
                Toast.makeText(requireContext(), "Enter a username", Toast.LENGTH_SHORT).show()
                return@setPositiveButton
            }
            val preset = presets[spinnerTime.selectedItemPosition]
            val color = when (spinnerColor.selectedItemPosition) {
                0 -> "white"
                1 -> "black"
                else -> "random"
            }
            val variant = variants[spinnerVariant.selectedItemPosition].key
            viewModel.playVsPlayer(username, switchRated.isChecked, preset, color, variant)
        }
        builder.setNegativeButton("Cancel", null)
        builder.show()
    }

    private fun observeState() {
        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            binding.progressBar.visibility = if (state.isLoading) View.VISIBLE else View.GONE

            state.user?.let { user ->
                binding.tvUsername.text = user.username
                val bullet = user.perfs["bullet"]?.rating ?: "-"
                val blitz = user.perfs["blitz"]?.rating ?: "-"
                val rapid = user.perfs["rapid"]?.rating ?: "-"
                val classical = user.perfs["classical"]?.rating ?: "-"
                binding.tvRatings.text = "🔫 $bullet  ⚡ $blitz  🏃 $rapid  🏛️ $classical"
            }

            state.error?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show()
                viewModel.clearError()
            }

            state.newGameId?.let { gameId ->
                val color = state.newGameColor ?: "white"
                val user = state.user
                startActivity(
                    GameActivity.newIntent(
                        requireContext(),
                        gameId = gameId,
                        myColor = color,
                        playerRating = user?.perfs?.get("blitz")?.rating
                    )
                )
                viewModel.clearNewGame()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class HomeViewModelFactory(private val repository: GameRepository) :
    ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HomeViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
