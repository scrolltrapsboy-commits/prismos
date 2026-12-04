package com.prism.glass

import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

/** Emulator smoke coverage for the real activity, onboarding, navigation and device discovery UI. */
class MainActivitySmokeTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun onboardingAndPhysicalWatchDiscoveryRemainUsable() {
        compose.onNodeWithText("PRISM CONNECT").assertExists()
        compose.onNodeWithText("Skip").performClick()

        compose.onNodeWithText("PHYSICAL BOAT WATCH").assertExists()
        compose.onNodeWithText("Connect").performClick()

        compose.onNodeWithText("Find your boAt watch").assertExists()
        compose.onNodeWithText("Scan Bluetooth").assertExists()
        compose.onNodeWithText("PRISM OS simulator (optional)").assertExists()
    }
}
