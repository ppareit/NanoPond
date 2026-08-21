package be.ppareit.nanopond

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import be.ppareit.nanopond.core.NanoPond
import be.ppareit.nanopond.gui.NanoPondActivity
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NanoPondActivityTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<NanoPondActivity>()

    @Test
    fun activityLaunchesWithBothDrawersClosed() {
        waitForAppContent()
        composeRule.onNodeWithText("NanoPond").assertIsDisplayed()
        composeRule.onNodeWithText("Report").assertDoesNotExist()
        composeRule.onNodeWithText("Detail").assertDoesNotExist()
    }

    @Test
    fun playPauseAndEditActionsAreClickable() {
        waitForAppContent()
        composeRule.onNodeWithContentDescription("Pause").performClick()
        composeRule.onNodeWithContentDescription("Run").performClick()
        composeRule.onNodeWithContentDescription("Edit").performClick()
    }

    @Test
    fun overflowMenuTogglesReportAndDetailDrawers() {
        waitForAppContent()
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Show Report").performClick()
        composeRule.onNodeWithText("Report").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Hide Report").performClick()
        composeRule.onNodeWithText("Report").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Show Detail").performClick()
        composeRule.onNodeWithText("Detail").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Hide Detail").performClick()
        composeRule.onNodeWithText("Detail").assertDoesNotExist()
    }

    @Test
    fun swipeFromLeftEdgeOpensReport() {
        waitForAppContent()
        composeRule.onNodeWithTag(NanoPondActivity.POND_TAG)
            .performTouchInput { swipeRight() }
        composeRule.onNodeWithText("Report").assertIsDisplayed()

        Espresso.pressBack()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Report").assertDoesNotExist()
    }

    @Test
    fun swipeFromRightEdgeOpensDetail() {
        waitForAppContent()
        composeRule.onNodeWithTag(NanoPondActivity.POND_TAG)
            .performTouchInput { swipeLeft() }
        composeRule.onNodeWithText("Detail").assertIsDisplayed()

        Espresso.pressBack()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Detail").assertDoesNotExist()
    }

    @Test
    fun openingOneDrawerClosesTheOther() {
        waitForAppContent()
        composeRule.onNodeWithTag(NanoPondActivity.POND_TAG)
            .performTouchInput { swipeRight() }
        composeRule.onNodeWithText("Report").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Show Detail").performClick()
        composeRule.onNodeWithText("Detail").assertIsDisplayed()
        composeRule.onNodeWithText("Report").assertDoesNotExist()
    }

    @Test
    fun simulationSurvivesActivityRecreation() {
        waitForAppContent()

        lateinit var pondBefore: NanoPond
        var yearBefore = 0L
        composeRule.activityRule.scenario.onActivity { activity ->
            pondBefore = activity.nanoPond
            yearBefore = activity.nanoPond.report.year
        }

        composeRule.activityRule.scenario.recreate()
        waitForAppContent()

        composeRule.activityRule.scenario.onActivity { activity ->
            assertSame(
                "the pond is rebuilt on recreation",
                pondBefore,
                activity.nanoPond
            )
            val yearAfter = activity.nanoPond.report.year
            assertTrue(
                "the year went backwards: $yearBefore -> $yearAfter",
                yearAfter >= yearBefore
            )
        }
    }

    private fun waitForAppContent() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            try {
                composeRule.onAllNodesWithText("NanoPond").fetchSemanticsNodes().isNotEmpty()
            } catch (_: IllegalStateException) {
                false
            }
        }
    }
}
