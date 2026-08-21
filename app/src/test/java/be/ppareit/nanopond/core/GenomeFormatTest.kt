package be.ppareit.nanopond.core

import org.junit.Assert.assertEquals
import org.junit.Test

class GenomeFormatTest {

    @Test
    fun groupsInFoursTwoGroupsPerLineWithDecimalOffsets() {
        val genome = ByteArray(NanoPond.POND_DEPTH) { (it % 16).toByte() }

        val expected = """
             0  0123 4567
             8  89ab cdef
            16  0123 4567
            24  89ab cdef
            32  0123 4567
            40  89ab cdef
            48  0123 4567
            56  89ab cdef
        """.trimIndent()
        assertEquals(expected, genome.toGenomeHexDump())
    }

    @Test
    fun rendersEveryInstructionIncludingTrailingStops() {
        val genome = Cell().genome

        assertEquals(NanoPond.POND_DEPTH, genome.size)
        assertEquals(8, genome.toGenomeHexDump().lines().size)
        assertEquals(" 0  ffff ffff", genome.toGenomeHexDump().lines().first())
    }

    @Test
    fun keepsPartialLastLine() {
        val genome = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)

        assertEquals(" 0  1234 5678\n 8  9a", genome.toGenomeHexDump())
    }
}
