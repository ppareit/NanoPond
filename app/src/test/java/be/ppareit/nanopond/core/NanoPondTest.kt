package be.ppareit.nanopond.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class NanoPondTest {

    @Test
    fun getNeighborWrapsAtPondEdges() {
        val nanoPond = NanoPond(13, 9)

        assertSame(
            nanoPond.pond[nanoPond.pondSizeX - 1][5],
            nanoPond.getNeighbor(0, 5, NanoPond.Direction.LEFT)
        )
        assertSame(
            nanoPond.pond[0][5],
            nanoPond.getNeighbor(nanoPond.pondSizeX - 1, 5, NanoPond.Direction.RIGHT)
        )
        assertSame(
            nanoPond.pond[7][nanoPond.pondSizeY - 1],
            nanoPond.getNeighbor(7, 0, NanoPond.Direction.UP)
        )
        assertSame(
            nanoPond.pond[7][0],
            nanoPond.getNeighbor(7, nanoPond.pondSizeY - 1, NanoPond.Direction.DOWN)
        )
    }

    @Test
    fun getNeighborReturnsAdjacentInteriorCells() {
        val nanoPond = NanoPond(20, 20)

        assertSame(nanoPond.pond[9][10], nanoPond.getNeighbor(10, 10, NanoPond.Direction.LEFT))
        assertSame(nanoPond.pond[11][10], nanoPond.getNeighbor(10, 10, NanoPond.Direction.RIGHT))
        assertSame(nanoPond.pond[10][9], nanoPond.getNeighbor(10, 10, NanoPond.Direction.UP))
        assertSame(nanoPond.pond[10][11], nanoPond.getNeighbor(10, 10, NanoPond.Direction.DOWN))
    }

    @Test
    fun seedSetsCellMetadataAndCopiesGenome() {
        val nanoPond = NanoPond(8, 6)
        val genome = ByteArray(NanoPond.POND_DEPTH) { (it % 16).toByte() }

        assertTrue(nanoPond.seed(3, 4, genome))

        val cell = nanoPond.pond[3][4]
        assertEquals(5, cell.generation)
        assertEquals(10000, cell.energy)
        assertEquals(-1, cell.ID)
        assertEquals(-1, cell.parentID)
        assertEquals(-1, cell.lineage)
        assertArrayEquals(genome, cell.genome)
    }

    @Test
    fun constructorAllocatesRequestedRectangularPond() {
        val nanoPond = NanoPond(3, 7)

        assertEquals(3, nanoPond.pondSizeX)
        assertEquals(7, nanoPond.pondSizeY)
        assertEquals(3, nanoPond.pond.size)
        nanoPond.pond.forEach { assertEquals(7, it.size) }
    }

    @Test(expected = IllegalArgumentException::class)
    fun constructorRejectsNonPositiveDimensions() {
        NanoPond(0, 4)
    }
}
