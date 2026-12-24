package com.aesoltec.khatamraml.geomancy

import com.aesoltec.khatamraml.geomancy.books.kassibo.KassiboPlateData

enum class DamirTradition(
    val id: String,
    val labelFr: String,
    val subtitleFr: String
) {
    SAHEL(
        id = "sahel",
        labelFr = "Sahel & Kassibo",
        subtitleFr = "Ni so (M1), demeures au repos & répétitions"
    ),
    SAYR_AL_NUQTA(
        id = "sayr_al_nuqta",
        labelFr = "Voie du Point",
        subtitleFr = "Sayr al-Nuqṭa depuis le Juge M15 (Bulūgh & ‘Amalī)"
    ),
    CLASSICAL_ARITHMETIC(
        id = "classical_arithmetic",
        labelFr = "Calculs & Combinaisons",
        subtitleFr = "Sommes mod 12, M1+M4, M1+M8, Tirchī & Al-Falk"
    )
}

data class DamirTutorialStep(
    val stepNumber: Int,
    val tradition: DamirTradition,
    val titleFr: String,
    val ruleRef: String,
    val explanationFr: String,
    val highlightedHouses: Set<Int>,
    val primaryFocusHouse: Int?,
    val resultingFigure: GeomanticFigure? = null,
    val houseLabels: Map<Int, String> = emptyMap()
)

data class WayOfPointResult(
    val isBlockedAlJamaa: Boolean,
    val isWeakAlIjtima: Boolean,
    val activeRowIndex: Int?,          // 0=Feu, 1=Air, 2=Eau, 3=Terre
    val activeElementNameFr: String?,
    val ascentPathHouses: List<Int>,   // e.g. [15, 13, 9, 2]
    val landedBaseHouse: Int?,         // 1..8
    val landedBaseFigure: GeomanticFigure?,
    val isLandedAtRestInTaskin: Boolean,
    val matchedTaskinNames: List<String>,
    val originPartnerHouse: Int?,      // 5, 1, 8, 4, etc.
    val originPartnerElementFr: String?,
    val combinedFigure: GeomanticFigure?,
    val combinedOccurrencesInShield: List<Int>, // 1..16
    val resolvedDamirHouse: Int?,      // 1..16
    val summaryFr: String
)

data class SahelRestMatch(
    val houseNumber: Int,              // 1..16
    val figure: GeomanticFigure,
    val kassiboSignName: String,
    val aliKaitinaHouseName: String
)

data class SahelRepetitionGroup(
    val figure: GeomanticFigure,
    val houses: List<Int>              // 1..16
)

data class SahelDamirResult(
    val m1ConsultantFigure: GeomanticFigure,
    val m1EchoHouses: List<Int>,       // other houses 2..16 sharing M1's figure
    val restMatches: List<SahelRestMatch>,
    val repeatedGroups: List<SahelRepetitionGroup>,
    val primaryAnchorHouse: Int,       // 1..16
    val summaryFr: String
)

data class ArithmeticDamirResult(
    val mothersTotalDots: Int,
    val mothersMod12House: Int,        // 1..12
    val shieldTotalDotsM1To15: Int,
    val shieldMod12House: Int,         // 1..12
    val m1PlusM4Figure: GeomanticFigure,
    val m1PlusM4HousesInShield: List<Int>,
    val m1PlusM8Figure: GeomanticFigure,
    val m1PlusM8HousesInShield: List<Int>,
    val tirchiAux1: GeomanticFigure,
    val tirchiAux2: GeomanticFigure,
    val tirchiFigure: GeomanticFigure,
    val tirchiHousesInShield: List<Int>,
    val awtadFigure: GeomanticFigure,
    val awtadHousesInShield: List<Int>,
    val falkJudgeEchoHouse: Int?,      // repeating house in M1..M14
    val falkCountDistance: Int?,
    val falkTargetHouse: Int?          // 1..16
)

data class DamirConvergenceCandidate(
    val houseNumber: Int,
    val houseMeta: HouseMeta,
    val figure: GeomanticFigure,
    val aliKaitinaLabel: String,
    val score: Int,
    val reasonsFr: List<String>
)

data class DamirPresetExample(
    val id: String,
    val titleFr: String,
    val subtitleFr: String,
    val sourceRef: String,
    val motherIds: List<Int>
)

data class DamirConsultationReport(
    val houses: List<GeomanticFigure>, // size 16
    val wayOfPoint: WayOfPointResult,
    val sahel: SahelDamirResult,
    val arithmetic: ArithmeticDamirResult,
    val convergenceRanking: List<DamirConvergenceCandidate>,
    val tutorialStepsByTradition: Map<DamirTradition, List<DamirTutorialStep>>
)

object DamirEngine {

    private val elementRowNamesFr = listOf("Feu (1er rang)", "Air (2e rang)", "Eau (3e rang)", "Terre (4e rang)")

