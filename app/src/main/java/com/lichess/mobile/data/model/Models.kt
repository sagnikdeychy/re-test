package com.lichess.mobile.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LichessUser(
    val id: String,
    val username: String,
    val perfs: Map<String, Perf> = emptyMap(),
    val online: Boolean = false,
    val playing: String? = null,
    val streaming: Boolean = false,
    val patron: Boolean = false
)

@Serializable
data class Perf(
    val games: Int = 0,
    val rating: Int = 1500,
    val rd: Int = 0,
    val prog: Int = 0,
    val prov: Boolean = false
)

@Serializable
data class GameSeek(
    val time: Int,
    val increment: Int,
    val rated: Boolean,
    val variant: String = "standard",
    val color: String = "random"
)

@Serializable
data class GameEvent(
    val type: String,
    val game: GameInfo? = null,
    val challenge: Challenge? = null
)

@Serializable
data class GameInfo(
    val id: String,
    val fen: String = "",
    val hasMoved: Boolean = false,
    val isMyTurn: Boolean = false,
    val lastMove: String? = null,
    val opponent: Opponent? = null,
    val perf: String = "",
    val rated: Boolean = false,
    val secondsLeft: Int? = null,
    val speed: String = "",
    val variant: Variant? = null,
    val color: String = "white",
    val status: GameStatus? = null
)

@Serializable
data class Opponent(
    val id: String? = null,
    val username: String = "Anonymous",
    val rating: Int? = null,
    val ai: Int? = null
)

@Serializable
data class Variant(
    val key: String = "standard",
    val name: String = "Standard"
)

@Serializable
data class GameStatus(
    val id: Int = 20,
    val name: String = "started"
)

@Serializable
data class Challenge(
    val id: String,
    val url: String = "",
    val status: String = "",
    val challenger: ChallengeUser? = null,
    val destUser: ChallengeUser? = null,
    val variant: Variant? = null,
    val rated: Boolean = false,
    val speed: String = "",
    val timeControl: TimeControl? = null,
    val color: String = "random",
    val finalColor: String = "white",
    val perf: ChallengePerf? = null
)

@Serializable
data class ChallengeUser(
    val id: String,
    val name: String,
    val rating: Int? = null,
    val provisional: Boolean = false,
    val online: Boolean = false,
    val lag: Int? = null
)

@Serializable
data class TimeControl(
    val type: String = "clock",
    val limit: Int = 300,
    val increment: Int = 0,
    val show: String = "5+0"
)

@Serializable
data class ChallengePerf(
    val icon: String = "",
    val name: String = ""
)

@Serializable
data class GameStateEvent(
    val type: String,
    // For "gameFull"
    val id: String? = null,
    val variant: Variant? = null,
    val clock: ClockConfig? = null,
    val speed: String? = null,
    val perf: ChallengePerf? = null,
    val rated: Boolean? = null,
    val createdAt: Long? = null,
    val white: PlayerInfo? = null,
    val black: PlayerInfo? = null,
    val initialFen: String? = null,
    val state: GameState? = null,
    // For "gameState"
    val moves: String? = null,
    val wtime: Long? = null,
    val btime: Long? = null,
    val winc: Long? = null,
    val binc: Long? = null,
    val wdraw: Boolean? = null,
    val bdraw: Boolean? = null,
    val status: String? = null,
    val winner: String? = null,
    // For "chatLine"
    val room: String? = null,
    val username: String? = null,
    val text: String? = null
)

@Serializable
data class GameState(
    val type: String = "gameState",
    val moves: String = "",
    val wtime: Long = 0,
    val btime: Long = 0,
    val winc: Long = 0,
    val binc: Long = 0,
    val status: String = "started",
    val winner: String? = null,
    val wdraw: Boolean = false,
    val bdraw: Boolean = false
)

@Serializable
data class ClockConfig(
    val initial: Int = 300000,
    val increment: Int = 0
)

@Serializable
data class PlayerInfo(
    val id: String? = null,
    val name: String? = null,
    val title: String? = null,
    val rating: Int? = null,
    val provisional: Boolean? = null,
    val aiLevel: Int? = null
)

@Serializable
data class MoveRequest(
    val move: String
)

@Serializable
data class ChallengeRequest(
    val rated: Boolean,
    val clock: ClockRequest,
    val color: String = "random",
    val variant: String = "standard"
)

@Serializable
data class ClockRequest(
    val limit: Int,
    val increment: Int
)

@Serializable
data class AiChallengeRequest(
    val level: Int,
    val clock: ClockRequest,
    val color: String = "random",
    val variant: String = "standard"
)

enum class TimeControlPreset(
    val displayName: String,
    val time: Int,
    val increment: Int,
    val category: String
) {
    BULLET_1_0("1+0", 60, 0, "Bullet"),
    BULLET_2_1("2+1", 120, 1, "Bullet"),
    BLITZ_3_0("3+0", 180, 0, "Blitz"),
    BLITZ_3_2("3+2", 180, 2, "Blitz"),
    BLITZ_5_0("5+0", 300, 0, "Blitz"),
    BLITZ_5_3("5+3", 300, 3, "Blitz"),
    RAPID_10_0("10+0", 600, 0, "Rapid"),
    RAPID_10_5("10+5", 600, 5, "Rapid"),
    RAPID_15_10("15+10", 900, 10, "Rapid"),
    CLASSICAL_30_0("30+0", 1800, 0, "Classical"),
    CLASSICAL_30_20("30+20", 1800, 20, "Classical")
}

enum class GameVariant(val key: String, val displayName: String) {
    STANDARD("standard", "Standard"),
    CHESS960("chess960", "Chess960"),
    CRAZYHOUSE("crazyhouse", "Crazyhouse"),
    ANTICHESS("antichess", "Antichess"),
    ATOMIC("atomic", "Atomic"),
    HORDE("horde", "Horde"),
    KING_OF_THE_HILL("kingOfTheHill", "King of the Hill"),
    RACING_KINGS("racingKings", "Racing Kings"),
    THREE_CHECK("threeCheck", "Three-check")
}
