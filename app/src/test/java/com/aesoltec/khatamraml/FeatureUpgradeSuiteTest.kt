package com.aesoltec.khatamraml

import com.aesoltec.khatamraml.data.db.DuelCalibrationEntity
import com.aesoltec.khatamraml.data.db.FlashcardSeeds
import com.aesoltec.khatamraml.data.db.LocalDataRepository
import com.aesoltec.khatamraml.geomancy.ExpertAnalysisEngine
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.NotationModel
import com.aesoltec.khatamraml.geomancy.WestAfricanFigureNames
import com.aesoltec.khatamraml.khatam.KhatamOrder
import com.aesoltec.khatamraml.khatam.MagicSquareVerifier
import com.aesoltec.khatamraml.khatam.PlanetaryHoursCalculator
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FeatureUpgradeSuiteTest {

    @Test
    fun manbaUsulJsonContainsFaithfulPage170AndExplicitPartialPage172() {
        val file = File("src/main/assets/courses/manba_usul.json")
        assertTrue("manba_usul.json must exist at ${file.absolutePath}", file.exists())
        val raw = file.readText(Charsets.UTF_8)
        assertTrue("manba_usul.json must declare pdfPage 170", raw.contains("\"pdfPage\": 170"))
        assertTrue("manba_usul.json must declare pdfPage 172", raw.contains("\"pdfPage\": 172"))
        assertTrue(raw.contains("Tontigui"))
        assertTrue(raw.contains("Lomara"))
        assertTrue(raw.contains("Bayaro"))
        assertTrue(raw.contains("Mangouchi"))
        assertTrue(raw.contains("Alou"))
        assertTrue("p.172 must explicitly mark partial excerpt", raw.contains("extrait partiel", ignoreCase = true))
        assertTrue("p.172 must mention missing p.171 faithfully", raw.contains("171"))
    }

    @Test
    fun confirmedWestAfricanFigureNamesMatchUserSpecification() {
        val byCode = GeomancyEngine.allFigures.associateBy { it.binaryCode }
        assertEquals("Tontigui", WestAfricanFigureNames.nameForId(byCode.getValue("1211").id))
        assertEquals("Kalalaw", WestAfricanFigureNames.nameForId(byCode.getValue("1122").id))
        assertEquals("Solomana", WestAfricanFigureNames.nameForId(byCode.getValue("1221").id))
    }

    @Test
    fun expertAnalysisEngineProducesRelationsAspectsTimingAndSaraka() {
        val shield = GeomancyEngine.buildShieldFromMothers(
            GeomancyEngine.figureById(2),
            GeomancyEngine.figureById(5),
            GeomancyEngine.figureById(9),
            GeomancyEngine.figureById(6)
        )
        val analysis = ExpertAnalysisEngine.analyzeCast(shield)
        assertTrue("Bazdaḥ total must be positive", analysis.bazdahTotal > 0)
        assertTrue("Aspects list must be populated", analysis.aspects.isNotEmpty())
        assertTrue("Timing estimate must be non-blank", analysis.timingEstimateFr.isNotBlank())
        assertTrue("Saraka offering must be non-blank", analysis.saraka.offeringFr.isNotBlank())
        assertTrue("Citations must be non-empty", analysis.citations.isNotEmpty())

        val formatted = ExpertAnalysisEngine.formatExpertSection(analysis, NotationModel.SAHEL)
        assertTrue(formatted.contains("Naẓar"))
        assertTrue(formatted.contains("Nuṭq"))
        assertTrue(formatted.contains("Bazdaḥ"))
        assertTrue(formatted.contains("Saraka"))
    }

    @Test
    fun multiTaskinMatrixEvaluatesAllTaskinsAndHeatCountsSumToTotal() {
        val mothers = listOf(2, 5, 9, 6).map { GeomancyEngine.figureById(it) }
        val matrix = ExpertAnalysisEngine.computeMultiTaskinMatrix(mothers, NotationModel.SAHEL)
        assertTrue("Matrix must include multiple Taskīns", matrix.cells.size >= 4)
        assertEquals(matrix.cells.size, matrix.houseHeatCounts.values.sum())
        assertTrue(matrix.consensusHouse in 1..16)
        assertTrue(matrix.consensusPct in 1..100)
    }

    @Test
    fun khatamPro6x6And7x7BaseSquaresAreMathematicallyPerfect() {
        assertEquals(111, KhatamOrder.MUSADDAS.baseSum)
        assertEquals(175, KhatamOrder.MUSABBA.baseSum)

        val flat7 = PlanetaryHoursCalculator.siameseMagicSquare(7)
        val v7 = MagicSquareVerifier.verify(7, flat7, 175)
        assertTrue("7x7 Siamese square must be perfect", v7.isPerfect)
        assertTrue("7x7 Siamese square must have distinct cells", v7.hasDistinctCells)

        // Verify exact 6x6 magic square of constant 111
        val sq6 = listOf(
            listOf(35, 1, 6, 26, 19, 24),
            listOf(3, 32, 7, 21, 23, 25),
            listOf(31, 9, 2, 22, 27, 20),
            listOf(8, 28, 33, 17, 10, 15),
            listOf(30, 5, 34, 12, 14, 16),
            listOf(4, 36, 29, 13, 18, 11)
        )
        val v6 = MagicSquareVerifier.verify(6, sq6.flatten(), 111)
        assertTrue("6x6 classic square must be perfect (111)", v6.isPerfect)
        assertTrue("6x6 square must have distinct cells", v6.hasDistinctCells)
    }

    @Test
    fun planetaryHoursCalculatorProduces24ValidHoursForBamakoAndParis() {
        val bamako = PlanetaryHoursCalculator.cityPresets.first { it.name == "Bamako" }
        val paris = PlanetaryHoursCalculator.cityPresets.first { it.name == "Paris" }
        listOf(bamako, paris).forEach { city ->
            val sched = PlanetaryHoursCalculator.compute(city)
            assertEquals("Must produce 24 unequal planetary hours", 24, sched.hours.size)
            assertEquals(12, sched.hours.count { it.isDayHour })
            assertEquals(12, sched.hours.count { !it.isDayHour })
            assertTrue("Sunrise must precede sunset", sched.sunriseMinutes < sched.sunsetMinutes)
            assertNotNull(sched.currentHour)
        }
    }

    @Test
    fun flashcardSeedsAndSm2IntervalSchedulerWorkCorrectly() {
        val deck = FlashcardSeeds.defaultDeck()
        assertTrue("Initial deck should cover figures, houses, and rules", deck.size >= 25)
        val sample = deck.first()

        val firstGood = FlashcardSeeds.applyReview(sample, quality = 4, nowMs = 1_000L)
        assertEquals(1, firstGood.repetitions)
        assertEquals(1, firstGood.intervalDays)

        val secondGood = FlashcardSeeds.applyReview(firstGood, quality = 4, nowMs = 2_000L)
        assertEquals(2, secondGood.repetitions)
        assertEquals(3, secondGood.intervalDays)

        val reset = FlashcardSeeds.applyReview(secondGood, quality = 1, nowMs = 3_000L)
        assertEquals(0, reset.repetitions)
        assertEquals(1, reset.intervalDays)
        assertFalse(reset.easeFactor < 1.3f)
    }

    @Test
    fun duelCalibrationSummaryComputesExactRuleAccuracies() {
        val items = listOf(
            DuelCalibrationEntity(
                id = "1", timestampMs = 1L, taskinId = "sahel", taskinName = "Sahel",
                camp1Name = "A", camp2Name = "B",
                predictedWinner = "CAMP1", actualOutcome = "CAMP1", certaintyPct = 80,
                ruleDirectWinner = "CAMP1", ruleArmiesWinner = "CAMP2",
                ruleMod9Winner = "CAMP1", ruleM3M9Winner = "CAMP1",
                houseIdsCsv = ""
            ),
            DuelCalibrationEntity(
                id = "2", timestampMs = 2L, taskinId = "sahel", taskinName = "Sahel",
                camp1Name = "C", camp2Name = "D",
                predictedWinner = "CAMP2", actualOutcome = "CAMP1", certaintyPct = 60,
                ruleDirectWinner = "CAMP2", ruleArmiesWinner = "CAMP1",
                ruleMod9Winner = "CAMP1", ruleM3M9Winner = "CAMP2",
                houseIdsCsv = ""
            )
        )
        val summary = LocalDataRepository.computeDuelSummary(items)
        assertEquals(2, summary.totalRecorded)
        assertEquals(50, summary.consensusAccuracy.accuracyPct)
        assertEquals(100, summary.mod9Accuracy.accuracyPct)
        assertEquals(50, summary.armiesAccuracy.accuracyPct)
    }
}