    val curatedPresets: List<DamirPresetExample> = listOf(
        DamirPresetExample(
            id = "falk_p360_damir",
            titleFr = "Al-Falk p. 360 (Ḍamīr marqué)",
            subtitleFr = "M3 = M15 (Naṣra Khārija) · Voie du Feu ouverte & décompte de 13",
            sourceRef = "Al-Falk Al-Mashhoun, p. 360 imp.",
            motherIds = listOf(14, 5, 9, 16)
        ),
        DamirPresetExample(
            id = "falk_p29_clair",
            titleFr = "Al-Falk p. 29 (Chemin complet)",
            subtitleFr = "Juge M15 ouvert en Feu · remontée complète vers les Mères",
            sourceRef = "Al-Falk Al-Mashhoun, p. 29 imp.",
            motherIds = listOf(2, 5, 9, 6)
        ),
        DamirPresetExample(
            id = "bulugh_marid_p58",
            titleFr = "Bulūgh p. 58 (Malade & Gain)",
            subtitleFr = "M15 = Al-Ijtimā‘ · vérification en Taskīn Abdaḥ & Sahel",
            sourceRef = "Bulūgh al-Amal, pp. 57–59 imp.",
            motherIds = listOf(1, 2, 2, 7)
        ),
        DamirPresetExample(
            id = "case_jamaa_closed",
            titleFr = "Cas fermé M15 = Al-Jamā‘a",
            subtitleFr = "Aucun point ouvert en M15 : bascule vers Sahel & Modulo 12",
            sourceRef = "Bulūgh al-Amal, Bāb 10 (p. 17 imp.)",
            motherIds = listOf(9, 10, 11, 12)
        )
    )

    fun analyze(houses: List<GeomanticFigure>): DamirConsultationReport {
        require(houses.size >= 16) { "Un Takht complet requiert 16 figures (M1..M16)." }
        val normalized = houses.take(16)

        val wayOfPoint = computeWayOfPoint(normalized)
        val sahel = computeSahelAnalysis(normalized)
        val arithmetic = computeArithmeticAnalysis(normalized)
        val convergence = computeConvergence(normalized, wayOfPoint, sahel, arithmetic)
        val steps = buildTutorialSteps(normalized, wayOfPoint, sahel, arithmetic, convergence)

        return DamirConsultationReport(
            houses = normalized,
            wayOfPoint = wayOfPoint,
            sahel = sahel,
            arithmetic = arithmetic,
            convergenceRanking = convergence,
            tutorialStepsByTradition = steps
        )
    }

    fun computeWayOfPoint(houses: List<GeomanticFigure>): WayOfPointResult {
        val judge = houses[14] // M15
        val abdahTaskin = GeomancyEngine.allTaskins.firstOrNull { it.id == "abdah" }?.figureIds.orEmpty()
        val zinatiTaskin = GeomancyEngine.allTaskins.firstOrNull { it.id == "zinati_sakan" }?.figureIds.orEmpty()
        val dairaTaskin = GeomancyEngine.allTaskins.firstOrNull { it.id == "daira" }?.figureIds.orEmpty()

        // M15 = Al-Jamā‘a (2222 -> all rows true)
        if (judge.rows.all { it }) {
            return WayOfPointResult(
                isBlockedAlJamaa = true,
                isWeakAlIjtima = false,
                activeRowIndex = null,
                activeElementNameFr = null,
                ascentPathHouses = listOf(15),
                landedBaseHouse = null,
                landedBaseFigure = null,
                isLandedAtRestInTaskin = false,
                matchedTaskinNames = emptyList(),
                originPartnerHouse = null,
                originPartnerElementFr = null,
                combinedFigure = null,
                combinedOccurrencesInShield = emptyList(),
                resolvedDamirHouse = null,
                summaryFr = "Le Juge M15 est Al-Jamā‘a (2222) : tous les points sont fermés (qafl al-nuqṭa). " +
                    "Selon Bulūgh al-Amal (Bāb 10, p. 17), le point ne peut pas cheminer ; on passe aux méthodes arithmétiques, aux répétitions ou à l'ancrage sahélien."
            )
        }

        // Priority rule (Bulūgh Bāb 10): Fire (0) > Earth (3) > Air (1) > Water (2)
        // Note: For M15 = Al-Ijtimā‘ (2112), Air(1) and Water(2) are open while Fire & Earth are closed.
        val isIjtima = judge.id == 11
        val priorityOrder = listOf(0, 3, 1, 2)
        val chosenRow = priorityOrder.firstOrNull { r -> !judge.rows[r] } ?: 0

        // Deterministic ascent from M15 (1-based) to M1..M8:
        // At every XOR step, child[r] == false (1 dot) means strictly ONE parent has rows[r] == false.
        val witnessHouse = if (!houses[12].rows[chosenRow]) 13 else 14
        val nieceHouse = if (witnessHouse == 13) {
            if (!houses[8].rows[chosenRow]) 9 else 10
        } else {
            if (!houses[10].rows[chosenRow]) 11 else 12
        }
        val baseHouse = when (nieceHouse) {
            9 -> if (!houses[0].rows[chosenRow]) 1 else 2
            10 -> if (!houses[2].rows[chosenRow]) 3 else 4
            11 -> if (!houses[4].rows[chosenRow]) 5 else 6
            else -> if (!houses[6].rows[chosenRow]) 7 else 8
        }

        val path = listOf(15, witnessHouse, nieceHouse, baseHouse)
        val landedFigure = houses[baseHouse - 1]

        // Check if landedFigure sits in its own seat in Abdaḥ, Zinātī or Dā’ira
        val matchedTaskins = buildList {
            if (abdahTaskin.getOrNull(baseHouse - 1) == landedFigure.id) add("Taskīn Abdaḥ")
            if (zinatiTaskin.getOrNull(baseHouse - 1) == landedFigure.id) add("Taskīn Al-Zinātī")
            if (dairaTaskin.getOrNull(baseHouse - 1) == landedFigure.id) add("Taskīn Al-Dā’ira")
        }
        val isAtRest = matchedTaskins.isNotEmpty()

        // Origin partner rule (Bulūgh Bāb 10, pp. 15–16)
        val inMothers = baseHouse in 1..4
        val (partnerHouse, partnerElem) = when (chosenRow) {
            0 -> if (inMothers) 5 to "M5 (tête des Mères)" else 1 to "M1 (tête des Filles)"
            3 -> if (inMothers) 8 to "M8 (pied des Mères)" else 4 to "M4 (pied des Filles)"
            1 -> if (inMothers) 6 to "M6 (2e rang des Mères)" else 2 to "M2 (2e rang des Filles)"
            else -> if (inMothers) 7 to "M7 (3e rang des Mères)" else 3 to "M3 (3e rang des Filles)"
        }

        val partnerFigure = houses[partnerHouse - 1]
        val combined = GeometryEngine.combineFigures(landedFigure, partnerFigure)
        val occurrences = houses.indices
            .filter { houses[it].id == combined.id }
            .map { it + 1 }

        // Resolve Damir house:
        // 1. If landed at rest in Taskin -> baseHouse
        // 2. Else if combined figure appears in M1..M12 -> first occurrence in M1..M12 (excluding partner if another house exists, or first match)
        // 3. Else fallback to its house in Taskīn Abdaḥ (index 1..16) or baseHouse
        val abdahSeat = abdahTaskin.indexOf(combined.id).let { if (it >= 0) it + 1 else null }
        val resolvedHouse = when {
            isAtRest -> baseHouse
            occurrences.any { it in 1..12 } -> occurrences.first { it in 1..12 }
            abdahSeat != null -> abdahSeat
            else -> baseHouse
        }

        val hasCustomWitnessOverride = houses[12].id != GeometryEngine.combineFigures(houses[8], houses[9]).id ||
            houses[13].id != GeometryEngine.combineFigures(houses[10], houses[11]).id

        val rowLabel = elementRowNamesFr[chosenRow]
        val summary = buildString {
            if (isIjtima) {
                append("M15 est Al-Ijtimā‘ (2112) : Feu et Terre sont fermés, seuls Air et Eau sont ouverts. ")
                append("Selon ‘Amalī, le 1er point ouvert (Air) remonte par ")
            } else {
                append("Le point ouvert de $rowLabel en M15 remonte par ")
            }
            append(path.joinToString(" → ") { "M$it" })
            append(" jusqu'à M$baseHouse (${landedFigure.nameFr}). ")
            if (hasCustomWitnessOverride) {
                append("(Témoins M13/M14 ajustés manuellement : remontée sur M9–M12 par la branche du Témoin retenu.) ")
            }
            if (isAtRest) {
                append("La figure y siège chez elle (${matchedTaskins.joinToString(", ")}) : le Ḍamīr est directement en M$baseHouse.")
            } else {
                append("On combine M$baseHouse (${landedFigure.nameFr}) + $partnerElem (${partnerFigure.nameFr}) = ${combined.nameFr}")
                if (occurrences.isNotEmpty()) {
                    append(", présente en ${occurrences.joinToString(", ") { "M$it" }}.")
                } else if (abdahSeat != null) {
                    append(", absente du Takht mais siégeant en M$abdahSeat dans le Taskīn Abdaḥ.")
                } else {
                    append(".")
                }
            }
        }

        return WayOfPointResult(
            isBlockedAlJamaa = false,
            isWeakAlIjtima = isIjtima,
            activeRowIndex = chosenRow,
            activeElementNameFr = rowLabel,
            ascentPathHouses = path,
            landedBaseHouse = baseHouse,
            landedBaseFigure = landedFigure,
            isLandedAtRestInTaskin = isAtRest,
            matchedTaskinNames = matchedTaskins,
            originPartnerHouse = partnerHouse,
            originPartnerElementFr = partnerElem,
            combinedFigure = combined,
            combinedOccurrencesInShield = occurrences,
            resolvedDamirHouse = resolvedHouse,
            summaryFr = summary
        )
    }

