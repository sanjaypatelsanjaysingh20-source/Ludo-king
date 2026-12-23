package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.online.authStateFlow
import com.example.ui.GameBoardScreen
import com.example.ui.HomeLobbyScreen
import com.example.ui.MatchSetupScreen
import com.example.ui.OnlineAuthScreen
import com.example.ui.OnlineFlowHost
import com.example.ui.theme.LudoKingTheme
import com.example.viewmodel.LudoScreen
import com.example.viewmodel.LudoViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )
    setContent {
      LudoKingTheme {
        LudoKingApp()
      }
    }
  }
}

@Composable
fun LudoKingApp(viewModel: LudoViewModel = viewModel()) {
  val screen by viewModel.currentScreen.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val setupConfig by viewModel.setupConfig.collectAsStateWithLifecycle()
  val gameState by viewModel.gameState.collectAsStateWithLifecycle()
  val lifecycleOwner = LocalLifecycleOwner.current

  DisposableEffect(lifecycleOwner, viewModel) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> viewModel.setForeground(true)
        Lifecycle.Event.ON_PAUSE -> viewModel.setForeground(false)
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  Crossfade(targetState = screen, label = "screen_transition") { current ->
    when (current) {
      LudoScreen.Home -> {
        HomeLobbyScreen(
          settings = settings,
          hasActiveMatch = gameState != null,
          onSelectMode = viewModel::openSetup,
          onOpenOnline = viewModel::openOnlineMode,
          onQuickStart = { mode, rule -> viewModel.startQuickMatch(mode, rule) },
          onResumeMatch = viewModel::resumeActiveMatch,
          onSelectPreferredRule = viewModel::updateSetupRuleVariant,
          onToggleSound = viewModel::toggleSound,
          onToggleMusic = viewModel::toggleMusic,
          onAddFreeCoins = viewModel::addFreeOfflineCoins,
          onClaimDailyBonus = viewModel::claimDailyOfflineBonus,
        )
      }
      is LudoScreen.MatchSetup -> {
        MatchSetupScreen(
          config = setupConfig,
          walletCoins = settings.virtualCoins,
          lastDailyClaimMillis = settings.lastDailyClaimMillis,
          onBack = viewModel::navigateBackFromSetup,
          onPlayerCountSelected = viewModel::updateSetupPlayerCount,
          onRuleVariantSelected = viewModel::updateSetupRuleVariant,
          onStakeSelected = viewModel::updateSetupStake,
          onAddFreeCoins = viewModel::addFreeOfflineCoins,
          onClaimDailyBonus = viewModel::claimDailyOfflineBonus,
          onPlayerNameChanged = viewModel::updatePlayerName,
          onTogglePlayerBot = viewModel::togglePlayerBot,
          onCyclePlayerColor = viewModel::cyclePlayerColor,
          onStartMatch = viewModel::startMatchFromSetup,
        )
      }
      LudoScreen.Board -> {
        val activeState = gameState
        if (activeState != null) {
          GameBoardScreen(
            gameState = activeState,
            soundEnabled = settings.soundEnabled,
            musicEnabled = settings.musicEnabled,
            onDiceTap = viewModel::onDiceTapped,
            onTokenTap = viewModel::onTokenTapped,
            onToggleSound = viewModel::toggleSound,
            onToggleMusic = viewModel::toggleMusic,
            onRestartMatch = viewModel::restartMatch,
            onExitToLobby = { abandon -> viewModel.returnToLobby(abandon) },
          )
        }
      }
      LudoScreen.Online -> {
        OnlineAuthGate(
          soundEnabled = settings.soundEnabled,
          musicEnabled = settings.musicEnabled,
          onToggleSound = viewModel::toggleSound,
          onToggleMusic = viewModel::toggleMusic,
          onBackToOfflineLobby = viewModel::navigateBackFromOnline,
        )
      }
    }
  }
}

@Composable
private fun OnlineAuthGate(
  soundEnabled: Boolean,
  musicEnabled: Boolean,
  onToggleSound: () -> Unit,
  onToggleMusic: () -> Unit,
  onBackToOfflineLobby: () -> Unit,
) {
  val auth = Firebase.auth
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
  val user = currentUser
  if (user == null) {
    OnlineAuthScreen(
      onBackToOfflineLobby = onBackToOfflineLobby,
      onAuthSuccess = {},
    )
  } else {
    key(user.uid) {
      OnlineFlowHost(
        currentUserId = user.uid,
        displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Royal Player",
        soundEnabled = soundEnabled,
        musicEnabled = musicEnabled,
        onToggleSound = onToggleSound,
        onToggleMusic = onToggleMusic,
        onBackToOfflineLobby = onBackToOfflineLobby,
      )
    }
  }
}
