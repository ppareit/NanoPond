package be.ppareit.nanopond.gui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TwoSidedModalDrawerTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun leftDrawerStaysLeftAndPreservesLtrContent() {
        verifyDrawer(LayoutDirection.Ltr, openLeft = true)
    }

    @Test
    fun rightDrawerStaysRightAndPreservesLtrContent() {
        verifyDrawer(LayoutDirection.Ltr, openLeft = false)
    }

    @Test
    fun leftDrawerStaysLeftAndPreservesRtlContent() {
        verifyDrawer(LayoutDirection.Rtl, openLeft = true)
    }

    @Test
    fun rightDrawerStaysRightAndPreservesRtlContent() {
        verifyDrawer(LayoutDirection.Rtl, openLeft = false)
    }

    private fun verifyDrawer(contentDirection: LayoutDirection, openLeft: Boolean) {
        val directionTag = contentDirection.name

        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                MaterialTheme {
                    TwoSidedModalDrawer(
                        state = rememberTwoSidedDrawerState(
                            initialLeftValue = if (openLeft) {
                                DrawerValue.Open
                            } else {
                                DrawerValue.Closed
                            },
                            initialRightValue = if (openLeft) {
                                DrawerValue.Closed
                            } else {
                                DrawerValue.Open
                            }
                        ),
                        drawerWidth = 100.dp,
                        drawerContainerColor = Color.Black,
                        scrimColor = Color.Transparent,
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        leftDrawerContent = {
                            DirectionProbe("left", Modifier.fillMaxSize())
                        },
                        rightDrawerContent = {
                            DirectionProbe("right", Modifier.fillMaxSize())
                        }
                    ) {
                        DirectionProbe("content", Modifier.fillMaxSize())
                    }
                }
            }
        }

        val openDrawer = if (openLeft) "left" else "right"
        val closedDrawer = if (openLeft) "right" else "left"
        composeRule.onNodeWithTag("$openDrawer-$directionTag").assertExists()
        composeRule.onNodeWithTag("$closedDrawer-$directionTag").assertDoesNotExist()
        composeRule.onNodeWithTag("content-$directionTag").assertExists()

        val rootBounds = composeRule.onNodeWithTag("content-$directionTag")
            .fetchSemanticsNode().boundsInRoot
        val drawerBounds = composeRule.onNodeWithTag("$openDrawer-$directionTag")
            .fetchSemanticsNode().boundsInRoot

        if (openLeft) {
            assertEquals(rootBounds.left, drawerBounds.left, POSITION_TOLERANCE)
        } else {
            assertEquals(rootBounds.right, drawerBounds.right, POSITION_TOLERANCE)
        }
    }

    @Composable
    private fun DirectionProbe(name: String, modifier: Modifier = Modifier) {
        Box(modifier.testTag("$name-${LocalLayoutDirection.current.name}"))
    }

    private companion object {
        const val POSITION_TOLERANCE = 1f
    }
}