    fun computeSahelAnalysis(houses: List<GeomanticFigure>): SahelDamirResult {
        val m1 = houses[0]
        val m1Echoes = (1 until 16).filter { houses[it].id == m1.id }.map { it + 1 }

        val plateByHouse = KassiboPlateData.plate13Figures.associateBy { it.sourceNumber }
        val page10ByHouse = KassiboPlateData.page10ComparisonRows.associateBy { it.orderNumber }

        val restMatches = houses.mapIndexedNotNull { idx, fig ->
            val houseNum = idx + 1
            val plateEntry = plateByHouse[houseNum]
            if (plateEntry?.verifiedFigureId == fig.id) {
                val aliName = page10ByHouse[houseNum]?.aliKaitinaHouse
                    ?: GeomancyEngine.housesMeta[idx].nameFr
                SahelRestMatch(
                    houseNumber = houseNum,
                    figure = fig,
                    kassiboSignName = plateEntry.sourceName,
                    aliKaitinaHouseName = aliName
                )
            } else {
                null
            }
        }

        val repeatedGroups = houses.indices
            .groupBy { houses[it].id }
            .filterValues { it.size >= 2 }
            .entries
            .sortedWith(
                compareByDescending<Map.Entry<Int, List<Int>>> { it.value.size }
                    .thenByDescending { it.key == m1.id }
                    .thenBy { it.value.first() }
            )
            .map { (figId, indices) ->
                SahelRepetitionGroup(
                    figure = GeometryEngine.figureById(figId),
                    houses = indices.map { it + 1 }
                )
            }

        val primaryAnchor = when {
            m1Echoes.any { it in 2..12 } -> m1Echoes.first { it in 2..12 }
            restMatches.isNotEmpty() -> restMatches.first().houseNumber
            repeatedGroups.isNotEmpty() -> repeatedGroups.first().houses.first()
            else -> 1
        }

        val summary = buildString {
            append("M1 (Ni so — Maison de la Vie) porte ${m1.canonicalName.ifBlank { m1.tradName }} (${m1.nameFr}). ")
            if (m1Echoes.isNotEmpty()) {
                append("Elle se répète en ${m1Echoes.joinToString(", ") { "M$it" }}, reliant directement le consultant à cette demeure. ")
            } else {
                append("Elle ne se répète pas dans les autres maisons. ")
            }
            if (restMatches.isNotEmpty()) {
                append("Au repos (Kassibo p. 13) : ${restMatches.joinToString(", ") { "M${it.houseNumber} (${it.kassiboSignName})" }} parle directement chez elle.")
            } else {
                append("Aucune figure ne siège dans sa propre case de repos (Kassibo p. 13).")
            }
        }

        return SahelDamirResult(
            m1ConsultantFigure = m1,
            m1EchoHouses = m1Echoes,
            restMatches = restMatches,
            repeatedGroups = repeatedGroups,
            primaryAnchorHouse = primaryAnchor,
            summaryFr = summary
        )
    }

