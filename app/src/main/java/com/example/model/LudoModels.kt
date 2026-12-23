package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoBlueLight
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoGreenLight
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoRedLight
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.LudoYellowLight

enum class PlayerColor(
  val displayName: String,
  val primary: Color,
  val dark: Color,
  val light: Color,
  val startTrackIndex: Int,
) {
  RED("Red", LudoRed, LudoRedDark, LudoRedLight, 0),
  GREEN("Green", LudoGreen, LudoGreenDark, LudoGreenLight, 13),
  YELLOW("Yellow", LudoYellow, LudoYellowDark, LudoYellowLight, 26),
  BLUE("Blue", LudoBlue, LudoBlueDark, LudoBlueLight, 39),
}

enum class GameMode(val title: String) {
  VS_COMPUTER("Vs Computer"),
  PASS_AND_PLAY("Pass & Play"),
}

enum class RuleVariant(val title: String, val tokensToWin: Int, val startsWithOneOut: Boolean) {
  CLASSIC("Classic", tokensToWin = 4, startsWithOneOut = false),
  QUICK("Quick", tokensToWin = 2, startsWithOneOut = true),
}

data class PlayerSetup(
  val color: PlayerColor,
  val name: String,
  val isBot: Boolean,
)

val STAKE_OPTIONS = listOf(0, 50, 100, 250, 500)

data class MatchConfig(
  val mode: GameMode = GameMode.VS_COMPUTER,
  val ruleVariant: RuleVariant = RuleVariant.CLASSIC,
  val players: List<PlayerSetup> = defaultPlayersForCount(4, GameMode.VS_COMPUTER),
  val entryStake: Int = 0,
)

fun defaultPlayersForCount(count: Int, mode: GameMode): List<PlayerSetup> {
  val colors =
    when (count) {
      2 -> listOf(PlayerColor.RED, PlayerColor.YELLOW)
      3 -> listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW)
      else -> listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE)
    }
  return colors.mapIndexed { index, color ->
    val isBot = mode == GameMode.VS_COMPUTER && index > 0
    val name =
      if (mode == GameMode.VS_COMPUTER) {
        if (index == 0) "You" else "Royal Bot ${index}"
      } else {
        "Player ${index + 1}"
      }
    PlayerSetup(color = color, name = name, isBot = isBot)
  }
}

data class TokenState(
  val id: Int, // 0..3
  val owner: PlayerColor,
  val progress: Int, // -1 = yard, 0..50 = outer track, 51..55 = home stretch, 56 = finished home
) {
  val isInYard: Boolean get() = progress == -1
  val isHome: Boolean get() = progress == 56
  val isOnOuterTrack: Boolean get() = progress in 0..50
  val isInHomeStretch: Boolean get() = progress in 51..55

  fun globalTrackIndex(): Int? {
    if (!isOnOuterTrack) return null
    return (owner.startTrackIndex + progress) % 52
  }
}

data class PlayerState(
  val setup: PlayerSetup,
  val tokens: List<TokenState>,
  val capturesCount: Int = 0,
  val finishRank: Int? = null,
) {
  val color: PlayerColor get() = setup.color
  val name: String get() = setup.name
  val isBot: Boolean get() = setup.isBot
  val homeCount: Int get() = tokens.count { it.isHome }
  val totalProgressScore: Int get() = tokens.sumOf { if (it.progress < 0) 0 else it.progress + 1 }
}

enum class TurnPhase {
  WAITING_FOR_ROLL,
  ROLLING_DICE,
  SELECTING_TOKEN,
  ANIMATING_MOVE,
  NO_MOVES_PAUSE,
  GAME_OVER,
}

sealed class MoveOutcome {
  data object Normal : MoveOutcome()
  data object Spawned : MoveOutcome()
  data class Captured(val capturedColor: PlayerColor, val count: Int) : MoveOutcome()
  data object ReachedHome : MoveOutcome()
}

data class GameEventBanner(
  val message: String,
  val accentColor: Color? = null,
  val eventId: Long = 0L,
)

data class LudoGameState(
  val config: MatchConfig,
  val players: List<PlayerState>,
  val currentPlayerIndex: Int = 0,
  val diceValue: Int = 6,
  val consecutiveSixes: Int = 0,
  val phase: TurnPhase = TurnPhase.WAITING_FOR_ROLL,
  val legalTokenIds: Set<Int> = emptySet(),
  val banner: GameEventBanner? = null,
  val winnerOrder: List<PlayerColor> = emptyList(),
  val turnNumber: Int = 1,
  val potCoins: Int = 0,
) {
  val currentPlayer: PlayerState get() = players[currentPlayerIndex]
}
