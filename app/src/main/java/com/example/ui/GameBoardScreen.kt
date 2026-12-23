package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LudoGameState
import com.example.model.PlayerColor
import com.example.model.PlayerState
import com.example.model.TurnPhase
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ImperialGoldBright
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.OnImperialGold
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalNavyBase
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.TextMutedOnNavy
import com.example.ui.theme.TextOnNavy
import kotlin.math.sin

@Composable
fun GameBoardScreen(
  gameState: LudoGameState,
  soundEnabled: Boolean,
  musicEnabled: Boolean,
  canInteract: Boolean = true,
  onlineBadge: String? = null,
  onDiceTap: () -> Unit,
  onTokenTap: (Int) -> Unit,
  onToggleSound: () -> Unit,
  onToggleMusic: () -> Unit,
  onRestartMatch: () -> Unit,
  onExitToLobby: (Boolean) -> Unit,
) {
  var showExitConfirm by remember { mutableStateOf(false) }

  BackHandler {
    if (gameState.phase == TurnPhase.GAME_OVER) {
      onExitToLobby(true)
    } else {
      showExitConfirm = true
    }
  }

  val playersByCorner = remember(gameState.players) {
    gameState.players.associateBy { it.color }
  }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(listOf(RoyalNavyDeep, RoyalNavyBase, Color(0xFF0A102B)))
        )
        .windowInsetsPadding(WindowInsets.safeDrawing)
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isWide = maxWidth > maxHeight && maxWidth >= 680.dp

      if (isWide) {
        // Adaptive Tablet / Landscape Layout with corner dice pods flanking the board
        Row(
          modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            contentAlignment = Alignment.Center,
          ) {
            LudoBoardCanvas(
              gameState = gameState,
              onTokenTapped = { if (canInteract) onTokenTap(it) },
              modifier = Modifier.fillMaxHeight().padding(4.dp),
            )
          }

          Column(
            modifier = Modifier.widthIn(min = 290.dp, max = 380.dp).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            BoardTopBar(
              titleText =
                (onlineBadge ?: "LUDO • ${gameState.config.ruleVariant.title}") +
                  if (gameState.potCoins > 0) " • ${gameState.potCoins} Pot" else "",
              showRestart = onlineBadge == null,
              soundEnabled = soundEnabled,
              musicEnabled = musicEnabled,
              onBackClick = {
                if (gameState.phase == TurnPhase.GAME_OVER) onExitToLobby(true)
                else showExitConfirm = true
              },
              onToggleSound = onToggleSound,
              onToggleMusic = onToggleMusic,
              onRestart = onRestartMatch,
            )

            TurnBannerPill(gameState = gameState)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              gameState.players.forEach { player ->
                CornerHomePod(
                  player = player,
                  gameState = gameState,
                  diceOnRight = true,
                  canInteract = canInteract,
                  onDiceTap = onDiceTap,
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            }
          }
        }
      } else {
        // Classic Portrait Ludo King Layout:
        // Each player's Dice sits right beside their corner Home Yard!
        Column(
          modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 4.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          BoardTopBar(
            titleText =
              (onlineBadge ?: "LUDO • ${gameState.config.ruleVariant.title}") +
                if (gameState.potCoins > 0) " • ${gameState.potCoins} Pot" else "",
            showRestart = onlineBadge == null,
            soundEnabled = soundEnabled,
            musicEnabled = musicEnabled,
            onBackClick = {
              if (gameState.phase == TurnPhase.GAME_OVER) onExitToLobby(true)
              else showExitConfirm = true
            },
            onToggleSound = onToggleSound,
            onToggleMusic = onToggleMusic,
            onRestart = onRestartMatch,
          )

          // Top Row: Red Home Pod (Left) & Green Home Pod (Right) with Dice beside each Home
          Row(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CornerHomeSlot(
              player = playersByCorner[PlayerColor.RED],
              gameState = gameState,
              diceOnRight = true,
              canInteract = canInteract,
              onDiceTap = onDiceTap,
              modifier = Modifier.weight(1f),
            )
            CornerHomeSlot(
              player = playersByCorner[PlayerColor.GREEN],
              gameState = gameState,
              diceOnRight = false,
              canInteract = canInteract,
              onDiceTap = onDiceTap,
              modifier = Modifier.weight(1f),
            )
          }

          // Center Square 15x15 Ludo Board with 3D Goti
          BoxWithConstraints(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 4.dp),
            contentAlignment = Alignment.Center,
          ) {
            val boardSide = minOf(maxWidth, maxHeight, 520.dp)
            LudoBoardCanvas(
              gameState = gameState,
              onTokenTapped = { if (canInteract) onTokenTap(it) },
              modifier = Modifier.size(boardSide),
            )
          }

          // Bottom Row: Blue Home Pod (Left) & Yellow Home Pod (Right) with Dice beside each Home
          Row(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CornerHomeSlot(
              player = playersByCorner[PlayerColor.BLUE],
              gameState = gameState,
              diceOnRight = true,
              canInteract = canInteract,
              onDiceTap = onDiceTap,
              modifier = Modifier.weight(1f),
            )
            CornerHomeSlot(
              player = playersByCorner[PlayerColor.YELLOW],
              gameState = gameState,
              diceOnRight = false,
              canInteract = canInteract,
              onDiceTap = onDiceTap,
              modifier = Modifier.weight(1f),
            )
          }

          // Compact Turn Event Status Pill
          TurnBannerPill(
            gameState = gameState,
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(bottom = 4.dp),
          )
        }
      }
    }

    // Victory Celebration Podium Overlay
    if (gameState.phase == TurnPhase.GAME_OVER) {
      VictoryPodiumOverlay(
        gameState = gameState,
        onPlayAgain = onRestartMatch,
        onBackToLobby = { onExitToLobby(true) },
      )
    }
  }

  if (showExitConfirm) {
    AlertDialog(
      onDismissRequest = { showExitConfirm = false },
      containerColor = RoyalNavyCard,
      titleContentColor = ImperialGoldBright,
      textContentColor = TextOnNavy,
      title = { Text(stringResource(R.string.exit_match_title)) },
      text = { Text(stringResource(R.string.exit_match_body)) },
      confirmButton = {
        TextButton(
          onClick = {
            showExitConfirm = false
            onExitToLobby(false)
          }
        ) {
          Text("Pause to Lobby", color = ImperialGold, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        Row {
          TextButton(
            onClick = {
              showExitConfirm = false
              onExitToLobby(true)
            }
          ) {
            Text("End Match", color = DangerCoral)
          }
          TextButton(onClick = { showExitConfirm = false }) {
            Text(stringResource(R.string.cancel_stay), color = TextMutedOnNavy)
          }
        }
      },
    )
  }
}

@Composable
private fun BoardTopBar(
  titleText: String,
  showRestart: Boolean,
  soundEnabled: Boolean,
  musicEnabled: Boolean,
  onBackClick: () -> Unit,
  onToggleSound: () -> Unit,
  onToggleMusic: () -> Unit,
  onRestart: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.weight(1f).padding(end = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBackClick, modifier = Modifier.testTag("board_back_button")) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Return to lobby",
          tint = TextOnNavy,
        )
      }
      Spacer(modifier = Modifier.width(4.dp))
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = RoyalNavyCard,
        border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.45f)),
      ) {
        Text(
          text = titleText,
          style = MaterialTheme.typography.labelLarge,
          color = ImperialGoldBright,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
      }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = onToggleMusic, modifier = Modifier.testTag("board_music_button")) {
        Icon(
          imageVector =
            if (musicEnabled) Icons.Rounded.MusicNote
            else Icons.Rounded.MusicOff,
          contentDescription = stringResource(R.string.settings_music),
          tint = if (musicEnabled) ImperialGold else TextMutedOnNavy,
        )
      }
      IconButton(onClick = onToggleSound, modifier = Modifier.testTag("board_sound_button")) {
        Icon(
          imageVector =
            if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp
            else Icons.AutoMirrored.Rounded.VolumeOff,
          contentDescription = stringResource(R.string.settings_sound),
          tint = if (soundEnabled) ImperialGold else TextMutedOnNavy,
        )
      }
      if (showRestart) {
        IconButton(onClick = onRestart, modifier = Modifier.testTag("board_restart_button")) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = "Restart match",
            tint = TextOnNavy,
          )
        }
      }
    }
  }
}