    fun computeArithmeticAnalysis(houses: List<GeomanticFigure>): ArithmeticDamirResult {
        val mothersTotal = houses.take(4).sumOf { it.dotCount }
        val mothersMod12 = ((mothersTotal - 1) % 12) + 1

        val shieldTotal15 = houses.take(15).sumOf { it.dotCount }
        val shieldMod12 = ((shieldTotal15 - 1) % 12) + 1

        val m1PlusM4 = GeometryEngine.combineFigures(houses[0], houses[3])
        val m1PlusM4Houses = houses.indices.filter { houses[it].id == m1PlusM4.id }.map { it + 1 }

        val m1PlusM8 = GeometryEngine.combineFigures(houses[0], houses[7])
        val m1PlusM8Houses = houses.indices.filter { houses[it].id == m1PlusM8.id }.map { it + 1 }

        // Tirchī Ḍamīr ('Amalī p. 15):
        // Aux1 = [M1 Feu(0), M2 Air(1), M3 Eau(2), M4 Terre(3)]
        // Aux2 = [M5 Terre(3), M6 Eau(2), M7 Air(1), M8 Feu(0)]
        val aux1 = GeometryEngine.findFigureByRows(
            listOf(houses[0].rows[0], houses[1].rows[1], houses[2].rows[2], houses[3].rows[3])
        )
        val aux2 = GeometryEngine.findFigureByRows(
            listOf(houses[4].rows[3], houses[5].rows[2], houses[6].rows[1], houses[7].rows[0])
        )
        val tirchi = GeometryEngine.combineFigures(aux1, aux2)
        val tirchiHouses = houses.indices.filter { houses[it].id == tirchi.id }.map { it + 1 }

        // Four Cardinal Pillars (Awtād): M1 + M4 + M7 + M10 (Bulūgh Bāb 10)
        val awtad = GeometryEngine.combineFigures(
            GeometryEngine.combineFigures(houses[0], houses[3]),
            GeometryEngine.combineFigures(houses[6], houses[9])
        )
        val awtadHouses = houses.indices.filter { houses[it].id == awtad.id }.map { it + 1 }

        // Al-Falk p. 360: find where Judge M15 repeats among M1..M14; distance = 15 - echoHouse + 1
        val judge = houses[14]
        val judgeEcho = (0..13).firstOrNull { houses[it].id == judge.id }?.plus(1)
        val falkDist = judgeEcho?.let { 15 - it + 1 }
        val falkTarget = falkDist?.let { ((15 + it - 1) % 16) + 1 }

        return ArithmeticDamirResult(
            mothersTotalDots = mothersTotal,
            mothersMod12House = mothersMod12,
            shieldTotalDotsM1To15 = shieldTotal15,
            shieldMod12House = shieldMod12,
            m1PlusM4Figure = m1PlusM4,
            m1PlusM4HousesInShield = m1PlusM4Houses,
            m1PlusM8Figure = m1PlusM8,
            m1PlusM8HousesInShield = m1PlusM8Houses,
            tirchiAux1 = aux1,
            tirchiAux2 = aux2,
            tirchiFigure = tirchi,
            tirchiHousesInShield = tirchiHouses,
            awtadFigure = awtad,
            awtadHousesInShield = awtadHouses,
            falkJudgeEchoHouse = judgeEcho,
            falkCountDistance = falkDist,
            falkTargetHouse = falkTarget
        )
    }

