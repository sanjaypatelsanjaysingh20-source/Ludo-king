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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.model.PlayerColor
import com.example.model.RuleVariant
import com.example.model.STAKE_OPTIONS
import com.example.model.TurnPhase
import com.example.online.LeaderboardEntry
import com.example.online.OnlineRepository
import com.example.online.OnlineRoom
import com.example.online.OnlineViewModel
import com.example.online.UiState
import com.example.online.UserProfile
import com.example.online.attemptAutoSignIn
import com.example.online.onGoogleSignInClicked
import com.example.online.signOutGoogle
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ImperialGoldBright
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.OnImperialGold
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalNavyBase
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextMutedOnNavy
import com.example.ui.theme.TextOnNavy
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineAuthScreen(
  onBackToOfflineLobby: () -> Unit,
  onAuthSuccess: () -> Unit,
) {
  BackHandler(onBack = onBackToOfflineLobby)

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = onAuthSuccess,
      onUnauthenticated = {},
      scope = scope,
    )
  }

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
          IconButton(onClick = onBackToOfflineLobby, modifier = Modifier.testTag("online_auth_back")) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Back to lobby",
              tint = TextOnNavy,
            )
          }
        },
        title = { Text("Online Multiplayer", style = MaterialTheme.typography.headlineMedium) },
      )
    },
  ) { innerPadding ->
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Brush.verticalGradient(listOf(RoyalNavyDeep, RoyalNavyBase)))
          .padding(innerPadding)
          .padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = RoyalNavyCard,
        border = BorderStroke(1.5.dp, ImperialGold.copy(alpha = 0.6f)),
        shadowElevation = 12.dp,
        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Surface(
            shape = CircleShape,
            color = ImperialGold.copy(alpha = 0.16f),
            border = BorderStroke(1.5.dp, ImperialGold),
            modifier = Modifier.size(68.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.Wifi,
                contentDescription = null,
                tint = ImperialGold,
                modifier = Modifier.size(34.dp),
              )
            }
          }

          Text(
            text = "Play Ludo Live",
            style = MaterialTheme.typography.displaySmall,
            color = ImperialGoldBright,
          )
          Text(
            text = "Sign in with Google to host private rooms, share 6-digit codes, or join live open tables with players anywhere.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextMutedOnNavy,
            textAlign = TextAlign.Center,
          )

          if (errorMessage != null) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = DangerCoral.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.5f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = errorMessage!!,
                style = MaterialTheme.typography.bodyMedium,
                color = DangerCoral,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          Button(
            onClick = {
              isLoading = true
              errorMessage = null
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                  isLoading = false
                  onAuthSuccess()
                },
                onAuthError = { msg ->
                  isLoading = false
                  errorMessage = msg
                },
                scope = scope,
                onAuthCancelled = { isLoading = false },
              )
            },
            enabled = !isLoading,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = ImperialGold,
                contentColor = OnImperialGold,
              ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("google_sign_in_button"),
          ) {
            if (isLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = OnImperialGold,
                strokeWidth = 2.5.dp,
              )
            } else {
              Text(
                text = "Sign in with Google",
                style = MaterialTheme.typography.titleMedium,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun OnlineFlowHost(
  currentUserId: String,
  displayName: String,
  soundEnabled: Boolean,
  musicEnabled: Boolean,
  onToggleSound: () -> Unit,
  onToggleMusic: () -> Unit,
  onBackToOfflineLobby: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val onlineViewModel: OnlineViewModel =
    viewModel(
      key = currentUserId,
      factory =
        viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY])
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            OnlineViewModel(
              repository = OnlineRepository(db),
              currentUserId = currentUserId,
              currentDisplayName = displayName,
            )
          }
        },
    )

  LaunchedEffect(soundEnabled) {
    onlineViewModel.setSoundEnabled(soundEnabled)
  }

  val profileState by onlineViewModel.userProfile.collectAsStateWithLifecycle()
  val leaderboardState by onlineViewModel.leaderboard.collectAsStateWithLifecycle()
  val myRoomsState by onlineViewModel.myRooms.collectAsStateWithLifecycle()
  val publicRoomsState by onlineViewModel.publicWaitingRooms.collectAsStateWithLifecycle()
  val activeRoomState by onlineViewModel.activeRoom.collectAsStateWithLifecycle()
  val actionState by onlineViewModel.actionState.collectAsStateWithLifecycle()
  val activeCode by onlineViewModel.activeRoomCode.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(actionState.errorMessage) {
    val msg = actionState.errorMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      onlineViewModel.clearError()
    }
  }

  val currentRoom = (activeRoomState as? UiState.Success)?.data
  when {
    activeCode != null && activeRoomState is UiState.Loading -> {
      BackHandler { onlineViewModel.closeRoom() }
      Box(
        modifier = Modifier.fillMaxSize().background(RoyalNavyDeep),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator(color = ImperialGold)
      }
    }
    activeCode != null && activeRoomState is UiState.Error -> {
      BackHandler { onlineViewModel.closeRoom() }
      OnlineErrorScreen(
        message = (activeRoomState as UiState.Error).message,
        onBack = { onlineViewModel.closeRoom() },
      )
    }
    currentRoom != null && currentRoom.status == "WAITING" -> {
      OnlineWaitingRoomScreen(
        room = currentRoom,
        currentUserId = currentUserId,
        isBusy = actionState.isBusy,
        snackbarHostState = snackbarHostState,
        onBack = { onlineViewModel.cancelWaitingRoom(currentRoom) },
        onStartMatch = { onlineViewModel.startMatch(currentRoom) },
      )
    }
    currentRoom != null && (currentRoom.status == "PLAYING" || currentRoom.status == "FINISHED") -> {
      val baseGameState = remember(currentRoom) { currentRoom.toLudoGameState() }
      val displayState =
        if (actionState.isRollingDice) baseGameState.copy(phase = TurnPhase.ROLLING_DICE)
        else baseGameState
      val isMyTurn = currentRoom.activeTurnUid() == currentUserId

      GameBoardScreen(
        gameState = displayState,
        soundEnabled = soundEnabled,
        musicEnabled = musicEnabled,
        canInteract = isMyTurn && !actionState.isBusy,
        onlineBadge = "ONLINE • ${currentRoom.roomCode}",
        onDiceTap = { onlineViewModel.rollDice(currentRoom) },
        onTokenTap = { tokenId -> onlineViewModel.moveToken(currentRoom, tokenId) },
        onToggleSound = onToggleSound,
        onToggleMusic = onToggleMusic,
        onRestartMatch = { onlineViewModel.closeRoom() },
        onExitToLobby = { _ -> onlineViewModel.closeRoom() },
      )
    }
    else -> {
      OnlineArenaScreen(
        currentUserId = currentUserId,
        currentDisplayName = displayName,
        profileState = profileState,
        leaderboardState = leaderboardState,
        myRoomsState = myRoomsState,
        publicRoomsState = publicRoomsState,
        isBusy = actionState.isBusy,
        snackbarHostState = snackbarHostState,
        onBack = onBackToOfflineLobby,
        onSignOut = {
          signOutGoogle(credentialManager, scope) {
            onBackToOfflineLobby()
          }
        },
        onAddFreeCoins = { amount -> onlineViewModel.addFreeCoins(amount.toLong()) },
        onClaimDailyBonus = { onlineViewModel.claimDailyBonus() },
        onCreateRoom = { maxP, variant, isPublic, stake ->
          onlineViewModel.createRoom(maxP, variant, isPublic, stake)
        },
        onJoinRoom = { code -> onlineViewModel.joinRoom(code) },
        onOpenRoom = { code -> onlineViewModel.openRoom(code) },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OnlineArenaScreen(
  currentUserId: String,
  currentDisplayName: String,
  profileState: UiState<UserProfile?>,
  leaderboardState: UiState<List<LeaderboardEntry>>,
  myRoomsState: UiState<List<OnlineRoom>>,
  publicRoomsState: UiState<List<OnlineRoom>>,
  isBusy: Boolean,
  snackbarHostState: SnackbarHostState,
  onBack: () -> Unit,
  onSignOut: () -> Unit,
  onAddFreeCoins: (Int) -> Unit,
  onClaimDailyBonus: () -> Unit,
  onCreateRoom: (Int, RuleVariant, Boolean, Long) -> Unit,
  onJoinRoom: (String) -> Unit,
  onOpenRoom: (String) -> Unit,
) {
  BackHandler(onBack = onBack)

  var selectedPlayers by remember { mutableIntStateOf(4) }
  var selectedRule by remember { mutableStateOf(RuleVariant.CLASSIC) }
  var selectedStake by remember { mutableIntStateOf(0) }
  var isPublicRoom by remember { mutableStateOf(true) }
  var joinCodeInput by remember { mutableStateOf("") }
  var showWalletDialog by remember { mutableStateOf(false) }
  var showLeaderboardDialog by remember { mutableStateOf(false) }

  Scaffold(
    containerColor = RoyalNavyDeep,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      CenterAlignedTopAppBar(
        colors =
          TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = RoyalNavyDeep,
            titleContentColor = ImperialGoldBright,
          ),
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("online_arena_back")) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Back to lobby",
              tint = TextOnNavy,
            )
          }
        },
        title = { Text("Online Arena", style = MaterialTheme.typography.headlineMedium) },
        actions = {
          IconButton(onClick = onSignOut, modifier = Modifier.testTag("online_sign_out_button")) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Logout,
              contentDescription = "Sign out",
              tint = TextMutedOnNavy,
            )
          }
        },
      )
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
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Player Profile & Virtual Wallet Banner
        val profile = (profileState as? UiState.Success)?.data
        val walletCoins = profile?.virtualCoins ?: 1000L
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = RoyalNavyCard,
          border = BorderStroke(1.2.dp, ImperialGold.copy(alpha = 0.55f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
              ) {
                Surface(
                  shape = CircleShape,
                  color = LudoGreen.copy(alpha = 0.22f),
                  border = BorderStroke(1.5.dp, LudoGreen),
                  modifier = Modifier.size(44.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Rounded.WorkspacePremium,
                      contentDescription = null,
                      tint = ImperialGold,
                    )
                  }
                }
                Column {
                  Text(
                    text = profile?.displayName ?: currentDisplayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextOnNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${profile?.wins ?: 0} Wins • ${profile?.matchesPlayed ?: 0} Matches",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ImperialGoldBright,
                  )
                }
              }
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = SuccessMint.copy(alpha = 0.16f),
              ) {
                Text(
                  text = "ONLINE",
                  style = MaterialTheme.typography.labelSmall,
                  color = SuccessMint,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                onClick = { showWalletDialog = true },
                shape = RoundedCornerShape(12.dp),
                color = RoyalNavyBase,
                border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.65f)),
                modifier = Modifier.weight(1f).height(48.dp).testTag("online_add_coins_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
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
                      text = "$walletCoins Coins",
                      style = MaterialTheme.typography.labelLarge,
                      color = ImperialGoldBright,
                    )
                  }
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.AddCircle,
                      contentDescription = "Add free virtual coins",
                      tint = ImperialGold,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = "Add",
                      style = MaterialTheme.typography.labelLarge,
                      color = TextOnNavy,
                    )
                  }
                }
              }

              OutlinedButton(
                onClick = { showLeaderboardDialog = true },
                border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp).testTag("online_leaderboard_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Leaderboard,
                  contentDescription = null,
                  tint = ImperialGold,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Ranks",
                  style = MaterialTheme.typography.labelLarge,
                  color = ImperialGoldBright,
                )
              }
            }
          }
        }

        // Create Online Room Card
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = RoyalNavyCard,
          border = BorderStroke(1.2.dp, RoyalBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Create Online Room",
              style = MaterialTheme.typography.titleLarge,
              color = ImperialGoldBright,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(2, 3, 4).forEach { count ->
                val selected = selectedPlayers == count
                Surface(
                  onClick = { selectedPlayers = count },
                  shape = RoundedCornerShape(12.dp),
                  color = if (selected) ImperialGold else RoyalNavyElevated,
                  modifier = Modifier.weight(1f).height(48.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = "${count}P",
                      style = MaterialTheme.typography.labelLarge,
                      color = if (selected) OnImperialGold else TextOnNavy,
                    )
                  }
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              RuleVariant.entries.forEach { variant ->
                val selected = selectedRule == variant
                Surface(
                  onClick = { selectedRule = variant },
                  shape = RoundedCornerShape(12.dp),
                  color = if (selected) RoyalNavyElevated else RoyalNavyBase,
                  border =
                    BorderStroke(
                      1.5.dp,
                      if (selected) ImperialGold else RoyalBorder,
                    ),
                  modifier = Modifier.weight(1f).height(48.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = variant.title,
                      style = MaterialTheme.typography.labelLarge,
                      color = if (selected) ImperialGoldBright else TextOnNavy,
                    )
                  }
                }
              }
            }

            // Virtual Table Stake Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              val hasEnoughForStake = walletCoins >= selectedStake.toLong()
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Table Stake (Play-Only Coins)",
                  style = MaterialTheme.typography.labelLarge,
                  color = TextMutedOnNavy,
                )
                if (selectedStake > 0) {
                  Text(
                    text =
                      if (hasEnoughForStake) "Pot: ${selectedStake * selectedPlayers}"
                      else "Insufficient coins",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (hasEnoughForStake) ImperialGoldBright else DangerCoral,
                  )
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                STAKE_OPTIONS.forEach { stake ->
                  val selected = selectedStake == stake
                  Surface(
                    onClick = { selectedStake = stake },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) ImperialGold else RoyalNavyElevated,
                    border = BorderStroke(1.dp, if (selected) ImperialGold else RoyalBorder),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("online_stake_$stake"),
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
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = if (isPublicRoom) Icons.Rounded.Public else Icons.Rounded.Lock,
                  contentDescription = null,
                  tint = ImperialGold,
                )
                Column {
                  Text(
                    text = if (isPublicRoom) "Public Table" else "Friends Only (Code)",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextOnNavy,
                  )
                  Text(
                    text =
                      if (isPublicRoom) "Visible in Open Tables below"
                      else "Join via 6-letter Room Code only",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMutedOnNavy,
                  )
                }
              }
              Switch(
                checked = isPublicRoom,
                onCheckedChange = { isPublicRoom = it },
                colors =
                  SwitchDefaults.colors(
                    checkedThumbColor = OnImperialGold,
                    checkedTrackColor = ImperialGold,
                  ),
              )
            }

            Button(
              onClick = {
                onCreateRoom(selectedPlayers, selectedRule, isPublicRoom, selectedStake.toLong())
              },
              enabled = !isBusy && walletCoins >= selectedStake.toLong(),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = ImperialGold,
                  contentColor = OnImperialGold,
                  disabledContainerColor = RoyalNavyElevated,
                  disabledContentColor = TextMutedOnNavy,
                ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("create_online_room_button"),
            ) {
              Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  if (walletCoins < selectedStake.toLong()) "Add Free Coins to Stake $selectedStake"
                  else if (selectedStake > 0) "Create Table ($selectedStake Coins)"
                  else "Create Room",
                style = MaterialTheme.typography.titleMedium,
              )
            }
          }
        }

        // Join by Room Code Card
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = RoyalNavyCard,
          border = BorderStroke(1.2.dp, RoyalBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Join with Room Code",
              style = MaterialTheme.typography.titleLarge,
              color = TextOnNavy,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = joinCodeInput,
                onValueChange = { joinCodeInput = it.uppercase().take(8) },
                singleLine = true,
                placeholder = { Text("e.g. LK4M8P") },
                colors =
                  OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ImperialGold,
                    unfocusedBorderColor = RoyalBorder,
                    focusedTextColor = TextOnNavy,
                    unfocusedTextColor = TextOnNavy,
                    cursorColor = ImperialGold,
                  ),
                modifier = Modifier.weight(1f).testTag("room_code_input"),
              )
              Button(
                onClick = { onJoinRoom(joinCodeInput) },
                enabled = !isBusy && joinCodeInput.trim().length >= 4,
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = LudoGreen,
                    contentColor = Color.White,
                  ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(54.dp).testTag("join_room_button"),
              ) {
                Text("Join", style = MaterialTheme.typography.titleMedium)
              }
            }
          }
        }

        // My Active Rooms
        val myRooms = (myRoomsState as? UiState.Success)?.data.orEmpty()
        if (myRooms.isNotEmpty()) {
          Text(
            text = "My Active Rooms",
            style = MaterialTheme.typography.titleMedium,
            color = ImperialGoldBright,
          )
          myRooms.forEach { room ->
            OnlineRoomListItem(
              room = room,
              actionLabel = if (room.status == "PLAYING") "Resume" else "Enter",
              onClick = { onOpenRoom(room.roomCode) },
            )
          }
        }

        // Public Open Tables
        Text(
          text = "Open Public Tables",
          style = MaterialTheme.typography.titleMedium,
          color = TextMutedOnNavy,
        )
        when (publicRoomsState) {
          is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
              CircularProgressIndicator(color = ImperialGold, modifier = Modifier.size(28.dp))
            }
          }
          is UiState.Error -> {
            Text(
              text = publicRoomsState.message,
              style = MaterialTheme.typography.bodyMedium,
              color = DangerCoral,
            )
          }
          is UiState.Success -> {
            val openRooms = publicRoomsState.data
            if (openRooms.isEmpty()) {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = RoyalNavyCard.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, RoyalBorder),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "No open tables right now — create a Public Table above and invite players!",
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextMutedOnNavy,
                  modifier = Modifier.padding(16.dp),
                )
              }
            } else {
              openRooms.forEach { room ->
                OnlineRoomListItem(
                  room = room,
                  actionLabel = "Join",
                  onClick = { onJoinRoom(room.roomCode) },
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }

  if (showWalletDialog) {
    val profile = (profileState as? UiState.Success)?.data
    VirtualWalletDialog(
      coins = profile?.virtualCoins ?: 1000L,
      lastDailyClaimMillis = profile?.lastDailyBonusEpochMs ?: 0L,
      onAddFreeCoins = onAddFreeCoins,
      onClaimDailyBonus = onClaimDailyBonus,
      onDismiss = { showWalletDialog = false },
    )
  }

  if (showLeaderboardDialog) {
    OnlineLeaderboardDialog(
      leaderboardState = leaderboardState,
      currentUserId = currentUserId,
      onDismiss = { showLeaderboardDialog = false },
    )
  }
}

@Composable
private fun OnlineRoomListItem(
  room: OnlineRoom,
  actionLabel: String,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = RoyalNavyCard,
    border = BorderStroke(1.dp, RoyalBorder),
    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = ImperialGold.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.5f)),
        ) {
          Text(
            text = room.roomCode,
            style = MaterialTheme.typography.labelLarge,
            color = ImperialGoldBright,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
        Column {
          Text(
            text = "${room.playerNames.firstOrNull() ?: "Host"}'s Table",
            style = MaterialTheme.typography.titleMedium,
            color = TextOnNavy,
          )
          val stakeText =
            if (room.entryStake > 0L) "Stake: ${room.entryStake} • Pot: ${room.potCoins}"
            else "Free Table"
          Text(
            text = "${room.memberUids.size}/${room.maxPlayers} Players • ${room.ruleVariant} • $stakeText",
            style = MaterialTheme.typography.bodyMedium,
            color = if (room.entryStake > 0L) ImperialGoldBright else TextMutedOnNavy,
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(10.dp),
        color = LudoGreen,
      ) {
        Text(
          text = actionLabel,
          style = MaterialTheme.typography.labelLarge,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OnlineWaitingRoomScreen(
  room: OnlineRoom,
  currentUserId: String,
  isBusy: Boolean,
  snackbarHostState: SnackbarHostState,
  onBack: () -> Unit,
  onStartMatch: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val clipboard = LocalClipboardManager.current
  val isHost = room.hostUid == currentUserId
  var copied by remember { mutableStateOf(false) }

  Scaffold(
    containerColor = RoyalNavyDeep,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      CenterAlignedTopAppBar(
        colors =
          TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = RoyalNavyDeep,
            titleContentColor = ImperialGoldBright,
          ),
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("waiting_room_back")) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Leave room",
              tint = TextOnNavy,
            )
          }
        },
        title = { Text("Room Lobby", style = MaterialTheme.typography.headlineMedium) },
      )
    },
  ) { innerPadding ->
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Brush.verticalGradient(listOf(RoyalNavyDeep, RoyalNavyBase)))
          .padding(innerPadding)
          .padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = RoyalNavyCard,
          border = BorderStroke(1.5.dp, ImperialGold),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "SHARE ROOM CODE",
              style = MaterialTheme.typography.labelSmall,
              color = TextMutedOnNavy,
            )
            Text(
              text = room.roomCode,
              style = MaterialTheme.typography.displayLarge,
              color = ImperialGoldBright,
            )
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = ImperialGold.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.45f)),
            ) {
              Text(
                text =
                  if (room.entryStake > 0L) "Stake: ${room.entryStake} • Pot: ${room.potCoins} Coins"
                  else "Friendly Free Table",
                style = MaterialTheme.typography.labelLarge,
                color = ImperialGoldBright,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
              )
            }
            OutlinedButton(
              onClick = {
                clipboard.setText(AnnotatedString(room.roomCode))
                copied = true
              },
              border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.6f)),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.height(48.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = null,
                tint = ImperialGold,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (copied) "Copied!" else "Copy Code",
                color = ImperialGoldBright,
              )
            }
          }
        }

        // Player Seats
        val maxSeats = room.maxPlayers.toInt().coerceIn(2, 4)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          for (seat in 0 until maxSeats) {
            val joinedUid = room.memberUids.getOrNull(seat)
            val joinedName = room.playerNames.getOrNull(seat)
            val colorName = room.playerColors.getOrNull(seat)
            val color =
              PlayerColor.entries.firstOrNull { it.name == colorName }
                ?: PlayerColor.entries[seat % PlayerColor.entries.size]

            Surface(
              shape = RoundedCornerShape(16.dp),
              color = if (joinedUid != null) RoyalNavyCard else RoyalNavyBase,
              border =
                BorderStroke(
                  1.2.dp,
                  if (joinedUid != null) color.primary else RoyalBorder,
                ),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Box(
                    modifier =
                      Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (joinedUid != null) color.primary else RoyalBorder)
                  )
                  Text(
                    text = joinedName ?: "Waiting for player…",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (joinedUid != null) TextOnNavy else TextMutedOnNavy,
                  )
                }
                if (joinedUid == room.hostUid) {
                  Text(
                    text = "HOST",
                    style = MaterialTheme.typography.labelSmall,
                    color = ImperialGoldBright,
                  )
                } else if (joinedUid == currentUserId) {
                  Text(
                    text = "YOU",
                    style = MaterialTheme.typography.labelSmall,
                    color = SuccessMint,
                  )
                }
              }
            }
          }
        }
      }

      Column(
        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (isHost) {
          Button(
            onClick = onStartMatch,
            enabled = !isBusy && room.memberUids.size >= 2,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = ImperialGold,
                contentColor = OnImperialGold,
              ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("start_online_match_button"),
          ) {
            Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text =
                if (room.memberUids.size >= 2) "Start Online Match"
                else "Waiting for 1 more player…",
              style = MaterialTheme.typography.titleMedium,
            )
          }
        } else {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = RoyalNavyCard,
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              CircularProgressIndicator(
                color = ImperialGold,
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = "Waiting for host to start the match…",
                style = MaterialTheme.typography.bodyLarge,
                color = TextOnNavy,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun OnlineErrorScreen(message: String, onBack: () -> Unit) {
  Box(
    modifier = Modifier.fillMaxSize().background(RoyalNavyDeep).padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = RoyalNavyCard,
      border = BorderStroke(1.dp, DangerCoral),
      modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("Connection Error", style = MaterialTheme.typography.headlineMedium, color = DangerCoral)
        Text(message, style = MaterialTheme.typography.bodyLarge, color = TextOnNavy, textAlign = TextAlign.Center)
        Button(onClick = onBack, modifier = Modifier.height(48.dp)) {
          Text("Back to Online Arena")
        }
      }
    }
  }
}

