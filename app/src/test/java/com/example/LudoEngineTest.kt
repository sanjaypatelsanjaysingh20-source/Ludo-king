package com.example

import com.example.engine.LudoBoardGeometry
import com.example.engine.LudoEngine
import com.example.model.GameMode
import com.example.model.MatchConfig
import com.example.model.MoveOutcome
import com.example.model.PlayerColor
import com.example.model.PlayerSetup
import com.example.model.RuleVariant
import com.example.model.TokenState
import com.example.model.TurnPhase
import com.example.model.defaultPlayersForCount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LudoEngineTest {

  @Test
  fun `outer track has 52 distinct cells`() {
    assertEquals(52, LudoBoardGeometry.OUTER_TRACK_CELLS.size)
    assertEquals(52, LudoBoardGeometry.OUTER_TRACK_CELLS.distinct().size)
  }

  @Test
  fun `classic starts all tokens in yard and quick starts one out`() {
    val classic =
      LudoEngine.createInitialState(
        MatchConfig(GameMode.PASS_AND_PLAY, RuleVariant.CLASSIC, defaultPlayersForCount(2, GameMode.PASS_AND_PLAY))
      )
    assertTrue(classic.players.all { p -> p.tokens.all { it.isInYard } })

    val quick =
      LudoEngine.createInitialState(
        MatchConfig(GameMode.PASS_AND_PLAY, RuleVariant.QUICK, defaultPlayersForCount(2, GameMode.PASS_AND_PLAY))
      )
    assertTrue(quick.players.all { p -> p.tokens.first().progress == 0 && p.tokens.drop(1).all { it.isInYard } })
  }

  @Test
  fun `rolling non-6 with all tokens in yard produces no legal moves`() {
    val initial = LudoEngine.createInitialState(MatchConfig())
    val afterRoll = LudoEngine.applyDiceRoll(initial, 4)
    assertEquals(TurnPhase.NO_MOVES_PAUSE, afterRoll.phase)
    assertTrue(afterRoll.legalTokenIds.isEmpty())
  }

  @Test
  fun `three consecutive sixes forfeits turn`() {
    var state = LudoEngine.createInitialState(MatchConfig())
    state = LudoEngine.applyDiceRoll(state, 6)
    state = LudoEngine.executeMove(state, 0).newState
    assertEquals(1, state.consecutiveSixes)

    state = LudoEngine.applyDiceRoll(state, 6)
    state = LudoEngine.executeMove(state, 1).newState
    assertEquals(2, state.consecutiveSixes)

    state = LudoEngine.applyDiceRoll(state, 6)
    assertEquals(TurnPhase.NO_MOVES_PAUSE, state.phase)
    assertTrue(state.legalTokenIds.isEmpty())
  }

  @Test
  fun `capture on non-safe tile sends opponent to yard and grants bonus roll`() {
    val red = PlayerSetup(PlayerColor.RED, "Red", isBot = false)
    val yellow = PlayerSetup(PlayerColor.YELLOW, "Yellow", isBot = false)
    val initial = LudoEngine.createInitialState(MatchConfig(GameMode.PASS_AND_PLAY, RuleVariant.CLASSIC, listOf(red, yellow)))

    // Red at progress 1 (global 1), Yellow at progress 29 -> (26 + 29) % 52 = 3 (not safe)
    // Red rolls 2 -> lands on global 3 and captures Yellow!
    val customPlayers =
      listOf(
        initial.players[0].copy(
          tokens = listOf(TokenState(0, PlayerColor.RED, 1)) + initial.players[0].tokens.drop(1)
        ),
        initial.players[1].copy(
          tokens = listOf(TokenState(0, PlayerColor.YELLOW, 29)) + initial.players[1].tokens.drop(1)
        ),
      )
    val rolled =
      initial.copy(
        players = customPlayers,
        diceValue = 2,
        phase = TurnPhase.SELECTING_TOKEN,
        legalTokenIds = setOf(0),
      )
    val result = LudoEngine.executeMove(rolled, 0)
    assertTrue(result.outcome is MoveOutcome.Captured)
    assertTrue(result.bonusTurnGranted)
    assertEquals(0, result.newState.currentPlayerIndex)
    assertEquals(-1, result.newState.players[1].tokens[0].progress)
  }

  @Test
  fun `safe star tile protects opponent from capture`() {
    val red = PlayerSetup(PlayerColor.RED, "Red", isBot = false)
    val green = PlayerSetup(PlayerColor.GREEN, "Green", isBot = false)
    val initial = LudoEngine.createInitialState(MatchConfig(GameMode.PASS_AND_PLAY, RuleVariant.CLASSIC, listOf(red, green)))

    // Global 8 is a star tile. Red at progress 5 -> +3 = 8. Green at progress 47 -> (13 + 47) % 52 = 8.
    val customPlayers =
      listOf(
        initial.players[0].copy(
          tokens = listOf(TokenState(0, PlayerColor.RED, 5)) + initial.players[0].tokens.drop(1)
        ),
        initial.players[1].copy(
          tokens = listOf(TokenState(0, PlayerColor.GREEN, 47)) + initial.players[1].tokens.drop(1)
        ),
      )
    val rolled =
      initial.copy(
        players = customPlayers,
        diceValue = 3,
        phase = TurnPhase.SELECTING_TOKEN,
        legalTokenIds = setOf(0),
      )
    val result = LudoEngine.executeMove(rolled, 0)
    assertFalse(result.outcome is MoveOutcome.Captured)
    assertEquals(47, result.newState.players[1].tokens[0].progress)
  }

  @Test
  fun `exact roll finishes token and wins quick match at 2 home tokens`() {
    val red = PlayerSetup(PlayerColor.RED, "Red", isBot = false)
    val yellow = PlayerSetup(PlayerColor.YELLOW, "Yellow", isBot = false)
    val initial = LudoEngine.createInitialState(MatchConfig(GameMode.PASS_AND_PLAY, RuleVariant.QUICK, listOf(red, yellow)))

    val customPlayers =
      listOf(
        initial.players[0].copy(
          tokens =
            listOf(
              TokenState(0, PlayerColor.RED, 56),
              TokenState(1, PlayerColor.RED, 53),
              TokenState(2, PlayerColor.RED, -1),
              TokenState(3, PlayerColor.RED, -1),
            )
        ),
        initial.players[1],
      )
    val state =
      initial.copy(
        players = customPlayers,
        diceValue = 3,
        phase = TurnPhase.SELECTING_TOKEN,
        legalTokenIds = setOf(1),
      )
    val result = LudoEngine.executeMove(state, 1)
    assertEquals(TurnPhase.GAME_OVER, result.newState.phase)
    assertEquals(PlayerColor.RED, result.newState.winnerOrder.first())
  }
}
