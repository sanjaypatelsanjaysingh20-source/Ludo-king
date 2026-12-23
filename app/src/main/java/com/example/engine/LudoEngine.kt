package com.example.engine

import com.example.model.GameEventBanner
import com.example.model.LudoGameState
import com.example.model.MatchConfig
import com.example.model.MoveOutcome
import com.example.model.PlayerColor
import com.example.model.PlayerState
import com.example.model.TokenState
import com.example.model.TurnPhase
import kotlin.random.Random

data class MoveExecutionResult(
  val newState: LudoGameState,
  val outcome: MoveOutcome,
  val bonusTurnGranted: Boolean,
)

object LudoEngine {

  fun createInitialState(config: MatchConfig): LudoGameState {
    val players =
      config.players.map { setup ->
        val tokens =
          (0..3).map { id ->
            val startProgress =
              if (config.ruleVariant.startsWithOneOut && id == 0) 0 else -1
            TokenState(id = id, owner = setup.color, progress = startProgress)
          }
        PlayerState(setup = setup, tokens = tokens)
      }
    return LudoGameState(
      config = config,
      players = players,
      currentPlayerIndex = 0,
      diceValue = 6,
      consecutiveSixes = 0,
      phase = TurnPhase.WAITING_FOR_ROLL,
      legalTokenIds = emptySet(),
      banner = GameEventBanner("${players.first().name}'s turn to roll!", players.first().color.primary, 1L),
      winnerOrder = emptyList(),
      turnNumber = 1,
      potCoins = (config.entryStake.coerceAtLeast(0)) * players.size,
    )
  }

  fun rollRandomDice(random: Random = Random.Default): Int = random.nextInt(1, 7)

  fun legalTokensFor(player: PlayerState, diceValue: Int): Set<Int> {
    return player.tokens
      .filter { token ->
        when {
          token.isHome -> false
          token.isInYard -> diceValue == 6
          else -> token.progress + diceValue <= 56
        }
      }
      .map { it.id }
      .toSet()
  }

  fun applyDiceRoll(state: LudoGameState, rolledValue: Int): LudoGameState {
    val current = state.currentPlayer
    val nextConsecutiveSixes = if (rolledValue == 6) state.consecutiveSixes + 1 else 0

    // Classic rule: Three 6s in a row forfeits turn
    if (nextConsecutiveSixes >= 3) {
      return state.copy(
        diceValue = rolledValue,
        consecutiveSixes = 3,
        legalTokenIds = emptySet(),
        phase = TurnPhase.NO_MOVES_PAUSE,
        banner =
          GameEventBanner(
            message = "${current.name} rolled three 6s! Turn forfeited.",
            accentColor = current.color.primary,
            eventId = state.turnNumber * 100L + 1,
          ),
      )
    }

    val legal = legalTokensFor(current, rolledValue)
    return if (legal.isEmpty()) {
      state.copy(
        diceValue = rolledValue,
        consecutiveSixes = nextConsecutiveSixes,
        legalTokenIds = emptySet(),
        phase = TurnPhase.NO_MOVES_PAUSE,
        banner =
          GameEventBanner(
            message = "${current.name} rolled $rolledValue — no legal moves",
            accentColor = current.color.primary,
            eventId = state.turnNumber * 100L + 2,
          ),
      )
    } else {
      state.copy(
        diceValue = rolledValue,
        consecutiveSixes = nextConsecutiveSixes,
        legalTokenIds = legal,
        phase = TurnPhase.SELECTING_TOKEN,
        banner =
          GameEventBanner(
            message =
              if (current.isBot) "${current.name} rolled $rolledValue"
              else "${current.name} rolled $rolledValue — pick a token",
            accentColor = current.color.primary,
            eventId = state.turnNumber * 100L + 3,
          ),
      )
    }
  }

