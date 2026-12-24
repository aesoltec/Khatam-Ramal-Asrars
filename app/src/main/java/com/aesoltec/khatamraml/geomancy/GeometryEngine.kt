package com.aesoltec.khatamraml.geomancy

/**
 * Moteur géométrique universel partagé par tous les ouvrages.
 * Opère exclusivement sur les identifiants (1..16) et les tracés binaires
 * (rows = [Feu, Air, Eau, Terre] : false = 1 point / Fard, true = 2 points / trait / Zouj).
 */
object GeometryEngine {

    private val figureByIdMap: Map<Int, GeomanticFigure> by lazy {
        GeomancyData.allFigures.associateBy { it.id }
    }

    private val figureByCodeMap: Map<String, GeomanticFigure> by lazy {
        GeomancyData.allFigures.associateBy { it.binaryCode }
    }

    fun figureById(id: Int): GeomanticFigure =
        figureByIdMap[id] ?: GeomancyData.allFigures.first()

    fun findFigureByIdOrNull(id: Int): GeomanticFigure? = figureByIdMap[id]

    fun findFigureByRows(rows: List<Boolean>): GeomanticFigure =
        GeomancyData.allFigures.firstOrNull { it.rows == rows } ?: GeomancyData.allFigures.first()

    /**
     * Retourne la figure correspondant à un code binaire à 4 chiffres ('1' = point, '2' = trait, haut → bas).
     */
    fun findFigureByCode(code: String): GeomanticFigure? {
        val cleaned = code.trim()
        if (cleaned.length != 4 || cleaned.any { it != '1' && it != '2' }) return null
        return figureByCodeMap[cleaned]
    }

    /**
     * Addition géomantique traditionnelle (Darb / التوليد) :
     * Pair + Pair = Pair (2), Impair + Impair = Pair (2), Pair + Impair = Impair (1).
     * Avec false = 1 (Fard) et true = 2 (Zouj), le résultat est simplement (a == b).
     */
    fun combineFigures(a: GeomanticFigure, b: GeomanticFigure): GeomanticFigure {
        val combinedRows = List(4) { i -> a.rows[i] == b.rows[i] }
        return findFigureByRows(combinedRows)
    }

    /**
     * Figure opposée / complémentaire (Ḍidd / الأضداد) : inversion 1 ↔ 2 sur les 4 rangs.
     */
    fun oppositeFigure(fig: GeomanticFigure): GeomanticFigure =
        findFigureByRows(fig.rows.map { !it })

    /**
     * Extraction complète d'un Takht à 16 maisons (M1..M16) à partir des 4 Mères (M1..M4).
     */
    fun buildShieldFromMothers(
        m1: GeomanticFigure,
        m2: GeomanticFigure,
        m3: GeomanticFigure,
        m4: GeomanticFigure
    ): List<GeomanticFigure> {
        val mothers = listOf(m1, m2, m3, m4)
        // Filles M5..M8 lues horizontalement depuis les rangs des 4 Mères
        val d1 = findFigureByRows(mothers.map { it.rows[0] })
        val d2 = findFigureByRows(mothers.map { it.rows[1] })
        val d3 = findFigureByRows(mothers.map { it.rows[2] })
        val d4 = findFigureByRows(mothers.map { it.rows[3] })

        // Nièces M9..M12
        val n1 = combineFigures(m1, m2)
        val n2 = combineFigures(m3, m4)
        val n3 = combineFigures(d1, d2)
        val n4 = combineFigures(d3, d4)

        // Témoins M13 (Droit = n1+n2) & M14 (Gauche = n3+n4)
        val w1 = combineFigures(n1, n2)
        val w2 = combineFigures(n3, n4)

        // Juge M15 = M13 + M14 (somme des points toujours paire : 4, 6 ou 8)
        val judge = combineFigures(w1, w2)

        // Conclave / Aqiba M16 = M15 + M1
        val aqiba = combineFigures(judge, m1)

        return listOf(m1, m2, m3, m4, d1, d2, d3, d4, n1, n2, n3, n4, w1, w2, judge, aqiba)
    }

    // Opérations de rapport (Al-Falk p. 40 & Bulugh p. 93)
    fun nazar(fig: GeomanticFigure): GeomanticFigure = combineFigures(fig, figureById(2))    // + Al-Ihyan
    fun nutq(fig: GeomanticFigure): GeomanticFigure = combineFigures(fig, figureById(7))     // + Humra
    fun ittisal(fig: GeomanticFigure): GeomanticFigure = combineFigures(fig, figureById(4))  // + Al-Bayad
    fun infisal(fig: GeomanticFigure): GeomanticFigure = combineFigures(fig, figureById(8))  // + Ankis
    fun shahid(fig: GeomanticFigure): GeomanticFigure = combineFigures(fig, figureById(14))  // + Qabd Kharij
}
