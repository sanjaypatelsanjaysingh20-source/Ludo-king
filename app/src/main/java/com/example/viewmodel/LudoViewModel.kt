package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.BackgroundMusicManager
import com.example.audio.SoundEffectsManager
import com.example.data.PreferencesRepository
import com.example.data.UserSettings
import com.example.engine.LudoEngine
import com.example.model.GameMode
import com.example.model.LudoGameState
import com.example.model.MatchConfig
import com.example.model.MoveOutcome
import com.example.model.PlayerColor
import com.example.model.RuleVariant
import com.example.model.TurnPhase
import com.example.model.defaultPlayersForCount
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface LudoScreen {
  data object Home : LudoScreen
  data class MatchSetup(val mode: GameMode) : LudoScreen
  data object Board : LudoScreen
  data object Online : LudoScreen
}

class LudoViewModel(application: Application) : AndroidViewModel(application) {

  private val prefsRepo = PreferencesRepository(application.applicationContext)
  private val soundManager = SoundEffectsManager()
  private val musicManager = BackgroundMusicManager()

  val settings: StateFlow<UserSettings> =
    prefsRepo.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = UserSettings(),
    )

  private val _currentScreen = MutableStateFlow<LudoScreen>(LudoScreen.Home)
  val currentScreen: StateFlow<LudoScreen> = _currentScreen.asStateFlow()

  private val _setupConfig = MutableStateFlow(MatchConfig())
  val setupConfig: StateFlow<MatchConfig> = _setupConfig.asStateFlow()

  private val _gameState = MutableStateFlow<LudoGameState?>(null)
  val gameState: StateFlow<LudoGameState?> = _gameState.asStateFlow()

  private var isForeground: Boolean = true
  private var hasLoadedSettings: Boolean = false
  private var turnLoopJob: Job? = null

  init {
    viewModelScope.launch {
      prefsRepo.settingsFlow.collect { current ->
        hasLoadedSettings = true
        soundManager.enabled = current.soundEnabled
        musicManager.updateState(enabled = current.musicEnabled, foreground = isForeground)
      }
    }
  }

  fun setForeground(foreground: Boolean) {
    isForeground = foreground
    if (hasLoadedSettings) {
      musicManager.updateState(enabled = settings.value.musicEnabled, foreground = foreground)
    } else if (!foreground) {
      musicManager.updateState(enabled = false, foreground = false)
    }
  }

  fun openSetup(mode: GameMode) {
    val currentRule = settings.value.preferredRule
    val defaultCount = if (mode == GameMode.VS_COMPUTER) 4 else 2
    _setupConfig.value =
      MatchConfig(
        mode = mode,
        ruleVariant = currentRule,
        players = defaultPlayersForCount(defaultCount, mode),
      )
    _currentScreen.value = LudoScreen.MatchSetup(mode)
  }

  fun startQuickMatch(mode: GameMode, ruleVariant: RuleVariant = settings.value.preferredRule) {
    val count = if (mode == GameMode.VS_COMPUTER) 4 else 2
    val config =
      MatchConfig(
        mode = mode,
        ruleVariant = ruleVariant,
        players = defaultPlayersForCount(count, mode),
      )
    startMatch(config)
  }

  fun updateSetupPlayerCount(count: Int) {
    val current = _setupConfig.value
    _setupConfig.value =
      current.copy(players = defaultPlayersForCount(count, current.mode))
  }

  fun updateSetupRuleVariant(ruleVariant: RuleVariant) {
    _setupConfig.value = _setupConfig.value.copy(ruleVariant = ruleVariant)
    viewModelScope.launch { prefsRepo.setPreferredRule(ruleVariant) }
  }

  fun updateSetupStake(stake: Int) {
    _setupConfig.value = _setupConfig.value.copy(entryStake = stake.coerceAtLeast(0))
  }

  fun addFreeOfflineCoins(amount: Int) {
    viewModelScope.launch { prefsRepo.addVirtualCoins(amount) }
  }

  fun claimDailyOfflineBonus() {
    viewModelScope.launch { prefsRepo.claimDailyBonus() }
  }

  fun updatePlayerName(index: Int, name: String) {
    val current = _setupConfig.value
    val updated =
      current.players.mapIndexed { idx, p ->
        if (idx == index) p.copy(name = name.take(16)) else p
      }
    _setupConfig.value = current.copy(players = updated)
  }

  fun togglePlayerBot(index: Int) {
    val current = _setupConfig.value
    if (index == 0 && current.mode == GameMode.VS_COMPUTER) return
    val updated =
      current.players.mapIndexed { idx, p ->
        if (idx == index) {
          val nowBot = !p.isBot
          val updatedName =
            if (nowBot && p.name.startsWith("Player")) "Royal Bot $idx"
            else if (!nowBot && p.name.startsWith("Royal Bot")) "Player ${idx + 1}"
            else p.name
          p.copy(isBot = nowBot, name = updatedName)
        } else p
      }
    _setupConfig.value = current.copy(players = updated)
  }

  fun cyclePlayerColor(index: Int) {
    val current = _setupConfig.value
    val players = current.players.toMutableList()
    val currentColor = players[index].color
    val allColors = PlayerColor.entries
    val nextColor = allColors[(allColors.indexOf(currentColor) + 1) % allColors.size]
    val swapIndex = players.indexOfFirst { it.color == nextColor }
    if (swapIndex >= 0 && swapIndex != index) {
      players[swapIndex] = players[swapIndex].copy(color = currentColor)
    }
    players[index] = players[index].copy(color = nextColor)
    _setupConfig.value = current.copy(players = players)
  }

  fun startMatchFromSetup() {
    val sanitized =
      _setupConfig.value.copy(
        players =
          _setupConfig.value.players.mapIndexed { idx, p ->
            p.copy(name = p.name.trim().ifEmpty { if (p.isBot) "Bot ${idx + 1}" else "Player ${idx + 1}" })
          }
      )
    viewModelScope.launch {
      if (sanitized.entryStake > 0) {
        val spent = prefsRepo.trySpendVirtualCoins(sanitized.entryStake)
        if (!spent) return@launch
      }
      startMatch(sanitized)
    }
  }

  fun startMatch(config: MatchConfig) {
    turnLoopJob?.cancel()
    _gameState.value = LudoEngine.createInitialState(config)
    _currentScreen.value = LudoScreen.Board
    scheduleAiTurnIfNeeded()
  }

  fun resumeActiveMatch() {
    if (_gameState.value != null) {
      _currentScreen.value = LudoScreen.Board
      scheduleAiTurnIfNeeded()
    }
  }

  fun restartMatch() {
    val currentConfig = _gameState.value?.config ?: return
    viewModelScope.launch {
      val launchConfig =
        if (currentConfig.entryStake > 0 && !prefsRepo.trySpendVirtualCoins(currentConfig.entryStake)) {
          currentConfig.copy(entryStake = 0)
        } else {
          currentConfig
        }
      startMatch(launchConfig)
    }
  }

  fun returnToLobby(abandonMatch: Boolean = false) {
    turnLoopJob?.cancel()
    if (abandonMatch) {
      _gameState.value = null
    }
    _currentScreen.value = LudoScreen.Home
  }

  fun navigateBackFromSetup() {
    _currentScreen.value = LudoScreen.Home
  }

  fun openOnlineMode() {
    _currentScreen.value = LudoScreen.Online
  }

  fun navigateBackFromOnline() {
    _currentScreen.value = LudoScreen.Home
  }

  fun toggleSound() {
    viewModelScope.launch { prefsRepo.setSoundEnabled(!settings.value.soundEnabled) }
  }

  fun toggleMusic() {
    viewModelScope.launch { prefsRepo.setMusicEnabled(!settings.value.musicEnabled) }
  }

  fun onDiceTapped() {
    val state = _gameState.value ?: return
    if (state.phase != TurnPhase.WAITING_FOR_ROLL) return
    if (state.currentPlayer.isBot) return
    performDiceRoll()
  }

  fun onTokenTapped(tokenId: Int) {
    val state = _gameState.value ?: return
    if (state.phase != TurnPhase.SELECTING_TOKEN) return
    if (state.currentPlayer.isBot) return
    if (tokenId !in state.legalTokenIds) return
    turnLoopJob?.cancel()
    animateAndExecuteMove(tokenId)
  }

  private fun performDiceRoll() {
    val current = _gameState.value ?: return
    if (current.phase != TurnPhase.WAITING_FOR_ROLL) return

    turnLoopJob?.cancel()
    turnLoopJob =
      viewModelScope.launch {
        _gameState.update { it?.copy(phase = TurnPhase.ROLLING_DICE) }
        soundManager.playDiceRoll()

        repeat(5) {
          val previewFace = LudoEngine.rollRandomDice()
          _gameState.update { s -> s?.copy(diceValue = previewFace) }
          delay(75L)
        }

        val rolled = LudoEngine.rollRandomDice()
        val afterRoll = LudoEngine.applyDiceRoll(_gameState.value ?: return@launch, rolled)
        _gameState.value = afterRoll

        when (afterRoll.phase) {
          TurnPhase.NO_MOVES_PAUSE -> {
            delay(850L)
            val next = LudoEngine.advanceTurnAfterNoMoves(_gameState.value ?: return@launch)
            _gameState.value = next
            scheduleAiTurnIfNeeded()
          }
          TurnPhase.SELECTING_TOKEN -> {
            if (afterRoll.currentPlayer.isBot) {
              delay(360L)
              val chosenTokenId = LudoEngine.chooseAiToken(afterRoll)
              animateMoveSuspend(chosenTokenId)
            } else if (afterRoll.legalTokenIds.size == 1) {
              delay(340L)
              val currentNow = _gameState.value ?: return@launch
              if (currentNow.phase == TurnPhase.SELECTING_TOKEN && currentNow.legalTokenIds.size == 1) {
                animateMoveSuspend(currentNow.legalTokenIds.first())
              }
            }
          }
          else -> Unit
        }
      }
  }

  private fun animateAndExecuteMove(tokenId: Int) {
    turnLoopJob = viewModelScope.launch { animateMoveSuspend(tokenId) }
  }

  private suspend fun animateMoveSuspend(tokenId: Int) {
    val startState = _gameState.value ?: return
    val playerIdx = startState.currentPlayerIndex
    val player = startState.players[playerIdx]
    val token = player.tokens.firstOrNull { it.id == tokenId } ?: return
    val dice = startState.diceValue

    _gameState.update { it?.copy(phase = TurnPhase.ANIMATING_MOVE, legalTokenIds = emptySet()) }

    if (token.isInYard) {
      soundManager.playStepHop(0)
      updateTokenVisualProgress(playerIdx, tokenId, 0)
      delay(200L)
    } else {
      for (step in 1..dice) {
        val intermediateProgress = (token.progress + step).coerceAtMost(56)
        updateTokenVisualProgress(playerIdx, tokenId, intermediateProgress)
        soundManager.playStepHop(step - 1)
        delay(125L)
      }
    }

    val result = LudoEngine.executeMove(startState, tokenId)
    _gameState.value = result.newState

    when (result.outcome) {
      is MoveOutcome.Captured -> soundManager.playCapture()
      MoveOutcome.ReachedHome -> {
        if (result.newState.phase == TurnPhase.GAME_OVER) {
          soundManager.playVictoryFanfare()
        } else {
          soundManager.playHomeChime()
        }
      }
      else -> {
        if (result.newState.phase == TurnPhase.GAME_OVER) {
          soundManager.playVictoryFanfare()
        }
      }
    }

    if (result.newState.phase == TurnPhase.GAME_OVER && result.newState.potCoins > 0) {
      val winnerColor = result.newState.winnerOrder.firstOrNull()
      val winnerPlayer = result.newState.players.firstOrNull { it.color == winnerColor }
      if (winnerPlayer != null && !winnerPlayer.isBot) {
        prefsRepo.addVirtualCoins(result.newState.potCoins)
      }
    }

    scheduleAiTurnIfNeeded()
  }

  private fun updateTokenVisualProgress(playerIdx: Int, tokenId: Int, progress: Int) {
    _gameState.update { state ->
      if (state == null) return@update null
      val updatedPlayers =
        state.players.mapIndexed { idx, p ->
          if (idx == playerIdx) {
            p.copy(
              tokens = p.tokens.map { t -> if (t.id == tokenId) t.copy(progress = progress) else t }
            )
          } else p
        }
      state.copy(players = updatedPlayers)
    }
  }

  private fun scheduleAiTurnIfNeeded() {
    val state = _gameState.value ?: return
    if (state.phase == TurnPhase.WAITING_FOR_ROLL && state.currentPlayer.isBot) {
      turnLoopJob?.cancel()
      turnLoopJob =
        viewModelScope.launch {
          delay(460L)
          performDiceRoll()
        }
    }
  }

  override fun onCleared() {
    super.onCleared()
    turnLoopJob?.cancel()
    musicManager.release()
  }
}
