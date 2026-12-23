package com.example.online

import androidx.annotation.Keep
import com.example.engine.LudoEngine
import com.example.model.GameEventBanner
import com.example.model.GameMode
import com.example.model.LudoGameState
import com.example.model.MatchConfig
import com.example.model.PlayerColor
import com.example.model.PlayerSetup
import com.example.model.PlayerState
import com.example.model.RuleVariant
import com.example.model.TokenState
import com.example.model.TurnPhase
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "Player",
  val matchesPlayed: Long = 0L,
  val wins: Long = 0L,
  val virtualCoins: Long = 1000L,
  val lastDailyBonusEpochMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "Player",
  val virtualCoins: Long = 1000L,
  val wins: Long = 0L,
  val matchesPlayed: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OnlineRoom(
  @DocumentId val id: String = "",
  val hostUid: String = "",
  val roomCode: String = "",
  @get:PropertyName("isPublic") @PropertyName("isPublic") val isPublic: Boolean = true,
  val status: String = "WAITING",
  val ruleVariant: String = "CLASSIC",
  val maxPlayers: Long = 4L,
  val entryStake: Long = 0L,
  val potCoins: Long = 0L,
  val memberUids: List<String> = emptyList(),
  val playerNames: List<String> = emptyList(),
  val playerColors: List<String> = emptyList(),
  val tokensFlat: List<Long> = List(16) { -1L },
  val capturesFlat: List<Long> = List(4) { 0L },
  val currentPlayerIndex: Long = 0L,
  val diceValue: Long = 6L,
  val consecutiveSixes: Long = 0L,
  val turnPhase: String = "WAITING_FOR_ROLL",
  val lastActionMessage: String = "",
  val winnerColors: List<String> = emptyList(),
  val turnNumber: Long = 1L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun activeTurnUid(): String? =
    memberUids.getOrNull(currentPlayerIndex.toInt())

  fun toLudoGameState(): LudoGameState {
    val variant = RuleVariant.entries.firstOrNull { it.name == ruleVariant } ?: RuleVariant.CLASSIC
    val seats =
      memberUids.indices.map { seatIdx ->
        val colorName = playerColors.getOrNull(seatIdx)
        val color =
          PlayerColor.entries.firstOrNull { it.name == colorName }
            ?: PlayerColor.entries[seatIdx % PlayerColor.entries.size]
        val name = playerNames.getOrNull(seatIdx).orEmpty().ifBlank { "Player ${seatIdx + 1}" }
        val tokens =
          (0..3).map { tokenIdx ->
            val flatIdx = seatIdx * 4 + tokenIdx
            val progress = tokensFlat.getOrNull(flatIdx)?.toInt() ?: -1
            TokenState(id = tokenIdx, owner = color, progress = progress)
          }
        val captures = capturesFlat.getOrNull(seatIdx)?.toInt() ?: 0
        PlayerState(
          setup = PlayerSetup(color = color, name = name, isBot = false),
          tokens = tokens,
          capturesCount = captures,
        )
      }

    val safePlayers =
      if (seats.isNotEmpty()) seats
      else listOf(
        PlayerState(
          setup = PlayerSetup(PlayerColor.RED, "Host", isBot = false),
          tokens = (0..3).map { TokenState(it, PlayerColor.RED, -1) },
        )
      )

    val activeIdx = currentPlayerIndex.toInt().coerceIn(0, safePlayers.lastIndex)
    val parsedPhase =
      TurnPhase.entries.firstOrNull { it.name == turnPhase } ?: TurnPhase.WAITING_FOR_ROLL
    val dice = diceValue.toInt().coerceIn(1, 6)
    val legalTokens =
      if (parsedPhase == TurnPhase.SELECTING_TOKEN) {
        LudoEngine.legalTokensFor(safePlayers[activeIdx], dice)
      } else emptySet()

    val winners =
      winnerColors.mapNotNull { cName -> PlayerColor.entries.firstOrNull { it.name == cName } }

    return LudoGameState(
      config =
        MatchConfig(
          mode = GameMode.PASS_AND_PLAY,
          ruleVariant = variant,
          players = safePlayers.map { it.setup },
          entryStake = entryStake.toInt().coerceAtLeast(0),
        ),
      players = safePlayers,
      currentPlayerIndex = activeIdx,
      diceValue = dice,
      consecutiveSixes = consecutiveSixes.toInt().coerceIn(0, 3),
      phase = parsedPhase,
      legalTokenIds = legalTokens,
      banner =
        GameEventBanner(
          message = lastActionMessage.ifBlank { "${safePlayers[activeIdx].name}'s turn" },
          accentColor = safePlayers[activeIdx].color.primary,
          eventId = turnNumber,
        ),
      winnerOrder = winners,
      turnNumber = turnNumber.toInt().coerceAtLeast(1),
      potCoins = potCoins.toInt().coerceAtLeast(0),
    )
  }
}

fun LudoGameState.toTokensFlat(): List<Long> {
  val list = MutableList(16) { -1L }
  players.forEachIndexed { seatIdx, p ->
    if (seatIdx < 4) {
      p.tokens.forEachIndexed { tokenIdx, t ->
        if (tokenIdx < 4) {
          list[seatIdx * 4 + tokenIdx] = t.progress.toLong()
        }
      }
    }
  }
  return list
}

fun LudoGameState.toCapturesFlat(): List<Long> {
  val list = MutableList(4) { 0L }
  players.forEachIndexed { seatIdx, p ->
    if (seatIdx < 4) {
      list[seatIdx] = p.capturesCount.toLong()
    }
  }
  return list
}
