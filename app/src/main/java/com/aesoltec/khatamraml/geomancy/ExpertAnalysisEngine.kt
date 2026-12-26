package com.aesoltec.khatamraml.geomancy

import com.aesoltec.khatamraml.data.CourseKnowledgeIndex
import com.aesoltec.khatamraml.data.KnowledgeCitation
import com.aesoltec.khatamraml.data.ManuscriptId
import com.aesoltec.khatamraml.geomancy.books.al_qawl.AlQawlBookData
import com.aesoltec.khatamraml.geomancy.books.bulugh.BulughBookData

/**
 * Represents a repeated figure across M1–M16 (passation / takrār).
 */
data class PassationLink(
    val figure: GeomanticFigure,
    val houses: List<Int>, // 1-indexed M1..M16
    val strengthLabelFr: String,
    val sourceRef: String
)

/**
 * Classical relational pair for a figure: Naẓar (regard), Nuṭq (parole), Ḍidd (opposé).
 */
data class FigureRelationTriad(
    val sourceLabel: String,
    val sourceFigure: GeomanticFigure,
    val nazar: GeomanticFigure,
    val nutq: GeomanticFigure,
    val opposite: GeomanticFigure,
    val nazarHitsInShield: List<Int>,
    val nutqHitsInShield: List<Int>,
    val oppositeHitsInShield: List<Int>
)

/**
 * Conjunction / Separation diagnostic between two houses (e.g. M1 & M7, M1 & M10).
 */
data class ContactAspect(
    val labelFr: String,
    val houseA: Int,
    val houseB: Int,
    val typeFr: String, // Ittiṣāl, Mutation, Infiṣāl
    val detailFr: String
)

/**
 * Saraka / alms prescription inspired by Kassibo / Ali Kaïtina tradition (pp. 34–40).
 */
data class SarakaRecommendation(
    val element: GeomanticElement,
    val targetHouse: Int,
    val triggerFigure: GeomanticFigure,
    val colorFr: String,
    val offeringFr: String,
    val timingDayFr: String,
    val sourceRef: String
)

/**
 * Structured expert analysis produced deterministically offline.
 */
data class ExpertCastAnalysis(
    val passations: List<PassationLink>,
    val m1Relations: FigureRelationTriad,
    val m15Relations: FigureRelationTriad,
    val aspects: List<ContactAspect>,
    val wayOfPointHouse: Int?,
    val wayOfPointNoteFr: String,
    val bazdahTotal: Int,
    val timingEstimateFr: String,
    val saraka: SarakaRecommendation,
    val citations: List<String>
)

/**
 * Single row in the Multi-Taskīn Ḍamīr Convergence Matrix.
 */
data class TaskinConvergenceCell(
    val taskin: TaskinDefinition,
    val isWestAfrican: Boolean,
    val damirHouse: Int,
    val damirFigure: GeomanticFigure,
    val score: Int,
    val restMatchCount: Int,
    val heartHouse: Int
)

data class MultiTaskinConvergenceMatrix(
    val cells: List<TaskinConvergenceCell>,
    val consensusHouse: Int,
    val consensusVoteCount: Int,
    val consensusPct: Int,
    val classicalConsensusHouse: Int,
    val westAfricanHouse: Int,
    val hasDivergence: Boolean,
    val houseHeatCounts: Map<Int, Int> // houseNumber (1..12 or 1..16) -> vote count
)

/**
 * Offline AI v2 rule & graph engine for deterministic, page-cited geomantic analysis.
 */
object ExpertAnalysisEngine {

