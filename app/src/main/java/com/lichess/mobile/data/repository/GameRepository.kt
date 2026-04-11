package com.lichess.mobile.data.repository

import android.util.Log
import com.lichess.mobile.api.LichessApiClient
import com.lichess.mobile.api.LichessApiService
import com.lichess.mobile.auth.TokenManager
import com.lichess.mobile.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import java.util.concurrent.TimeUnit

class GameRepository(private val tokenManager: TokenManager) {

    private val TAG = "GameRepository"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val apiService: LichessApiService = LichessApiClient.create(tokenManager)

    private val sseClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val token = tokenManager.getToken()
            val request = if (token != null) {
                chain.request().newBuilder()
                    .addHeader("Authorization", "Bearer $token")
                    .addHeader("Accept", "text/event-stream")
                    .build()
            } else chain.request()
            chain.proceed(request)
        }
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun getAccount(): Result<LichessUser> = withContext(Dispatchers.IO) {
        try {
            val user = apiService.getAccount()
            tokenManager.saveUsername(user.username)
            Result.success(user)
        } catch (e: Exception) {
            Log.e(TAG, "getAccount error", e)
            Result.failure(e)
        }
    }

    suspend fun challengeAi(
        level: Int,
        clockLimit: Int,
        clockIncrement: Int,
        color: String,
        variant: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.challengeAi(level, clockLimit, clockIncrement, color, variant)
            if (response.isSuccessful) {
                val body = response.body()?.string() ?: ""
                val parsed = json.decodeFromString<kotlinx.serialization.json.JsonObject>(body)
                val gameId = parsed["id"]?.toString()?.trim('"') ?: ""
                Result.success(gameId)
            } else {
                Result.failure(Exception("Failed to challenge AI: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "challengeAi error", e)
            Result.failure(e)
        }
    }

    suspend fun challengeUser(
        username: String,
        rated: Boolean,
        clockLimit: Int,
        clockIncrement: Int,
        color: String,
        variant: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.challengeUser(username, rated, clockLimit, clockIncrement, color, variant)
            if (response.isSuccessful) {
                val body = response.body()?.string() ?: ""
                val parsed = json.decodeFromString<kotlinx.serialization.json.JsonObject>(body)
                val challengeId = parsed["challenge"]
                    ?.let { json.decodeFromString<kotlinx.serialization.json.JsonObject>(it.toString()) }
                    ?.get("id")?.toString()?.trim('"') ?: ""
                Result.success(challengeId)
            } else {
                val errorBody = response.errorBody()?.string()
                Result.failure(Exception("Failed to challenge user: $errorBody"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "challengeUser error", e)
            Result.failure(e)
        }
    }

    suspend fun makeMove(gameId: String, move: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.makeMove(gameId, move)
            if (response.isSuccessful) Result.success(Unit)
            else Result.failure(Exception("Move failed: ${response.code()}"))
        } catch (e: Exception) {
            Log.e(TAG, "makeMove error", e)
            Result.failure(e)
        }
    }

    suspend fun resignGame(gameId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.resignGame(gameId)
            if (response.isSuccessful) Result.success(Unit)
            else Result.failure(Exception("Resign failed: ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun abortGame(gameId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.abortGame(gameId)
            if (response.isSuccessful) Result.success(Unit)
            else Result.failure(Exception("Abort failed: ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendChatMessage(gameId: String, message: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.sendChatMessage(gameId, "player", message)
            if (response.isSuccessful) Result.success(Unit)
            else Result.failure(Exception("Chat failed: ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun streamGameEvents(gameId: String): Flow<GameStateEvent> = callbackFlow {
        val token = tokenManager.getToken() ?: run {
            close(Exception("No token available"))
            return@callbackFlow
        }

        val request = Request.Builder()
            .url("${LichessApiClient.BASE_URL}api/board/game/stream/$gameId")
            .addHeader("Authorization", "Bearer $token")
            .build()

        val listener = object : EventSourceListener() {
            override fun onEvent(
                eventSource: EventSource,
                id: String?,
                type: String?,
                data: String
            ) {
                if (data.isBlank() || data == "\n") return
                try {
                    val event = json.decodeFromString<GameStateEvent>(data)
                    trySend(event)
                } catch (e: Exception) {
                    Log.e(TAG, "Parse error: $data", e)
                }
            }

            override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
                Log.e(TAG, "SSE failure", t)
                close(t ?: Exception("SSE stream failed"))
            }

            override fun onClosed(eventSource: EventSource) {
                close()
            }
        }

        val eventSource = EventSources.createFactory(sseClient)
            .newEventSource(request, listener)

        awaitClose { eventSource.cancel() }
    }.flowOn(Dispatchers.IO)

    fun streamAccountEvents(): Flow<GameEvent> = callbackFlow {
        val token = tokenManager.getToken() ?: run {
            close(Exception("No token"))
            return@callbackFlow
        }

        val request = Request.Builder()
            .url("${LichessApiClient.BASE_URL}api/stream/event")
            .addHeader("Authorization", "Bearer $token")
            .build()

        val listener = object : EventSourceListener() {
            override fun onEvent(
                eventSource: EventSource,
                id: String?,
                type: String?,
                data: String
            ) {
                if (data.isBlank()) return
                try {
                    val event = json.decodeFromString<GameEvent>(data)
                    trySend(event)
                } catch (e: Exception) {
                    Log.e(TAG, "Event parse error: $data", e)
                }
            }

            override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
                close(t ?: Exception("Account stream failed"))
            }

            override fun onClosed(eventSource: EventSource) {
                close()
            }
        }

        val eventSource = EventSources.createFactory(sseClient)
            .newEventSource(request, listener)

        awaitClose { eventSource.cancel() }
    }.flowOn(Dispatchers.IO)
}