@Composable
private fun OnlineLeaderboardDialog(
  leaderboardState: UiState<List<LeaderboardEntry>>,
  currentUserId: String,
  onDismiss: () -> Unit,
) {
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
        modifier = Modifier.size(52.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = ImperialGold,
            modifier = Modifier.size(28.dp),
          )
        }
      }
    },
    title = {
      Text(
        text = "Royal Leaderboard",
        style = MaterialTheme.typography.headlineMedium,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Friendly rankings • Play-only virtual coins",
          style = MaterialTheme.typography.labelSmall,
          color = SuccessMint,
        )
        when (leaderboardState) {
          is UiState.Loading -> {
            Box(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(color = ImperialGold, modifier = Modifier.size(26.dp))
            }
          }
          is UiState.Error -> {
            Text(
              text = leaderboardState.message,
              style = MaterialTheme.typography.bodyMedium,
              color = DangerCoral,
            )
          }
          is UiState.Success -> {
            val entries = leaderboardState.data
            if (entries.isEmpty()) {
              Text(
                text = "Play online matches or add free coins to appear on the Royal Leaderboard!",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMutedOnNavy,
              )
            } else {
              entries.forEachIndexed { index, entry ->
                val isMe = entry.userId == currentUserId
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = if (isMe) ImperialGold.copy(alpha = 0.16f) else RoyalNavyBase,
                  border =
                    BorderStroke(
                      1.dp,
                      if (isMe) ImperialGold else RoyalBorder,
                    ),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      modifier = Modifier.weight(1f),
                    ) {
                      Text(
                        text = "#${index + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (index < 3) ImperialGoldBright else TextMutedOnNavy,
                        fontWeight = FontWeight.Bold,
                      )
                      Column {
                        Text(
                          text = if (isMe) "${entry.displayName} (You)" else entry.displayName,
                          style = MaterialTheme.typography.bodyLarge,
                          color = TextOnNavy,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = "${entry.wins}W / ${entry.matchesPlayed}M",
                          style = MaterialTheme.typography.labelSmall,
                          color = TextMutedOnNavy,
                        )
                      }
                    }
                    Text(
                      text = "${entry.virtualCoins}",
                      style = MaterialTheme.typography.titleMedium,
                      color = ImperialGoldBright,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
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
        modifier = Modifier.height(48.dp).testTag("close_leaderboard_dialog"),
      ) {
        Text("Close", fontWeight = FontWeight.Bold)
      }
    },
  )
}
