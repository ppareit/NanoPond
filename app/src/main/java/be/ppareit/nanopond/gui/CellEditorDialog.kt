package be.ppareit.nanopond.gui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import be.ppareit.nanopond.R
import be.ppareit.nanopond.core.Instruction
import be.ppareit.nanopond.core.NanoPond
import be.ppareit.nanopond.core.toPaddedGenome
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

internal const val GENOME_FIELD_TAG = "genome_field"
internal const val SAVE_CELL_TAG = "save_cell"
private const val GENOME_DIGITS_PER_GROUP = 4
private const val NARROW_GROUPS_PER_LINE = 4
private const val WIDE_GROUPS_PER_LINE = 8
private const val EMPTY_INSTRUCTION = 'F'
private val SIDE_BY_SIDE_LAYOUT_MIN_WIDTH = 600.dp

@Composable
internal fun CellEditorDialog(
    initialHex: String,
    cellsAround: () -> List<CellSnapshot>,
    isRunning: Boolean,
    onToggleRun: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (ByteArray) -> Unit
) {
    var draft by remember(initialHex) {
        val normalized = normalizeGenomeInput(initialHex)
        mutableStateOf(TextFieldValue(normalized, TextRange(normalized.length)))
    }
    var cells by remember { mutableStateOf(cellsAround()) }
    LaunchedEffect(Unit) {
        while (true) {
            cells = cellsAround()
            delay(100.milliseconds)
        }
    }
    val genome = draft.text.toPaddedGenome()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier.width(minOf(maxWidth * 0.94f, 900.dp)).heightIn(max = 760.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                val wide = maxWidth >= SIDE_BY_SIDE_LAYOUT_MIN_WIDTH
                val narrowPreviewMax = maxHeight * 0.28f
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        PreviewPane(cells, genome, Modifier.weight(1f))
                        EditorControls(draft, { draft = it }, Modifier.weight(1f))
                    }
                } else {
                    Column(
                        Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        PreviewPane(
                            cells = cells,
                            draft = genome,
                            modifier = Modifier.fillMaxWidth(),
                            maxGridSize = narrowPreviewMax
                        )
                        EditorControls(draft, { draft = it }, Modifier.fillMaxWidth())
                    }
                }
                }
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val editorStart = if (maxWidth >= SIDE_BY_SIDE_LAYOUT_MIN_WIDTH) {
                        (maxWidth + 20.dp) / 2
                    } else {
                        0.dp
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(start = editorStart),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(onClick = onToggleRun) {
                            Text(
                                stringResource(
                                    if (isRunning) R.string.pause_title else R.string.play_title
                                )
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                        TextButton(
                            onClick = { onSave(genome) },
                            enabled = draft.text.isNotEmpty(),
                            modifier = Modifier.testTag(SAVE_CELL_TAG)
                        ) { Text("Save") }
                    }
                }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun EditorControls(value: TextFieldValue, onValueChange: (TextFieldValue) -> Unit, modifier: Modifier) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val wideInput = maxWidth >= 380.dp
            val groupsPerLine = if (wideInput) WIDE_GROUPS_PER_LINE else NARROW_GROUPS_PER_LINE
            val digitsPerLine = groupsPerLine * GENOME_DIGITS_PER_GROUP
            InterceptPlatformTextInput(interceptor = { _, _ -> awaitCancellation() }) {
                BasicTextField(
                    value = value,
                    minLines = (NanoPond.POND_DEPTH + digitsPerLine - 1) / digitsPerLine,
                    visualTransformation = GenomeVisualTransformation(groupsPerLine),
                    onValueChange = { changed ->
                        val normalized = normalizeGenomeInput(changed.text)
                        onValueChange(changed.copy(text = normalized, selection = changed.selection.coerceIn(0, normalized.length)))
                    },
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace,
                        fontSize = if (wideInput) 15.sp else 18.sp,
                        textAlign = TextAlign.End
                    ),
                    modifier = Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                        .padding(12.dp).focusRequester(focusRequester).testTag(GENOME_FIELD_TAG)
                )
            }
        }
        HexKeypad(value, onValueChange)
    }
}

@Composable
private fun HexKeypad(value: TextFieldValue, onValueChange: (TextFieldValue) -> Unit) {
    fun handleKey(key: String) {
        val newValue = when (key) {
            "<" -> moveCursorLeft(value)
            ">" -> moveCursorRight(value)
            "⌫" -> backspace(value)
            "Clear" -> clear(value)
            else -> insertHex(value, key)
        }
        onValueChange(newValue)
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(
            listOf("7", "8", "9", "A", "D"),
            listOf("4", "5", "6", "B", "E"),
            listOf("1", "2", "3", "C", "F"),
            listOf("0", "<", ">", "⌫", "Clear")
        ).forEach { row ->
            KeypadRow(row, onKey = ::handleKey)
        }
    }
}

@Composable
private fun KeypadRow(keys: List<String>, onKey: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        keys.forEach { key ->
            KeypadButton(key, Modifier.weight(1f)) { onKey(key) }
        }
    }
}

