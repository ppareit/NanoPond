package be.ppareit.nanopond.gui

import be.ppareit.nanopond.core.Cell
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

internal object NanoPondColors {

    enum class Scheme {
        /** Color straight from the lineage counter, fixed palette for seeded cells. */
        LINEAGE_COUNTER,

        /** Avalanche hash over the whole genome, one mutation gives an unrelated color. */
        GENOME_HASH,

        /** Projection over the k-mers of the executed genome, related genomes stay close. */
        GENOME_PROJECTION,
    }

    /** Compile time choice of how a cell is colored. */
    internal val scheme = Scheme.GENOME_PROJECTION

    fun getColor(cell: Cell, scheme: Scheme = this.scheme): Int = when (scheme) {
        Scheme.LINEAGE_COUNTER -> lineageColor(cell)
        Scheme.GENOME_HASH -> genomeHashColor(cell.genome)
        Scheme.GENOME_PROJECTION -> genomeProjectionColor(cell.genome)
    }

    /** No lineage available here, so LINEAGE falls back to the genome hash. */
    fun getColor(genome: ByteArray, scheme: Scheme = this.scheme): Int = when (scheme) {
        Scheme.LINEAGE_COUNTER, Scheme.GENOME_HASH -> genomeHashColor(genome)
        Scheme.GENOME_PROJECTION -> genomeProjectionColor(genome)
    }

    /* Our original Lineage algorithm */

    private val artificial = intArrayOf(
        0xffffffff.toInt(),
        0xff00ff00.toInt(),
        0xff00ffff.toInt(),
        0xffffff00.toInt(),
        0xffff0000.toInt(),
        0xffff00ff.toInt()
    )

    private fun lineageColor(cell: Cell): Int {
        if (cell.lineage < 0) {
            val index = abs(cell.lineage).toInt() % artificial.size
            return artificial[index]
        }

        val lsp = cell.lineage.toInt()
        val alpha = 0xff
        val red = cap(lsp % 256)
        val green = cap(lsp % (256 * 256) / 256)
        val blue = cap(lsp % (256 * 256 * 256) / 256 / 256)
        return argb(alpha, red, green, blue)
    }

    private fun cap(i: Int): Int = i.coerceIn(0, 255)

    private fun argb(alpha: Int, red: Int, green: Int, blue: Int): Int =
        alpha shl 24 or (red shl 16) or (green shl 8) or blue

    /* A color algorithm that based on the hash, one mutation -> complete different color */

    private fun genomeHashColor(genome: ByteArray): Int {
        var hash = FNV_OFFSET
        repeat(GENOME_LENGTH) { index ->
            val nibble = if (index < genome.size) genome[index].toInt() and 0xf else STOP
            hash = ((hash xor nibble.toLong()) * FNV_PRIME) and 0xffffffffL
        }
        return hueToArgb((hash % 360L).toFloat())
    }


    /**
     * One fixed vector per possible k-mer. Summing the vectors of all k-mers in a
     * genome gives a direction that moves a little when the genome changes a little, so
     * a lineage keeps its shade and drifts as it accumulates mutations. Windows running
     * past the end of the code are padded with STOP, so very short genomes still get a
     * color.
     */
    private val kmerX = FloatArray(1 shl (4 * KMER_LENGTH))
    private val kmerY = FloatArray(1 shl (4 * KMER_LENGTH))

    init {
        for (kmer in kmerX.indices) {
            var hash = FNV_OFFSET
            repeat(KMER_LENGTH) { nibble ->
                hash = ((hash xor ((kmer shr (nibble * 4)) and 0xf).toLong()) * FNV_PRIME)
                hash = hash and 0xffffffffL
            }
            val angle = (hash % 65536L) / 65536f * 2f * PI.toFloat()
            kmerX[kmer] = cos(angle)
            kmerY[kmer] = sin(angle)
        }
        /*
         * The vectors of the windows a coding region can hold do not cancel out by
         * themselves, and what is left over pulls every genome towards one hue. Subtract
         * it, so no color is handed out more often than another.
         */
        var meanX = 0f
        var meanY = 0f
        var reachable = 0
        for (kmer in kmerX.indices) {
            if (!isReachable(kmer)) continue
            meanX += kmerX[kmer]
            meanY += kmerY[kmer]
            reachable++
        }
        meanX /= reachable
        meanY /= reachable
        for (kmer in kmerX.indices) {
            kmerX[kmer] -= meanX
            kmerY[kmer] -= meanY
        }
    }

    /** A window inside the coding region never holds a STOP, the code ends there. */
    private fun isReachable(kmer: Int) =
        (0 until KMER_LENGTH).all { ((kmer shr (it * 4)) and 0xf) != STOP }

