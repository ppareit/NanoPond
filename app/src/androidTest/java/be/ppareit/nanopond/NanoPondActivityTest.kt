package be.ppareit.nanopond

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import be.ppareit.nanopond.core.NanoPond
import be.ppareit.nanopond.gui.NanoPondActivity
import be.ppareit.nanopond.gui.ABOUT_CONTENT_TAG
import be.ppareit.nanopond.gui.HELP_CONTENT_TAG
import be.ppareit.nanopond.gui.RESET_CONFIRM_TAG
import org.junit.Assert.assertSame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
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
    fun helpDialogOpensAndDismisses() {
        waitForAppContent()
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Help").performClick()
        composeRule.onNodeWithTag(HELP_CONTENT_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("OK").performClick()
        composeRule.onNodeWithTag(HELP_CONTENT_TAG).assertDoesNotExist()
    }

    @Test
    fun aboutDialogOpensAndDismisses() {
        waitForAppContent()
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("About").performClick()
        composeRule.onNodeWithTag(ABOUT_CONTENT_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("OK").performClick()
        composeRule.onNodeWithTag(ABOUT_CONTENT_TAG).assertDoesNotExist()
    }

    @Test
    fun resetCanBeCancelledOrConfirmed() {
        waitForAppContent()
        composeRule.onNodeWithContentDescription("Pause").performClick()

        lateinit var originalPond: NanoPond
        composeRule.activityRule.scenario.onActivity { activity ->
            originalPond = activity.viewModel.nanoPond
        }

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Reset").performClick()
        composeRule.onNodeWithText("The current simulation will be permanently discarded.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.activityRule.scenario.onActivity { activity ->
            assertSame(originalPond, activity.viewModel.nanoPond)
        }

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Reset").performClick()
        composeRule.onNodeWithTag(RESET_CONFIRM_TAG).performClick()
        composeRule.activityRule.scenario.onActivity { activity ->
            assertNotSame(originalPond, activity.viewModel.nanoPond)
            assertEquals(originalPond.pondSizeX, activity.viewModel.nanoPond.pondSizeX)
            assertEquals(originalPond.pondSizeY, activity.viewModel.nanoPond.pondSizeY)
            assertEquals(false, activity.viewModel.isRunning)
        }
    }

    @Test
    fun swipeFromLeftEdgeOpensReport() {
        waitForAppContent()
        composeRule.onNodeWithTag(NanoPondActivity.POND_TAG)
            .performTouchInput {
                swipe(Offset(1f, center.y), Offset(width / 2f, center.y), 500)
            }
        composeRule.onNodeWithText("Report").assertIsDisplayed()

        Espresso.pressBack()
        waitForTextToDisappear("Report")
        composeRule.onNodeWithText("Report").assertDoesNotExist()
    }

    @Test
    fun swipeFromRightEdgeOpensDetail() {
        waitForAppContent()
        composeRule.onNodeWithTag(NanoPondActivity.POND_TAG)
            .performTouchInput {
                swipe(Offset(width - 1f, center.y), Offset(width / 2f, center.y), 500)
            }
        composeRule.onNodeWithText("Detail").assertIsDisplayed()

        Espresso.pressBack()
        waitForTextToDisappear("Detail")
        composeRule.onNodeWithText("Detail").assertDoesNotExist()
    }

    @Test
    fun openingOneDrawerClosesTheOther() {
        waitForAppContent()
        composeRule.onNodeWithTag(NanoPondActivity.POND_TAG)
            .performTouchInput {
                swipe(Offset(1f, center.y), Offset(width / 2f, center.y), 500)
            }
        composeRule.onNodeWithText("Report").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Show Detail").performClick()
        composeRule.onNodeWithText("Detail").assertIsDisplayed()
        waitForTextToDisappear("Report")
        composeRule.onNodeWithText("Report").assertDoesNotExist()
    }

    @Test
    fun simulationSurvivesActivityRecreation() {
        waitForAppContent()
        composeRule.onNodeWithContentDescription("Pause").performClick()

        lateinit var pondBefore: NanoPond
        var yearBefore = 0L
        composeRule.activityRule.scenario.onActivity { activity ->
            pondBefore = activity.viewModel.nanoPond
            yearBefore = activity.viewModel.nanoPond.report.year
        }

        composeRule.activityRule.scenario.recreate()
        waitForAppContent()

        composeRule.activityRule.scenario.onActivity { activity ->
            assertSame(
                "the pond is rebuilt on recreation",
                pondBefore,
                activity.viewModel.nanoPond
            )
            val yearAfter = activity.viewModel.nanoPond.report.year
            assertTrue(
                "the year went backwards: $yearBefore -> $yearAfter",
                yearAfter >= yearBefore
            )
        }
    }

    @Test
    fun pondDimensionsComeFromRenderedContentArea() {
        waitForAppContent()
        composeRule.activityRule.scenario.onActivity { activity ->
            val contentSize = requireNotNull(activity.pondDrawableSize)
            val targetCellPx = 4f * activity.resources.displayMetrics.density
            assertEquals(maxOf(1, (contentSize.first / targetCellPx).toInt()), activity.viewModel.nanoPond.pondSizeX)
            assertEquals(maxOf(1, (contentSize.second / targetCellPx).toInt()), activity.viewModel.nanoPond.pondSizeY)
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
        composeRule.waitUntil(timeoutMillis = 10_000) {
            var laidOut = false
            composeRule.activityRule.scenario.onActivity { activity ->
                laidOut = activity.pondDrawableSize?.let { (w, h) -> w > 0 && h > 0 } == true
            }
            laidOut
        }
    }

    private fun waitForTextToDisappear(text: String) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()
        }
    }

}
