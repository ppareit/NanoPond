package be.ppareit.nanopond.gui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import be.ppareit.nanopond.core.NanoPond
import be.ppareit.nanopond.core.toGenomeHexDump
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.time.Duration.Companion.milliseconds

private data class InfoRow(
    val label: String,
    val value: String,
    val monospace: Boolean = false
)

@Composable
fun ReportPanel(
    nanoPond: NanoPond,
    modifier: Modifier = Modifier
) {
    InfoPanel(
        modifier = modifier,
        stackRowContent = LocalConfiguration.current.screenWidthDp.dp < ADAPTIVE_LAYOUT_BREAKPOINT,
        nanoPond
    ) {
        val report = nanoPond.report
        listOf(
            InfoRow("Year", report.year.toString()),
            InfoRow("Energy", report.energy.toString()),
            InfoRow("Max generation", report.maxGeneration.toString()),
            InfoRow("Active cells", report.activeCells.toString()),
            InfoRow("Viable replicators", report.viableReplicators.toString()),
            InfoRow("Kills", report.kills.toString()),
            InfoRow("Replaced", report.replaced.toString()),
            InfoRow("Shares", report.shares.toString())
        )
    }
}

@Composable
fun DetailPanel(
    nanoPond: NanoPond,
    pondView: NanoPondView,
    modifier: Modifier = Modifier
) {
    InfoPanel(
        modifier = modifier,
        stackRowContent = LocalConfiguration.current.screenWidthDp.dp < ADAPTIVE_LAYOUT_BREAKPOINT,
        nanoPond,
        pondView
    ) {
        if (!pondView.isCellActive) {
            emptyList()
        } else {
            val x = pondView.activeCellCol
            val y = pondView.activeCellRow
            val cell = nanoPond.pond[x][y]
            listOf(
                InfoRow("Lineage", cell.lineage.toString()),
                InfoRow("Energy", cell.energy.toString()),
                InfoRow("X", x.toString()),
                InfoRow("Y", y.toString()),
                InfoRow("ID", cell.ID.toString()),
                InfoRow("ParentID", cell.parentID.toString()),
                InfoRow("Generation", cell.generation.toString()),
                InfoRow("Hexa", cell.genome.toGenomeHexDump(), monospace = true),
                InfoRow("Disassemble", cell.genome.disassemble(nanoPond))
            )
        }
    }
}

@Composable
private fun InfoPanel(
    modifier: Modifier,
    stackRowContent: Boolean,
    vararg refreshKeys: Any?,
    rowsProvider: () -> List<InfoRow>
) {
    val rows by produceState(initialValue = rowsProvider(), *refreshKeys) {
        delay(INITIAL_REFRESH_DELAY)
        while (isActive) {
            value = rowsProvider()
            delay(REFRESH_INTERVAL)
        }
    }

    if (stackRowContent) {
        StackedInfoList(rows = rows, modifier = modifier)
    } else {
        HorizontalInfoTable(rows = rows, modifier = modifier)
    }
}

@Composable
private fun StackedInfoList(rows: List<InfoRow>, modifier: Modifier = Modifier) {
    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        rows.forEach { row ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ROW_BACKGROUND_COLOR)
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = row.label,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = row.value,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End,
                    style = row.valueStyle()
                )
            }
        }
    }
}

@Composable
private fun HorizontalInfoTable(rows: List<InfoRow>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .background(ROW_BACKGROUND_COLOR)
            .padding(horizontal = 8.dp)
    ) {
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = row.label,
                    modifier = Modifier.weight(LABEL_COLUMN_WEIGHT),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = row.value,
                    modifier = Modifier
                        .weight(VALUE_COLUMN_WEIGHT)
                        .padding(start = HORIZONTAL_COLUMN_GAP),
                    textAlign = TextAlign.End,
                    style = row.valueStyle()
                )
            }
        }
    }
}

private fun ByteArray.disassemble(nanoPond: NanoPond): String = buildString {
    this@disassemble.forEachIndexed { index, instruction ->
        append(index)
        append('\t')
        append(nanoPond.getInstructionName(instruction.toInt()))
        append('\n')
    }
}

@Composable
private fun InfoRow.valueStyle(): TextStyle = with(MaterialTheme.typography) {
    if (monospace) bodySmall.copy(fontFamily = FontFamily.Monospace) else bodyMedium
}

private val INITIAL_REFRESH_DELAY = 1_000.milliseconds
private val REFRESH_INTERVAL = 100.milliseconds
private val ROW_BACKGROUND_COLOR = Color(0x7777AAAA)
private val HORIZONTAL_COLUMN_GAP = 12.dp
private val ADAPTIVE_LAYOUT_BREAKPOINT = 600.dp
private const val LABEL_COLUMN_WEIGHT = 5f
private const val VALUE_COLUMN_WEIGHT = 4f
