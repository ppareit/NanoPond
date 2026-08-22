package be.ppareit.nanopond.gui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.TextFieldValue
import be.ppareit.nanopond.core.NanoPond
import org.junit.Assert.assertEquals
import org.junit.Test

class CellEditorTest {
    @Test fun cellsAroundWrapAtEveryBoundary() {
        val viewModel = NanoPondViewModel()
        viewModel.nanoPond.pauze()
        viewModel.nanoPond.pond[NanoPond.POND_SIZE_X - 2][NanoPond.POND_SIZE_Y - 2].genome[0] = 1
        viewModel.nanoPond.pond[0][0].genome[0] = 2
        viewModel.nanoPond.pond[1][1].genome[0] = 3

        assertEquals(1, viewModel.cellsAround(0, 0).first().genome[0].toInt())
        assertEquals(2, viewModel.cellsAround(0, 0)[12].genome[0].toInt())
        assertEquals(3, viewModel.cellsAround(NanoPond.POND_SIZE_X - 1, NanoPond.POND_SIZE_Y - 1).last().genome[0].toInt())
    }

    @Test fun keypadReplacesSelectionAndBackspacesAtCursor() {
        val replaced = insertHex(TextFieldValue(normalizeGenomeInput("1234"), TextRange(1, 3)), "A")
        assertEquals("1A4" + "F".repeat(NanoPond.POND_DEPTH - 3), replaced.text)
        assertEquals(TextRange(2), replaced.selection)
        assertEquals("14" + "F".repeat(NanoPond.POND_DEPTH - 2), backspace(replaced).text)
    }

    @Test fun deletingSelectionContainingEmptySlotsShiftsRemainingInstructionsLeft() {
        val value = TextFieldValue(normalizeGenomeInput("12FF34AB"), TextRange(1, 5))

        val deleted = backspace(value)

        assertEquals("14AB" + "F".repeat(NanoPond.POND_DEPTH - 4), deleted.text)
        assertEquals(TextRange(1), deleted.selection)
    }

    @Test fun keypadInsertionShiftsTheGenomeAndDropsTheLastSlot() {
        val full = TextFieldValue("F".repeat(NanoPond.POND_DEPTH), TextRange(NanoPond.POND_DEPTH))
        assertEquals(
            "A" + "1234" + "F".repeat(NanoPond.POND_DEPTH - 5),
            insertHex(TextFieldValue(normalizeGenomeInput("1234"), TextRange.Zero), "A").text
        )
        assertEquals(full, insertHex(full, "A"))
    }

    @Test fun cursorKeysMoveAndCollapseSelections() {
        val value = TextFieldValue("1234", TextRange(1, 3))
        assertEquals(TextRange(1), moveCursorLeft(value).selection)
        assertEquals(TextRange(3), moveCursorRight(value).selection)
        assertEquals(TextRange(0), moveCursorLeft(value.copy(selection = TextRange(0))).selection)
        assertEquals(TextRange(4), moveCursorRight(value.copy(selection = TextRange(4))).selection)
    }

    @Test fun clearRemovesTheWholeInputAndResetsTheCursor() {
        val cleared = clear(TextFieldValue("12AB", TextRange(1, 3)))
        assertEquals("F".repeat(NanoPond.POND_DEPTH), cleared.text)
        assertEquals(TextRange.Zero, cleared.selection)
    }

    @Test fun genomeInputIsGroupedAndOffsetMappingSkipsSeparators() {
        val transformed = GenomeVisualTransformation(4).filter(AnnotatedString("0123456789ABCDEF0"))
        assertEquals("0123 4567 89AB CDEF\n0", transformed.text.text)
        assertEquals(4, transformed.offsetMapping.originalToTransformed(4))
        assertEquals(6, transformed.offsetMapping.originalToTransformed(5))
        assertEquals(19, transformed.offsetMapping.originalToTransformed(16))
        assertEquals(21, transformed.offsetMapping.originalToTransformed(17))
        assertEquals(4, transformed.offsetMapping.transformedToOriginal(5))
        assertEquals(16, transformed.offsetMapping.transformedToOriginal(20))
    }

    @Test fun wideGenomeInputUsesEightGroupsPerLine() {
        val text = "0123456789ABCDEF".repeat(2) + "0"
        val transformed = GenomeVisualTransformation(8).filter(AnnotatedString(text))
        assertEquals(
            "0123 4567 89AB CDEF 0123 4567 89AB CDEF\n0",
            transformed.text.text
        )
    }
}
