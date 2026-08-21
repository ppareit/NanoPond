package be.ppareit.nanopond.core

/**
 * The virtual machine instruction set.
 *
 * A genome byte holds one instruction in its low nibble, so the ordinal of each entry
 * is the opcode as it appears in a genome.
 */
enum class Instruction {
    ZERO, FWD, BACK, INC, DEC, READG, WRITEG, READB,
    WRITEB, LOOP, REP, TURN, XCHG, KILL, SHARE, STOP;

    companion object {
        fun of(genomeByte: Byte): Instruction = entries[genomeByte.toInt() and 0xf]
    }
}