    fun analyzeCast(
        houses: List<GeomanticFigure>,
        notationModel: NotationModel = NotationModel.SAHEL
    ): ExpertCastAnalysis {
        require(houses.size >= 16) { "16 maisons requises pour l'analyse experte." }

        val m1 = houses[0]
        val m7 = houses[6]
        val m10 = houses[9]
        val m15 = houses[14]

        // 1. Passations (Takrār)
        val passations = houses.mapIndexed { idx, fig -> fig.id to (idx + 1) }
            .groupBy({ it.first }, { it.second })
            .filterValues { it.size >= 2 }
            .entries
            .sortedByDescending { it.value.size }
            .map { (figId, positions) ->
                val fig = GeomancyEngine.figureById(figId)
                val strength = when {
                    1 in positions && 7 in positions -> "Face-à-face direct (M1 ↔ M7)"
                    1 in positions && 10 in positions -> "Axe d'élévation & pouvoir (M1 ↔ M10)"
                    1 in positions && (15 in positions || 16 in positions) -> "Accord entre Consultant et Sentence"
                    positions.size >= 3 -> "Répétition majeure (×${positions.size})"
                    else -> "Passation simple (×${positions.size})"
                }
                PassationLink(
                    figure = fig,
                    houses = positions,
                    strengthLabelFr = strength,
                    sourceRef = "Aide à la Géomancie p. 26–32 & Madaan p. 34"
                )
            }

        // 2. Naẓar, Nuṭq, Aḍdād triads
        fun buildTriad(label: String, fig: GeomanticFigure): FigureRelationTriad {
            val naz = GeomancyEngine.nazar(fig)
            val nut = GeomancyEngine.nutq(fig)
            val opp = GeomancyEngine.oppositeFigure(fig)
            return FigureRelationTriad(
                sourceLabel = label,
                sourceFigure = fig,
                nazar = naz,
                nutq = nut,
                opposite = opp,
                nazarHitsInShield = houses.indices.filter { houses[it].id == naz.id }.map { it + 1 },
                nutqHitsInShield = houses.indices.filter { houses[it].id == nut.id }.map { it + 1 },
                oppositeHitsInShield = houses.indices.filter { houses[it].id == opp.id }.map { it + 1 }
            )
        }
        val m1Triad = buildTriad("M1 (Consultant)", m1)
        val m15Triad = buildTriad("M15 (Juge)", m15)

        // 3. Ittiṣāl / Infiṣāl aspects
        fun contactBetween(label: String, aIdx: Int, bIdx: Int): ContactAspect {
            val fa = houses[aIdx]
            val fb = houses[bIdx]
            val ha = aIdx + 1
            val hb = bIdx + 1
            val sameFig = fa.id == fb.id
            val isOpp = fa.id == GeomancyEngine.oppositeFigure(fb).id
            val sharedLines = fa.rows.zip(fb.rows).count { (x, y) -> x == y }
            val (type, detail) = when {
                sameFig -> "Ittiṣāl parfait (Conjonction)" to
                    "Identité directe entre M$ha et M$hb : lien immédiat et accord fort."
                isOpp -> "Aḍdād (Opposition frontale)" to
                    "M$ha et M$hb sont strictement inversées : tension, retournement ou dualité."
                sharedLines >= 3 -> "Ittiṣāl proche (Affinité 3/4)" to
                    "M$ha et M$hb partagent 3 lignes sur 4 : rapprochement possible par négociation."
                fa.element == fb.element -> "Ittiṣāl élémentaire (${fa.element.labelFr})" to
                    "Même nature (${fa.element.labelFr}) entre M$ha et M$hb : compréhension fluide."
                else -> "Infiṣāl (Séparation)" to
                    "M$ha (${fa.element.labelFr}) et M$hb (${fb.element.labelFr}) divergent : patience ou médiation requise."
            }
            return ContactAspect(label, ha, hb, type, detail)
        }
        val aspects = listOf(
            contactBetween("Consultant ↔ Vis-à-vis", 0, 6),
            contactBetween("Consultant ↔ Autorité / Œuvre", 0, 9),
            contactBetween("Consultant ↔ Foyer / Racine", 0, 3),
            contactBetween("Témoin droit ↔ Témoin gauche", 12, 13)
        )

        // 4. Voie du Point (Sayr al-Nuqṭa)
        val damir = DamirEngine.analyze(houses)
        val wayHouse = damir.wayOfPoint.resolvedDamirHouse
        val wayNote = if (damir.wayOfPoint.isBlockedAlJamaa) {
            "Juge M15 fermé (Massaman / Al-Jamā‘a 2222) : la Voie du Point s’arrête ; on recourt au Taskīn et au total des points (Bulūgh p. 15)."
        } else {
            "Remontée du Point depuis M15 → ${wayHouse?.let { "M$it (${GeomancyEngine.housesMeta[it - 1].nameFr})" } ?: "non résolue"} (Aide à la Géomancie p. 30–32 ; Al-Falk p. 295)."
        }

        // 5. Bazdaḥ timing calculation
        fun bazdahWeight(f: GeomanticFigure): Int {
            var s = 0
            if (!f.rows[0]) s += 2 // Fire
            if (!f.rows[1]) s += 7 // Air
            if (!f.rows[2]) s += 4 // Water
            if (!f.rows[3]) s += 8 // Earth
            return if (s == 0) 16 else s
        }
        val bazTotal = bazdahWeight(m1) + bazdahWeight(m15)
        val unitLabel = when (m15.movement) {
            GeomanticMovement.MUNQALIB, GeomanticMovement.KHARIJ -> "jours à $bazTotal jours / ~${(bazTotal / 7).coerceAtLeast(1)} sem."
            GeomanticMovement.DAKHIL -> "semaines (environ ${(bazTotal / 3).coerceAtLeast(2)} semaines)"
            GeomanticMovement.THABIT -> "mois (rythme lent et durable, $bazTotal jours à ${(bazTotal / 4).coerceAtLeast(2)} mois)"
        }
        val timingFr = "Somme Bazdaḥ (M1=${bazdahWeight(m1)} + M15=${bazdahWeight(m15)}) = $bazTotal • Délai indicatif : $unitLabel (Bulūgh p. 51 / Al-Falk p. 227–267)."

        // 6. Saraka / Aumône recommendation (Kassibo pp. 34–40)
        val weakestElem = GeomanticElement.entries.minByOrNull { e -> houses.count { it.element == e } }
            ?: GeomanticElement.EAU
        val triggerFig = houses.firstOrNull { it.quality == GeomanticQuality.NAHS } ?: m15
        val triggerHouse = houses.indexOfFirst { it.id == triggerFig.id }.takeIf { it >= 0 }?.plus(1) ?: 15
        val saraka = when (weakestElem) {
            GeomanticElement.FEU -> SarakaRecommendation(
                element = weakestElem,
                targetHouse = triggerHouse,
                triggerFigure = triggerFig,
                colorFr = "Rouge / ocre / colas rouges",
                offeringFr = "Noix de cola rouges, sucre ou bougies/lumière offerts avec droiture",
                timingDayFr = "Dimanche ou Mardi matin",
                sourceRef = "Kassibo pp. 32–43 (sarakas d’Ali Kaïtina)"
            )
            GeomanticElement.AIR -> SarakaRecommendation(
                element = weakestElem,
                targetHouse = triggerHouse,
                triggerFigure = triggerFig,
                colorFr = "Blanc / jaune clair",
                offeringFr = "Lait frais, galettes ou grains de mil partagés avec des voisins ou enfants",
                timingDayFr = "Mercredi ou Jeudi matin",
                sourceRef = "Kassibo pp. 32–43 (sarakas d’Ali Kaïtina)"
            )
            GeomanticElement.EAU -> SarakaRecommendation(
                element = weakestElem,
                targetHouse = triggerHouse,
                triggerFigure = triggerFig,
                colorFr = "Blanc / argenté / eau pure",
                offeringFr = "Eau fraîche, sucre blanc, sel ou riz cru offert à une personne modeste",
                timingDayFr = "Lundi ou Vendredi matin",
                sourceRef = "Kassibo pp. 32–43 (sarakas d’Ali Kaïtina)"
            )
            GeomanticElement.TERRE -> SarakaRecommendation(
                element = weakestElem,
                targetHouse = triggerHouse,
                triggerFigure = triggerFig,
                colorFr = "Sombre / terre / dattes",
                offeringFr = "Dattes, haricots, céréales sèches ou pièce de monnaie donnée discrètement",
                timingDayFr = "Samedi matin",
                sourceRef = "Kassibo pp. 32–43 (sarakas d’Ali Kaïtina)"
            )
        }

        val citations = listOf(
            "Aide à la Géomancie p. 26–32 (Passations & Voie du Point)",
            "Bulūgh al-Amal p. 24–27 (Aḍdād) & p. 51 (Bazdaḥ)",
            "Al-Falk al-Mashhoun p. 227–267 (Naẓar, Nuṭq, Délais)",
            "Kassibo pp. 32–43 (Sarakas d’Ali Kaïtina)"
        )

        return ExpertCastAnalysis(
            passations = passations,
            m1Relations = m1Triad,
            m15Relations = m15Triad,
            aspects = aspects,
            wayOfPointHouse = wayHouse,
            wayOfPointNoteFr = wayNote,
            bazdahTotal = bazTotal,
            timingEstimateFr = timingFr,
            saraka = saraka,
            citations = citations
        )
    }

