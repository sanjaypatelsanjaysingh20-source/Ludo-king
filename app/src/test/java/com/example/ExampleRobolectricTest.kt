package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `app name matches Ludo King`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Ludo King", appName)
  }

  @Test
  fun `lobby displays modes, music toggle without vibrate option, and launches board via instant play`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Ludo King").assertIsDisplayed()
    composeTestRule.onNodeWithTag("toggle_sound_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("toggle_music_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("toggle_haptics_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("online_multiplayer_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("vs_computer_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("pass_and_play_card").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("instant_play_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("board_music_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("ludo_board_canvas").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dice_roll_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dice_slot_green").assertIsDisplayed()
  }

  @Test
  fun `lobby virtual coins wallet opens and adds free play-only coins`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("open_wallet_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("claim_daily_bonus_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("add_coins_500").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.waitUntil(timeoutMillis = 3_000) {
      composeTestRule.onAllNodesWithText("1500 Royal Coins").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("close_wallet_dialog").performClick()
    composeTestRule.waitForIdle()
  }
}