  fun executeMove(state: LudoGameState, tokenId: Int): MoveExecutionResult {
    val playerIdx = state.currentPlayerIndex
    val player = state.players[playerIdx]
    val token = player.tokens.first { it.id == tokenId }
    val dice = state.diceValue

    val newProgress = if (token.isInYard) 0 else (token.progress + dice).coerceAtMost(56)
    val movedToken = token.copy(progress = newProgress)

    var updatedPlayers = state.players.toMutableList()
    updatedPlayers[playerIdx] =
      player.copy(tokens = player.tokens.map { if (it.id == tokenId) movedToken else it })

    var outcome: MoveOutcome =
      when {
        token.isInYard -> MoveOutcome.Spawned
        newProgress == 56 -> MoveOutcome.ReachedHome
        else -> MoveOutcome.Normal
      }

    // Check capture on outer track if not a safe tile
    val landedGlobal = movedToken.globalTrackIndex()
    if (landedGlobal != null && !LudoBoardGeometry.isSafeTrackIndex(landedGlobal)) {
      var capturedColor: PlayerColor? = null
      var capturedTotal = 0
      updatedPlayers =
        updatedPlayers
          .mapIndexed { idx, other ->
            if (idx == playerIdx) {
              other
            } else {
              val hitTokens = other.tokens.filter { it.globalTrackIndex() == landedGlobal }
              if (hitTokens.isNotEmpty()) {
                capturedColor = other.color
                capturedTotal += hitTokens.size
                other.copy(
                  tokens =
                    other.tokens.map { t ->
                      if (t.globalTrackIndex() == landedGlobal) t.copy(progress = -1) else t
                    }
                )
              } else {
                other
              }
            }
          }
          .toMutableList()

      if (capturedColor != null && capturedTotal > 0) {
        outcome = MoveOutcome.Captured(capturedColor!!, capturedTotal)
        updatedPlayers[playerIdx] =
          updatedPlayers[playerIdx].copy(
            capturesCount = updatedPlayers[playerIdx].capturesCount + capturedTotal
          )
      }
    }

    // Check win condition for current player
    val updatedCurrent = updatedPlayers[playerIdx]
    val tokensNeeded = state.config.ruleVariant.tokensToWin
    val playerFinishedNow =
      updatedCurrent.homeCount >= tokensNeeded && updatedCurrent.color !in state.winnerOrder

    if (playerFinishedNow) {
      val rank = state.winnerOrder.size + 1
      updatedPlayers[playerIdx] = updatedCurrent.copy(finishRank = rank)
      // Rank all remaining players by homeCount + totalProgressScore so podium is complete
      val remainingRanked =
        updatedPlayers
          .filter { it.color != updatedCurrent.color }
          .sortedWith(
            compareByDescending<PlayerState> { it.homeCount }
              .thenByDescending { it.totalProgressScore }
              .thenByDescending { it.capturesCount }
          )
      val fullWinnerOrder = listOf(updatedCurrent.color) + remainingRanked.map { it.color }
      remainingRanked.forEachIndexed { idx, p ->
        val pIndex = updatedPlayers.indexOfFirst { it.color == p.color }
        if (pIndex >= 0) {
          updatedPlayers[pIndex] = updatedPlayers[pIndex].copy(finishRank = idx + 2)
        }
      }

      val finalState =
        state.copy(
          players = updatedPlayers,
          legalTokenIds = emptySet(),
          phase = TurnPhase.GAME_OVER,
          winnerOrder = fullWinnerOrder,
          banner =
            GameEventBanner(
              message = "${updatedCurrent.name} wins the Royal Crown!",
              accentColor = updatedCurrent.color.primary,
              eventId = state.turnNumber * 100L + 99,
            ),
        )
      return MoveExecutionResult(finalState, outcome, bonusTurnGranted = false)
    }

    val bonusTurn =
      dice == 6 || outcome is MoveOutcome.Captured || outcome is MoveOutcome.ReachedHome

    val nextIndex = if (bonusTurn) playerIdx else (playerIdx + 1) % updatedPlayers.size
    val nextPlayer = updatedPlayers[nextIndex]
    val nextConsecutiveSixes = if (bonusTurn && dice == 6) state.consecutiveSixes else 0

    val bannerMsg =
      when {
        outcome is MoveOutcome.Captured ->
          "${updatedCurrent.name} captured ${(outcome as MoveOutcome.Captured).capturedColor.displayName}! Bonus roll!"
        outcome is MoveOutcome.ReachedHome ->
          "${updatedCurrent.name} reached Home! Bonus roll!"
        dice == 6 -> "${updatedCurrent.name} rolled 6 — roll again!"
        else -> "${nextPlayer.name}'s turn"
      }

    val nextState =
      state.copy(
        players = updatedPlayers,
        currentPlayerIndex = nextIndex,
        consecutiveSixes = nextConsecutiveSixes,
        phase = TurnPhase.WAITING_FOR_ROLL,
        legalTokenIds = emptySet(),
        turnNumber = state.turnNumber + 1,
        banner =
          GameEventBanner(
            message = bannerMsg,
            accentColor = nextPlayer.color.primary,
            eventId = state.turnNumber * 100L + 10,
          ),
      )
    return MoveExecutionResult(nextState, outcome, bonusTurnGranted = bonusTurn)
  }

