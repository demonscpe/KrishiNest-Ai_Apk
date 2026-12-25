package com.krishinest_ai.ui.nursery.batches

import androidx.compose.ui.graphics.Color
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.Emerald600
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.Sun
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class BatchSort(val label: String) {
    READY_DATE("Ready date"),
    NEWEST("Newest"),
    CROP_AZ("Crop A-Z"),
    PLANT_COUNT("Plant count"),
}

data class StageStyle(
    val label: String,
    val badgeBg: Color,
    val badgeFg: Color,
)

/**
 * Consistent stage palette across chips, progress bars, tray tiles, and charts:
 * Sown = grey, Germination = amber, Seedling = green, Ready = dark green, Closed = muted.
 */
fun stageStyleFor(stage: String, status: String = "active"): StageStyle {
    if (status.trim().lowercase() == "closed") {
        return StageStyle("Closed", Color(0xFF9E9E9E).copy(alpha = 0.22f), Color(0xFF616161))
    }
    return when (stage.trim().lowercase()) {
        "sown" -> StageStyle("Sown", Color(0xFF78909C).copy(alpha = 0.20f), Color(0xFF455A64))
        "germination" -> StageStyle("Germination", Sun.copy(alpha = 0.24f), Color(0xFF8C5A00))
        "seedling" -> StageStyle("Seedling", AccentGreen.copy(alpha = 0.22f), Emerald600)
        "ready" -> StageStyle("Ready", EmeraldPrimary, Color.White)
        else -> StageStyle(stage.replaceFirstChar(Char::uppercase), AccentGreen.copy(alpha = 0.2f), Emerald600)
    }
}

fun occupancyBarColor(percent: Int): Color = when {
    percent < 70 -> AccentGreen
    percent <= 90 -> Sun
    else -> Color(0xFFD32F2F)
}

fun nextStageAfter(current: String): String? = when (current.trim().lowercase()) {
    "sown" -> "germination"
    "germination" -> "seedling"
    "seedling" -> "ready"
    else -> null
}

fun formatShortDate(iso: String?): String {
    if (iso.isNullOrBlank()) return "—"
    return runCatching {
        LocalDate.parse(iso.take(10))
            .format(DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("en-IN")))
    }.getOrDefault(iso.take(10))
}

fun batchTimelineProgress(sowing: String?, ready: String?): Pair<Float, String> {
    val sowDate = sowing?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
    val readyDate = ready?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
    val today = LocalDate.now()
    if (sowDate == null || readyDate == null || !readyDate.isAfter(sowDate)) {
        val label = readyDate?.let {
            val left = ChronoUnit.DAYS.between(today, it)
            when {
                left < 0 -> "Ready (${-left}d ago)"
                left == 0L -> "Ready today"
                else -> "Ready in ${left}d"
            }
        } ?: "Ready date TBD"
        return 0.35f to label
    }
    val totalDays = ChronoUnit.DAYS.between(sowDate, readyDate).coerceAtLeast(1L).toFloat()
    val elapsed = ChronoUnit.DAYS.between(sowDate, today).coerceAtLeast(0L).toFloat()
    val left = ChronoUnit.DAYS.between(today, readyDate)
    val label = when {
        left < 0 -> "Ready (${-left}d ago)"
        left == 0L -> "Ready today"
        left == 1L -> "Ready in 1 day"
        else -> "Ready in $left days"
    }
    return (elapsed / totalDays).coerceIn(0.05f, 1f) to label
}

data class TrayTile(
    val number: Int,
    val code: String,
    val plantCount: Int,
)

fun buildTrayTiles(batch: NurseryBatch): List<TrayTile> {
    val (totalTrays, perTray) = resolvedTrays(batch)
    var remaining = batch.plantCount
    return (1..totalTrays).map { idx ->
        val count = remaining.coerceIn(0, perTray)
        remaining = (remaining - count).coerceAtLeast(0)
        TrayTile(idx, "T-${idx.toString().padStart(2, '0')}", count)
    }
}

fun resolvedTrays(batch: NurseryBatch): Pair<Int, Int> {
    val perTray = (batch.plantsPerTray ?: 50).coerceAtLeast(1)
    val trays = batch.trayCount ?: ((batch.plantCount + perTray - 1) / perTray).coerceAtLeast(1)
    return trays to perTray
}

/**
 * Deterministic visual QR matrix (21x21) generated from any payload string for crisp offline previews.
 */
fun generateVisualQrMatrix(payload: String, size: Int = 21): Array<BooleanArray> {
    val grid = Array(size) { BooleanArray(size) }

    fun drawFinder(top: Int, left: Int) {
        for (r in 0..6) {
            for (c in 0..6) {
                val border = r == 0 || r == 6 || c == 0 || c == 6
                val center = r in 2..4 && c in 2..4
                grid[top + r][left + c] = border || center
            }
        }
    }
    drawFinder(0, 0)
    drawFinder(0, size - 7)
    drawFinder(size - 7, 0)

    var seed = payload.hashCode()
    for (r in 0 until size) {
        for (c in 0 until size) {
            val inFinder = (r < 8 && c < 8) || (r < 8 && c >= size - 8) || (r >= size - 8 && c < 8)
            if (inFinder) continue
            if (r == 6 || c == 6) {
                grid[r][c] = (r + c) % 2 == 0
                continue
            }
            seed = seed * 1664525 + 1013904223 + r * 31 + c
            grid[r][c] = ((seed ushr 16) and 1) == 1
        }
    }
    return grid
}
