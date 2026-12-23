package com.example.online

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffectsManager
import com.example.data.DAILY_BONUS_COINS
import com.example.engine.LudoEngine
import com.example.model.RuleVariant
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

data class OnlineActionState(
  val isBusy: Boolean = false,
  val isRollingDice: Boolean = false,
  val errorMessage: String? = null,
)

class OnlineViewModel(
  private val repository: OnlineRepository,
  val currentUserId: String,
  val currentDisplayName: String,
) : ViewModel() {

  private val soundManager = SoundEffectsManager()
  private val _activeRoomCode = MutableStateFlow<String?>(null)
  val activeRoomCode: StateFlow<String?> = _activeRoomCode.asStateFlow()

  private val _actionState = MutableStateFlow(OnlineActionState())
  val actionState: StateFlow<OnlineActionState> = _actionState.asStateFlow()

  private val recordedOutcomeRooms = mutableSetOf<String>()

  init {
    viewModelScope.launch {
      repository.ensureUserProfile(currentDisplayName)
    }
  }

  val userProfile: StateFlow<UiState<UserProfile?>> =
    repository
      .observeUserProfile(currentUserId)
      .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing profile", rootError)
        emit(UiState.Error(rootError.message ?: "Failed to load profile"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val leaderboard: StateFlow<UiState<List<LeaderboardEntry>>> =
    repository
      .observeLeaderboard()
      .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing leaderboard", rootError)
        emit(UiState.Error(rootError.message ?: "Failed to load leaderboard"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val myRooms: StateFlow<UiState<List<OnlineRoom>>> =
    repository
      .observeMyRooms(currentUserId)
      .map<List<OnlineRoom>, UiState<List<OnlineRoom>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing my rooms", rootError)
        emit(UiState.Error(rootError.message ?: "Failed to load active rooms"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val publicWaitingRooms: StateFlow<UiState<List<OnlineRoom>>> =
    repository
      .observePublicWaitingRooms()
      .map<List<OnlineRoom>, UiState<List<OnlineRoom>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing public rooms", rootError)
        emit(UiState.Error(rootError.message ?: "Failed to load public tables"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  @OptIn(ExperimentalCoroutinesApi::class)
  val activeRoom: StateFlow<UiState<OnlineRoom?>> =
    _activeRoomCode
      .flatMapLatest { code ->
        if (code.isNullOrBlank()) {
          flowOf<UiState<OnlineRoom?>>(UiState.Success(null))
        } else {
          repository
            .observeRoom(code)
            .map<OnlineRoom?, UiState<OnlineRoom?>> { room ->
              if (room != null && room.status == "FINISHED" && recordedOutcomeRooms.add(room.roomCode)) {
                val seatIndex = room.memberUids.indexOf(currentUserId)
                val myColor = room.playerColors.getOrNull(seatIndex)
                val didWin = myColor != null && room.winnerColors.firstOrNull() == myColor
                val prize = if (didWin) room.potCoins else 0L
                viewModelScope.launch { repository.recordMatchOutcome(didWin, prize) }
              }
              UiState.Success(room)
            }
            .catch { error ->
              val firestoreError =
                generateSequence(error) { it.cause }
                  .filterIsInstance<FirebaseFirestoreException>()
                  .firstOrNull()
              if (firestoreError == null && error is CancellationException) throw error
              val rootError = firestoreError ?: error
              Log.w(TAG, "Error observing room $code", rootError)
              emit(UiState.Error(rootError.message ?: "Connection to room lost"))
            }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Success(null),
      )

  fun setSoundEnabled(enabled: Boolean) {
    soundManager.enabled = enabled
  }

  fun clearError() {
    _actionState.value = _actionState.value.copy(errorMessage = null)
  }

  fun openRoom(roomCode: String) {
    _activeRoomCode.value = roomCode.trim().uppercase()
  }

  fun closeRoom() {
    _activeRoomCode.value = null
  }

  fun addFreeCoins(amount: Long) {
    if (_actionState.value.isBusy) return
    viewModelScope.launch {
      _actionState.value = OnlineActionState(isBusy = true)
      val result = repository.addFreeVirtualCoins(amount, currentDisplayName)
      _actionState.value =
        result.fold(
          onSuccess = {
            OnlineActionState(isBusy = false, errorMessage = "+$amount free Royal Coins added!")
          },
          onFailure = { err ->
            OnlineActionState(isBusy = false, errorMessage = err.localizedMessage ?: "Failed to add coins")
          },
        )
    }
  }

  fun claimDailyBonus() {
    if (_actionState.value.isBusy) return
    viewModelScope.launch {
      _actionState.value = OnlineActionState(isBusy = true)
      val result = repository.claimDailyBonus(currentDisplayName)
      _actionState.value =
        result.fold(
          onSuccess = {
            OnlineActionState(
              isBusy = false,
              errorMessage = "+$DAILY_BONUS_COINS Daily Royal Bonus claimed!",
            )
          },
          onFailure = { err ->
            OnlineActionState(isBusy = false, errorMessage = err.localizedMessage ?: "Could not claim bonus")
          },
        )
    }
  }

  fun createRoom(maxPlayers: Int, ruleVariant: RuleVariant, isPublic: Boolean, entryStake: Long) {
    if (_actionState.value.isBusy) return
    viewModelScope.launch {
      _actionState.value = OnlineActionState(isBusy = true)
      val result = repository.createRoom(currentDisplayName, maxPlayers, ruleVariant, isPublic, entryStake)
      result
        .onSuccess { code ->
          _activeRoomCode.value = code
          _actionState.value = OnlineActionState(isBusy = false)
        }
        .onFailure { err ->
          _actionState.value =
            OnlineActionState(isBusy = false, errorMessage = err.localizedMessage ?: "Failed to create room")
        }
    }
  }

  fun joinRoom(roomCode: String) {
    if (_actionState.value.isBusy) return
    viewModelScope.launch {
      _actionState.value = OnlineActionState(isBusy = true)
      val result = repository.joinRoom(roomCode, currentDisplayName)
      result
        .onSuccess { code ->
          _activeRoomCode.value = code
          _actionState.value = OnlineActionState(isBusy = false)
        }
        .onFailure { err ->
          _actionState.value =
            OnlineActionState(isBusy = false, errorMessage = err.localizedMessage ?: "Could not join room")
        }
    }
  }

  fun startMatch(room: OnlineRoom) {
    if (_actionState.value.isBusy) return
    viewModelScope.launch {
      _actionState.value = OnlineActionState(isBusy = true)
      val result = repository.startMatch(room)
      _actionState.value =
        if (result.isSuccess) OnlineActionState(isBusy = false)
        else OnlineActionState(
          isBusy = false,
          errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Unable to start match",
        )
    }
  }

  fun cancelWaitingRoom(room: OnlineRoom) {
    viewModelScope.launch {
      if (room.hostUid == currentUserId && room.status == "WAITING") {
        repository.deleteWaitingRoom(room.roomCode)
      }
      _activeRoomCode.value = null
    }
  }

  fun rollDice(room: OnlineRoom) {
    if (_actionState.value.isBusy || _actionState.value.isRollingDice) return
    if (room.activeTurnUid() != currentUserId) return
    if (room.turnPhase != "WAITING_FOR_ROLL") return

    viewModelScope.launch {
      _actionState.value = _actionState.value.copy(isBusy = true, isRollingDice = true, errorMessage = null)
      soundManager.playDiceRoll()
      delay(420L)
      val rolled = LudoEngine.rollRandomDice()
      val result = repository.submitDiceRoll(room, rolled)
      _actionState.value =
        OnlineActionState(
          isBusy = false,
          isRollingDice = false,
          errorMessage = result.exceptionOrNull()?.localizedMessage,
        )
    }
  }

  fun moveToken(room: OnlineRoom, tokenId: Int) {
    if (_actionState.value.isBusy) return
    if (room.activeTurnUid() != currentUserId) return
    if (room.turnPhase != "SELECTING_TOKEN") return

    viewModelScope.launch {
      _actionState.value = _actionState.value.copy(isBusy = true, errorMessage = null)
      soundManager.playStepHop(0)
      val result = repository.submitTokenMove(room, tokenId)
      _actionState.value =
        OnlineActionState(
          isBusy = false,
          errorMessage = result.exceptionOrNull()?.localizedMessage,
        )
    }
  }

  private companion object {
    const val TAG = "OnlineVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
