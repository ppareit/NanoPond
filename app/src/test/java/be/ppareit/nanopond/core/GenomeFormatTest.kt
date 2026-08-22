package be.ppareit.nanopond.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GenomeFormatTest {

    @Test
    fun parsesHexDraftAndPadsWithStop() {
        val genome = "0aF".toPaddedGenome()

        assertEquals(NanoPond.POND_DEPTH, genome.size)
        assertArrayEquals(byteArrayOf(0, 10, 15), genome.copyOfRange(0, 3))
        assertTrue(genome.drop(3).all { it == 15.toByte() })
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMoreThanMaximumGenomeLength() {
        "A".repeat(NanoPond.POND_DEPTH + 1).toPaddedGenome()
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonHexDraft() {
        "01G".toPaddedGenome()
    }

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

    @Test
    fun disassemblesOneInstructionPerLineInFixedWidthColumns() {
        val genome = byteArrayOf(1, 9, 3, 6)

        val expected = listOf(
            " 0  FWD   ",
            " 1  LOOP  ",
            " 2  INC   ",
            " 3  WRITEG"
        ).joinToString("\n")
        assertEquals(expected, genome.disassemble())
    }

    @Test
    fun alignsIndexColumnPastNineInstructions() {
        val genome = ByteArray(11) { 14 }

        assertEquals(" 9  SHARE ", genome.disassemble().lines()[9])
        assertEquals("10  SHARE ", genome.disassemble().lines()[10])
    }

    @Test
    fun disassemblesTheLowNibbleOfNegativeBytes() {
        val genome = byteArrayOf(0xff.toByte())

        assertEquals(" 0  STOP  ", genome.disassemble())
    }
}
