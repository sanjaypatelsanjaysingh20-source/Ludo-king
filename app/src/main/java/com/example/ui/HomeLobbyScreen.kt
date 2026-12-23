package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserSettings
import com.example.model.GameMode
import com.example.model.RuleVariant
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ImperialGoldBright
import com.example.ui.theme.ImperialGoldDeep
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

@Composable
fun HomeLobbyScreen(
  settings: UserSettings,
  hasActiveMatch: Boolean,
  onSelectMode: (GameMode) -> Unit,
  onOpenOnline: () -> Unit,
  onQuickStart: (GameMode, RuleVariant) -> Unit,
  onResumeMatch: () -> Unit,
  onSelectPreferredRule: (RuleVariant) -> Unit,
  onToggleSound: () -> Unit,
  onToggleMusic: () -> Unit,
  onAddFreeCoins: (Int) -> Unit,
  onClaimDailyBonus: () -> Unit,
) {
  var showRulesDialog by remember { mutableStateOf(false) }
  var showWalletDialog by remember { mutableStateOf(false) }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(RoyalNavyDeep, RoyalNavyBase, Color(0xFF0A102B))
          )
        )
        .windowInsetsPadding(WindowInsets.safeDrawing)
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Top Header Bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = CircleShape,
              color = ImperialGold.copy(alpha = 0.16f),
              border = BorderStroke(1.5.dp, ImperialGold.copy(alpha = 0.6f)),
              modifier = Modifier.size(44.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.WorkspacePremium,
                  contentDescription = null,
                  tint = ImperialGold,
                  modifier = Modifier.size(26.dp),
                )
              }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = ImperialGoldBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = stringResource(R.string.tagline_royal),
                style = MaterialTheme.typography.bodyMedium,
                color = TextMutedOnNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onToggleSound,
              modifier = Modifier.testTag("toggle_sound_button"),
            ) {
              Icon(
                imageVector =
                  if (settings.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp
                  else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = stringResource(R.string.settings_sound),
                tint = if (settings.soundEnabled) ImperialGold else TextMutedOnNavy,
              )
            }
            IconButton(
              onClick = onToggleMusic,
              modifier = Modifier.testTag("toggle_music_button"),
            ) {
              Icon(
                imageVector =
                  if (settings.musicEnabled) Icons.Rounded.MusicNote
                  else Icons.Rounded.MusicOff,
                contentDescription = stringResource(R.string.settings_music),
                tint = if (settings.musicEnabled) ImperialGold else TextMutedOnNavy,
              )
            }
            IconButton(
              onClick = { showRulesDialog = true },
              modifier = Modifier.testTag("how_to_play_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                contentDescription = stringResource(R.string.how_to_play_title),
                tint = TextOnNavy,
              )
            }
          }
        }

        // Royal Virtual Coins Wallet Strip
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = RoyalNavyCard,
          border = BorderStroke(1.2.dp, ImperialGold.copy(alpha = 0.55f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f).padding(end = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = null,
                tint = ImperialGold,
                modifier = Modifier.size(28.dp),
              )
              Column {
                Text(
                  text = "${settings.virtualCoins} Royal Coins",
                  style = MaterialTheme.typography.titleMedium,
                  color = ImperialGoldBright,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "Free play-only chips • No cash value",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextMutedOnNavy,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Button(
              onClick = { showWalletDialog = true },
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = ImperialGold,
                  contentColor = OnImperialGold,
                ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.height(48.dp).testTag("open_wallet_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.AddCircle,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.add_free_coins),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }

        // Royal Tabletop Hero Banner
        Card(
          shape = RoundedCornerShape(24.dp),
          border = BorderStroke(1.5.dp, ImperialGold.copy(alpha = 0.45f)),
          colors = CardDefaults.cardColors(containerColor = RoyalNavyCard),
          elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
          modifier = Modifier.fillMaxWidth().height(154.dp),
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            Image(
              painter = painterResource(id = R.drawable.img_hero_banner),
              contentDescription = "Ludo King royal tabletop banner",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier =
                Modifier
                  .fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      colors =
                        listOf(
                          Color.Transparent,
                          RoyalNavyDeep.copy(alpha = 0.45f),
                          RoyalNavyDeep.copy(alpha = 0.92f),
                        )
                    )
                  )
            )
            Row(
              modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(16.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  listOf(LudoRed, LudoGreen, LudoYellow, LudoBlue).forEach { dotColor ->
                    Box(
                      modifier =
                        Modifier
                          .size(10.dp)
                          .clip(CircleShape)
                          .background(dotColor)
                    )
                  }
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "ROYAL TABLETOP EDITION",
                    style = MaterialTheme.typography.labelSmall,
                    color = ImperialGoldBright,
                  )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "2 to 4 Players • Offline Ready",
                  style = MaterialTheme.typography.titleLarge,
                  color = TextOnNavy,
                )
              }

              Button(
                onClick = { onQuickStart(GameMode.VS_COMPUTER, settings.preferredRule) },
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = ImperialGold,
                    contentColor = OnImperialGold,
                  ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(48.dp).testTag("instant_play_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.PlayArrow,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "Play Now", style = MaterialTheme.typography.labelLarge)
              }
            }
          }
        }

        // Resume Active Match Banner if in progress
        AnimatedVisibility(visible = hasActiveMatch) {
          Surface(
            onClick = onResumeMatch,
            shape = RoundedCornerShape(18.dp),
            color = ImperialGold.copy(alpha = 0.14f),
            border = BorderStroke(1.5.dp, ImperialGold),
            modifier = Modifier.fillMaxWidth().testTag("resume_match_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.Casino,
                  contentDescription = null,
                  tint = ImperialGold,
                  modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(
                    text = stringResource(R.string.resume_match_cta),
                    style = MaterialTheme.typography.titleMedium,
                    color = ImperialGoldBright,
                  )
                  Text(
                    text = "Jump right back to your active board",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMutedOnNavy,
                  )
                }
              }
              Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = ImperialGold,
              )
            }
          }
        }

        // Rule Style Toggle (Classic vs Quick)
        Text(
          text = stringResource(R.string.rule_style_label),
          style = MaterialTheme.typography.titleMedium,
          color = TextMutedOnNavy,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          RuleOptionCard(
            title = stringResource(R.string.rules_classic),
            subtitle = stringResource(R.string.rules_classic_desc),
            icon = Icons.Rounded.WorkspacePremium,
            selected = settings.preferredRule == RuleVariant.CLASSIC,
            onClick = { onSelectPreferredRule(RuleVariant.CLASSIC) },
            modifier = Modifier.weight(1f).testTag("lobby_rule_classic"),
          )
          RuleOptionCard(
            title = stringResource(R.string.rules_quick),
            subtitle = stringResource(R.string.rules_quick_desc),
            icon = Icons.Rounded.Bolt,
            selected = settings.preferredRule == RuleVariant.QUICK,
            onClick = { onSelectPreferredRule(RuleVariant.QUICK) },
            modifier = Modifier.weight(1f).testTag("lobby_rule_quick"),
          )
        }

        // Game Mode Cards
        Text(
          text = "Choose Game Mode",
          style = MaterialTheme.typography.titleMedium,
          color = TextMutedOnNavy,
        )

        ModeActionCard(
          title = "Online Multiplayer",
          description = "Create rooms, share codes, or play live tables",
          badge = "LIVE • 2–4P",
          accentColor = ImperialGold,
          icon = Icons.Rounded.Wifi,
          onClick = onOpenOnline,
          modifier = Modifier.testTag("online_multiplayer_card"),
        )

        ModeActionCard(
          title = stringResource(R.string.mode_vs_computer),
          description = stringResource(R.string.mode_vs_computer_desc),
          badge = "SOLO",
          accentColor = LudoBlue,
          icon = Icons.Rounded.SmartToy,
          onClick = { onSelectMode(GameMode.VS_COMPUTER) },
          modifier = Modifier.testTag("vs_computer_card"),
        )

        ModeActionCard(
          title = stringResource(R.string.mode_pass_and_play),
          description = stringResource(R.string.mode_pass_and_play_desc),
          badge = "2–4 LOCAL",
          accentColor = LudoGreen,
          icon = Icons.Rounded.Groups,
          onClick = { onSelectMode(GameMode.PASS_AND_PLAY) },
          modifier = Modifier.testTag("pass_and_play_card"),
        )

        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }

  if (showRulesDialog) {
    RulesDialog(onDismiss = { showRulesDialog = false })
  }
  if (showWalletDialog) {
    VirtualWalletDialog(
      coins = settings.virtualCoins.toLong(),
      lastDailyClaimMillis = settings.lastDailyClaimMillis,
      onAddFreeCoins = onAddFreeCoins,
      onClaimDailyBonus = onClaimDailyBonus,
      onDismiss = { showWalletDialog = false },
    )
  }
}

