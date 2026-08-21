package be.ppareit.nanopond.gui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import be.ppareit.nanopond.core.NanoPond
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.time.Duration.Companion.milliseconds

private data class InfoRow(val label: String, val value: String)

@Composable
fun ReportPanel(nanoPond: NanoPond, modifier: Modifier = Modifier) {
    val rows by produceState(initialValue = reportRows(nanoPond), nanoPond) {
        delay(INITIAL_REFRESH_DELAY)
        while (isActive) {
            value = reportRows(nanoPond)
            delay(REFRESH_INTERVAL)
        }
    }

    InfoList(rows = rows, modifier = modifier)
}

@Composable
fun DetailPanel(
    nanoPond: NanoPond,
    pondView: NanoPondView,
    modifier: Modifier = Modifier
) {
    val rows by produceState(initialValue = detailRows(nanoPond, pondView), nanoPond, pondView) {
        delay(INITIAL_REFRESH_DELAY)
        while (isActive) {
            value = detailRows(nanoPond, pondView)
            delay(REFRESH_INTERVAL)
        }
    }

    InfoList(rows = rows, modifier = modifier)
}

@Composable
private fun InfoList(rows: List<InfoRow>, modifier: Modifier = Modifier) {
    LazyColumn(modifier = modifier) {
        items(items = rows, key = InfoRow::label) { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ROW_BACKGROUND_COLOR)
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = row.label,
                    modifier = Modifier.weight(5f),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = row.value,
                    modifier = Modifier.weight(4f),
                    textAlign = TextAlign.End,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

private fun reportRows(nanoPond: NanoPond): List<InfoRow> {
    val report = nanoPond.report
    return listOf(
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

private fun detailRows(nanoPond: NanoPond, pondView: NanoPondView): List<InfoRow> {
    if (!pondView.isCellActive) return emptyList()

    val x = pondView.activeCellCol
    val y = pondView.activeCellRow
    val cell = nanoPond.pond[x][y]
    return listOf(
        InfoRow("Lineage", cell.lineage.toString()),
        InfoRow("Energy", cell.energy.toString()),
        InfoRow("X", x.toString()),
        InfoRow("Y", y.toString()),
        InfoRow("ID", cell.ID.toString()),
        InfoRow("ParentID", cell.parentID.toString()),
        InfoRow("Generation", cell.generation.toString()),
        InfoRow("Hexa", cell.genome.toHexString()),
        InfoRow("Disassemble", cell.genome.disassemble(nanoPond))
    )
}

private fun ByteArray.toHexString(): String {
    val output = buildString {
        this@toHexString.forEach { append(Integer.toHexString(it.toInt())) }
    }
    return output.substring(0, output.indexOf("ff") + 1)
}

private fun ByteArray.disassemble(nanoPond: NanoPond): String = buildString {
    this@disassemble.forEachIndexed { index, instruction ->
        append(index)
        append('\t')
        append(nanoPond.getInstructionName(instruction.toInt()))
        append('\n')
    }
}

private val INITIAL_REFRESH_DELAY = 1_000.milliseconds
private val REFRESH_INTERVAL = 100.milliseconds
private val ROW_BACKGROUND_COLOR = Color(0x7777AAAA)
