package be.ppareit.nanopond.gui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertThrows
import org.junit.Test

class NanoPondViewModelTest {
    @Test fun cellsAroundWrapAtEveryBoundary() {
        val viewModel = NanoPondViewModel()
        viewModel.initializePond(28, 20, 1f)
        val pond = viewModel.nanoPond
        pond.pauze()
        val lastCol = pond.pondSizeX - 1
        val lastRow = pond.pondSizeY - 1
        pond.pond[lastCol - 1][lastRow - 1].genome[0] = 1
        pond.pond[0][0].genome[0] = 2
        pond.pond[1][1].genome[0] = 3

        assertEquals(1, viewModel.cellsAround(0, 0).first().genome[0].toInt())
        assertEquals(2, viewModel.cellsAround(0, 0)[12].genome[0].toInt())
        assertEquals(3, viewModel.cellsAround(lastCol, lastRow).last().genome[0].toInt())
    }

    @Test fun runPauseIsSafeBeforeAndAfterInitialization() {
        val viewModel = NanoPondViewModel()

        viewModel.toggleRunning()
        assertEquals(false, viewModel.isRunning)
        viewModel.initializePond(40, 24, 2f)
        assertEquals(5, viewModel.nanoPond.pondSizeX)
        assertEquals(3, viewModel.nanoPond.pondSizeY)

        viewModel.toggleRunning()
        assertEquals(true, viewModel.isRunning)
        viewModel.toggleRunning()
    }

    @Test fun cellGenomeHexReadsTheSelectedCell() {
        val viewModel = NanoPondViewModel()
        viewModel.toggleRunning()
        viewModel.initializePond(8, 8, 1f)
        viewModel.nanoPond.pond[1][0].genome[0] = 0x2a

        assertEquals("A" + "F".repeat(63), viewModel.cellGenomeHex(1, 0))
    }

    @Test fun pondSizingUsesFourDpCellsAndClampsTinyAreas() {
        assertEquals(25 to 50, pondDimensions(200, 400, 2f))
        assertEquals(75 to 25, pondDimensions(600, 200, 2f))
        assertEquals(1 to 1, pondDimensions(1, 1, 3f))
    }

    @Test fun resetReplacesPondAndPreservesPausedStateAndDimensions() {
        val viewModel = NanoPondViewModel()
        assertEquals(false, viewModel.canReset)
        viewModel.toggleRunning()
        viewModel.initializePond(40, 24, 2f)
        assertEquals(true, viewModel.canReset)
        val oldPond = viewModel.nanoPond

        viewModel.resetPond()

        assertNotSame(oldPond, viewModel.nanoPond)
        assertEquals(oldPond.pondSizeX, viewModel.nanoPond.pondSizeX)
        assertEquals(oldPond.pondSizeY, viewModel.nanoPond.pondSizeY)
        assertEquals(false, viewModel.isRunning)
    }

    @Test fun resetBeforeInitializationFails() {
        val viewModel = NanoPondViewModel()

        val error = assertThrows(IllegalStateException::class.java) {
            viewModel.resetPond()
        }

        assertEquals("Pond has not been initialized", error.message)
    }

    @Test fun resetPreservesRunningState() {
        val viewModel = NanoPondViewModel()
        viewModel.initializePond(40, 24, 2f)
        val oldPond = viewModel.nanoPond

        viewModel.resetPond()

        assertNotSame(oldPond, viewModel.nanoPond)
        assertEquals(true, viewModel.isRunning)
        viewModel.toggleRunning()
    }
}