    private fun genomeProjectionColor(genome: ByteArray): Int {
        val coding = codingLength(genome)
        if (coding == 0) return NO_CODE
        var x = 0f
        var y = 0f
        for (start in 0 until coding) {
            var kmer = 0
            repeat(KMER_LENGTH) { offset ->
                val index = start + offset
                val nibble = if (index < coding) genome[index].toInt() and 0xf else STOP
                kmer = kmer or (nibble shl (offset * 4))
            }
            x += kmerX[kmer]
            y += kmerY[kmer]
        }
        val hue = (Math.toDegrees(atan2(y, x).toDouble()).toFloat() + 360f) % 360f
        return hueToArgb(hue)
    }

    /** Everything from the first STOP on is never executed, so it should not color the cell. */
    private fun codingLength(genome: ByteArray): Int {
        val stop = genome.indexOfFirst { (it.toInt() and 0xf) == STOP }
        return if (stop < 0) genome.size else stop
    }

    /**
     * Hue to color through Oklch, at the most chroma that hue can carry on screen.
     * Unlike the hue of HSV, the hue of Oklch is roughly even to the eye, so a green and
     * a blue that are equally far apart in the genome look equally far apart here, and
     * green stops taking a third of the wheel.
     */
    private fun hueToArgb(hue: Float): Int =
        palette[((hue / 360f) * PALETTE_SIZE).toInt().coerceIn(0, PALETTE_SIZE - 1)]

    private val palette = IntArray(PALETTE_SIZE) { index ->
        val hue = index.toFloat() / PALETTE_SIZE * 2f * PI.toFloat()
        /*
         * How much chroma a hue can hold depends on how light it is, and the brightest
         * yellow and the deepest blue do not live at the same lightness. Walk the range
         * we are willing to draw on black and keep the most colorful point of it.
         */
        var best = NO_CODE
        var bestChroma = -1f
        for (step in 0..LIGHTNESS_STEPS) {
            val lightness =
                LIGHTNESS_MIN + (LIGHTNESS_MAX - LIGHTNESS_MIN) * step / LIGHTNESS_STEPS
            val chroma = maxChroma(hue, lightness)
            if (chroma > bestChroma) {
                bestChroma = chroma
                best = oklch(hue, lightness, chroma * CHROMA_HEADROOM) ?: best
            }
        }
        best
    }

    /** The most chroma this hue holds at this lightness before it leaves the gamut. */
    private fun maxChroma(hue: Float, lightness: Float): Float {
        var low = 0f
        var high = 0.4f
        repeat(10) {
            val middle = (low + high) / 2f
            if (oklchToLinear(hue, lightness, middle) == null) high = middle else low = middle
        }
        return low
    }

    /** Oklch to ARGB, null when that chroma does not fit in the screen gamut. */
    private fun oklch(hue: Float, lightness: Float, chroma: Float): Int? {
        val linear = oklchToLinear(hue, lightness, chroma) ?: return null
        return (0xff shl 24) or
            (gamma(linear[0]) shl 16) or
            (gamma(linear[1]) shl 8) or
            gamma(linear[2])
    }

    /**
     * Oklch to linear rgb, null when it leaves the gamut. The search for the most chroma
     * a hue can hold runs on this, so it stays clear of the gamma curve.
     */
    private fun oklchToLinear(hue: Float, lightness: Float, chroma: Float): FloatArray? {
        val a = chroma * cos(hue)
        val b = chroma * sin(hue)
        val long = cube(lightness + 0.3963377774f * a + 0.2158037573f * b)
        val medium = cube(lightness - 0.1055613458f * a - 0.0638541728f * b)
        val short = cube(lightness - 0.0894841775f * a - 1.2914855480f * b)
        val red = 4.0767416621f * long - 3.3077115913f * medium + 0.2309699292f * short
        val green = -1.2684380046f * long + 2.6097574011f * medium - 0.3413193965f * short
        val blue = -0.0041960863f * long - 0.7034186147f * medium + 1.7076147010f * short
        if (red !in 0f..1f || green !in 0f..1f || blue !in 0f..1f) return null
        return floatArrayOf(red, green, blue)
    }

    private fun cube(value: Float) = value * value * value

    private fun gamma(value: Float): Int {
        val encoded =
            if (value <= 0.0031308f) 12.92f * value
            else 1.055f * value.pow(1f / 2.4f) - 0.055f
        return (encoded * 255f).roundToInt().coerceIn(0, 255)
    }

    private const val STOP = 0xf
    private const val GENOME_LENGTH = 64
    private const val KMER_LENGTH = 2
    private const val FNV_OFFSET = 0x811c9dc5L
    private const val FNV_PRIME = 0x01000193L
    private const val NO_CODE = 0xff808080.toInt()
    private const val PALETTE_SIZE = 360
    private const val LIGHTNESS_MIN = 0.58f
    private const val LIGHTNESS_MAX = 0.84f
    private const val LIGHTNESS_STEPS = 12
    private const val CHROMA_HEADROOM = 0.98f
}