    private fun computeConvergence(
        houses: List<GeomanticFigure>,
        way: WayOfPointResult,
        sahel: SahelDamirResult,
        arith: ArithmeticDamirResult
    ): List<DamirConvergenceCandidate> {
        val reasonsByHouse = (1..16).associateWith { mutableListOf<String>() }
        val scoresByHouse = (1..16).associateWith { 0 }.toMutableMap()

        fun addSignal(house: Int?, points: Int, reason: String) {
            if (house == null || house !in 1..16) return
            scoresByHouse[house] = (scoresByHouse[house] ?: 0) + points
            reasonsByHouse[house]?.add(reason)
        }

        way.resolvedDamirHouse?.let { h ->
            addSignal(
                h,
                points = 4,
                reason = if (way.isLandedAtRestInTaskin) {
                    "Voie du Point : arrêt direct en demeure propre (${way.matchedTaskinNames.firstOrNull().orEmpty()})"
                } else {
                    "Voie du Point (Sayr al-Nuqṭa → combinaison ${way.combinedFigure?.nameFr})"
                }
            )
        }
        way.landedBaseHouse?.let { h ->
            if (h != way.resolvedDamirHouse) {
                addSignal(h, points = 2, reason = "Base d'atterrissage du point (M$h)")
            }
        }

        sahel.restMatches.forEach { match ->
            addSignal(match.houseNumber, points = 3, reason = "Sahel au repos : ${match.kassiboSignName} chez elle")
        }
        sahel.m1EchoHouses.forEach { h ->
            addSignal(h, points = 3, reason = "Passation directe de M1 (Ni so)")
        }
        sahel.repeatedGroups.firstOrNull()?.let { dominant ->
            dominant.houses.filter { it in 1..12 }.forEach { h ->
                addSignal(h, points = 1, reason = "Répétition dominante (${dominant.figure.nameFr} ×${dominant.houses.size})")
            }
        }

        addSignal(arith.mothersMod12House, points = 2, reason = "Somme M1–M4 mod 12 (${arith.mothersTotalDots} pts)")
        addSignal(arith.shieldMod12House, points = 2, reason = "Somme M1–M15 mod 12 (${arith.shieldTotalDotsM1To15} pts)")
        arith.m1PlusM4HousesInShield.filter { it in 1..12 }.forEach {
            addSignal(it, points = 1, reason = "Combinaison M1 + M4 (${arith.m1PlusM4Figure.nameFr})")
        }
        arith.m1PlusM8HousesInShield.filter { it in 1..12 }.forEach {
            addSignal(it, points = 1, reason = "Combinaison M1 + M8 (${arith.m1PlusM8Figure.nameFr})")
        }
        arith.tirchiHousesInShield.filter { it in 1..12 }.forEach {
            addSignal(it, points = 1, reason = "Tirchī Ḍamīr (‘Amalī p. 15)")
        }
        arith.falkTargetHouse?.let {
            addSignal(it, points = 2, reason = "Décompte Al-Falk p. 360 (distance ${arith.falkCountDistance})")
        }

        val page10ByHouse = KassiboPlateData.page10ComparisonRows.associateBy { it.orderNumber }
        return (1..16)
            .map { h ->
                val idx = h - 1
                DamirConvergenceCandidate(
                    houseNumber = h,
                    houseMeta = GeomancyEngine.housesMeta[idx],
                    figure = houses[idx],
                    aliKaitinaLabel = page10ByHouse[h]?.aliKaitinaHouse ?: GeomancyEngine.housesMeta[idx].nameFr,
                    score = scoresByHouse[h] ?: 0,
                    reasonsFr = reasonsByHouse[h]?.toList().orEmpty()
                )
            }
            .filter { it.score > 0 }
            .sortedWith(compareByDescending<DamirConvergenceCandidate> { it.score }.thenBy { it.houseNumber })
    }

