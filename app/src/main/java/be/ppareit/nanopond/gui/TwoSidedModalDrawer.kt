package be.ppareit.nanopond.gui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Stable
internal class TwoSidedDrawerState internal constructor(
    internal val leftDrawerState: DrawerState,
    internal val rightDrawerState: DrawerState,
    private val coroutineScope: CoroutineScope
) {
    private val transitionMutex = Mutex()

    val isLeftOpen: Boolean get() = leftDrawerState.isOpen
    val isRightOpen: Boolean get() = rightDrawerState.isOpen

    val isLeftVisible: Boolean
        get() = leftDrawerState.currentValue == DrawerValue.Open ||
                leftDrawerState.targetValue == DrawerValue.Open

    val isRightVisible: Boolean
        get() = rightDrawerState.currentValue == DrawerValue.Open ||
                rightDrawerState.targetValue == DrawerValue.Open

    fun openLeft() = transition {
        rightDrawerState.close()
        leftDrawerState.open()
    }

    fun openRight() = transition {
        leftDrawerState.close()
        rightDrawerState.open()
    }

    fun closeLeft() = transition { leftDrawerState.close() }

    fun closeRight() = transition { rightDrawerState.close() }

    fun toggleLeft() = transition {
        if (leftDrawerState.isOpen) leftDrawerState.close()
        else {
            rightDrawerState.close()
            leftDrawerState.open()
        }
    }

    fun toggleRight() = transition {
        if (rightDrawerState.isOpen) rightDrawerState.close()
        else {
            leftDrawerState.close()
            rightDrawerState.open()
        }
    }

    private fun transition(block: suspend () -> Unit) {
        coroutineScope.launch {
            transitionMutex.withLock { block() }
        }
    }
}

@Composable
internal fun rememberTwoSidedDrawerState(
    initialLeftValue: DrawerValue = DrawerValue.Closed,
    initialRightValue: DrawerValue = DrawerValue.Closed
): TwoSidedDrawerState {
    val leftDrawerState = rememberDrawerState(initialLeftValue)
    val rightDrawerState = rememberDrawerState(initialRightValue)
    val coroutineScope = rememberCoroutineScope()

    return remember(leftDrawerState, rightDrawerState, coroutineScope) {
        TwoSidedDrawerState(leftDrawerState, rightDrawerState, coroutineScope)
    }
}

/**
 * Two modal drawers pinned to physical screen edges.
 */
@Composable
internal fun TwoSidedModalDrawer(
    state: TwoSidedDrawerState,
    drawerWidth: Dp,
    drawerContainerColor: Color,
    scrimColor: Color,
    windowInsets: WindowInsets = WindowInsets(0, 0, 0, 0),
    leftDrawerContent: @Composable ColumnScope.() -> Unit,
    rightDrawerContent: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val contentDirection = LocalLayoutDirection.current

    PhysicalModalDrawer(
        drawerState = state.rightDrawerState,
        drawerDirection = LayoutDirection.Rtl,
        contentDirection = contentDirection,
        gesturesEnabled = state.isRightOpen,
        drawerWidth = drawerWidth,
        drawerContainerColor = drawerContainerColor,
        scrimColor = scrimColor,
        windowInsets = windowInsets,
        drawerContent = {
            if (state.isRightVisible) rightDrawerContent()
        },
        modifier = modifier
    ) {
        PhysicalModalDrawer(
            drawerState = state.leftDrawerState,
            drawerDirection = LayoutDirection.Ltr,
            contentDirection = contentDirection,
            gesturesEnabled = state.isLeftOpen,
            drawerWidth = drawerWidth,
            drawerContainerColor = drawerContainerColor,
            scrimColor = scrimColor,
            windowInsets = windowInsets,
            drawerContent = {
                if (state.isLeftVisible) leftDrawerContent()
            },
            modifier = Modifier.fillMaxSize(),
            content = {
                Box(
                    modifier = contentModifier
                        .fillMaxSize()
                        .edgeSwipe(
                            onOpenLeft = state::openLeft,
                            onOpenRight = state::openRight
                        )
                ) {
                    content()
                }
            }
        )
    }
}

/**
 * Opens a drawer when a drag starts near a physical edge and goes inwards. The hosted
 * content still receives taps and ordinary pans
 */
private fun Modifier.edgeSwipe(
    onOpenLeft: () -> Unit,
    onOpenRight: () -> Unit
) = pointerInput(onOpenLeft, onOpenRight) {
    val edge = EDGE_SWIPE_WIDTH.toPx()
    awaitEachGesture {
        // An AndroidView may already have consumed the down; observe it anyway.
        val down = awaitFirstDown(requireUnconsumed = false)
        val fromLeft = down.position.x <= edge
        val fromRight = down.position.x >= size.width - edge
        if (!fromLeft && !fromRight) return@awaitEachGesture

        var travelled = 0f
        awaitHorizontalTouchSlopOrCancellation(down.id) { change, overSlop ->
            travelled = overSlop
            if (opensDrawer(fromLeft, overSlop)) change.consume()
        } ?: return@awaitEachGesture

        if (opensDrawer(fromLeft, travelled)) {
            if (fromLeft) onOpenLeft() else onOpenRight()
        }
    }
}

private fun opensDrawer(fromLeft: Boolean, travelled: Float) =
    if (fromLeft) travelled > 0f else travelled < 0f

private val EDGE_SWIPE_WIDTH = 48.dp

@Composable
private fun PhysicalModalDrawer(
    drawerState: DrawerState,
    drawerDirection: LayoutDirection,
    contentDirection: LayoutDirection,
    gesturesEnabled: Boolean,
    drawerWidth: Dp,
    drawerContainerColor: Color,
    scrimColor: Color,
    windowInsets: WindowInsets,
    drawerContent: @Composable ColumnScope.() -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides drawerDirection) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = gesturesEnabled,
            scrimColor = scrimColor,
            drawerContent = {
                ModalDrawerSheet(
                    drawerState = drawerState,
                    modifier = Modifier.width(drawerWidth),
                    drawerContainerColor = drawerContainerColor,
                    windowInsets = windowInsets
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                        drawerContent()
                    }
                }
            },
            modifier = modifier
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                content()
            }
        }
    }
}
