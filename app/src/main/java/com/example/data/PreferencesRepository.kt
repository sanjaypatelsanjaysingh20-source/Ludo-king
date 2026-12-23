package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.RuleVariant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ludoDataStore: DataStore<Preferences> by preferencesDataStore(name = "ludo_prefs")

const val DEFAULT_STARTING_COINS = 1000
const val DAILY_BONUS_COINS = 500
const val DAILY_BONUS_COOLDOWN_MS = 86_400_000L

data class UserSettings(
  val soundEnabled: Boolean = true,
  val musicEnabled: Boolean = true,
  val preferredRule: RuleVariant = RuleVariant.CLASSIC,
  val virtualCoins: Int = DEFAULT_STARTING_COINS,
  val lastDailyClaimMillis: Long = 0L,
)

class PreferencesRepository(private val context: Context) {

  private object Keys {
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
    val PREFERRED_RULE = stringPreferencesKey("preferred_rule")
    val VIRTUAL_COINS = intPreferencesKey("virtual_coins")
    val LAST_DAILY_CLAIM_MS = longPreferencesKey("last_daily_claim_ms")
  }

  val settingsFlow: Flow<UserSettings> =
    context.ludoDataStore.data.map { prefs ->
      val ruleName = prefs[Keys.PREFERRED_RULE]
      val rule = RuleVariant.entries.firstOrNull { it.name == ruleName } ?: RuleVariant.CLASSIC
      UserSettings(
        soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
        musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
        preferredRule = rule,
        virtualCoins = (prefs[Keys.VIRTUAL_COINS] ?: DEFAULT_STARTING_COINS).coerceAtLeast(0),
        lastDailyClaimMillis = prefs[Keys.LAST_DAILY_CLAIM_MS] ?: 0L,
      )
    }

  suspend fun setSoundEnabled(enabled: Boolean) {
    context.ludoDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
  }

  suspend fun setMusicEnabled(enabled: Boolean) {
    context.ludoDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
  }

  suspend fun setPreferredRule(rule: RuleVariant) {
    context.ludoDataStore.edit { it[Keys.PREFERRED_RULE] = rule.name }
  }

  suspend fun addVirtualCoins(amount: Int) {
    if (amount <= 0) return
    context.ludoDataStore.edit { prefs ->
      val current = prefs[Keys.VIRTUAL_COINS] ?: DEFAULT_STARTING_COINS
      prefs[Keys.VIRTUAL_COINS] = (current + amount).coerceAtMost(100_000_000)
    }
  }

  suspend fun trySpendVirtualCoins(amount: Int): Boolean {
    if (amount <= 0) return true
    var spent = false
    context.ludoDataStore.edit { prefs ->
      val current = prefs[Keys.VIRTUAL_COINS] ?: DEFAULT_STARTING_COINS
      if (current >= amount) {
        prefs[Keys.VIRTUAL_COINS] = current - amount
        spent = true
      }
    }
    return spent
  }

  suspend fun claimDailyBonus(
    amount: Int = DAILY_BONUS_COINS,
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    var claimed = false
    context.ludoDataStore.edit { prefs ->
      val lastClaim = prefs[Keys.LAST_DAILY_CLAIM_MS] ?: 0L
      if (nowMillis - lastClaim >= DAILY_BONUS_COOLDOWN_MS) {
        val current = prefs[Keys.VIRTUAL_COINS] ?: DEFAULT_STARTING_COINS
        prefs[Keys.VIRTUAL_COINS] = (current + amount).coerceAtMost(100_000_000)
        prefs[Keys.LAST_DAILY_CLAIM_MS] = nowMillis
        claimed = true
      }
    }
    return claimed
  }
}