    /**
     * Formats the expert graph analysis into concise French text for offline responses.
     */
    fun formatExpertSection(
        analysis: ExpertCastAnalysis,
        notationModel: NotationModel
    ): String {
        fun fName(fig: GeomanticFigure): String = when (notationModel) {
            NotationModel.SAHEL -> "${WestAfricanFigureNames.nameForId(fig.id)} [${fig.binaryCode}]"
            NotationModel.AL_QAWL -> "${fig.nameAr} (${fig.nameFr})"
            NotationModel.TRADITIONAL_TASKIN -> "${fig.nameFr} (${fig.binaryCode})"
        }
        return buildString {
            appendLine("Analyse experte avancée (Naẓar / Nuṭq / Aspects / Délais) :")
            appendLine("• M1 (${fName(analysis.m1Relations.sourceFigure)}) → Regard (Naẓar) : ${fName(analysis.m1Relations.nazar)} • Parole (Nuṭq) : ${fName(analysis.m1Relations.nutq)} • Opposé : ${fName(analysis.m1Relations.opposite)}.")
            if (analysis.m1Relations.nazarHitsInShield.isNotEmpty()) {
                appendLine("  Le regard de M1 se pose directement sur : ${analysis.m1Relations.nazarHitsInShield.joinToString(", ") { "M$it" }}.")
            }
            if (analysis.m1Relations.nutqHitsInShield.isNotEmpty()) {
                appendLine("  La parole de M1 résonne en : ${analysis.m1Relations.nutqHitsInShield.joinToString(", ") { "M$it" }}.")
            }
            analysis.aspects.take(2).forEach { asp ->
                appendLine("• ${asp.labelFr} (M${asp.houseA}↔M${asp.houseB}) : ${asp.typeFr} — ${asp.detailFr}")
            }
            appendLine("• Voie du Point : ${analysis.wayOfPointNoteFr}")
            appendLine("• Délai Bazdaḥ : ${analysis.timingEstimateFr}")
            appendLine("• Saraka / Aumône (${analysis.saraka.sourceRef}) : élément ${analysis.saraka.element.labelFr} — ${analysis.saraka.offeringFr} (${analysis.saraka.timingDayFr}).")
        }.trim()
    }

