package com.krishinest_ai

import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.ui.nursery.computeBoundaryAreaSqMeters
import com.krishinest_ai.ui.nursery.computeScheduleTimes
import com.krishinest_ai.ui.nursery.computeWaterLitersPerCycle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NurseryDomainLogicTest {

    @Test
    fun escapeCsvCell_neutralizesFormulaInjectionPrefixes() {
        assertEquals("\"'=SUM(A1:A2)\"", NurseryBackendService.escapeCsvCell("=SUM(A1:A2)"))
        assertEquals("\"'+cmd\"", NurseryBackendService.escapeCsvCell("+cmd"))
        assertEquals("\"'-1+1\"", NurseryBackendService.escapeCsvCell("-1+1"))
        assertEquals("\"'@IMPORT\"", NurseryBackendService.escapeCsvCell("@IMPORT"))
        assertEquals("\"'\t=1\"", NurseryBackendService.escapeCsvCell("\t=1"))
        assertEquals("\"'\r=1\"", NurseryBackendService.escapeCsvCell("\r=1"))
        assertEquals("\"Tomato\"", NurseryBackendService.escapeCsvCell("Tomato"))
        assertEquals("\"Tomato, \"\"Arka\"\"\"", NurseryBackendService.escapeCsvCell("Tomato, \"Arka\""))
    }

    @Test
    fun computeScheduleTimes_formatsMultipleCyclesAndGuardsOverflow() {
        val line = NurseryBackendService.IrrigationLineData(
            id = "line-1",
            name = "Polyhouse Drip A",
            emitterCount = 120,
            flowLph = 2.0,
            minutesPerCycle = 15.0,
            cyclesPerDay = 3,
            startTime = "06:30",
            intervalMinutes = 240,
        )
        assertEquals(listOf("06:30", "10:30", "14:30"), computeScheduleTimes(line))

        val overflowing = line.copy(startTime = "22:00", cyclesPerDay = 2, intervalMinutes = 180)
        assertEquals(emptyList<String>(), computeScheduleTimes(overflowing))
    }

    @Test
    fun computeWaterLitersPerCycle_calculatesDripVolume() {
        val line = NurseryBackendService.IrrigationLineData(
            id = "line-2",
            name = "Shade Net",
            emitterCount = 60,
            flowLph = 4.0,
            minutesPerCycle = 15.0,
            cyclesPerDay = 2,
            startTime = "07:00",
            intervalMinutes = 300,
        )
        assertEquals(60.0, computeWaterLitersPerCycle(line), 0.001)
    }

    @Test
    fun computeBoundaryAreaSqMeters_computesNonZeroPolygonArea() {
        val square = listOf(
            NurseryBackendService.MapPointData(17.3850, 78.4867),
            NurseryBackendService.MapPointData(17.3850, 78.4877),
            NurseryBackendService.MapPointData(17.3859, 78.4877),
            NurseryBackendService.MapPointData(17.3859, 78.4867),
        )
        val area = computeBoundaryAreaSqMeters(square)
        // Roughly 100m x 106m = ~10,600 sq meters
        assertTrue("Expected realistic field area in m^2, got $area", area in 8_000.0..13_000.0)
        assertEquals(0.0, computeBoundaryAreaSqMeters(square.take(2)), 0.001)
    }
}
