package com.example.usbclightcontroller

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented tests for MainActivity.
 *
 * Verifies that the main screen renders correctly with expected UI elements.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainScreen_displaysAppTitle() {
        composeTestRule.onNodeWithText("USB-C Light Controller").assertIsDisplayed()
    }

    @Test
    fun mainScreen_displaysScanButton() {
        composeTestRule.onNodeWithText("Skanuj urządzenia USB").assertIsDisplayed()
    }

    @Test
    fun mainScreen_displaysConnectionStatus() {
        composeTestRule.onNodeWithText("Status połączenia USB-C").assertIsDisplayed()
    }

    @Test
    fun mainScreen_displaysPowerSection() {
        composeTestRule.onNodeWithText("Zasilanie").assertIsDisplayed()
    }

    @Test
    fun mainScreen_displaysStrobeSection() {
        composeTestRule.onNodeWithText("Stroboskop").assertIsDisplayed()
    }

    @Test
    fun mainScreen_displaysMusicSyncSection() {
        composeTestRule.onNodeWithText("Synchronizacja z muzyką").assertIsDisplayed()
    }
}
