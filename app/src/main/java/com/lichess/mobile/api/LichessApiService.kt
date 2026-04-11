package com.lichess.mobile.api

import com.lichess.mobile.data.model.*
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface LichessApiService {

    @GET("api/account")
    suspend fun getAccount(): LichessUser

    @GET("api/account/playing")
    suspend fun getOngoingGames(): Response<ResponseBody>

    @POST("api/challenge/ai")
    @FormUrlEncoded
    suspend fun challengeAi(
        @Field("level") level: Int,
        @Field("clock.limit") clockLimit: Int,
        @Field("clock.increment") clockIncrement: Int,
        @Field("color") color: String,
        @Field("variant") variant: String
    ): Response<ResponseBody>

    @POST("api/challenge/{username}")
    @FormUrlEncoded
    suspend fun challengeUser(
        @Path("username") username: String,
        @Field("rated") rated: Boolean,
        @Field("clock.limit") clockLimit: Int,
        @Field("clock.increment") clockIncrement: Int,
        @Field("color") color: String,
        @Field("variant") variant: String
    ): Response<ResponseBody>

    @POST("api/challenge/{challengeId}/accept")
    suspend fun acceptChallenge(@Path("challengeId") challengeId: String): Response<ResponseBody>

    @POST("api/challenge/{challengeId}/decline")
    suspend fun declineChallenge(@Path("challengeId") challengeId: String): Response<ResponseBody>

    @POST("api/board/game/{gameId}/move/{move}")
    suspend fun makeMove(
        @Path("gameId") gameId: String,
        @Path("move") move: String,
        @Query("offeringDraw") offeringDraw: Boolean = false
    ): Response<ResponseBody>

    @POST("api/board/game/{gameId}/resign")
    suspend fun resignGame(@Path("gameId") gameId: String): Response<ResponseBody>

    @POST("api/board/game/{gameId}/abort")
    suspend fun abortGame(@Path("gameId") gameId: String): Response<ResponseBody>

    @POST("api/board/game/{gameId}/draw/{accept}")
    suspend fun handleDrawOffer(
        @Path("gameId") gameId: String,
        @Path("accept") accept: Boolean
    ): Response<ResponseBody>

    @POST("api/board/game/{gameId}/chat")
    @FormUrlEncoded
    suspend fun sendChatMessage(
        @Path("gameId") gameId: String,
        @Field("room") room: String,
        @Field("text") text: String
    ): Response<ResponseBody>

    @GET("api/stream/event")
    @Streaming
    suspend fun streamEvents(): Response<ResponseBody>

    @GET("api/board/game/stream/{gameId}")
    @Streaming
    suspend fun streamGame(@Path("gameId") gameId: String): Response<ResponseBody>
}
