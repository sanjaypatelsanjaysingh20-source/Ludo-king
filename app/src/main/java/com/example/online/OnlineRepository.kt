package com.example.online

import android.content.Context
import com.example.R
import com.example.data.DAILY_BONUS_COINS
import com.example.data.DAILY_BONUS_COOLDOWN_MS
import com.example.data.DEFAULT_STARTING_COINS
import com.example.engine.LudoEngine
import com.example.model.PlayerColor
import com.example.model.RuleVariant
import com.example.model.TurnPhase
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class OnlineRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  suspend fun ensureUserProfile(displayName: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val path = "users/$uid"
    return try {
      val userRef = db.collection("users").document(uid)
      val lbRef = db.collection("leaderboard").document(uid)
      val snap = userRef.get().await()
      val lbSnap = lbRef.get().await()
      val cleanName = displayName.trim().ifEmpty { "Royal Player" }.take(40)

      val coins: Long
      val wins: Long
      val matches: Long
      if (!snap.exists()) {
        coins = DEFAULT_STARTING_COINS.toLong()
        wins = 0L
        matches = 0L
        userRef.set(
          mapOf(
            "userId" to uid,
            "displayName" to cleanName,
            "matchesPlayed" to matches,
            "wins" to wins,
            "virtualCoins" to coins,
            "lastDailyBonusEpochMs" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        val currentCoins = snap.getLong("virtualCoins")
        val resolvedName = snap.getString("displayName")?.takeIf { it.isNotBlank() } ?: cleanName
        coins = currentCoins ?: DEFAULT_STARTING_COINS.toLong()
        wins = snap.getLong("wins") ?: 0L
        matches = snap.getLong("matchesPlayed") ?: 0L
        val updates = mutableMapOf<String, Any>()
        if (snap.getString("displayName").isNullOrBlank()) {
          updates["displayName"] = resolvedName
        }
        if (currentCoins == null) {
          updates["virtualCoins"] = coins
          updates["lastDailyBonusEpochMs"] = 0L
        }
        if (updates.isNotEmpty()) {
          updates["updatedAt"] = FieldValue.serverTimestamp()
          userRef.update(updates).await()
        }
      }

      if (!lbSnap.exists()) {
        lbRef.set(
          mapOf(
            "userId" to uid,
            "displayName" to cleanName,
            "virtualCoins" to coins,
            "wins" to wins,
            "matchesPlayed" to matches,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Profile stream requested for another user" }
    val path = "users/$uid"
    emitAll(
      db.collection("users").document(uid)
        .snapshots()
        .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          logStreamError(error, OperationType.GET, path, uid)
          throw error
        }
    )
  }

  fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
    val uid = requireUserId()
    val path = "leaderboard"
    emitAll(
      db.collection(path)
        .orderBy("virtualCoins", Query.Direction.DESCENDING)
        .limit(20)
        .snapshots()
        .map { snap ->
          snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          logStreamError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  suspend fun addFreeVirtualCoins(amount: Long, fallbackDisplayName: String): Result<Long> {
    val safeAmount = amount.coerceIn(1L, 10_000L)
    var path = "users"
    return try {
      val uid = requireUserId()
      path = "users/$uid"
      val userRef = db.collection("users").document(uid)
      val lbRef = db.collection("leaderboard").document(uid)

      val newBalance =
        db.runTransaction { tx ->
          val userSnap = tx.get(userRef)
          val lbSnap = tx.get(lbRef)
          val currentCoins = userSnap.getLong("virtualCoins") ?: DEFAULT_STARTING_COINS.toLong()
          val updatedCoins = (currentCoins + safeAmount).coerceAtMost(100_000_000L)
          val name =
            userSnap.getString("displayName")?.takeIf { it.isNotBlank() }
              ?: fallbackDisplayName.trim().ifEmpty { "Royal Player" }.take(40)
          val matches = userSnap.getLong("matchesPlayed") ?: 0L
          val wins = userSnap.getLong("wins") ?: 0L

          if (!userSnap.exists()) {
            tx.set(
              userRef,
              mapOf(
                "userId" to uid,
                "displayName" to name,
                "matchesPlayed" to matches,
                "wins" to wins,
                "virtualCoins" to updatedCoins,
                "lastDailyBonusEpochMs" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          } else {
            tx.update(
              userRef,
              mapOf(
                "virtualCoins" to updatedCoins,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }

          if (!lbSnap.exists()) {
            tx.set(
              lbRef,
              mapOf(
                "userId" to uid,
                "displayName" to name,
                "virtualCoins" to updatedCoins,
                "wins" to wins,
                "matchesPlayed" to matches,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          } else {
            tx.update(
              lbRef,
              mapOf(
                "virtualCoins" to updatedCoins,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          updatedCoins
        }.await()

      Result.success(newBalance)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun claimDailyBonus(fallbackDisplayName: String): Result<Long> {
    var path = "users"
    return try {
      val uid = requireUserId()
      path = "users/$uid"
      val userRef = db.collection("users").document(uid)
      val lbRef = db.collection("leaderboard").document(uid)
      val now = System.currentTimeMillis()
      val bonus = DAILY_BONUS_COINS.toLong()

      val newBalance =
        db.runTransaction { tx ->
          val userSnap = tx.get(userRef)
          val lbSnap = tx.get(lbRef)
          val lastClaim = userSnap.getLong("lastDailyBonusEpochMs") ?: 0L
          if (now - lastClaim < DAILY_BONUS_COOLDOWN_MS) {
            throw IllegalStateException("Daily Royal Bonus already claimed today. Come back tomorrow!")
          }
          val currentCoins = userSnap.getLong("virtualCoins") ?: DEFAULT_STARTING_COINS.toLong()
          val updatedCoins = (currentCoins + bonus).coerceAtMost(100_000_000L)
          val name =
            userSnap.getString("displayName")?.takeIf { it.isNotBlank() }
              ?: fallbackDisplayName.trim().ifEmpty { "Royal Player" }.take(40)
          val matches = userSnap.getLong("matchesPlayed") ?: 0L
          val wins = userSnap.getLong("wins") ?: 0L

          if (!userSnap.exists()) {
            tx.set(
              userRef,
              mapOf(
                "userId" to uid,
                "displayName" to name,
                "matchesPlayed" to matches,
                "wins" to wins,
                "virtualCoins" to updatedCoins,
                "lastDailyBonusEpochMs" to now,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          } else {
            tx.update(
              userRef,
              mapOf(
                "virtualCoins" to updatedCoins,
                "lastDailyBonusEpochMs" to now,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }

          if (!lbSnap.exists()) {
            tx.set(
              lbRef,
              mapOf(
                "userId" to uid,
                "displayName" to name,
                "virtualCoins" to updatedCoins,
                "wins" to wins,
                "matchesPlayed" to matches,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          } else {
            tx.update(
              lbRef,
              mapOf(
                "virtualCoins" to updatedCoins,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          updatedCoins
        }.await()

      Result.success(newBalance)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  fun observeMyRooms(userId: String): Flow<List<OnlineRoom>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Room list requested for another user" }
    val path = "online_rooms"
    emitAll(
      db.collection(path)
        .whereArrayContains("memberUids", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(OnlineRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter { it.status != "FINISHED" }
            .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }
        .catch { error ->
          logStreamError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  fun observePublicWaitingRooms(): Flow<List<OnlineRoom>> = flow {
    val uid = requireUserId()
    val path = "online_rooms"
    emitAll(
      db.collection(path)
        .whereEqualTo("isPublic", true)
        .whereEqualTo("status", "WAITING")
        .limit(12)
        .snapshots()
        .map { snap ->
          snap.toObjects(OnlineRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter { it.memberUids.size < it.maxPlayers.toInt() }
        }
        .catch { error ->
          logStreamError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  fun observeRoom(roomCode: String): Flow<OnlineRoom?> = flow {
    val uid = requireUserId()
    val normalized = roomCode.trim().uppercase()
    val path = "online_rooms/$normalized"
    emitAll(
      db.collection("online_rooms").document(normalized)
        .snapshots()
        .map { snap ->
          if (!snap.exists()) null
          else snap.toObject(OnlineRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          logStreamError(error, OperationType.GET, path, uid)
          throw error
        }
    )
  }

  suspend fun createRoom(
    displayName: String,
    maxPlayers: Int,
    ruleVariant: RuleVariant,
    isPublic: Boolean,
    entryStake: Long,
  ): Result<String> {
    var path = "online_rooms"
    return try {
      val uid = requireUserId()
      val clampedMax = maxPlayers.coerceIn(2, 4)
      val stake = entryStake.coerceIn(0L, 10_000L)
      val cleanName = displayName.trim().ifEmpty { "Player 1" }.take(20)
      val code = generateRoomCode()
      path = "online_rooms/$code"

      val initialTokens = MutableList(16) { -1L }
      if (ruleVariant.startsWithOneOut) {
        initialTokens[0] = 0L
      }

      val userRef = db.collection("users").document(uid)
      val lbRef = db.collection("leaderboard").document(uid)
      val roomRef = db.collection("online_rooms").document(code)

      db.runTransaction { tx ->
        val userSnap = tx.get(userRef)
        val lbSnap = tx.get(lbRef)
        val currentCoins = userSnap.getLong("virtualCoins") ?: DEFAULT_STARTING_COINS.toLong()
        if (currentCoins < stake) {
          throw IllegalStateException("Need $stake Royal Coins to host this table. Tap Add Coins for free!")
        }

        if (stake > 0L) {
          val remainingCoins = currentCoins - stake
          if (userSnap.exists()) {
            tx.update(
              userRef,
              mapOf("virtualCoins" to remainingCoins, "updatedAt" to FieldValue.serverTimestamp()),
            )
          }
          if (lbSnap.exists()) {
            tx.update(
              lbRef,
              mapOf("virtualCoins" to remainingCoins, "updatedAt" to FieldValue.serverTimestamp()),
            )
          }
        }

        val payload =
          mapOf(
            "hostUid" to uid,
            "roomCode" to code,
            "isPublic" to isPublic,
            "status" to "WAITING",
            "ruleVariant" to ruleVariant.name,
            "maxPlayers" to clampedMax.toLong(),
            "entryStake" to stake,
            "potCoins" to stake,
            "memberUids" to listOf(uid),
            "playerNames" to listOf(cleanName),
            "playerColors" to listOf(PlayerColor.RED.name),
            "tokensFlat" to initialTokens,
            "capturesFlat" to listOf(0L, 0L, 0L, 0L),
            "currentPlayerIndex" to 0L,
            "diceValue" to 6L,
            "consecutiveSixes" to 0L,
            "turnPhase" to TurnPhase.WAITING_FOR_ROLL.name,
            "lastActionMessage" to "$cleanName created room $code",
            "winnerColors" to emptyList<String>(),
            "turnNumber" to 1L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        tx.set(roomRef, payload)
        null
      }.await()

      Result.success(code)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun joinRoom(roomCode: String, displayName: String): Result<String> {
    val cleanCode = roomCode.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
    if (cleanCode.length < 4) {
      return Result.failure(IllegalArgumentException("Enter a valid 6-character room code"))
    }
    val path = "online_rooms/$cleanCode"
    return try {
      val uid = requireUserId()
      val cleanName = displayName.trim().ifEmpty { "Player" }.take(20)
      val roomRef = db.collection("online_rooms").document(cleanCode)
      val userRef = db.collection("users").document(uid)
      val lbRef = db.collection("leaderboard").document(uid)

      db.runTransaction { tx ->
        val snap = tx.get(roomRef)
        val userSnap = tx.get(userRef)
        val lbSnap = tx.get(lbRef)
        if (!snap.exists()) throw IllegalStateException("Room $cleanCode not found")
        val room =
          snap.toObject(OnlineRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: throw IllegalStateException("Room $cleanCode is invalid")

        if (uid in room.memberUids) {
          return@runTransaction null
        }
        if (room.status != "WAITING") {
          throw IllegalStateException("Match already started in room $cleanCode")
        }
        if (room.memberUids.size >= room.maxPlayers.toInt()) {
          throw IllegalStateException("Room $cleanCode is full")
        }

        val stake = room.entryStake.coerceAtLeast(0L)
        val currentCoins = userSnap.getLong("virtualCoins") ?: DEFAULT_STARTING_COINS.toLong()
        if (currentCoins < stake) {
          throw IllegalStateException("Need $stake Royal Coins to join. Tap Add Coins for free!")
        }

        if (stake > 0L) {
          val remainingCoins = currentCoins - stake
          if (userSnap.exists()) {
            tx.update(
              userRef,
              mapOf("virtualCoins" to remainingCoins, "updatedAt" to FieldValue.serverTimestamp()),
            )
          }
          if (lbSnap.exists()) {
            tx.update(
              lbRef,
              mapOf("virtualCoins" to remainingCoins, "updatedAt" to FieldValue.serverTimestamp()),
            )
          }
        }

        val seatIdx = room.memberUids.size
        val nextColor = assignedColorForSeat(seatIdx, room.maxPlayers.toInt())
        val updatedUids = room.memberUids + uid
        val updatedNames = room.playerNames + cleanName
        val updatedColors = room.playerColors + nextColor.name

        val updatedTokens = room.tokensFlat.toMutableList()
        while (updatedTokens.size < 16) updatedTokens.add(-1L)
        if (room.ruleVariant == RuleVariant.QUICK.name) {
          updatedTokens[seatIdx * 4] = 0L
        }

        tx.update(
          roomRef,
          mapOf(
            "memberUids" to updatedUids,
            "playerNames" to updatedNames,
            "playerColors" to updatedColors,
            "tokensFlat" to updatedTokens,
            "potCoins" to (room.potCoins + stake),
            "lastActionMessage" to "$cleanName joined the table",
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        null
      }.await()

      Result.success(cleanCode)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun startMatch(room: OnlineRoom): Result<Unit> {
    val path = "online_rooms/${room.roomCode}"
    return try {
      val uid = requireUserId()
      require(room.hostUid == uid) { "Only the host can start the match" }
      require(room.memberUids.size >= 2) { "At least 2 players are needed to start" }

      val updatedTokens = room.tokensFlat.toMutableList()
      while (updatedTokens.size < 16) updatedTokens.add(-1L)
      if (room.ruleVariant == RuleVariant.QUICK.name) {
        room.memberUids.indices.forEach { seatIdx ->
          updatedTokens[seatIdx * 4] = 0L
        }
      }
      val firstName = room.playerNames.firstOrNull().orEmpty().ifBlank { "Player 1" }

      db.collection("online_rooms").document(room.roomCode).update(
        mapOf(
          "status" to "PLAYING",
          "turnPhase" to TurnPhase.WAITING_FOR_ROLL.name,
          "currentPlayerIndex" to 0L,
          "tokensFlat" to updatedTokens,
          "lastActionMessage" to "Match started! $firstName's turn to roll",
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun submitDiceRoll(room: OnlineRoom, rolledValue: Int): Result<Unit> {
    val path = "online_rooms/${room.roomCode}"
    return try {
      val uid = requireUserId()
      require(room.activeTurnUid() == uid) { "It is not your turn" }

      val currentState = room.toLudoGameState()
      val afterRoll = LudoEngine.applyDiceRoll(currentState, rolledValue)

      val resolvedState =
        if (afterRoll.phase == TurnPhase.NO_MOVES_PAUSE) {
          val advanced = LudoEngine.advanceTurnAfterNoMoves(afterRoll)
          val reason = afterRoll.banner?.message ?: "${currentState.currentPlayer.name} rolled $rolledValue"
          advanced.copy(
            diceValue = rolledValue,
            banner =
              afterRoll.banner?.copy(
                message = "$reason • ${advanced.currentPlayer.name}'s turn"
              ),
          )
        } else {
          afterRoll
        }

      val msg = (resolvedState.banner?.message ?: "Rolled $rolledValue").take(140)
      db.collection("online_rooms").document(room.roomCode).update(
        mapOf(
          "tokensFlat" to resolvedState.toTokensFlat(),
          "capturesFlat" to resolvedState.toCapturesFlat(),
          "currentPlayerIndex" to resolvedState.currentPlayerIndex.toLong(),
          "diceValue" to resolvedState.diceValue.toLong(),
          "consecutiveSixes" to resolvedState.consecutiveSixes.toLong(),
          "turnPhase" to resolvedState.phase.name,
          "lastActionMessage" to msg,
          "winnerColors" to resolvedState.winnerOrder.map { it.name },
          "status" to if (resolvedState.phase == TurnPhase.GAME_OVER) "FINISHED" else "PLAYING",
          "turnNumber" to resolvedState.turnNumber.toLong(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun submitTokenMove(room: OnlineRoom, tokenId: Int): Result<Unit> {
    val path = "online_rooms/${room.roomCode}"
    return try {
      val uid = requireUserId()
      require(room.activeTurnUid() == uid) { "It is not your turn" }

      val currentState = room.toLudoGameState()
      require(tokenId in currentState.legalTokenIds) { "Selected token cannot move" }

      val result = LudoEngine.executeMove(currentState, tokenId)
      val next = result.newState
      val msg = (next.banner?.message ?: "Moved token").take(140)

      db.collection("online_rooms").document(room.roomCode).update(
        mapOf(
          "tokensFlat" to next.toTokensFlat(),
          "capturesFlat" to next.toCapturesFlat(),
          "currentPlayerIndex" to next.currentPlayerIndex.toLong(),
          "diceValue" to next.diceValue.toLong(),
          "consecutiveSixes" to next.consecutiveSixes.toLong(),
          "turnPhase" to next.phase.name,
          "lastActionMessage" to msg,
          "winnerColors" to next.winnerOrder.map { it.name },
          "status" to if (next.phase == TurnPhase.GAME_OVER) "FINISHED" else "PLAYING",
          "turnNumber" to next.turnNumber.toLong(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteWaitingRoom(roomCode: String): Result<Unit> {
    val path = "online_rooms/$roomCode"
    return try {
      val uid = requireUserId()
      val roomRef = db.collection("online_rooms").document(roomCode)
      val userRef = db.collection("users").document(uid)
      val lbRef = db.collection("leaderboard").document(uid)

      db.runTransaction { tx ->
        val roomSnap = tx.get(roomRef)
        val userSnap = tx.get(userRef)
        val lbSnap = tx.get(lbRef)
        if (!roomSnap.exists()) return@runTransaction null
        val hostUid = roomSnap.getString("hostUid")
        val status = roomSnap.getString("status")
        val stake = roomSnap.getLong("entryStake") ?: 0L
        if (hostUid == uid && status == "WAITING") {
          if (stake > 0L) {
            val currentCoins = userSnap.getLong("virtualCoins") ?: DEFAULT_STARTING_COINS.toLong()
            val refunded = (currentCoins + stake).coerceAtMost(100_000_000L)
            if (userSnap.exists()) {
              tx.update(
                userRef,
                mapOf("virtualCoins" to refunded, "updatedAt" to FieldValue.serverTimestamp()),
              )
            }
            if (lbSnap.exists()) {
              tx.update(
                lbRef,
                mapOf("virtualCoins" to refunded, "updatedAt" to FieldValue.serverTimestamp()),
              )
            }
          }
          tx.delete(roomRef)
        }
        null
      }.await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun recordMatchOutcome(didWin: Boolean, prizePot: Long): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val path = "users/$uid"
    return try {
      val userRef = db.collection("users").document(uid)
      val lbRef = db.collection("leaderboard").document(uid)
      val award = if (didWin) prizePot.coerceAtLeast(0L) else 0L

      db.runTransaction { tx ->
        val userSnap = tx.get(userRef)
        val lbSnap = tx.get(lbRef)
        val currentMatches = userSnap.getLong("matchesPlayed") ?: 0L
        val currentWins = userSnap.getLong("wins") ?: 0L
        val currentCoins = userSnap.getLong("virtualCoins") ?: DEFAULT_STARTING_COINS.toLong()
        val newMatches = currentMatches + 1L
        val newWins = currentWins + (if (didWin) 1L else 0L)
        val newCoins = (currentCoins + award).coerceAtMost(100_000_000L)
        val name = userSnap.getString("displayName")?.takeIf { it.isNotBlank() } ?: "Royal Player"

        if (userSnap.exists()) {
          tx.update(
            userRef,
            mapOf(
              "matchesPlayed" to newMatches,
              "wins" to newWins,
              "virtualCoins" to newCoins,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        if (lbSnap.exists()) {
          tx.update(
            lbRef,
            mapOf(
              "displayName" to name,
              "matchesPlayed" to newMatches,
              "wins" to newWins,
              "virtualCoins" to newCoins,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        } else {
          tx.set(
            lbRef,
            mapOf(
              "userId" to uid,
              "displayName" to name,
              "virtualCoins" to newCoins,
              "wins" to newWins,
              "matchesPlayed" to newMatches,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        null
      }.await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  private fun assignedColorForSeat(seatIndex: Int, maxPlayers: Int): PlayerColor {
    return if (maxPlayers == 2) {
      if (seatIndex == 0) PlayerColor.RED else PlayerColor.YELLOW
    } else {
      PlayerColor.entries[seatIndex % PlayerColor.entries.size]
    }
  }

  private fun generateRoomCode(): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    return "LK" + (1..4).map { alphabet[Random.nextInt(alphabet.length)] }.joinToString("")
  }

  private fun logStreamError(
    error: Throwable,
    op: OperationType,
    path: String,
    expectedUid: String,
  ) {
    val firestoreError =
      generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val toLog = firestoreError ?: (error as? Exception)
    if (toLog != null && auth.currentUser?.uid == expectedUid) {
      handleFirestoreError(toLog, op, path)
    }
  }
}
