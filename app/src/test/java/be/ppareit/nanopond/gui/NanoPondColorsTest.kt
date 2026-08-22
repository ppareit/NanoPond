package be.ppareit.nanopond.gui

import be.ppareit.nanopond.core.Cell
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class NanoPondColorsTest {

    @Test fun colorIsDeterministicAndIndependentOfLineage() {
        assumeTrue(NanoPondColors.scheme != NanoPondColors.Scheme.LINEAGE_COUNTER)
        val first = Cell().apply { lineage = 1 }
        val second = Cell().apply { lineage = 999 }
        assertEquals(NanoPondColors.getColor(first), NanoPondColors.getColor(second))
        assertEquals(NanoPondColors.getColor(first), NanoPondColors.getColor(first.genome))
    }

    @Test fun representativeGenomeEditChangesColor() {
        assumeTrue(NanoPondColors.scheme != NanoPondColors.Scheme.LINEAGE_COUNTER)
        val original = genome(Random(1))
        val edited = original.copyOf().apply { this[12] = 3 }
        assertNotEquals(NanoPondColors.getColor(original), NanoPondColors.getColor(edited))
    }

    @Test fun offspringStaysCloserInColorThanAnUnrelatedGenome() {
        assumeTrue(NanoPondColors.scheme == NanoPondColors.Scheme.GENOME_PROJECTION)
        val random = Random(2)
        var relatedDistance = 0
        var unrelatedDistance = 0
        repeat(SAMPLES) {
            val parent = genome(random)
            val child = parent.copyOf().apply { this[random.nextInt(CODING)] = mutation(random) }
            relatedDistance += distance(parent, child)
            unrelatedDistance += distance(parent, genome(random))
        }
        assertTrue(
            "related $relatedDistance, unrelated $unrelatedDistance",
            relatedDistance * 2 < unrelatedDistance
        )
    }

    @Test fun mutationsBehindTheStopInstructionDoNotChangeColor() {
        assumeTrue(NanoPondColors.scheme == NanoPondColors.Scheme.GENOME_PROJECTION)
        val random = Random(3)
        val original = genome(random)
        val junk = original.copyOf().apply {
            for (index in CODING + 1 until size) this[index] = random.nextInt(16).toByte()
        }
        assertEquals(NanoPondColors.getColor(original), NanoPondColors.getColor(junk))
    }

    /** Coding nibbles, a STOP, then junk, the way a genome in the pond looks. */
    private fun genome(random: Random) = ByteArray(64) { index ->
        when {
            index < CODING -> mutation(random)
            index == CODING -> 0xf.toByte()
            else -> random.nextInt(16).toByte()
        }
    }

    private fun mutation(random: Random) = random.nextInt(15).toByte()

    private fun distance(first: ByteArray, second: ByteArray): Int {
        val left = NanoPondColors.getColor(first)
        val right = NanoPondColors.getColor(second)
        return (0..2).sumOf { channel ->
            val shift = channel * 8
            abs(((left shr shift) and 0xff) - ((right shr shift) and 0xff))
        }
    }

    private companion object {
        const val CODING = 40
        const val SAMPLES = 200
    }
}