@Composable
private fun CornerHomeSlot(
  player: PlayerState?,
  gameState: LudoGameState,
  diceOnRight: Boolean,
  canInteract: Boolean,
  onDiceTap: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (player == null) {
    Spacer(modifier = modifier.height(64.dp))
  } else {
    CornerHomePod(
      player = player,
      gameState = gameState,
      diceOnRight = diceOnRight,
      canInteract = canInteract,
      onDiceTap = onDiceTap,
      modifier = modifier,
    )
  }
}

/**
 * Combines the player's Home Yard banner + their personal Dice Dock right beside each corner.
 */
@Composable
private fun CornerHomePod(
  player: PlayerState,
  gameState: LudoGameState,
  diceOnRight: Boolean,
  canInteract: Boolean,
  onDiceTap: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isCurrentTurn =
    gameState.currentPlayer.color == player.color && gameState.phase != TurnPhase.GAME_OVER
  val canHumanRoll =
    canInteract && isCurrentTurn && gameState.phase == TurnPhase.WAITING_FOR_ROLL && !player.isBot
  val isRolling = isCurrentTurn && gameState.phase == TurnPhase.ROLLING_DICE
  val tokensNeeded = gameState.config.ruleVariant.tokensToWin

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = if (isCurrentTurn) RoyalNavyElevated else RoyalNavyCard.copy(alpha = 0.85f),
    border =
      BorderStroke(
        width = if (isCurrentTurn) 2.dp else 1.dp,
        color = if (isCurrentTurn) ImperialGold else player.color.primary.copy(alpha = 0.45f),
      ),
    modifier = modifier.height(64.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      val diceComposable: @Composable () -> Unit = {
        DiceView(
          value = if (isCurrentTurn) gameState.diceValue else 6,
          isRolling = isRolling,
          canRoll = canHumanRoll,
          isActiveOwner = isCurrentTurn,
          ownerColor = player.color,
          onClick = onDiceTap,
          size = 52.dp,
          modifier =
            if (isCurrentTurn) Modifier.testTag("dice_roll_button")
            else Modifier.testTag("dice_slot_${player.color.name.lowercase()}"),
        )
      }

      val infoComposable: @Composable () -> Unit = {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier =
              Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(player.color.primary),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (player.isBot) Icons.Rounded.SmartToy else Icons.Rounded.Person,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(14.dp),
            )
          }

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = player.name,
              style = MaterialTheme.typography.labelLarge,
              color = if (isCurrentTurn) ImperialGoldBright else TextOnNavy,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Row(
              horizontalArrangement = Arrangement.spacedBy(3.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              repeat(tokensNeeded) { idx ->
                val filled = idx < player.homeCount
                Box(
                  modifier =
                    Modifier
                      .size(7.dp)
                      .clip(CircleShape)
                      .background(
                        if (filled) ImperialGold else player.color.primary.copy(alpha = 0.35f)
                      )
                )
              }
              if (player.capturesCount > 0) {
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                  text = "×${player.capturesCount}",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextMutedOnNavy,
                )
              }
            }
          }
        }
      }

      if (diceOnRight) {
        infoComposable()
        diceComposable()
      } else {
        diceComposable()
        infoComposable()
      }
    }
  }
}

