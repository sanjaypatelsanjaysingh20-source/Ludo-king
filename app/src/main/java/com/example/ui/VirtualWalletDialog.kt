package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DAILY_BONUS_COINS
import com.example.data.DAILY_BONUS_COOLDOWN_MS
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ImperialGoldBright
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.OnImperialGold
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalNavyBase
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextMutedOnNavy
import com.example.ui.theme.TextOnNavy

@Composable
fun VirtualWalletDialog(
  coins: Long,
  lastDailyClaimMillis: Long,
  onAddFreeCoins: (Int) -> Unit,
  onClaimDailyBonus: () -> Unit,
  onDismiss: () -> Unit,
) {
  val now = System.currentTimeMillis()
  val elapsed = now - lastDailyClaimMillis
  val canClaimDaily = lastDailyClaimMillis <= 0L || elapsed >= DAILY_BONUS_COOLDOWN_MS
  val remainingHours =
    if (canClaimDaily) 0L else (((DAILY_BONUS_COOLDOWN_MS - elapsed) / 3_600_000L) + 1L)

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = RoyalNavyCard,
    titleContentColor = ImperialGoldBright,
    textContentColor = TextOnNavy,
    icon = {
      Surface(
        shape = CircleShape,
        color = ImperialGold.copy(alpha = 0.16f),
        border = BorderStroke(1.5.dp, ImperialGold),
        modifier = Modifier.size(56.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.MonetizationOn,
            contentDescription = null,
            tint = ImperialGold,
            modifier = Modifier.size(32.dp),
          )
        }
      }
    },
    title = {
      Text(
        text = stringResource(R.string.virtual_coins_title),
        style = MaterialTheme.typography.headlineMedium,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Current balance display
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = RoyalNavyBase,
          border = BorderStroke(1.2.dp, ImperialGold.copy(alpha = 0.6f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "CURRENT VIRTUAL BALANCE",
              style = MaterialTheme.typography.labelSmall,
              color = TextMutedOnNavy,
            )
            Text(
              text = "$coins Royal Coins",
              style = MaterialTheme.typography.headlineMedium,
              color = ImperialGoldBright,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = stringResource(R.string.virtual_coins_disclaimer),
              style = MaterialTheme.typography.labelSmall,
              color = SuccessMint,
            )
          }
        }

        // Daily Royal Bonus
        Button(
          onClick = onClaimDailyBonus,
          enabled = canClaimDaily,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = LudoGreen,
              contentColor = TextOnNavy,
              disabledContainerColor = RoyalNavyElevated,
              disabledContentColor = TextMutedOnNavy,
            ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("claim_daily_bonus_button"),
        ) {
          Icon(imageVector = Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text =
              if (canClaimDaily) "Claim Daily Bonus (+$DAILY_BONUS_COINS)"
              else "Daily Bonus Claimed (${remainingHours}h left)",
            style = MaterialTheme.typography.labelLarge,
          )
        }

        Text(
          text = "Free Play-Only Coin Top-Up",
          style = MaterialTheme.typography.labelLarge,
          color = TextMutedOnNavy,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(250, 500, 1000).forEach { pack ->
            OutlinedButton(
              onClick = { onAddFreeCoins(pack) },
              border = BorderStroke(1.2.dp, ImperialGold.copy(alpha = 0.7f)),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).height(48.dp).testTag("add_coins_$pack"),
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                  imageVector = Icons.Rounded.AddCircle,
                  contentDescription = null,
                  tint = ImperialGold,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "+$pack",
                  style = MaterialTheme.typography.labelLarge,
                  color = ImperialGoldBright,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = ImperialGold,
            contentColor = OnImperialGold,
          ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.height(48.dp).testTag("close_wallet_dialog"),
      ) {
        Text("Done", fontWeight = FontWeight.Bold)
      }
    },
  )
}
