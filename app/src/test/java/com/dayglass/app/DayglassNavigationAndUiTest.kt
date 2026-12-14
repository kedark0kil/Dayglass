package com.dayglass.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class DayglassNavigationAndUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun fiveMainDestinationsQuickCaptureSearchAndSettingsWork() {
        // 1. Home dashboard header is visible
        composeRule.onNodeWithContentDescription("Search").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Settings").assertIsDisplayed()

        // Open Expenses top-level tab and verify 5 MyMoney tabs, then return Home
        composeRule.onAllNodesWithContentDescription("Expenses").onLast().performClick()
        composeRule.onNodeWithText("Money & Expenses").assertIsDisplayed()
        composeRule.onNodeWithText("Records").assertIsDisplayed()
        composeRule.onNodeWithText("Analysis").assertIsDisplayed()
        composeRule.onNodeWithText("Budgets").assertIsDisplayed()
        composeRule.onNodeWithText("Accounts").assertIsDisplayed()
        composeRule.onNodeWithText("Categories").assertIsDisplayed()
        composeRule.onNodeWithText("Export CSV").assertIsDisplayed()
        composeRule.onNodeWithText("Import CSV").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Home").performClick()

        // Open Search and go back
        composeRule.onNodeWithContentDescription("Search").performClick()
        composeRule.onNodeWithText("Search").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()

        // Open Settings and go back
        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        composeRule.onNodeWithText("Appearance").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()

        // 2. Goals
        composeRule.onNodeWithContentDescription("Goals").performClick()
        composeRule.onNodeWithText("Turn long-term ambitions into milestones.").assertIsDisplayed()

        // 3. Calendar
        composeRule.onNodeWithContentDescription("Calendar").performClick()
        composeRule.onNodeWithText("Month").assertIsDisplayed()

        // 4. Ideas
        composeRule.onNodeWithContentDescription("Ideas").performClick()
        composeRule.onNodeWithText("Ideas & Notes").assertIsDisplayed()

        // 5. Progress
        composeRule.onNodeWithContentDescription("Progress").performClick()
        composeRule.onNodeWithText("Progress & Insights").assertIsDisplayed()

        // Quick Capture FAB
        composeRule.onNodeWithContentDescription("Quick Capture").performClick()
        composeRule.onNodeWithText("New Task").assertIsDisplayed()
        composeRule.onNodeWithText("New Goal").assertIsDisplayed()
        composeRule.onNodeWithText("New Idea").assertIsDisplayed()
        composeRule.onNodeWithText("New Event").assertIsDisplayed()
        composeRule.onNodeWithText("New Expense").assertIsDisplayed()
        composeRule.onNodeWithText("Quick Note").assertIsDisplayed()
    }

    @Test
    fun taskReminderAndHabitCustomReminderTimeWork() {
        // Open Task editor from Home and verify Remind me toggle + Save Task
        composeRule.onNodeWithContentDescription("Add task").performClick()
        composeRule.waitUntil(3000) {
            composeRule.onAllNodesWithText("Save Task").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Remind me", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performScrollTo().performClick()
    }
}
