package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GameMode
import com.example.model.MatchConfig
import com.example.model.PlayerSetup
import com.example.model.RuleVariant
import com.example.model.STAKE_OPTIONS
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ImperialGoldBright
import com.example.ui.theme.OnImperialGold
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalNavyBase
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.TextMutedOnNavy
import com.example.ui.theme.TextOnNavy

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchSetupScreen(
  config: MatchConfig,
  walletCoins: Int,
  lastDailyClaimMillis: Long,
  onBack: () -> Unit,
  onPlayerCountSelected: (Int) -> Unit,
  onRuleVariantSelected: (RuleVariant) -> Unit,
  onStakeSelected: (Int) -> Unit,
  onAddFreeCoins: (Int) -> Unit,
  onClaimDailyBonus: () -> Unit,
  onPlayerNameChanged: (Int, String) -> Unit,
  onTogglePlayerBot: (Int) -> Unit,
  onCyclePlayerColor: (Int) -> Unit,
  onStartMatch: () -> Unit,
) {
  BackHandler(onBack = onBack)
  var showWalletDialog by remember { mutableStateOf(false) }
  val hasEnoughCoins = walletCoins >= config.entryStake

  Scaffold(
    containerColor = RoyalNavyDeep,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      CenterAlignedTopAppBar(
        colors =
          TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = RoyalNavyDeep,
            titleContentColor = ImperialGoldBright,
          ),
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("setup_back_button")) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Back to lobby",
              tint = TextOnNavy,
            )
          }
        },
        title = {
          Text(
            text = config.mode.title,
            style = MaterialTheme.typography.headlineMedium,
          )
        },
      )
    },
    bottomBar = {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .background(RoyalNavyDeep.copy(alpha = 0.96f))
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
      ) {
        Button(
          onClick = onStartMatch,
          enabled = hasEnoughCoins,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = ImperialGold,
              contentColor = OnImperialGold,
              disabledContainerColor = RoyalNavyElevated,
              disabledContentColor = TextMutedOnNavy,
            ),
          shape = RoundedCornerShape(18.dp),
          modifier =
            Modifier
              .widthIn(max = 600.dp)
              .fillMaxWidth()
              .height(54.dp)
              .testTag("start_match_button"),
        ) {
          Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text =
              if (!hasEnoughCoins) "Need ${config.entryStake} Coins (Tap Add Coins)"
              else if (config.entryStake > 0) "Stake ${config.entryStake} & Start Match"
              else stringResource(R.string.start_match_cta),
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }
    },
  ) { innerPadding ->
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Brush.verticalGradient(listOf(RoyalNavyDeep, RoyalNavyBase)))
          .padding(innerPadding)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        // Player Count Selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = stringResource(R.string.players_count_label),
            style = MaterialTheme.typography.titleMedium,
            color = TextMutedOnNavy,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            listOf(2, 3, 4).forEach { count ->
              val selected = config.players.size == count
              Surface(
                onClick = { onPlayerCountSelected(count) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) ImperialGold else RoyalNavyCard,
                border =
                  BorderStroke(
                    width = 1.2.dp,
                    color = if (selected) ImperialGold else RoyalBorder,
                  ),
                modifier =
                  Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("player_count_$count"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = "$count Players",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) OnImperialGold else TextOnNavy,
                  )
                }
              }
            }
          }
        }

        // Match Rules Selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = stringResource(R.string.rule_style_label),
            style = MaterialTheme.typography.titleMedium,
            color = TextMutedOnNavy,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            RuleVariant.entries.forEach { variant ->
              val selected = config.ruleVariant == variant
              Surface(
                onClick = { onRuleVariantSelected(variant) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) RoyalNavyElevated else RoyalNavyCard,
                border =
                  BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) ImperialGold else RoyalBorder,
                  ),
                modifier =
                  Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("setup_rule_${variant.name.lowercase()}"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Icon(
                    imageVector =
                      if (variant == RuleVariant.CLASSIC) Icons.Rounded.WorkspacePremium
                      else Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = if (selected) ImperialGold else TextMutedOnNavy,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = variant.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) ImperialGoldBright else TextOnNavy,
                  )
                }
              }
            }
          }
        }

        // Virtual Table Stake Selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.table_stake_label),
              style = MaterialTheme.typography.titleMedium,
              color = TextMutedOnNavy,
            )
            OutlinedButton(
              onClick = { showWalletDialog = true },
              border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.65f)),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.height(48.dp).testTag("setup_add_coins_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = null,
                tint = ImperialGold,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "$walletCoins Coins +",
                style = MaterialTheme.typography.labelLarge,
                color = ImperialGoldBright,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            STAKE_OPTIONS.forEach { stake ->
              val selected = config.entryStake == stake
              Surface(
                onClick = { onStakeSelected(stake) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) ImperialGold else RoyalNavyCard,
                border = BorderStroke(1.dp, if (selected) ImperialGold else RoyalBorder),
                modifier = Modifier.weight(1f).height(48.dp).testTag("stake_option_$stake"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = if (stake == 0) "Free" else "$stake",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) OnImperialGold else TextOnNavy,
                  )
                }
              }
            }
          }

          if (config.entryStake > 0) {
            val totalPot = config.entryStake * config.players.size
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Winner Pot: $totalPot Virtual Coins",
                style = MaterialTheme.typography.bodyMedium,
                color = if (hasEnoughCoins) ImperialGoldBright else DangerCoral,
              )
              if (!hasEnoughCoins) {
                Text(
                  text = "Insufficient coins",
                  style = MaterialTheme.typography.labelSmall,
                  color = DangerCoral,
                )
              }
            }
          }
        }

        // Player Seats
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.customize_players_label),
              style = MaterialTheme.typography.titleMedium,
              color = TextMutedOnNavy,
            )
            Text(
              text = "Tap color orb to swap",
              style = MaterialTheme.typography.bodyMedium,
              color = TextMutedOnNavy,
            )
          }

          config.players.forEachIndexed { index, player ->
            PlayerSetupRow(
              index = index,
              player = player,
              canToggleBot = !(index == 0 && config.mode == GameMode.VS_COMPUTER),
              onNameChange = { onPlayerNameChanged(index, it) },
              onToggleBot = { onTogglePlayerBot(index) },
              onCycleColor = { onCyclePlayerColor(index) },
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }

  if (showWalletDialog) {
    VirtualWalletDialog(
      coins = walletCoins.toLong(),
      lastDailyClaimMillis = lastDailyClaimMillis,
      onAddFreeCoins = onAddFreeCoins,
      onClaimDailyBonus = onClaimDailyBonus,
      onDismiss = { showWalletDialog = false },
    )
  }
}