@Composable
private fun RuleOptionCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    color = if (selected) RoyalNavyElevated else RoyalNavyCard,
    border =
      BorderStroke(
        width = if (selected) 2.dp else 1.dp,
        color = if (selected) ImperialGold else RoyalBorder,
      ),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (selected) ImperialGold else TextMutedOnNavy,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = if (selected) ImperialGoldBright else TextOnNavy,
        )
      }
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = TextMutedOnNavy,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ModeActionCard(
  title: String,
  description: String,
  badge: String,
  accentColor: Color,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = RoyalNavyCard),
    border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.55f)),
    modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = accentColor.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
        modifier = Modifier.size(56.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(30.dp),
          )
        }
      }
      Spacer(modifier = Modifier.width(16.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TextOnNavy,
          )
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = accentColor.copy(alpha = 0.22f),
          ) {
            Text(
              text = badge,
              style = MaterialTheme.typography.labelSmall,
              color = accentColor,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = description,
          style = MaterialTheme.typography.bodyMedium,
          color = TextMutedOnNavy,
        )
      }
      Icon(
        imageVector = Icons.Rounded.PlayArrow,
        contentDescription = "Configure $title",
        tint = ImperialGold,
        modifier = Modifier.size(26.dp),
      )
    }
  }
}

@Composable
private fun RulesDialog(onDismiss: () -> Unit) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = RoyalNavyCard,
    titleContentColor = ImperialGoldBright,
    textContentColor = TextOnNavy,
    icon = {
      Icon(
        imageVector = Icons.Rounded.Star,
        contentDescription = null,
        tint = ImperialGold,
        modifier = Modifier.size(30.dp),
      )
    },
    title = {
      Text(
        text = stringResource(R.string.how_to_play_title),
        style = MaterialTheme.typography.headlineMedium,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RuleBullet("1. Roll a 6", "Roll a 6 to release a token from your Home Yard onto the starting square.")
        RuleBullet("2. Bonus Rolls", "Earn an extra roll whenever you roll a 6, capture an opponent, or reach the center Home.")
        RuleBullet("3. Safe Stars", "Colored start tiles and Star tiles protect all tokens from capture.")
        RuleBullet("4. Three 6s Rule", "Rolling three 6s in a row forfeits that turn.")
        RuleBullet("5. Classic vs Quick", "Classic requires all 4 tokens home; Quick starts 1 token out and needs just 2 home!")
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(
          text = "Got It",
          color = ImperialGold,
          fontWeight = FontWeight.Bold,
        )
      }
    },
  )
}

@Composable
private fun RuleBullet(heading: String, body: String) {
  Column {
    Text(text = heading, style = MaterialTheme.typography.labelLarge, color = ImperialGoldBright)
    Text(text = body, style = MaterialTheme.typography.bodyMedium, color = TextMutedOnNavy)
  }
}
