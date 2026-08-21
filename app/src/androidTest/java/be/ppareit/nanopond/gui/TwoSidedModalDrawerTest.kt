package be.ppareit.nanopond.gui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test
    fun openingDrawerFromClosedKeepsItVisible() {
        lateinit var state: TwoSidedDrawerState

        composeRule.setContent {
            MaterialTheme {
                state = rememberTwoSidedDrawerState()
                TwoSidedModalDrawer(
                    state = state,
                    leftDrawerModifier = Modifier.width(100.dp),
                    rightDrawerModifier = Modifier.width(100.dp),
                    drawerContainerColor = Color.Black,
                    leftDrawerContent = { DirectionProbe("left") },
                    rightDrawerContent = { DirectionProbe("right") }
                ) {
                    DirectionProbe("content", Modifier.fillMaxSize())
                }
            }
        }

        composeRule.runOnIdle { state.openLeft() }
        composeRule.waitForIdle()

        composeRule.runOnIdle {
            assertTrue(state.isLeftOpen)
            assertFalse(state.isRightOpen)
        }
    }

    @Test
    fun swipingLeftDrawerOverItsEdgeClosesIt() {
        verifySwipeToClose(DrawerSide.Left)
    }

    @Test
    fun swipingRightDrawerOverItsEdgeClosesIt() {
        verifySwipeToClose(DrawerSide.Right)
    }

    private fun verifySwipeToClose(side: DrawerSide) {
        val tag = if (side == DrawerSide.Left) "left-Ltr" else "right-Ltr"

        composeRule.setContent {
            MaterialTheme {
                TwoSidedModalDrawer(
                    state = rememberTwoSidedDrawerState(initialOpenSide = side),
                    leftDrawerModifier = Modifier.width(100.dp),
                    rightDrawerModifier = Modifier.width(100.dp),
                    drawerContainerColor = Color.Black,
                    leftDrawerContent = { DirectionProbe("left", Modifier.fillMaxSize()) },
                    rightDrawerContent = { DirectionProbe("right", Modifier.fillMaxSize()) }
                ) {
                    DirectionProbe("content", Modifier.fillMaxSize())
                }
            }
        }

        composeRule.onNodeWithTag(tag).assertExists()
        composeRule.onNodeWithTag(tag).performTouchInput {
            // Drag the drawer back out over the edge it is pinned to.
            val target = if (side == DrawerSide.Left) 1f else width - 1f
            swipe(center, Offset(target, center.y), SWIPE_DURATION)
        }

        composeRule.onNodeWithTag(tag).assertDoesNotExist()
        composeRule.onNodeWithTag("content-Ltr").assertExists()
    }

    private fun verifyDrawer(contentDirection: LayoutDirection, openLeft: Boolean) {
        val directionTag = contentDirection.name

        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                MaterialTheme {
                    TwoSidedModalDrawer(
                        state = rememberTwoSidedDrawerState(
                            initialOpenSide = if (openLeft) DrawerSide.Left else DrawerSide.Right
                        ),
                        leftDrawerModifier = Modifier.width(100.dp),
                        rightDrawerModifier = Modifier.width(100.dp),
                        drawerContainerColor = Color.Black,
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
        const val SWIPE_DURATION = 200L
    }
}
