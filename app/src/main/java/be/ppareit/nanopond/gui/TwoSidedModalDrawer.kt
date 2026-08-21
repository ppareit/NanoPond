package be.ppareit.nanopond.gui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.DrawerDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** The physical screen edge a drawer is pinned to. */
internal enum class DrawerSide { Left, Right }

@Stable
internal class TwoSidedDrawerState internal constructor(initialOpenSide: DrawerSide?) {
    /** At most one drawer is open, so a single side identifies the whole state. */
    var openSide: DrawerSide? by mutableStateOf(initialOpenSide)
        private set

    val isLeftOpen: Boolean get() = openSide == DrawerSide.Left
    val isRightOpen: Boolean get() = openSide == DrawerSide.Right

    fun openLeft() {
        openSide = DrawerSide.Left
    }

    fun openRight() {
        openSide = DrawerSide.Right
    }

    fun closeLeft() {
        if (isLeftOpen) close()
    }

    fun closeRight() {
        if (isRightOpen) close()
    }

    fun toggleLeft() {
        openSide = if (isLeftOpen) null else DrawerSide.Left
    }

    fun toggleRight() {
        openSide = if (isRightOpen) null else DrawerSide.Right
    }

    fun close() {
        openSide = null
    }

    companion object {
        val Saver: Saver<TwoSidedDrawerState, String> = Saver(
            save = { it.openSide?.name ?: NO_OPEN_SIDE },
            restore = { saved ->
                TwoSidedDrawerState(
                    if (saved == NO_OPEN_SIDE) null else DrawerSide.valueOf(saved)
                )
            }
        )

        private const val NO_OPEN_SIDE = "none"
    }
}

@Composable
internal fun rememberTwoSidedDrawerState(
    initialOpenSide: DrawerSide? = null
): TwoSidedDrawerState = rememberSaveable(saver = TwoSidedDrawerState.Saver) {
    TwoSidedDrawerState(initialOpenSide)
}

/**
 * Two modal drawers pinned to physical screen edges.
 */
@Composable
internal fun TwoSidedModalDrawer(
    state: TwoSidedDrawerState,
    modifier: Modifier = Modifier,
    leftDrawerModifier: Modifier,
    rightDrawerModifier: Modifier,
    drawerContainerColor: Color,
    windowInsets: WindowInsets = WindowInsets(0, 0, 0, 0),
    leftDrawerContent: @Composable ColumnScope.() -> Unit,
    rightDrawerContent: @Composable ColumnScope.() -> Unit,
    contentModifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val contentDirection = LocalLayoutDirection.current

    BackHandler(enabled = state.openSide != null) {
        state.close()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = modifier) {
            CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                Box(
                    modifier = contentModifier
                        .fillMaxSize()
                        .dismissDrawerOnInteraction(state)
                ) {
                    content()
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(EDGE_SWIPE_WIDTH)
                            .horizontalSwipe(
                                rightwards = contentDirection == LayoutDirection.Ltr,
                                onSwipe = if (contentDirection == LayoutDirection.Ltr) {
                                    state::openLeft
                                } else {
                                    state::openRight
                                }
                            )
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(EDGE_SWIPE_WIDTH)
                            .horizontalSwipe(
                                rightwards = contentDirection == LayoutDirection.Rtl,
                                onSwipe = if (contentDirection == LayoutDirection.Ltr) {
                                    state::openRight
                                } else {
                                    state::openLeft
                                }
                            )
                    )
                }
            }

            if (state.isLeftOpen) {
                DrawerSurface(
                    modifier = leftDrawerModifier
                        .align(Alignment.CenterStart)
                        .horizontalSwipe(rightwards = false, onSwipe = state::close),
                    shape = DrawerDefaults.shape,
                    drawerContainerColor = drawerContainerColor,
                    windowInsets = windowInsets,
                    contentDirection = contentDirection,
                    content = leftDrawerContent
                )
            }
            if (state.isRightOpen) {
                DrawerSurface(
                    modifier = rightDrawerModifier
                        .align(Alignment.CenterEnd)
                        .horizontalSwipe(rightwards = true, onSwipe = state::close),
                    shape = DrawerDefaults.shape.mirrored(),
                    drawerContainerColor = drawerContainerColor,
                    windowInsets = windowInsets,
                    contentDirection = contentDirection,
                    content = rightDrawerContent
                )
            }
        }
    }
}

private fun Modifier.dismissDrawerOnInteraction(state: TwoSidedDrawerState) =
    pointerInput(state) {
        awaitEachGesture {
            awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial
            )
            state.close()
        }
    }

/**
 * Reports a horizontal drag that goes rightwards or leftwards.
 * Taps, ordinary pans and vertical scrolls are left to the hosted content.
 */
private fun Modifier.horizontalSwipe(
    rightwards: Boolean,
    onSwipe: () -> Unit
) = pointerInput(rightwards, onSwipe) {
    awaitEachGesture {
        // an AndroidView may already have consumed the down; observe it anyway.
        val down = awaitFirstDown(requireUnconsumed = false)
        var travelled = 0f
        awaitHorizontalTouchSlopOrCancellation(down.id) { change, overSlop ->
            travelled = overSlop
            if (goesRightwards(rightwards, overSlop)) change.consume()
        } ?: return@awaitEachGesture

        if (goesRightwards(rightwards, travelled)) {
            onSwipe()
        }
    }
}

private fun goesRightwards(rightwards: Boolean, travelled: Float) =
    if (rightwards) travelled > 0f else travelled < 0f

private val EDGE_SWIPE_WIDTH = 48.dp

/**
 * Swaps the start and end corners. This whole component lays out left to right, so the
 * drawer shape, which is rounded on the end side, needs mirroring for the right drawer.
 */
private fun Shape.mirrored(): Shape = when (this) {
    is CornerBasedShape -> copy(
        topStart = topEnd,
        topEnd = topStart,
        bottomEnd = bottomStart,
        bottomStart = bottomEnd
    )

    else -> this
}

@Composable
private fun DrawerSurface(
    modifier: Modifier,
    shape: Shape,
    contentDirection: LayoutDirection,
    drawerContainerColor: Color,
    windowInsets: WindowInsets,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = shape,
        color = drawerContainerColor
    ) {
        Column(modifier = Modifier.windowInsetsPadding(windowInsets)) {
            CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                content()
            }
        }
    }
}
