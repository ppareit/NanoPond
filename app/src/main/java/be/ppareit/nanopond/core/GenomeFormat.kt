package be.ppareit.nanopond.core

/**
 * Renders a genome as a hexdump style grid, one hex digit per instruction.
 *
 * Instructions are grouped in fours, two groups per line, and every line is prefixed
 * with the decimal index of its first instruction so the grid lines up with the
 * disassembly listing:
 *
 * ```
 *  0  ba2f 42af
 *  8  ff34 2ff2
 * 16  3f2a 9c01
 * ```
 */
internal fun ByteArray.toGenomeHexDump(): String = buildString {
    this@toGenomeHexDump.map { HEX_DIGITS[it.toInt() and 0xf] }
        .chunked(NIBBLES_PER_LINE)
        .forEachIndexed { lineIndex, line ->
            if (lineIndex > 0) append('\n')
            append((lineIndex * NIBBLES_PER_LINE).toString().padStart(OFFSET_WIDTH))
            append(OFFSET_GAP)
            line.chunked(NIBBLES_PER_GROUP).forEachIndexed { groupIndex, group ->
                if (groupIndex > 0) append(' ')
                group.forEach { append(it) }
            }
        }
}

private const val HEX_DIGITS = "0123456789abcdef"
private const val NIBBLES_PER_GROUP = 4
private const val GROUPS_PER_LINE = 2
private const val NIBBLES_PER_LINE = NIBBLES_PER_GROUP * GROUPS_PER_LINE
private const val OFFSET_WIDTH = 2
private const val OFFSET_GAP = "  "
