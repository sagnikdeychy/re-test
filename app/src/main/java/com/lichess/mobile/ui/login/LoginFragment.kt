package com.lichess.mobile.ui.login

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.lichess.mobile.R
import com.lichess.mobile.api.LichessApiClient
import com.lichess.mobile.auth.TokenManager
import com.lichess.mobile.databinding.FragmentLoginBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private lateinit var tokenManager: TokenManager

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        tokenManager = TokenManager(requireContext())

        if (tokenManager.isLoggedIn()) {
            findNavController().navigate(R.id.action_loginFragment_to_homeFragment)
            return
        }

        binding.btnLogin.setOnClickListener { validateAndLogin() }
        binding.tvHowToGetToken.setOnClickListener { showTokenHelp() }
    }

    private fun validateAndLogin() {
        val token = binding.etToken.text.toString().trim()
        if (token.isEmpty()) {
            binding.tilToken.error = "Please enter your API token"
            return
        }
        if (!token.startsWith("lip_") && token.length < 15) {
            binding.tilToken.error = "Token format looks incorrect. Lichess tokens start with 'lip_'"
            return
        }
        binding.tilToken.error = null
        verifyToken(token)
    }

    private fun verifyToken(token: String) {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnLogin.isEnabled = false

        lifecycleScope.launch {
            try {
                val username = withContext(Dispatchers.IO) {
                    val client = OkHttpClient()
                    val request = Request.Builder()
                        .url("https://lichess.org/api/account")
                        .addHeader("Authorization", "Bearer $token")
                        .addHeader("Accept", "application/json")
                        .build()
                    val response = client.newCall(request).execute()
                    if (!response.isSuccessful) {
                        throw Exception("Invalid token (HTTP ${response.code})")
                    }
                    val body = response.body?.string() ?: throw Exception("Empty response")
                    val json = Json { ignoreUnknownKeys = true }
                    val obj = json.parseToJsonElement(body).jsonObject
                    obj["username"]?.jsonPrimitive?.content ?: throw Exception("Could not parse username")
                }

                tokenManager.saveToken(token)
                tokenManager.saveUsername(username)

                Toast.makeText(requireContext(), "Welcome, $username! ♟️", Toast.LENGTH_SHORT).show()
                findNavController().navigate(R.id.action_loginFragment_to_homeFragment)
            } catch (e: Exception) {
                binding.tilToken.error = "Authentication failed: ${e.message}"
                Toast.makeText(requireContext(), "Login failed: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.btnLogin.isEnabled = true
            }
        }
    }

    private fun showTokenHelp() {
        android.app.AlertDialog.Builder(requireContext())
            .setTitle("How to get a Lichess API Token")
            .setMessage(
                "1. Go to lichess.org and log in\n\n" +
                "2. Navigate to:\nAccount → Preferences → API Access Tokens\n\n" +
                "3. Click 'Generate a personal token'\n\n" +
                "4. Give it a name like 'Mobile App'\n\n" +
                "5. Select these permissions:\n" +
                "   • Read preferences\n" +
                "   • Play games with the board API\n" +
                "   • Read incoming challenges\n\n" +
                "6. Click 'Generate' and copy the token\n\n" +
                "The token starts with 'lip_'"
            )
            .setPositiveButton("OK", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
