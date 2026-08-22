package be.ppareit.nanopond.gui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import be.ppareit.nanopond.core.NanoPond

internal data class CellSnapshot(val genome: ByteArray, val isAlive: Boolean)

class NanoPondViewModel : ViewModel() {

    val nanoPond = NanoPond()

    var isRunning by mutableStateOf(true)
        private set

    init {
        nanoPond.run()
    }

    fun toggleRunning() {
        val running = !isRunning
        if (running) nanoPond.run() else nanoPond.pauze()
        isRunning = running
    }

    internal fun cellsAround(centerX: Int, centerY: Int): List<CellSnapshot> {
        val cells = mutableListOf<CellSnapshot>()

        for (yOffset in -2..2) {
            for (xOffset in -2..2) {
                val x = Math.floorMod(centerX + xOffset, NanoPond.POND_SIZE_X)
                val y = Math.floorMod(centerY + yOffset, NanoPond.POND_SIZE_Y)
                val cell = nanoPond.pond[x][y]

                cells += CellSnapshot(
                    genome = cell.genome.copyOf(),
                    isAlive = cell.generation > 2 && cell.energy > 0
                )
            }
        }

        return cells
    }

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
        nanoPond.pauze()
    }
}
