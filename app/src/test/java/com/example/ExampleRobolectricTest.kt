package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app launches cleanly and navigates across main monochrome tabs`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_hero_card").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_calculators").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hero_standard_calc_card").assertIsDisplayed()

        composeRule.onNodeWithTag("hero_standard_calc_card").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("std_key_2").performClick()
        composeRule.onNodeWithTag("std_key_+").performClick()
        composeRule.onNodeWithTag("std_key_3").performClick()
        composeRule.onNodeWithTag("std_key_=").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("std_calc_result").assertIsDisplayed()

        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_customers").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fab_add_customer").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_reports").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
    }
}