    private fun buildTutorialSteps(
        houses: List<GeomanticFigure>,
        way: WayOfPointResult,
        sahel: SahelDamirResult,
        arith: ArithmeticDamirResult,
        convergence: List<DamirConvergenceCandidate>
    ): Map<DamirTradition, List<DamirTutorialStep>> {
        // 1. Sahel steps
        val page10ByHouse = KassiboPlateData.page10ComparisonRows.associateBy { it.orderNumber }
        val sahelStep1 = DamirTutorialStep(
            stepNumber = 1,
            tradition = DamirTradition.SAHEL,
            titleFr = "Ancrer le consultant en M1 (Ni so)",
            ruleRef = "Kassibo p. 10 & p. 12 — Tableau d'Ali Kaïtina",
            explanationFr = "En géomancie ouest-africaine, lorsque le consultant formule une intention silencieuse, la 1re maison (Ni so, « maison de la vie ») porte ${houses[0].canonicalName.ifBlank { houses[0].tradName }} (${houses[0].binaryCode}). " +
                if (sahel.m1EchoHouses.isNotEmpty()) {
                    "Sa figure reparaît en ${sahel.m1EchoHouses.joinToString(", ") { "M$it" }}, liant immédiatement le demandeur à ces demeures."
                } else {
                    "Elle ne se répète pas ailleurs dans le Takht : on examine donc ses maisons au repos et les figures dominantes."
                },
            highlightedHouses = (listOf(1) + sahel.m1EchoHouses).toSet(),
            primaryFocusHouse = 1,
            resultingFigure = houses[0],
            houseLabels = buildMap {
                put(1, "Ni so")
                sahel.m1EchoHouses.forEach { put(it, "Écho M1") }
            }
        )

        val restHousesSet = sahel.restMatches.map { it.houseNumber }.toSet()
        val sahelStep2 = DamirTutorialStep(
            stepNumber = 2,
            tradition = DamirTradition.SAHEL,
            titleFr = "Détecter les figures « au repos » (Kassibo p. 13)",
            ruleRef = "Kassibo Planche p. 13 / imp. 552 — Système au repos",
            explanationFr = if (sahel.restMatches.isNotEmpty()) {
                "Une figure tombée dans sa propre case du système au repos est un « signe qui parle » directement : " +
                    sahel.restMatches.joinToString(" • ") {
                        "M${it.houseNumber} (${it.aliKaitinaHouseName}) reçoit ${it.kassiboSignName}"
                    } + "."
            } else {
                "Aucune des 16 figures de ce tirage n'occupe sa propre case du système au repos (Janfa Almamy en M1, Adama en M2… Jamati Moussa en M16). Le thème est entièrement en mouvement."
            },
            highlightedHouses = if (restHousesSet.isNotEmpty()) restHousesSet else setOf(1),
            primaryFocusHouse = sahel.restMatches.firstOrNull()?.houseNumber,
            resultingFigure = sahel.restMatches.firstOrNull()?.figure,
            houseLabels = sahel.restMatches.associate { it.houseNumber to "Repos" }
        )

        val domGroup = sahel.repeatedGroups.firstOrNull()
        val sahelStep3 = DamirTutorialStep(
            stepNumber = 3,
            tradition = DamirTradition.SAHEL,
            titleFr = "Suivre les répétitions & passations dominantes",
            ruleRef = "Kassibo p. 19 • ‘Amalī p. 18 • Bulūgh Bāb 10 (6e voie)",
            explanationFr = if (domGroup != null) {
                "La figure ${domGroup.figure.canonicalName.ifBlank { domGroup.figure.tradName }} (${domGroup.figure.nameFr}) revient ${domGroup.houses.size} fois en ${domGroup.houses.joinToString(", ") { "M$it" }}. " +
                    "Dans la lecture sahélienne, la figure qui se multiplie relie les maisons qu'elle visite pour dévoiler la préoccupation dominante."
            } else {
                "Toutes les figures présentes sont uniques sans répétition dominante : il faut observer les figures d'appui ou trancher par le Juge M15."
            },
            highlightedHouses = domGroup?.houses?.toSet() ?: setOf(1, 15),
            primaryFocusHouse = domGroup?.houses?.firstOrNull(),
            resultingFigure = domGroup?.figure,
            houseLabels = domGroup?.houses?.associateWith { "×${domGroup.houses.size}" }.orEmpty()
        )

        val sahelStep4 = DamirTutorialStep(
            stepNumber = 4,
            tradition = DamirTradition.SAHEL,
            titleFr = "Formuler le Ḍamīr selon Ali Kaïtina",
            ruleRef = "Synthèse sahélienne (Ni so · Repos · Passation)",
            explanationFr = run {
                val anchor = sahel.primaryAnchorHouse
                val ali = page10ByHouse[anchor]?.aliKaitinaHouse ?: GeomancyEngine.housesMeta[anchor - 1].nameFr
                val fig = houses[anchor - 1]
                "L'ancre sahélienne principale désigne M$anchor ($ali), occupée par ${fig.canonicalName.ifBlank { fig.tradName }} (${fig.nameFr}, ${fig.quality.labelFr}). " +
                    "On lit la nature de cette maison avec la réponse portée par M15 (${houses[14].nameFr}) et M16 (${houses[15].nameFr})."
            },
            highlightedHouses = setOf(1, sahel.primaryAnchorHouse, 15, 16),
            primaryFocusHouse = sahel.primaryAnchorHouse,
            resultingFigure = houses[sahel.primaryAnchorHouse - 1],
            houseLabels = mapOf(
                sahel.primaryAnchorHouse to "Ancre",
                15 to "M15",
                16 to "M16"
            )
        )

        // 2. Way of the Point (Sayr al-Nuqṭa) steps
        val waySteps = if (way.isBlockedAlJamaa) {
            listOf(
                DamirTutorialStep(
                    stepNumber = 1,
                    tradition = DamirTradition.SAYR_AL_NUQTA,
                    titleFr = "Inspecter le Juge M15 : cas fermé Al-Jamā‘a",
                    ruleRef = "Bulūgh al-Amal, Bāb 10 (p. 17 imp.)",
                    explanationFr = "On commence toujours par observer le Juge M15. Ici M15 est Al-Jamā‘a (2222) : ses quatre rangs (Feu, Air, Eau, Terre) sont pairs/fermés. « Lā yumkin sayr al-nuqṭa li-qaflihā » : le point ne peut pas cheminer.",
                    highlightedHouses = setOf(15),
                    primaryFocusHouse = 15,
                    resultingFigure = houses[14],
                    houseLabels = mapOf(15 to "Fermé")
                ),
                DamirTutorialStep(
                    stepNumber = 2,
                    tradition = DamirTradition.SAYR_AL_NUQTA,
                    titleFr = "Bascule canonique vers les autres méthodes",
                    ruleRef = "Bulūgh Bāb 10 (p. 17 imp.) — Triplicité & Calcul",
                    explanationFr = "Lorsque M15 est fermé, Bulūgh prescrit de remplacer la Voie du Point par les sommes modulo 12 (M1–M4 → M${arith.mothersMod12House}, M1–M15 → M${arith.shieldMod12House}), les combinaisons M1+M4 / M1+M8 ou les répétitions (${sahel.repeatedGroups.firstOrNull()?.let { it.figure.nameFr } ?: "voir onglet Sahel"}).",
                    highlightedHouses = setOf(15, arith.mothersMod12House, arith.shieldMod12House),
                    primaryFocusHouse = arith.mothersMod12House,
                    resultingFigure = houses[arith.mothersMod12House - 1],
                    houseLabels = mapOf(
                        arith.mothersMod12House to "M1–4%12",
                        arith.shieldMod12House to "M1–15%12"
                    )
                )
            )
        } else {
            val p = way.ascentPathHouses // [15, witness, niece, base]
            val baseH = way.landedBaseHouse ?: 1
            val partnerH = way.originPartnerHouse ?: 5
            val resolvedH = way.resolvedDamirHouse ?: baseH
            val rowName = way.activeElementNameFr ?: "Feu"
            val landedFig = way.landedBaseFigure ?: houses[0]

            listOf(
                DamirTutorialStep(
                    stepNumber = 1,
                    tradition = DamirTradition.SAYR_AL_NUQTA,
                    titleFr = "Choisir le point ouvert prioritaire en M15",
                    ruleRef = "Bulūgh Bāb 10 (pp. 14 & 17 imp.) • ‘Amalī p. 16",
                    explanationFr = "On observe les 4 rangs de M15 (${houses[14].nameFr}, ${houses[14].binaryCode}). " +
                        if (way.isWeakAlIjtima) {
                            "Feu et Terre sont fermés (M15 = Al-Ijtimā‘ 2112) : ‘Amalī suit le 1er point ouvert ($rowName), tandis que Bulūgh recommande de croiser avec le calcul."
                        } else {
                            "Selon la règle de priorité (Feu avant Terre), on retient le point impair (« 1 ») du rang $rowName en M15."
                        },
                    highlightedHouses = setOf(15),
                    primaryFocusHouse = 15,
                    resultingFigure = houses[14],
                    houseLabels = mapOf(15 to "Départ")
                ),
                DamirTutorialStep(
                    stepNumber = 2,
                    tradition = DamirTradition.SAYR_AL_NUQTA,
                    titleFr = "Remonter M15 → Témoin → Nièce",
                    ruleRef = "Principe XOR du Bouclier (‘Ilm al-Raml)",
                    explanationFr = "Puisque M15 est la somme des deux Témoins (M13 + M14), un point impair « 1 » en M15 provient obligatoirement d'un seul parent ayant « 1 » à ce même rang : ici M${p[1]} (${houses[p[1] - 1].nameFr}), qui provient à son tour de la Nièce M${p[2]} (${houses[p[2] - 1].nameFr}).",
                    highlightedHouses = setOf(15, p[1], p[2]),
                    primaryFocusHouse = p[2],
                    resultingFigure = houses[p[2] - 1],
                    houseLabels = mapOf(15 to "1", p[1] to "2", p[2] to "3")
                ),
                DamirTutorialStep(
                    stepNumber = 3,
                    tradition = DamirTradition.SAYR_AL_NUQTA,
                    titleFr = "Atteindre la Mère ou Fille (M$baseH)",
                    ruleRef = "Bulūgh Bāb 10 (p. 15 imp.) — Arrêt en M1–M8",
                    explanationFr = "Depuis la Nièce M${p[2]}, le même point « 1 » remonte vers M$baseH (${landedFig.nameFr}, ${landedFig.binaryCode}). " +
                        if (way.isLandedAtRestInTaskin) {
                            "Or ${landedFig.nameFr} siège précisément dans sa propre maison selon ${way.matchedTaskinNames.joinToString(", ")} ! Le cheminement s'arrête ici."
                        } else {
                            "Comme ${landedFig.nameFr} n'est pas dans sa propre demeure de Taskīn (Abdaḥ / Zinātī), on applique l'étape d'origine du point."
                        },
                    highlightedHouses = p.toSet(),
                    primaryFocusHouse = baseH,
                    resultingFigure = landedFig,
                    houseLabels = mapOf(15 to "1", p[1] to "2", p[2] to "3", baseH to "Arrivée")
                ),
                DamirTutorialStep(
                    stepNumber = 4,
                    tradition = DamirTradition.SAYR_AL_NUQTA,
                    titleFr = if (way.isLandedAtRestInTaskin) {
                        "Ḍamīr confirmé directement en M$baseH"
                    } else {
                        "Combiner M$baseH + M$partnerH → Ḍamīr en M$resolvedH"
                    },
                    ruleRef = "Bulūgh Bāb 10 (pp. 15–16 imp.) — Origine du point",
                    explanationFr = if (way.isLandedAtRestInTaskin) {
                        "Parce que la figure d'arrivée occupe sa maison natale dans le Taskīn, le Ḍamīr réside directement en M$baseH (${GeomancyEngine.housesMeta[baseH - 1].nameFr})."
                    } else {
                        val comb = way.combinedFigure ?: landedFig
                        "Les têtes des 4 Mères forment M5 et celles des 4 Filles forment M1. On additionne M$baseH (${landedFig.nameFr}) + ${way.originPartnerElementFr} (${houses[partnerH - 1].nameFr}) = ${comb.nameFr} (${comb.binaryCode}), qui fixe le Ḍamīr en M$resolvedH (${GeomancyEngine.housesMeta[resolvedH - 1].nameFr})."
                    },
                    highlightedHouses = setOf(baseH, partnerH, resolvedH),
                    primaryFocusHouse = resolvedH,
                    resultingFigure = way.combinedFigure ?: landedFig,
                    houseLabels = buildMap {
                        put(baseH, "Base")
                        if (!way.isLandedAtRestInTaskin) put(partnerH, "Origine")
                        put(resolvedH, "Ḍamīr")
                    }
                )
            )
        }

        // 3. Arithmetic & Combinatorial steps
        val arithStep1 = DamirTutorialStep(
            stepNumber = 1,
            tradition = DamirTradition.CLASSICAL_ARITHMETIC,
            titleFr = "Comptes Modulo 12 (Bulūgh 1re & 2e voies)",
            ruleRef = "Bulūgh al-Amal, Bāb 10 (p. 13 imp.)",
            explanationFr = "• 1re voie (M1–M4) : les 4 Mères totalisent ${arith.mothersTotalDots} points ; reste mod 12 = M${arith.mothersMod12House} (${GeomancyEngine.housesMeta[arith.mothersMod12House - 1].nameFr}).\n" +
                "• 2e voie (M1–M15) : les 15 maisons totalisent ${arith.shieldTotalDotsM1To15} points ; reste mod 12 = M${arith.shieldMod12House} (${GeomancyEngine.housesMeta[arith.shieldMod12House - 1].nameFr}).",
            highlightedHouses = setOf(1, 2, 3, 4, arith.mothersMod12House, arith.shieldMod12House),
            primaryFocusHouse = arith.mothersMod12House,
            resultingFigure = houses[arith.mothersMod12House - 1],
            houseLabels = mapOf(
                arith.mothersMod12House to "M1–4%12",
                arith.shieldMod12House to "M1–15%12"
            )
        )

        val arithStep2 = DamirTutorialStep(
            stepNumber = 2,
            tradition = DamirTradition.CLASSICAL_ARITHMETIC,
            titleFr = "Combinaisons directes (M1+M4, M1+M8, Awtād)",
            ruleRef = "Bulūgh Bāb 10 (4e voie) • ‘Amalī p. 15 & p. 113",
            explanationFr = "• M1 + M4 = ${arith.m1PlusM4Figure.nameFr} (${arith.m1PlusM4HousesInShield.ifEmpty { listOf("absente") }.joinToString(", ") { if (it is Int) "M$it" else it.toString() }}).\n" +
                "• M1 + M8 = ${arith.m1PlusM8Figure.nameFr} (${arith.m1PlusM8HousesInShield.ifEmpty { listOf("absente") }.joinToString(", ") { if (it is Int) "M$it" else it.toString() }}).\n" +
                "• Quatre Piliers (M1+M4+M7+M10) = ${arith.awtadFigure.nameFr}.",
            highlightedHouses = (listOf(1, 4, 7, 8, 10) + arith.m1PlusM4HousesInShield + arith.m1PlusM8HousesInShield).toSet(),
            primaryFocusHouse = arith.m1PlusM4HousesInShield.firstOrNull() ?: arith.m1PlusM8HousesInShield.firstOrNull() ?: 1,
            resultingFigure = arith.m1PlusM4Figure,
            houseLabels = buildMap {
                put(1, "M1")
                put(4, "M4")
                put(8, "M8")
                arith.m1PlusM4HousesInShield.firstOrNull()?.let { put(it, "M1+M4") }
                arith.m1PlusM8HousesInShield.firstOrNull()?.let { put(it, "M1+M8") }
            }
        )

        val arithStep3 = DamirTutorialStep(
            stepNumber = 3,
            tradition = DamirTradition.CLASSICAL_ARITHMETIC,
            titleFr = "Méthode diagonale : Tirchī Ḍamīr (‘Amalī p. 15)",
            ruleRef = "‘Amalī Kitāb-i Raml, p. 15 (Raml Shāstra)",
            explanationFr = "1) Diagonale Mères [Feu M1, Air M2, Eau M3, Terre M4] = ${arith.tirchiAux1.nameFr} (${arith.tirchiAux1.binaryCode}).\n" +
                "2) Diagonale Filles inversée [Terre M5, Eau M6, Air M7, Feu M8] = ${arith.tirchiAux2.nameFr} (${arith.tirchiAux2.binaryCode}).\n" +
                "3) Somme = ${arith.tirchiFigure.nameFr} (${arith.tirchiFigure.binaryCode}), " +
                if (arith.tirchiHousesInShield.isNotEmpty()) {
                    "présente en ${arith.tirchiHousesInShield.joinToString(", ") { "M$it" }}."
                } else {
                    "absente du Takht (on consulte son lieu dans le Taskīn ou son Ham-wazn)."
                },
            highlightedHouses = ((1..8) + arith.tirchiHousesInShield).toSet(),
            primaryFocusHouse = arith.tirchiHousesInShield.firstOrNull(),
            resultingFigure = arith.tirchiFigure,
            houseLabels = arith.tirchiHousesInShield.associateWith { "Tirchī" }
        )

        val topConv = convergence.firstOrNull()
        val arithStep4 = DamirTutorialStep(
            stepNumber = 4,
            tradition = DamirTradition.CLASSICAL_ARITHMETIC,
            titleFr = if (arith.falkTargetHouse != null) {
                "Règle du Juge marqué (Al-Falk p. 360) & Convergence"
            } else {
                "Convergence finale vers le Ḍamīr"
            },
            ruleRef = "Al-Falk Al-Mashhoun p. 360 • Synthèse des méthodes",
            explanationFr = buildString {
                if (arith.falkEchoAndTargetText() != null) {
                    append(arith.falkEchoAndTargetText())
                    append("\n")
                } else {
                    append("Le Juge M15 (${houses[14].nameFr}) ne se répète pas dans M1–M14 sur ce thème : le comptage d'Al-Falk p. 360 ne s'applique pas ici.\n")
                }
                if (topConv != null) {
                    append("Convergence maximale : M${topConv.houseNumber} (${topConv.houseMeta.nameFr} / ${topConv.aliKaitinaLabel}) avec ${topConv.reasonsFr.size} indice(s).")
                }
            },
            highlightedHouses = buildSet {
                arith.falkJudgeEchoHouse?.let { add(it) }
                arith.falkTargetHouse?.let { add(it) }
                add(15)
                topConv?.let { add(it.houseNumber) }
            },
            primaryFocusHouse = topConv?.houseNumber ?: arith.falkTargetHouse ?: 15,
            resultingFigure = topConv?.figure ?: houses[14],
            houseLabels = buildMap {
                arith.falkJudgeEchoHouse?.let { put(it, "Écho M15") }
                arith.falkTargetHouse?.let { put(it, "Al-Falk") }
                topConv?.let { put(it.houseNumber, "Ḍamīr ★") }
            }
        )

        return mapOf(
            DamirTradition.SAHEL to listOf(sahelStep1, sahelStep2, sahelStep3, sahelStep4),
            DamirTradition.SAYR_AL_NUQTA to waySteps,
            DamirTradition.CLASSICAL_ARITHMETIC to listOf(arithStep1, arithStep2, arithStep3, arithStep4)
        )
    }

    private fun ArithmeticDamirResult.falkEchoAndTargetText(): String? {
        val echo = falkJudgeEchoHouse ?: return null
        val dist = falkCountDistance ?: return null
        val target = falkTargetHouse ?: return null
        return "Al-Falk p. 360 : M15 se retrouve en M$echo (écart M$echo → M15 = $dist). En comptant $dist pas depuis M15, on tombe sur M$target."
    }
}