@Composable
private fun TurnBannerPill(
  gameState: LudoGameState,
  modifier: Modifier = Modifier,
) {
  val current = gameState.currentPlayer
  val canHumanRoll = gameState.phase == TurnPhase.WAITING_FOR_ROLL && !current.isBot
  val fallbackPrompt =
    when {
      current.isBot && gameState.phase == TurnPhase.WAITING_FOR_ROLL ->
        "${current.name} ${stringResource(R.string.ai_thinking_prompt)}"
      gameState.phase == TurnPhase.WAITING_FOR_ROLL ->
        "${current.name}: ${stringResource(R.string.roll_dice_prompt)}"
      gameState.phase == TurnPhase.ROLLING_DICE -> "${current.name} is rolling…"
      gameState.phase == TurnPhase.SELECTING_TOKEN && !current.isBot ->
        stringResource(R.string.select_token_prompt)
      else -> gameState.banner?.message ?: ""
    }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = RoyalNavyCard,
    border = BorderStroke(1.2.dp, current.color.primary.copy(alpha = 0.7f)),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(current.color.primary))
      Spacer(modifier = Modifier.width(8.dp))
      AnimatedContent(targetState = gameState.banner?.message ?: fallbackPrompt, label = "banner") { msg ->
        Text(
          text = msg,
          style = MaterialTheme.typography.bodyMedium,
          color = if (canHumanRoll) ImperialGoldBright else TextOnNavy,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun VictoryPodiumOverlay(
  gameState: LudoGameState,
  onPlayAgain: () -> Unit,
  onBackToLobby: () -> Unit,
) {
  val rankedPlayers =
    gameState.winnerOrder.mapNotNull { color -> gameState.players.firstOrNull { it.color == color } }
  val winner = rankedPlayers.firstOrNull() ?: gameState.players.first()

  val infinite = rememberInfiniteTransition(label = "confetti")
  val phase by
    infinite.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
      label = "confetti_phase",
    )

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(RoyalNavyDeep.copy(alpha = 0.86f))
        .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val colors = listOf(ImperialGold, LudoRed, LudoGreen, LudoYellow, LudoBlue)
      for (i in 0 until 26) {
        val xFrac = ((i * 37) % 100) / 100f
        val speed = 0.6f + (i % 4) * 0.25f
        val yFrac = ((phase * speed + (i * 0.13f)) % 1f)
        val sway = sin((phase * 6.28f + i).toDouble()).toFloat() * 18f
        drawCircle(
          color = colors[i % colors.size].copy(alpha = 0.78f),
          radius = (5 + (i % 4) * 2).toFloat(),
          center = Offset(size.width * xFrac + sway, size.height * yFrac),
        )
      }
    }

    Surface(
      shape = RoundedCornerShape(28.dp),
      color = RoyalNavyCard,
      border = BorderStroke(2.dp, ImperialGold),
      shadowElevation = 16.dp,
      modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth().testTag("victory_podium_dialog"),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = winner.color.primary.copy(alpha = 0.22f),
          border = BorderStroke(2.dp, ImperialGold),
          modifier = Modifier.size(68.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.WorkspacePremium,
              contentDescription = null,
              tint = ImperialGold,
              modifier = Modifier.size(38.dp),
            )
          }
        }

        Text(
          text = stringResource(R.string.match_complete_title),
          style = MaterialTheme.typography.displaySmall,
          color = ImperialGoldBright,
        )
        Text(
          text = "${winner.name} claims the Crown!",
          style = MaterialTheme.typography.titleLarge,
          color = TextOnNavy,
        )

        if (gameState.potCoins > 0) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = ImperialGold.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, ImperialGold),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = null,
                tint = ImperialGold,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "+${gameState.potCoins} Virtual Coins Pot Won!",
                style = MaterialTheme.typography.labelLarge,
                color = ImperialGoldBright,
              )
            }
          }
        }

        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          rankedPlayers.forEachIndexed { idx, p ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = if (idx == 0) ImperialGold.copy(alpha = 0.16f) else RoyalNavyBase,
              border =
                BorderStroke(
                  1.dp,
                  if (idx == 0) ImperialGold else RoyalBorder,
                ),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Text(
                    text = "#${idx + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (idx == 0) ImperialGoldBright else TextMutedOnNavy,
                  )
                  Box(
                    modifier = Modifier.size(14.dp).clip(CircleShape).background(p.color.primary)
                  )
                  Text(
                    text = p.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextOnNavy,
                  )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = if (idx == 0) ImperialGold else TextMutedOnNavy,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "${p.homeCount}/${gameState.config.ruleVariant.tokensToWin} Home",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMutedOnNavy,
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
          onClick = onPlayAgain,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = ImperialGold,
              contentColor = OnImperialGold,
            ),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("play_again_button"),
        ) {
          Text(
            text = stringResource(R.string.play_again_cta),
            style = MaterialTheme.typography.titleMedium,
          )
        }

        OutlinedButton(
          onClick = onBackToLobby,
          border = BorderStroke(1.2.dp, RoyalBorder),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("back_to_lobby_button"),
        ) {
          Text(
            text = stringResource(R.string.back_to_lobby_cta),
            style = MaterialTheme.typography.labelLarge,
            color = TextOnNavy,
          )
        }
      }
    }
  }
}
