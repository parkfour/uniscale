package com.uniscale.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uniscale.app.model.BloodPressureData
import com.uniscale.app.model.SleepData
import com.uniscale.app.model.WeightData
import com.uniscale.app.sync.Dose
import java.time.Duration
import java.time.ZonedDateTime

/** The morning panel shows from 04:00 until 10:00 local time; the rest of the day keeps the usual layout. */
internal fun isMorning(hour: Int) = hour in 4 until 10

/** One cell of the panel. [pending]: nothing measured yet today, shown muted. */
internal data class MorningCell(val label: String, val value: String, val sub: String?, val pending: Boolean)

/** The four cells (doses only when there are morning doses), as plain text so they can be unit tested. */
internal fun morningCells(
    weight: WeightData?,
    prevWeight: WeightData?,
    unit: String,
    bp: BloodPressureData?,
    sleep: SleepData?,
    doses: List<Dose>,
    now: ZonedDateTime
): List<MorningCell> {
    val today = now.toLocalDate()
    fun isToday(t: java.time.Instant) = t.atZone(now.zone).toLocalDate() == today
    fun ago(t: java.time.Instant) = ageLabel(Duration.between(t, now.toInstant()))
    fun shown(w: WeightData) = if (unit == "kg") "${"%.1f".format(w.weightKg)} kg" else "${"%.1f".format(w.weightLb)} lb"

    val weightCell = if (weight != null && isToday(weight.timestamp)) {
        val change = prevWeight?.let {
            if (unit == "kg") "${signed(weight.weightKg - it.weightKg, 1)} kg vs last" else "${signed(weight.weightLb - it.weightLb, 1)} lb vs last"
        }
        MorningCell("Weight", shown(weight), change, pending = false)
    } else {
        MorningCell("Weight", "Not weighed yet today", weight?.let { "Last: ${shown(it)}, ${ago(it.timestamp)}" }, pending = true)
    }

    val bpCell = if (bp != null && isToday(bp.timestamp)) {
        MorningCell("Blood pressure", "${bp.systolic}/${bp.diastolic}", "${bpLevel(bp.systolic, bp.diastolic).label} · pulse ${bp.pulse}", pending = false)
    } else {
        MorningCell("Blood pressure", "Not taken yet today", bp?.let { "Last: ${it.systolic}/${it.diastolic}, ${ago(it.timestamp)}" }, pending = true)
    }

    // A night is dated by the day it ends on or the day it starts on, depending on the source: accept both.
    val nightDate = sleep?.date?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }
    val sleepCell = if (sleep != null && sleep.durationSeconds > 0 && (nightDate == today || nightDate == today.minusDays(1))) {
        val mins = sleep.durationSeconds / 60
        val score = sleep.deviceSleepScore?.let { "Sleep score $it" } ?: sleep.estimatedSleepScore?.let { "Sleep score ~$it" }
        MorningCell("Last night's sleep", "${mins / 60} h ${mins % 60} m", score, pending = false)
    } else {
        MorningCell("Last night's sleep", "No data for last night", "The watch may not have synced yet", pending = true)
    }

    val morningDoses = doses.filter { it.slot == "wake" || it.slot == "breakfast" }
    val dosesCell = morningDoses.takeIf { it.isNotEmpty() }?.let { ds ->
        val open = ds.filterNot { it.taken }
        MorningCell(
            "Morning doses",
            "${ds.size - open.size} of ${ds.size}",
            if (open.isEmpty()) "All taken" else "Next: " + open.take(2).joinToString(", ") { it.name } + if (open.size > 2) "…" else "",
            pending = false
        )
    }
    return listOfNotNull(weightCell, bpCell, sleepCell, dosesCell)
}

/** "This morning": weight, blood pressure, last night's sleep and morning doses, each opening its own tile. */
@Composable
internal fun MorningPanel(cells: List<MorningCell>, onOpen: (label: String) -> Unit) {
    ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("This morning", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            cells.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { cell -> MorningCellView(cell, Modifier.weight(1f).fillMaxHeight()) { onOpen(cell.label) } }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MorningCellView(cell: MorningCell, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClickLabel = "Open ${cell.label.lowercase()}", onClick = onClick)
            .padding(12.dp)
    ) {
        Text(cell.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (cell.pending) {
            Text(cell.value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text(cell.value, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        cell.sub?.let {
            Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