@Composable
private fun PlayerSetupRow(
  index: Int,
  player: PlayerSetup,
  canToggleBot: Boolean,
  onNameChange: (String) -> Unit,
  onToggleBot: () -> Unit,
  onCycleColor: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = RoyalNavyCard,
    border = BorderStroke(1.2.dp, player.color.primary.copy(alpha = 0.55f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // 48dp touch target color orb
      Box(
        modifier =
          Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onCycleColor)
            .semantics { contentDescription = "Swap color for ${player.name}" }
            .testTag("player_color_$index"),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier =
            Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(
                Brush.radialGradient(
                  colors = listOf(player.color.light, player.color.primary, player.color.dark)
                )
              )
        )
      }

      OutlinedTextField(
        value = player.name,
        onValueChange = onNameChange,
        singleLine = true,
        label = { Text(player.color.displayName) },
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = player.color.primary,
            unfocusedBorderColor = RoyalBorder,
            focusedLabelColor = player.color.primary,
            unfocusedLabelColor = TextMutedOnNavy,
            focusedTextColor = TextOnNavy,
            unfocusedTextColor = TextOnNavy,
            cursorColor = ImperialGold,
          ),
        modifier = Modifier.weight(1f).testTag("player_name_input_$index"),
      )

      Surface(
        onClick = { if (canToggleBot) onToggleBot() },
        enabled = canToggleBot,
        shape = RoundedCornerShape(12.dp),
        color =
          if (player.isBot) RoyalNavyElevated
          else player.color.primary.copy(alpha = 0.22f),
        border =
          BorderStroke(
            1.dp,
            if (player.isBot) RoyalBorder else player.color.primary,
          ),
        modifier = Modifier.height(48.dp).testTag("player_bot_toggle_$index"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = if (player.isBot) Icons.Rounded.SmartToy else Icons.Rounded.Person,
            contentDescription = if (player.isBot) "Bot player" else "Human player",
            tint = if (player.isBot) ImperialGold else TextOnNavy,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = if (player.isBot) "Bot" else "Human",
            style = MaterialTheme.typography.labelLarge,
            color = if (player.isBot) ImperialGoldBright else TextOnNavy,
          )
        }
      }
    }
  }
}
