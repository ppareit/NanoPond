package be.ppareit.nanopond.gui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import be.ppareit.nanopond.core.NanoPond
import be.ppareit.nanopond.core.toGenomeHex

internal data class CellSnapshot(val genome: ByteArray, val isAlive: Boolean)

class NanoPondViewModel : ViewModel() {

    private var pondState by mutableStateOf<NanoPond?>(null)
    val initializedPond: NanoPond? get() = pondState
    val nanoPond: NanoPond get() = checkNotNull(pondState) { "Pond has not been initialized" }
    val canReset: Boolean get() = pondState != null

    var isRunning by mutableStateOf(true)
        private set

    /**
     * Sizes the pond to the area it will be drawn in. Only the first call has an effect
     */
    fun initializePond(widthPx: Int, heightPx: Int, density: Float) {
        if (pondState != null || widthPx <= 0 || heightPx <= 0 || density <= 0f) return
        val (columns, rows) = pondDimensions(widthPx, heightPx, density)
        pondState = NanoPond(columns, rows).also { pond ->
            if (isRunning) pond.run()
        }
    }

    fun toggleRunning() {
        val running = !isRunning
        pondState?.let { pond ->
            if (running) pond.run() else pond.pauze()
        }
        isRunning = running
    }

    fun resetPond() {
        val oldPond = nanoPond
        oldPond.pauze()
        pondState = NanoPond(oldPond.pondSizeX, oldPond.pondSizeY).also { pond ->
            if (isRunning) pond.run()
        }
    }

    internal fun cellsAround(centerX: Int, centerY: Int): List<CellSnapshot> {
        val cells = mutableListOf<CellSnapshot>()

        for (yOffset in -2..2) {
            for (xOffset in -2..2) {
                val x = Math.floorMod(centerX + xOffset, nanoPond.pondSizeX)
                val y = Math.floorMod(centerY + yOffset, nanoPond.pondSizeY)
                val cell = nanoPond.pond[x][y]

                cells += CellSnapshot(
                    genome = cell.genome.copyOf(),
                    isAlive = cell.generation > 2 && cell.energy > 0
                )
            }
        }

        return cells
    }

    internal fun cellGenomeHex(x: Int, y: Int): String =
        nanoPond.pond[x][y].genome.toGenomeHex()

    fun saveCellGenome(x: Int, y: Int, genome: ByteArray) {
        val wasRunning = isRunning
        if (wasRunning) nanoPond.pauze()
        try {
            nanoPond.seed(x, y, genome)
        } finally {
            if (wasRunning) nanoPond.run()
        }
    }

    override fun onCleared() {
        pondState?.pauze()
    }
}

internal fun pondDimensions(widthPx: Int, heightPx: Int, density: Float): Pair<Int, Int> {
    require(widthPx > 0 && heightPx > 0) { "Available size must be positive" }
    require(density > 0f) { "Density must be positive" }
    val targetCellPx = 4f * density
    return maxOf(1, (widthPx / targetCellPx).toInt()) to
        maxOf(1, (heightPx / targetCellPx).toInt())
}
