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

/**
 * Renders a genome as a disassembly listing, one instruction per line, every line
 * prefixed with the decimal index of its instruction so the listing lines up with the
 * hexdump grid.
 */
internal fun ByteArray.disassemble(): String = buildString {
    this@disassemble.forEachIndexed { index, genomeByte ->
        if (index > 0) append('\n')
        append(index.toString().padStart(OFFSET_WIDTH))
        append(OFFSET_GAP)
        append(Instruction.of(genomeByte).name.padEnd(INSTRUCTION_NAME_WIDTH))
    }
}

/** Converts a hexadecimal draft to a complete STOP-padded NanoPond genome. */
internal fun String.toPaddedGenome(): ByteArray {
    require(length <= NanoPond.POND_DEPTH) { "A genome can contain at most ${NanoPond.POND_DEPTH} instructions" }
    require(all { it.digitToIntOrNull(16) != null }) { "A genome must contain only hexadecimal digits" }
    return ByteArray(NanoPond.POND_DEPTH) { index ->
        if (index < length) this[index].digitToInt(16).toByte() else 0xf.toByte()
    }
}

internal fun ByteArray.toGenomeHex(): String = buildString(size) {
    this@toGenomeHex.forEach { append(HEX_DIGITS[it.toInt() and 0xf].uppercaseChar()) }
}

private val INSTRUCTION_NAME_WIDTH = Instruction.entries.maxOf { it.name.length }
private const val HEX_DIGITS = "0123456789abcdef"
private const val NIBBLES_PER_GROUP = 4
private const val GROUPS_PER_LINE = 2
private const val NIBBLES_PER_LINE = NIBBLES_PER_GROUP * GROUPS_PER_LINE
private const val OFFSET_WIDTH = 2
private const val OFFSET_GAP = "  "
