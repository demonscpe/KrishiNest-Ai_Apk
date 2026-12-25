package com.krishinest_ai

import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.ui.farmer.parseFarmerCropCsvRows
import com.krishinest_ai.ui.nursery.tools.WhatsAppShareHelper
import com.krishinest_ai.ui.nursery.tools.computeBatchEconomics
import com.krishinest_ai.ui.nursery.tools.parseSeedCsvRows
import com.krishinest_ai.ui.nursery.tools.parseSoilReportText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnhancementFeaturesTest {

    @Test
    fun utf8BomCsv_prependsByteOrderMarkAndEscapesNewlineFormulas() {
        val bytes = NurseryBackendService.toUtf8BomCsvBytes("crop,qty\nTomato,100\n")
        assertTrue(bytes.size > 3)
        assertEquals(0xEF.toByte(), bytes[0])
        assertEquals(0xBB.toByte(), bytes[1])
        assertEquals(0xBF.toByte(), bytes[2])
        assertEquals("\"'\n=CMD\"", NurseryBackendService.escapeCsvCell("\n=CMD"))
    }

    @Test
    fun fcmDeviceIdContract_matchesFastApi32HexSha256Prefix() {
        val svc = NurseryBackendService()
        val id = svc.deviceIdForFcmToken("sample-fcm-device-token-12345")
        assertEquals(32, id.length)
        assertTrue(id.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun computeBatchEconomics_calculatesUnitCostPriceAndMargin() {
        val econ = computeBatchEconomics(
            plantCount = 1000,
            seedCost = 600.0,
            mediaCost = 400.0,
            labourCost = 600.0,
            waterFertCost = 400.0,
            targetMarginPct = 50.0,
        )
        assertEquals(2000.0, econ.totalCost, 0.01)
        assertEquals(2.0, econ.costPerPlant, 0.001)
        assertEquals(4.0, econ.suggestedPricePerPlant, 0.001)
        assertEquals(2000.0, econ.projectedProfit, 0.01)
    }

    @Test
    fun parseSeedCsvRows_parsesValidRowsAndEnforces100RowLimit() {
        val csv = "\uFEFFcrop,variety,category,quantity,unit,low_stock_threshold,grade,expiry_date\n" +
            "Tomato,Arka Rakshak,vegetable,5000,seeds,500,A+,2027-06-30\n" +
            "Chilli,Teja S-17,spice,2.5,kg,0.5,A,2027-05-15\n"
        val res = parseSeedCsvRows(csv)
        assertTrue(res.isSuccess)
        val rows = res.getOrThrow()
        assertEquals(2, rows.size)
        assertEquals("Tomato", rows[0].crop)
        assertEquals(5000.0, rows[0].quantity, 0.001)
        assertEquals("2027-06-30", rows[0].expiryDate)

        val tooMany = buildString {
            appendLine("crop,variety,category,quantity")
            repeat(101) { i -> appendLine("Crop$i,Var$i,vegetable,100") }
        }
        assertTrue(parseSeedCsvRows(tooMany).isFailure)
    }

    @Test
    fun parseFarmerCropCsvRows_parsesValidCropImports() {
        val csv = "crop,variety,quantity,status,planting_date\nTomato,Arka Rakshak,500,Planted,2026-12-22\n"
        val rows = parseFarmerCropCsvRows(csv).getOrThrow()
        assertEquals(1, rows.size)
        assertEquals("Tomato", rows[0].crop)
        assertEquals(500, rows[0].quantity)
        assertEquals("Planted", rows[0].status)
    }

    @Test
    fun parseSoilReportText_extractsLabMetricsOffline() {
        val text = "Lab Report — pH = 6.45, EC: 1.28 dS/m, Nitrogen: 295 kg/ha, Phosphorus: 22, Potassium: 210, OC: 0.78%"
        val parsed = parseSoilReportText(text)
        assertEquals("6.45", parsed.ph)
        assertEquals("1.28", parsed.ec)
        assertEquals("295", parsed.nitrogen)
        assertEquals("22", parsed.phosphorus)
        assertEquals("210", parsed.potassium)
        assertEquals("0.78", parsed.organicCarbon)
    }

    @Test
    fun whatsAppShareHelper_buildsFormattedLinks() {
        val msg = WhatsAppShareHelper.buildNurseryShareMessage("Green Valley Nursery", "pub-123", verified = true)
        assertTrue(msg.contains("Green Valley Nursery"))
        assertTrue(msg.contains("https://krishinest.ai/nurseries/pub-123"))
    }

    @Test
    fun applySeasonalDemandAdjustment_scalesCropDemandGapsAndHorizon() {
        val base = NurseryBackendService.DemandForecastReport(
            weeklyForecast = listOf(
                NurseryBackendService.WeeklyForecastPoint("2026-W52", "2026-12-21", 1000, 800, 1200),
            ),
            entries = listOf(
                NurseryBackendService.DemandForecastEntry("Chilli", 1000, 400, 600, "high", 7, 35, "2026-12-20"),
                NurseryBackendService.DemandForecastEntry("Cabbage", 1000, 900, 100, "medium", 2, 28, "2026-12-24"),
            ),
        )

        val all = NurseryBackendService.applySeasonalDemandAdjustment(base, "All")
        assertEquals(1000, all.entries.first { it.crop == "Chilli" }.forecastedDemand)
        assertEquals(1000, all.weeklyForecast.first().expectedPlants)

        val kharif = NurseryBackendService.applySeasonalDemandAdjustment(base, "Kharif")
        val kharifChilli = kharif.entries.first { it.crop == "Chilli" }
        val kharifCabbage = kharif.entries.first { it.crop == "Cabbage" }
        assertEquals(1220, kharifChilli.forecastedDemand)
        assertEquals(820, kharifChilli.gap)
        assertEquals((820 + 97) / 98, kharifChilli.recommendedTrays98Cell)
        assertEquals(850, kharifCabbage.forecastedDemand)
        assertEquals(0, kharifCabbage.gap)
        assertEquals(1150, kharif.weeklyForecast.first().expectedPlants)

        val rabi = NurseryBackendService.applySeasonalDemandAdjustment(base, "Rabi")
        assertEquals(1250, rabi.entries.first { it.crop == "Cabbage" }.forecastedDemand)
        assertEquals(1100, rabi.weeklyForecast.first().expectedPlants)

        val zaid = NurseryBackendService.applySeasonalDemandAdjustment(base, "Zaid")
        assertEquals(750, zaid.entries.first { it.crop == "Cabbage" }.forecastedDemand)
        assertEquals(950, zaid.weeklyForecast.first().expectedPlants)
    }
}