  fun advanceTurnAfterNoMoves(state: LudoGameState): LudoGameState {
    val nextIndex = (state.currentPlayerIndex + 1) % state.players.size
    val nextPlayer = state.players[nextIndex]
    return state.copy(
      currentPlayerIndex = nextIndex,
      consecutiveSixes = 0,
      phase = TurnPhase.WAITING_FOR_ROLL,
      legalTokenIds = emptySet(),
      turnNumber = state.turnNumber + 1,
      banner =
        GameEventBanner(
          message = "${nextPlayer.name}'s turn",
          accentColor = nextPlayer.color.primary,
          eventId = state.turnNumber * 100L + 20,
        ),
    )
  }

  /**
   * Tactical AI heuristic picking the strongest legal token move.
   */
  fun chooseAiToken(state: LudoGameState): Int {
    val legal = state.legalTokenIds
    if (legal.size <= 1) return legal.first()

    val player = state.currentPlayer
    val dice = state.diceValue
    val opponents = state.players.filter { it.color != player.color }

    return legal.maxByOrNull { tokenId ->
      val token = player.tokens.first { it.id == tokenId }
      scoreMove(token, player, opponents, dice)
    } ?: legal.first()
  }

  private fun scoreMove(
    token: TokenState,
    player: PlayerState,
    opponents: List<PlayerState>,
    dice: Int,
  ): Int {
    if (token.isInYard) {
      // Bringing a token out on a 6 is strong, especially if few tokens are active
      val activeCount = player.tokens.count { !it.isInYard && !it.isHome }
      return when (activeCount) {
        0 -> 900
        1 -> 650
        else -> 420
      }
    }

    val targetProgress = token.progress + dice
    if (targetProgress == 56) {
      return 1200 // Reaching Home grants win progress + bonus roll
    }

    var score = targetProgress * 4 // General forward progress

    // Entering the safe home stretch
    if (token.progress <= 50 && targetProgress in 51..55) {
      score += 360
    }

    val currentGlobal = token.globalTrackIndex()
    val targetGlobal =
      if (targetProgress in 0..50) (token.owner.startTrackIndex + targetProgress) % 52 else null

    // Check if target captures an opponent on a non-safe tile
    if (targetGlobal != null && !LudoBoardGeometry.isSafeTrackIndex(targetGlobal)) {
      val hitsOpponent =
        opponents.any { opp -> opp.tokens.any { it.globalTrackIndex() == targetGlobal } }
      if (hitsOpponent) {
        score += 1000
      }
    }

    // Bonus for landing on a safe star/start tile
    if (targetGlobal != null && LudoBoardGeometry.isSafeTrackIndex(targetGlobal)) {
      score += 240
    }

    // Danger assessment: is the token currently threatened within 1..6 steps behind?
    if (currentGlobal != null && !LudoBoardGeometry.isSafeTrackIndex(currentGlobal)) {
      if (isThreatenedAt(currentGlobal, opponents)) {
        score += 260 // Incentive to move away from threat
      }
    }

    // Penalty for landing in front of an opponent within 1..6 steps on a non-safe tile
    if (targetGlobal != null && !LudoBoardGeometry.isSafeTrackIndex(targetGlobal)) {
      if (isThreatenedAt(targetGlobal, opponents)) {
        score -= 180
      }
    }

    // Slight preference to leave a safe tile only if another option isn't much better
    if (currentGlobal != null && LudoBoardGeometry.isSafeTrackIndex(currentGlobal)) {
      score -= 40
    }

    return score
  }

  private fun isThreatenedAt(trackIndex: Int, opponents: List<PlayerState>): Boolean {
    return opponents.any { opp ->
      opp.tokens.any { oppToken ->
        val oppIdx = oppToken.globalTrackIndex() ?: return@any false
        val distance = (trackIndex - oppIdx + 52) % 52
        distance in 1..6
      }
    }
  }
}