@Composable
private fun KeypadButton(label: String, modifier: Modifier, onClick: () -> Unit) {
    val instruction = label.singleOrNull()
        ?.digitToIntOrNull(16)
        ?.let { Instruction.entries[it].name }
    Button(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(32.dp)) {
            when (label) {
                "<" -> Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Move cursor left",
                    modifier = Modifier.align(Alignment.Center)
                )
                ">" -> Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Move cursor right",
                    modifier = Modifier.align(Alignment.Center)
                )
                else -> Text(
                    text = label,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            instruction?.let {
                Text(
                    text = it,
                    fontSize = 8.sp,
                    lineHeight = 8.sp,
                    color = LocalContentColor.current.copy(alpha = 0.6f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(x = 8.dp, y = 4.dp)
                )
            }
        }
    }
}

internal fun insertHex(value: TextFieldValue, digit: String): TextFieldValue {
    val start = value.selection.min
    val end = value.selection.max
    val text = normalizeGenomeInput(value.text.removeRange(start, end).let {
        it.substring(0, start) + digit + it.substring(start)
    })
    return TextFieldValue(text, TextRange((start + 1).coerceAtMost(text.length)))
}

internal fun backspace(value: TextFieldValue): TextFieldValue {
    val start = value.selection.min
    val end = value.selection.max
    if (start != end) {
        return TextFieldValue(normalizeGenomeInput(value.text.removeRange(start, end)), TextRange(start))
    }
    if (start == 0) return value
    return TextFieldValue(
        normalizeGenomeInput(value.text.removeRange(start - 1, start)),
        TextRange(start - 1)
    )
}

internal fun clear(value: TextFieldValue): TextFieldValue =
    value.copy(text = EMPTY_INSTRUCTION.toString().repeat(NanoPond.POND_DEPTH), selection = TextRange.Zero, composition = null)

internal fun normalizeGenomeInput(text: String): String =
    text.filter { it.isDigit() || it.uppercaseChar() in 'A'..'F' }
        .uppercase()
        .take(NanoPond.POND_DEPTH)
        .padEnd(NanoPond.POND_DEPTH, EMPTY_INSTRUCTION)

internal class GenomeVisualTransformation(groupsPerLine: Int) : VisualTransformation {
    private val digitsPerLine = groupsPerLine * GENOME_DIGITS_PER_GROUP

    override fun filter(text: AnnotatedString): TransformedText {
        val formatted = buildString {
            text.forEachIndexed { index, digit ->
                if (index > 0) {
                    when {
                        index % digitsPerLine == 0 -> append('\n')
                        index % GENOME_DIGITS_PER_GROUP == 0 -> append(' ')
                    }
                }
                append(digit)
            }
        }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                offset + if (offset == 0) 0 else (offset - 1) / GENOME_DIGITS_PER_GROUP

            override fun transformedToOriginal(offset: Int): Int =
                (0..text.length).last { originalToTransformed(it) <= offset }
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}

internal fun moveCursorLeft(value: TextFieldValue): TextFieldValue {
    val position = if (value.selection.collapsed) value.selection.start - 1 else value.selection.min
    return value.copy(selection = TextRange(position.coerceAtLeast(0)))
}

internal fun moveCursorRight(value: TextFieldValue): TextFieldValue {
    val position = if (value.selection.collapsed) value.selection.end + 1 else value.selection.max
    return value.copy(selection = TextRange(position.coerceAtMost(value.text.length)))
}

@Composable
private fun PreviewPane(
    cells: List<CellSnapshot>,
    draft: ByteArray,
    modifier: Modifier,
    maxGridSize: androidx.compose.ui.unit.Dp = 240.dp
) {
    BoxWithConstraints(modifier) {
        val heightAvailableForGrid = (maxHeight - 32.dp).coerceAtLeast(0.dp)
        val availableGridSize = if (maxHeight == androidx.compose.ui.unit.Dp.Infinity) {
            maxWidth
        } else {
            minOf(maxWidth, heightAvailableForGrid)
        }
        val gridSize = minOf(availableGridSize, maxGridSize)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Edit cell", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Column(Modifier.size(gridSize)) {
                repeat(5) { row ->
                    Row(Modifier.weight(1f)) {
                        repeat(5) { column ->
                            val center = row == 2 && column == 2
                            val cell = cells.getOrNull(row * 5 + column)
                            val color = when {
                                center -> Color(NanoPondColors.getColor(draft))
                                cell?.isAlive == true -> Color(NanoPondColors.getColor(cell.genome))
                                else -> Color.Black
                            }
                            Box(Modifier.weight(1f).fillMaxHeight().padding(1.dp).background(color)
                                .then(if (center) Modifier.border(3.dp, Color.White) else Modifier))
                        }
                    }
                }
            }
        }
    }
}

private fun TextRange.coerceIn(minimum: Int, maximum: Int) =
    TextRange(start.coerceIn(minimum, maximum), end.coerceIn(minimum, maximum))