    /**
     * Computes Ḍamīr convergence simultaneously across ALL available Taskīns
     * to power the Oracle heat-map matrix and classical vs West African divergence detector.
     */
    fun computeMultiTaskinMatrix(
        mothers: List<GeomanticFigure>,
        model: NotationModel = NotationModel.SAHEL,
        alQawlData: AlQawlBookData? = null,
        bulughData: BulughBookData? = null
    ): MultiTaskinConvergenceMatrix {
        val cells = OracleConsultationEngine.allOracleTaskins.map { taskin ->
            val res = OracleConsultationEngine.analyze(
                mothers = mothers,
                taskin = taskin,
                model = model,
                alQawlData = alQawlData,
                bulughData = bulughData
            )
            TaskinConvergenceCell(
                taskin = taskin,
                isWestAfrican = taskin.id == "sahel_kassibo",
                damirHouse = res.primaryDamir.houseNumber,
                damirFigure = res.primaryDamir.figure,
                score = res.primaryDamir.score,
                restMatchCount = res.restMatchesInTaskin.size,
                heartHouse = res.consultantHeartHouseInTaskin
            )
        }
        val heatCounts = cells.groupingBy { it.damirHouse }.eachCount()
        val consensusEntry = heatCounts.maxByOrNull { it.value }
        val consensusHouse = consensusEntry?.key ?: 1
        val consensusVotes = consensusEntry?.value ?: 0
        val consensusPct = if (cells.isEmpty()) 0 else (consensusVotes * 100) / cells.size

        val classicalCells = cells.filterNot { it.isWestAfrican }
        val classicalHouse = classicalCells.groupingBy { it.damirHouse }.eachCount()
            .maxByOrNull { it.value }?.key ?: consensusHouse
        val waHouse = cells.firstOrNull { it.isWestAfrican }?.damirHouse ?: consensusHouse

        return MultiTaskinConvergenceMatrix(
            cells = cells,
            consensusHouse = consensusHouse,
            consensusVoteCount = consensusVotes,
            consensusPct = consensusPct,
            classicalConsensusHouse = classicalHouse,
            westAfricanHouse = waHouse,
            hasDivergence = classicalHouse != waHouse,
            houseHeatCounts = heatCounts
        )
    }

    /**
     * Author comparison helper used by the Global Search screen.
     */
    fun compareAuthorsForQuery(
        query: String,
        index: CourseKnowledgeIndex,
        notationModel: NotationModel = NotationModel.SAHEL
    ): List<Pair<ManuscriptId, com.aesoltec.khatamraml.data.KnowledgeExcerpt?>> {
        val authors = listOf(
            ManuscriptId.BULUGH,
            ManuscriptId.FALK,
            ManuscriptId.MADAAN,
            ManuscriptId.KASSIBO,
            ManuscriptId.QAWL_JAMI,
            ManuscriptId.MANBA_USUL
        )
        return authors.map { ms ->
            val hit = index.search(
                query = query,
                topK = 1,
                preferredManuscripts = setOf(ms),
                notationModel = notationModel
            ).firstOrNull { it.citation.manuscriptId == ms }
            ms to hit
        }
    }
}
