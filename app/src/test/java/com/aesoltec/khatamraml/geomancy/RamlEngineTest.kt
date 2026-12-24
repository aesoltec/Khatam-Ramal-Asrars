package com.aesoltec.khatamraml.geomancy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests covering canonical Raml mathematical invariants in [GeometryEngine]
 * and [GeomancyEngine]: XOR group laws, opposite complementation, daughter
 * transposition, judge parity, and edge-case lookups.
 */
class RamlEngineTest {

    private val allFigures = GeomancyData.allFigures

    @Test
    fun `canonical catalog contains exactly 16 distinct 4-row figures`() {
        assertEquals(16, allFigures.size)
        assertEquals(16, allFigures.map { it.id }.distinct().size)
        assertEquals(16, allFigures.map { it.binaryCode }.distinct().size)
        allFigures.forEach { fig ->
            assertEquals("Figure ${fig.id} must have 4 rows", 4, fig.rows.size)
            assertEquals(4, fig.binaryCode.length)
            assertTrue(fig.binaryCode.all { it == '1' || it == '2' })
            val expectedDots = fig.rows.count { it } * 2 + fig.rows.count { !it }
            assertEquals(expectedDots, fig.dotCount)
        }
    }

    @Test
    fun `geomantic addition satisfies identity commutativity and self-inverse laws`() {
        val identity = GeometryEngine.findFigureByCode("2222")
        assertNotNull(identity)
        identity!!

        for (a in allFigures) {
            // Identity element: a + (2222) = a
            assertEquals(a.id, GeometryEngine.combineFigures(a, identity).id)
            // Self-inverse: a + a = (2222)
            assertEquals(identity.id, GeometryEngine.combineFigures(a, a).id)
            // Commutativity: a + b = b + a
            for (b in allFigures) {
                assertEquals(
                    GeometryEngine.combineFigures(a, b).id,
                    GeometryEngine.combineFigures(b, a).id
                )
            }
        }
    }

    @Test
    fun `oppositeFigure flips all four rows and is an involution`() {
        for (fig in allFigures) {
            val opp = GeometryEngine.oppositeFigure(fig)
            assertEquals(fig.rows.map { !it }, opp.rows)
            assertEquals(fig.id, GeometryEngine.oppositeFigure(opp).id)
            // Sum of a figure and its opposite is always Via / Al-Tariq (1111)
            val sumWithOpp = GeometryEngine.combineFigures(fig, opp)
            assertEquals("1111", sumWithOpp.binaryCode)
        }
    }

    @Test
    fun `buildShieldFromMothers produces 16 houses with even-dot judge M15 invariant`() {
        // Exhaustive sampling across multiple mother quadruples
        val samples = listOf(
            listOf(1, 2, 3, 4),
            listOf(16, 16, 16, 16),
            listOf(1, 16, 1, 16),
            listOf(7, 11, 5, 14),
            listOf(2, 5, 9, 6)
        )
        for (quad in samples) {
            val (m1, m2, m3, m4) = quad.map { GeometryEngine.figureById(it) }
            val shield = GeometryEngine.buildShieldFromMothers(m1, m2, m3, m4)
            assertEquals(16, shield.size)

            // Daughters M5..M8 are the horizontal transpose of Mothers M1..M4
            for (rowIdx in 0..3) {
                assertEquals(
                    listOf(m1.rows[rowIdx], m2.rows[rowIdx], m3.rows[rowIdx], m4.rows[rowIdx]),
                    shield[4 + rowIdx].rows
                )
            }

            // Nephews M9..M12
            assertEquals(GeometryEngine.combineFigures(shield[0], shield[1]).id, shield[8].id)
            assertEquals(GeometryEngine.combineFigures(shield[2], shield[3]).id, shield[9].id)
            assertEquals(GeometryEngine.combineFigures(shield[4], shield[5]).id, shield[10].id)
            assertEquals(GeometryEngine.combineFigures(shield[6], shield[7]).id, shield[11].id)

            // Witnesses M13..M14
            assertEquals(GeometryEngine.combineFigures(shield[8], shield[9]).id, shield[12].id)
            assertEquals(GeometryEngine.combineFigures(shield[10], shield[11]).id, shield[13].id)

            // Judge M15 = M13 + M14 and MUST always have an even dot count (4, 6, or 8)
            val judge = shield[14]
            assertEquals(GeometryEngine.combineFigures(shield[12], shield[13]).id, judge.id)
            assertEquals("Judge M15 dotCount must be even for mothers $quad", 0, judge.dotCount % 2)

            // Conclave / Aqiba M16 = M15 + M1
            assertEquals(GeometryEngine.combineFigures(judge, m1).id, shield[15].id)
        }
    }

    @Test
    fun `findFigureByCode handles valid whitespace and rejects invalid inputs`() {
        assertEquals(allFigures.first { it.binaryCode == "1111" }.id, GeometryEngine.findFigureByCode(" 1111 ")?.id)
        assertNull(GeometryEngine.findFigureByCode(""))
        assertNull(GeometryEngine.findFigureByCode("111"))
        assertNull(GeometryEngine.findFigureByCode("11111"))
        assertNull(GeometryEngine.findFigureByCode("1234"))
        assertNull(GeometryEngine.findFigureByIdOrNull(999))
    }

    @Test
    fun `traditional relation operations match fixed partner XOR definitions`() {
        val sample = GeometryEngine.figureById(3)
        assertEquals(GeometryEngine.combineFigures(sample, GeometryEngine.figureById(2)).id, GeometryEngine.nazar(sample).id)
        assertEquals(GeometryEngine.combineFigures(sample, GeometryEngine.figureById(7)).id, GeometryEngine.nutq(sample).id)
        assertEquals(GeometryEngine.combineFigures(sample, GeometryEngine.figureById(4)).id, GeometryEngine.ittisal(sample).id)
        assertEquals(GeometryEngine.combineFigures(sample, GeometryEngine.figureById(8)).id, GeometryEngine.infisal(sample).id)
        assertEquals(GeometryEngine.combineFigures(sample, GeometryEngine.figureById(14)).id, GeometryEngine.shahid(sample).id)
    }
}
