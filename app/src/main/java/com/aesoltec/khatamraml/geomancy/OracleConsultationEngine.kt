package com.aesoltec.khatamraml.geomancy

import com.aesoltec.khatamraml.geomancy.books.al_qawl.AlQawlBookData
import com.aesoltec.khatamraml.geomancy.books.bulugh.BulughBookData
import com.aesoltec.khatamraml.geomancy.books.kassibo.KassiboPlateData

enum class OracleVerdictTone(val labelFr: String, val badgeAr: String) {
    FAVORABLE("Favorable (Sa‘d)", "سعد وفتح"),
    MITIGE("Nuancé (Mumtazij)", "امتزاج وتريّث"),
    VIGILANCE("Épreuve & Vigilance (Naḥs)", "نحس واحتراز")
}

enum class DuelVictor(val labelFr: String, val badgeAr: String) {
    CAMP_1("Victoire de l'Équipe 1 (Domicile)", "غلبة الطالب"),
    CAMP_2("Victoire de l'Équipe 2 (Extérieur)", "غلبة المطلوب"),
    PEACE_DRAW("Match nul / Partage des points (Ṣulḥ)", "صلح ومهادنة")
}

data class DuelDirectCombatResult(
    val camp1Figure: GeomanticFigure,
    val camp2Figure: GeomanticFigure,
    val camp1RelativeHouse: Int,
    val camp2RelativeHouse: Int,
    val camp1PowerScore: Int,
    val camp2PowerScore: Int,
    val victor: DuelVictor,
    val explanationFr: String
)

data class DuelArmiesResult(
    val oddHousesFigures: List<GeomanticFigure>,
    val evenHousesFigures: List<GeomanticFigure>,
    val camp1FasteCount: Int,
    val camp2FasteCount: Int,
    val camp1NefasteSortanteCount: Int,
    val camp2NefasteSortanteCount: Int,
    val victor: DuelVictor,
    val explanationFr: String
)

data class DuelModuloNineResult(
    val camp1OpenDots: Int,
    val camp2OpenDots: Int,
    val camp1Remainder: Int,
    val camp2Remainder: Int,
    val camp1Parity: String,
    val camp2Parity: String,
    val ruleAppliedFr: String,
    val poeticVersesFr: String,
    val victor: DuelVictor,
    val explanationFr: String
)

data class DuelTacticalSynthesis(
    val terrainHouse4: GeomanticFigure,
    val arbiterHouse10: GeomanticFigure,
    val allianceHouse11: GeomanticFigure,
    val allianceBeneficiary: String,
    val durationHouse12: GeomanticFigure,
    val combinedMeetingFigure: GeomanticFigure,
    val m3TimesM9Figure: GeomanticFigure,
    val m3TimesM9Victor: DuelVictor,
    val victor: DuelVictor,
    val explanationFr: String
)

data class OracleDuelAnalysis(
    val camp1Name: String,
    val camp2Name: String,
    val directCombat: DuelDirectCombatResult,
    val armiesComparison: DuelArmiesResult,
    val moduloNineRule: DuelModuloNineResult,
    val tacticalSynthesis: DuelTacticalSynthesis,
    val consensusVictor: DuelVictor,
    val consensusScoreCamp1: Int,
    val consensusScoreCamp2: Int,
    val certaintyPercentage: Int,
    val masterVerdictFr: String,
    val keyFactorsFr: List<String>,
    val peacefulRedirectionNote: String? = null,
    val regionalVariantNote: String = "",
    val documentaryLimitsNote: String = ""
)

data class OracleTaskinRestMatch(
    val houseNumber: Int,
    val figure: GeomanticFigure,
    val houseMeta: HouseMeta
)

data class OracleDamirCandidate(
    val houseNumber: Int,
    val houseMeta: HouseMeta,
    val figure: GeomanticFigure,
    val resolvedName: String,
    val aliKaitinaLabel: String,
    val score: Int,
    val reasonsFr: List<String>
)

data class OracleMasterPronouncement(
    val masterGreetingFr: String,
    val consultantPortraitFr: String,
    val damirRevelationFr: String,
    val taskinReadingFr: String,
    val courtVerdictFr: String,
    val masterAdviceFr: String,
    val verdictTone: OracleVerdictTone,
    val verdictHeadlineFr: String
)

data class OracleConsultationResult(
    val selectedTaskin: TaskinDefinition,
    val mothers: List<GeomanticFigure>,
    val houses: List<GeomanticFigure>, // M1..M16
    val damirReport: DamirConsultationReport,
    val restMatchesInTaskin: List<OracleTaskinRestMatch>,
    val consultantHeartHouseInTaskin: Int, // 1..16
    val taskinAdjustedWayHouse: Int?,
    val taskinSpecificMetricLabelFr: String,
    val rankedDamirCandidates: List<OracleDamirCandidate>,
    val primaryDamir: OracleDamirCandidate,
    val pronouncement: OracleMasterPronouncement,
    val duelAnalysis: OracleDuelAnalysis? = null
) {
    fun formatFullVerdictForShare(
        model: NotationModel = NotationModel.SAHEL,
        alQawlData: AlQawlBookData? = null,
        bulughData: BulughBookData? = null
    ): String = buildString {
        appendLine("====================================================")
        appendLine("ORACLE ‘ILM AL-RAML — VERDICT DU MAÎTRE GÉOMANCIEN")
        appendLine("====================================================")
        appendLine("Taskīn retenu : ${selectedTaskin.nameFr} (${selectedTaskin.nameAr})")
        appendLine("Verdict       : ${pronouncement.verdictTone.labelFr} — ${pronouncement.verdictHeadlineFr}")
        appendLine(
            "Ḍamīr révélé  : M${primaryDamir.houseNumber} (${primaryDamir.houseMeta.nameFr}) — " +
                "${primaryDamir.resolvedName} [${primaryDamir.figure.binaryCode}]"
        )
        appendLine()
        appendLine("--- 16 MAISONS DÉRIVÉES ---")
        appendLine("Mères (M1–M4)  : " + (0..3).joinToString(" | ") { idx ->
            val f = houses[idx]
            "M${idx + 1} ${NotationModelResolver.resolveFigure(f, model, alQawlData, bulughData).primaryName}"
        })
        appendLine("Filles (M5–M8) : " + (4..7).joinToString(" | ") { idx ->
            val f = houses[idx]
            "M${idx + 1} ${NotationModelResolver.resolveFigure(f, model, alQawlData, bulughData).primaryName}"
        })
        appendLine("Nièces (M9–12) : " + (8..11).joinToString(" | ") { idx ->
            val f = houses[idx]
            "M${idx + 1} ${NotationModelResolver.resolveFigure(f, model, alQawlData, bulughData).primaryName}"
        })
        appendLine("Cour (M13–16)  : M13 ${houses[12].nameFr} | M14 ${houses[13].nameFr} | M15 ${houses[14].nameFr} | M16 ${houses[15].nameFr}")
        appendLine()
        appendLine("1) PAROLE D'OUVERTURE DU MAÎTRE")
        appendLine(pronouncement.masterGreetingFr)
        appendLine()
        appendLine("2) PORTRAIT DU CONSULTANT (M1 — AL-SĀ’IL)")
        appendLine(pronouncement.consultantPortraitFr)
        appendLine()
        appendLine("3) RÉVÉLATION DU ḌAMĪR (LA QUESTION CACHÉE)")
        appendLine(pronouncement.damirRevelationFr)
        appendLine()
        appendLine("4) CLEF SPÉCIFIQUE AU TASKĪN CHOISI")
        appendLine(pronouncement.taskinReadingFr)
        appendLine()
        appendLine("5) SENTENCE DES TÉMOINS, DU JUGE (M15) & DU CONCLAVE (M16)")
        appendLine(pronouncement.courtVerdictFr)
        appendLine()
        appendLine("6) CONSEIL & CONDUITE PRESCRITE PAR LE MAÎTRE")
        appendLine(pronouncement.masterAdviceFr)

        if (duelAnalysis != null) {
            appendLine()
            appendLine("====================================================")
            appendLine("PRONOSTIC MATCH & DEUX ÉQUIPES — AL-GHĀLIB WA-L-MAGHLŪB")
            appendLine("====================================================")
            if (duelAnalysis.peacefulRedirectionNote != null) {
                appendLine(duelAnalysis.peacefulRedirectionNote)
                appendLine()
            }
            appendLine("Équipe 1 (M1 / Domicile)  : ${duelAnalysis.camp1Name}")
            appendLine("Équipe 2 (M7 / Extérieur) : ${duelAnalysis.camp2Name}")
            appendLine("VERDICT FINAL : ${duelAnalysis.consensusVictor.labelFr} (${duelAnalysis.certaintyPercentage}% de convergence)")
            appendLine()
            appendLine(duelAnalysis.masterVerdictFr)
            appendLine()
            appendLine("--- DÉTAIL DES 4 MÉTHODES CANONIQUES (SOURCES DOCUMENTAIRES) ---")
            appendLine("1. Duel direct M1 vs M7 (Al-Fulk, imp. 152–153 / PDF pp. 154–155 ; Aide-mémoire p. 41) : ${duelAnalysis.directCombat.explanationFr}")
            appendLine("2. Lignes d'équipes impaires vs paires (Al-Fulk, imp. 156–157 / PDF pp. 158–159 ; Kitāb, imp. 58–59 / PDF pp. 61–62) : ${duelAnalysis.armiesComparison.explanationFr}")
            appendLine("3. Règle du reste par 9 (Al-Fulk, imp. 154–156 & 164 / PDF pp. 156–158 & 166 ; Bulūgh, imp. 96 / PDF p. 97) : ${duelAnalysis.moduloNineRule.explanationFr}")
            appendLine("4. Synthèse tactique (Al-Fulk, imp. 154, 157–158 & 161 / PDF pp. 156, 159–160 & 163) : ${duelAnalysis.tacticalSynthesis.explanationFr}")
            if (duelAnalysis.regionalVariantNote.isNotBlank()) {
                appendLine()
                appendLine(duelAnalysis.regionalVariantNote)
            }
            if (duelAnalysis.documentaryLimitsNote.isNotBlank()) {
                appendLine()
                appendLine(duelAnalysis.documentaryLimitsNote)
            }
        }
    }.trim()
}

object OracleConsultationEngine {

    val sahelKassiboTaskin: TaskinDefinition by lazy {
        val sortedPlate = KassiboPlateData.plate13Figures.sortedBy { it.sourceNumber }
        val figIds = if (sortedPlate.size >= 16) {
            sortedPlate.take(16).map { it.verifiedFigureId ?: it.sourceNumber }
        } else {
            listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16)
        }
        TaskinDefinition(
            id = "sahel_kassibo",
            nameFr = "Taskīn Sahel / Kassibo (Planche p. 13)",
            nameAr = "تسكين الساحل وكاسيبو",
            sourceRef = "Kassibo Planche p. 13 (imp. 552) & Ali Kaïtina (pp. 34–36)",
            ruleSummaryFr = "Système ouest-africain au repos (Janfa Almamy en M1, Adama en M2… Jamati Moussa en M16). Révèle d'abord Ni so (M1), les figures assises chez elles et les chaînes de répétition.",
            figureIds = figIds
        )
    }

    val allOracleTaskins: List<TaskinDefinition> by lazy {
        listOf(sahelKassiboTaskin) + GeomancyEngine.allTaskins
    }

    fun taskinById(id: String): TaskinDefinition =
        allOracleTaskins.firstOrNull { it.id == id } ?: allOracleTaskins.first()

    fun analyze(
        mothers: List<GeomanticFigure>,
        taskin: TaskinDefinition = allOracleTaskins.first(),
        consultantName: String = "",
        silentIntention: String = "",
        camp2Name: String = "",
        model: NotationModel = NotationModel.SAHEL,
        alQawlData: AlQawlBookData? = null,
        bulughData: BulughBookData? = null
    ): OracleConsultationResult {
        require(mothers.size >= 4) { "Quatre figures Mères (M1–M4) sont requises pour consulter l'Oracle." }
        val normalizedMothers = mothers.take(4)
        val houses = GeomancyEngine.buildShieldFromMothers(
            normalizedMothers[0],
            normalizedMothers[1],
            normalizedMothers[2],
            normalizedMothers[3]
        )
        val damirReport = DamirEngine.analyze(houses)
        val page10ByHouse = KassiboPlateData.page10ComparisonRows.associateBy { it.orderNumber }

        // 1. Houses at rest in the selected Taskin (figure sits in its own seat of this Taskin)
        val restMatches = houses.mapIndexedNotNull { idx, fig ->
            val houseNum = idx + 1
            if (taskin.figureIds.getOrNull(idx) == fig.id) {
                OracleTaskinRestMatch(
                    houseNumber = houseNum,
                    figure = fig,
                    houseMeta = GeomancyEngine.housesMeta[idx]
                )
            } else null
        }

        // 2. Consultant's Heart Seat ("Bayt al-Talib"): where M1 belongs naturally in this Taskin
        val m1 = houses[0]
        val consultantHeartHouse = (taskin.figureIds.indexOf(m1.id).takeIf { it >= 0 } ?: 0) + 1

        // 3. Taskin-specific Sayr al-Nuqta termination check
        val way = damirReport.wayOfPoint
        val taskinAdjustedWayHouse: Int? = if (way.isBlockedAlJamaa) {
            null
        } else {
            val landedH = way.landedBaseHouse
            val landedFig = way.landedBaseFigure
            when {
                landedH != null && landedFig != null &&
                    taskin.figureIds.getOrNull(landedH - 1) == landedFig.id -> landedH
                way.combinedOccurrencesInShield.any { it in 1..12 } ->
                    way.combinedOccurrencesInShield.first { it in 1..12 }
                way.combinedFigure != null ->
                    (taskin.figureIds.indexOf(way.combinedFigure.id).takeIf { it >= 0 }?.plus(1))
                        ?: way.resolvedDamirHouse
                else -> way.resolvedDamirHouse
            }
        }

        // 4. Combine DamirEngine convergence with active Taskin rules
        val scores = (1..16).associateWith { 0 }.toMutableMap()
        val reasons = (1..16).associateWith { mutableListOf<String>() }
        fun addSignal(house: Int?, pts: Int, reason: String) {
            if (house == null || house !in 1..16) return
            scores[house] = (scores[house] ?: 0) + pts
            reasons[house]?.add(reason)
        }

        damirReport.convergenceRanking.forEach { base ->
            addSignal(base.houseNumber, base.score, "")
            base.reasonsFr.forEach { r ->
                if (!reasons[base.houseNumber]!!.contains(r)) {
                    reasons[base.houseNumber]!!.add(r)
                }
            }
        }
        // Remove blank sentinel reason if any
        reasons.values.forEach { list -> list.removeAll { it.isBlank() } }

        restMatches.forEach { match ->
            addSignal(
                match.houseNumber,
                4,
                "Au repos dans ${taskin.nameFr} : ${match.figure.nameFr} siège chez elle en M${match.houseNumber}"
            )
        }

        if (taskinAdjustedWayHouse != null) {
            val landedAtRestHere = way.landedBaseHouse == taskinAdjustedWayHouse &&
                way.landedBaseFigure?.id == taskin.figureIds.getOrNull(taskinAdjustedWayHouse - 1)
            addSignal(
                taskinAdjustedWayHouse,
                if (landedAtRestHere) 5 else 3,
                if (landedAtRestHere) {
                    "Voie du Point arrêtée chez elle selon ${taskin.nameFr} en M$taskinAdjustedWayHouse"
                } else {
                    "Renvoi du Point selon le siège ${taskin.nameFr} (M$taskinAdjustedWayHouse)"
                }
            )
        }

        // Taskin-specific analytical weights & summary metric
        val taskinMetricLabel = applyTaskinSpecificWeighting(
            taskin = taskin,
            houses = houses,
            damirReport = damirReport,
            consultantHeartHouse = consultantHeartHouse,
            addSignal = ::addSignal
        )

        val ranked = (1..16).map { h ->
            val idx = h - 1
            val fig = houses[idx]
            val resName = NotationModelResolver.resolveFigure(fig, model, alQawlData, bulughData).primaryName
            OracleDamirCandidate(
                houseNumber = h,
                houseMeta = GeomancyEngine.housesMeta[idx],
                figure = fig,
                resolvedName = resName,
                aliKaitinaLabel = page10ByHouse[h]?.aliKaitinaHouse ?: GeomancyEngine.housesMeta[idx].nameFr,
                score = scores[h] ?: 0,
                reasonsFr = reasons[h]?.toList().orEmpty()
            )
        }
            .filter { it.score > 0 }
            .sortedWith(compareByDescending<OracleDamirCandidate> { it.score }.thenBy { it.houseNumber })
            .ifEmpty {
                listOf(
                    OracleDamirCandidate(
                        houseNumber = 1,
                        houseMeta = GeomancyEngine.housesMeta[0],
                        figure = m1,
                        resolvedName = NotationModelResolver.resolveFigure(m1, model, alQawlData, bulughData).primaryName,
                        aliKaitinaLabel = page10ByHouse[1]?.aliKaitinaHouse ?: GeomancyEngine.housesMeta[0].nameFr,
                        score = 1,
                        reasonsFr = listOf("Ancrage direct sur M1 (${m1.nameFr})")
                    )
                )
            }

        val primaryDamir = ranked.first()

        val pronouncement = buildMasterPronouncement(
            taskin = taskin,
            houses = houses,
            damirReport = damirReport,
            restMatches = restMatches,
            consultantHeartHouse = consultantHeartHouse,
            taskinAdjustedWayHouse = taskinAdjustedWayHouse,
            taskinMetricLabel = taskinMetricLabel,
            primaryDamir = primaryDamir,
            ranked = ranked,
            consultantName = consultantName.trim(),
            silentIntention = silentIntention.trim(),
            model = model,
            alQawlData = alQawlData,
            bulughData = bulughData
        )

        val duelAnalysis: OracleDuelAnalysis? = if (camp2Name.isNotBlank()) {
            computeDuelAnalysis(
                houses = houses,
                taskin = taskin,
                camp1Name = consultantName.ifBlank { "Équipe 1 (Domicile)" },
                camp2Name = camp2Name,
                silentIntention = silentIntention,
                model = model,
                alQawlData = alQawlData,
                bulughData = bulughData
            )
        } else null

        return OracleConsultationResult(
            selectedTaskin = taskin,
            mothers = normalizedMothers,
            houses = houses,
            damirReport = damirReport,
            restMatchesInTaskin = restMatches,
            consultantHeartHouseInTaskin = consultantHeartHouse,
            taskinAdjustedWayHouse = taskinAdjustedWayHouse,
            taskinSpecificMetricLabelFr = taskinMetricLabel,
            rankedDamirCandidates = ranked,
            primaryDamir = primaryDamir,
            pronouncement = pronouncement,
            duelAnalysis = duelAnalysis
        )
    }

    private fun applyTaskinSpecificWeighting(
        taskin: TaskinDefinition,
        houses: List<GeomanticFigure>,
        damirReport: DamirConsultationReport,
        consultantHeartHouse: Int,
        addSignal: (Int?, Int, String) -> Unit
    ): String {
        val m1 = houses[0]
        val m15 = houses[14]
        return when (taskin.id) {
            "sahel_kassibo" -> {
                damirReport.sahel.m1EchoHouses.forEach {
                    addSignal(it, 2, "Passation sahélienne de Ni so (M1) vers M$it")
                }
                val dom = damirReport.sahel.repeatedGroups.firstOrNull()
                if (dom != null) {
                    dom.houses.filter { it in 1..12 }.forEach {
                        addSignal(it, 2, "Figure récurrente majeure du Takht (${dom.figure.nameFr} ×${dom.houses.size})")
                    }
                }
                "Sahel : M1 (Ni so) ancrée en M$consultantHeartHouse dans la planche p. 13"
            }

            "bazdah" -> {
                val bazdahWeight: (GeomanticFigure) -> Int = { f ->
                    var s = 0
                    if (!f.rows[0]) s += 2 // Feu = 2
                    if (!f.rows[1]) s += 7 // Air = 7
                    if (!f.rows[2]) s += 4 // Eau = 4
                    if (!f.rows[3]) s += 8 // Terre = 8
                    if (s == 0) 16 else s
                }
                val totalBazdah = bazdahWeight(m1) + bazdahWeight(m15)
                val targetHouse = ((totalBazdah - 1) % 12) + 1
                addSignal(targetHouse, 3, "Calcul Bazdaḥ (Feu=2, Air=7, Eau=4, Terre=8) : total $totalBazdah → M$targetHouse")
                val delayUnit = when {
                    m15.movement == GeomanticMovement.MUNQALIB || m15.movement == GeomanticMovement.KHARIJ -> "jours à 2 semaines"
                    m15.movement == GeomanticMovement.DAKHIL -> "semaines proches"
                    else -> "mois (rythme lent et stable)"
                }
                "Bazdaḥ : Indice temporel $totalBazdah ($delayUnit) • Maison numérique M$targetHouse"
            }

            "abdah" -> {
                val abdahWeight: (GeomanticFigure) -> Int = { f ->
                    var s = 0
                    if (!f.rows[0]) s += 1
                    if (!f.rows[1]) s += 2
                    if (!f.rows[2]) s += 4
                    if (!f.rows[3]) s += 8
                    if (s == 0) 16 else s
                }
                val wM15 = abdahWeight(m15)
                val abdahTarget = ((wM15 - 1) % 12) + 1
                addSignal(abdahTarget, 3, "Poids binaire Abdaḥ de M15 = $wM15 → M$abdahTarget")
                "Abdaḥ : Poids binaire M1 = ${abdahWeight(m1)}, M15 = $wM15 → cible M$abdahTarget"
            }

            "daira" -> {
                val axisPairs = listOf(1 to 7, 4 to 10, 2 to 8, 5 to 11, 3 to 9, 6 to 12)
                var mirroredCount = 0
                axisPairs.forEach { (a, b) ->
                    val fa = houses[a - 1]
                    val fb = houses[b - 1]
                    if (fa.id == fb.id || fa.id == GeomancyEngine.oppositeFigure(fb).id) {
                        mirroredCount++
                        addSignal(a, 2, "Symétrie du Cercle (Dā’ira) sur l'axe M$a ↔ M$b")
                    }
                }
                "Al-Dā’ira : $mirroredCount axe(s) en résonance circulaire • Cœur en M$consultantHeartHouse"
            }

            "tabia" -> {
                val dominantElem = GeomanticElement.entries.maxByOrNull { e -> houses.count { it.element == e } }
                    ?: GeomanticElement.FEU
                val domHouses = (1..12).filter { houses[it - 1].element == dominantElem }
                domHouses.take(2).forEach {
                    addSignal(it, 2, "Tempérament Al-Ṭabī‘a (${dominantElem.labelFr}) concentré en M$it")
                }
                "Al-Ṭabī‘a : Élément dominant ${dominantElem.labelFr} (${houses.count { it.element == dominantElem }}/16 maisons)"
            }

            "ayqagh" -> {
                val ayqaghVal: (GeomanticFigure) -> Int = { f ->
                    var v = 0
                    if (!f.rows[0]) v += 1
                    if (!f.rows[1]) v += 10
                    if (!f.rows[2]) v += 100
                    if (!f.rows[3]) v += 1000
                    if (v == 0) 1111 else v
                }
                val v1 = ayqaghVal(m1)
                val v15 = ayqaghVal(m15)
                val rankHouse = (((v1 + v15) - 1) % 12) + 1
                addSignal(rankHouse, 3, "Degré décimal Ayqaġ ($v1 + $v15) → M$rankHouse")
                val scaleDesc = if (v15 >= 1000) "enjeu profond de Terre/durée (1000)"
                else if (v15 >= 100) "maturation émotionnelle/Eau (100)"
                else "mouvement rapide Feu/Air (1–10)"
                "Ayqaġ : Rang $v15 ($scaleDesc) • Réduction M$rankHouse"
            }

            "huruf" -> {
                val targetByAbjad = ((m1.bazdahValue + m15.bazdahValue - 1) % 12) + 1
                addSignal(targetByAbjad, 3, "Résonance des lettres (${m1.lettersAr} + ${m15.lettersAr}) → M$targetByAbjad")
                "Al-Ḥurūf : Lettres M1 [${m1.lettersAr}] & M15 [${m15.lettersAr}] • Siège M$consultantHeartHouse"
            }

            "addad" -> {
                val oppM1 = GeomancyEngine.oppositeFigure(m1)
                val oppHits = (1..12).filter { houses[it - 1].id == oppM1.id }
                oppHits.forEach {
                    addSignal(it, 3, "Force inverse (Ḍidd de M1 : ${oppM1.nameFr}) postée en M$it")
                }
                "Al-Aḍdād : Opposé caché de M1 = ${oppM1.nameFr}" +
                    if (oppHits.isNotEmpty()) " (actif en ${oppHits.joinToString(", ") { "M$it" }})" else " (absent du Takht)"
            }

            else -> { // zinati_sakan
                val m7 = houses[6]
                if (m1.id == m7.id || m1.element == m7.element) {
                    addSignal(7, 2, "Dialogue direct M1 ↔ M7 (Demandeur et Face-à-face) en Al-Zinātī")
                }
                addSignal(consultantHeartHouse.takeIf { it in 1..12 }, 2, "Siège natal de M1 en Al-Zinātī (M$consultantHeartHouse)")
                "Al-Zinātī : Cœur de M1 en M$consultantHeartHouse • M7 = ${m7.nameFr}"
            }
        }
    }

    private fun buildMasterPronouncement(
        taskin: TaskinDefinition,
        houses: List<GeomanticFigure>,
        damirReport: DamirConsultationReport,
        restMatches: List<OracleTaskinRestMatch>,
        consultantHeartHouse: Int,
        taskinAdjustedWayHouse: Int?,
        taskinMetricLabel: String,
        primaryDamir: OracleDamirCandidate,
        ranked: List<OracleDamirCandidate>,
        consultantName: String,
        silentIntention: String,
        model: NotationModel,
        alQawlData: AlQawlBookData?,
        bulughData: BulughBookData?
    ): OracleMasterPronouncement {
        val m1 = houses[0]
        val m4 = houses[3]
        val m7 = houses[6]
        val m10 = houses[9]
        val m13 = houses[12]
        val m14 = houses[13]
        val m15 = houses[14]
        val m16 = houses[15]

        val rM1 = NotationModelResolver.resolveFigure(m1, model, alQawlData, bulughData)
        val rM13 = NotationModelResolver.resolveFigure(m13, model, alQawlData, bulughData)
        val rM14 = NotationModelResolver.resolveFigure(m14, model, alQawlData, bulughData)
        val rM15 = NotationModelResolver.resolveFigure(m15, model, alQawlData, bulughData)
        val rM16 = NotationModelResolver.resolveFigure(m16, model, alQawlData, bulughData)

        val heartMeta = GeomancyEngine.housesMeta[consultantHeartHouse - 1]
        val addressName = if (consultantName.isNotBlank()) ", $consultantName" else ""

        val greeting = buildString {
            append("Assieds-toi devant le Takht$addressName. J’ai tracé les quatre Mères ")
            append("(${houses[0].nameFr}, ${houses[1].nameFr}, ${houses[2].nameFr}, ${houses[3].nameFr}) ")
            append("et levé les douze demeures restantes sous l’ordre du ${taskin.nameFr}. ")
            append("Avant même que ta bouche ne formule entièrement sa demande, les seize empreintes du sable parlent déjà de ton état et de ce qui pèse sur ton cœur.")
        }

        val portrait = buildString {
            append("Dans ta première demeure (M1 — Al-Sā’il / Ni so), tu apparais sous le signe ${rM1.primaryName} ")
            append("(${m1.nameAr}, ${m1.binaryCode}), figure d’élément ${rM1.element.element?.labelFr ?: m1.element.labelFr} ")
            append("gouvernée par ${m1.planetFr} (${m1.quality.labelFr}, mouvement ${m1.movement.labelFr.lowercase()}). ")
            append("Sur le plan de l’être et du corps, le signe touche la zone « ${m1.bodyPartFr} » : ")
            when (m1.movement) {
                GeomanticMovement.DAKHIL -> append("tu traverses une phase d’intériorisation et d’attente : quelque chose cherche à entrer dans ta vie ou à se consolider à l’abri des regards. ")
                GeomanticMovement.KHARIJ -> append("ton esprit est déjà tourné vers le départ, la libération ou le changement rapide ; une tension cherche une issue immédiate. ")
                GeomanticMovement.THABIT -> append("tu montres une posture ferme, parfois figée par l’obstination ou le poids d’un engagement durable. ")
                GeomanticMovement.MUNQALIB -> append("tu es dans une période mouvante et partagée, oscillant entre deux décisions qui exigent de la clarté. ")
            }
            append("Selon l’assise du ${taskin.nameFr}, ta figure de M1 appartient naturellement à la demeure M$consultantHeartHouse (${heartMeta.nameFr}) : ")
            append("c’est là que ton esprit se porte secrètement aujourd’hui.")
        }

        val damirDomainDesc = houseDomainNarrationFr(primaryDamir.houseNumber)
        val damirRev = buildString {
            append("Voici ton Ḍamīr — l’intention secrète qui t’amène devant moi : ")
            append("les lignes du sable convergent vers M${primaryDamir.houseNumber} (${primaryDamir.houseMeta.nameFr} / ${primaryDamir.aliKaitinaLabel}), ")
            append("occupée par ${primaryDamir.resolvedName} [${primaryDamir.figure.binaryCode}]. ")
            append("En langage clair : $damirDomainDesc ")
            if (silentIntention.isNotBlank()) {
                append("Ton propos exprimé (« $silentIntention ») s’accorde avec cette maison : le sable en éclaire le ressort caché. ")
            } else {
                append("Tu n’avais même pas besoin de prononcer la question : cette demeure porte la marque de ta préoccupation réelle. ")
            }
            val secondary = ranked.getOrNull(1)
            if (secondary != null) {
                append("En second plan, surveille aussi M${secondary.houseNumber} (${secondary.houseMeta.nameFr} — ${secondary.resolvedName}), qui colore l’enjeu principal.")
            }
        }

        val taskinReading = buildString {
            append("Sous le ${taskin.nameFr} (${taskin.ruleSummaryFr}) : ")
            if (restMatches.isNotEmpty()) {
                append(
                    "les figures suivantes siègent exactement chez elles et disent la vérité sans détour : " +
                        restMatches.joinToString(", ") { "M${it.houseNumber} (${it.figure.nameFr} en ${it.houseMeta.shortFr})" } + ". "
                )
            } else {
                append("aucune figure ne dort dans sa demeure natale de ce Taskīn : tout dans ta situation est en mouvement et rien n’est encore figé. ")
            }
            if (taskinAdjustedWayHouse != null) {
                append("La remontée du point depuis M15 désigne M$taskinAdjustedWayHouse dans ce référentiel. ")
            } else {
                append("Le Juge M15 étant fermé (Al-Jamā‘a), la lecture s’appuie sur le poids du Taskīn et la somme des points. ")
            }
            append(taskinMetricLabel)
            append(".")
        }

        // Compute verdict tone from M15, M16, M13, M14, and M1
        val sadCount = listOf(m1, m13, m14, m15, m16).count { it.quality == GeomanticQuality.SAD }
        val nahsCount = listOf(m1, m13, m14, m15, m16).count { it.quality == GeomanticQuality.NAHS }
        val tone = when {
            m15.quality == GeomanticQuality.SAD && sadCount >= nahsCount + 1 -> OracleVerdictTone.FAVORABLE
            m15.quality == GeomanticQuality.NAHS || nahsCount >= 3 -> OracleVerdictTone.VIGILANCE
            else -> OracleVerdictTone.MITIGE
        }
        val headline = when (tone) {
            OracleVerdictTone.FAVORABLE -> "Ouverture favorable : la voie du sable consent et accompagne l’entreprise."
            OracleVerdictTone.MITIGE -> "Issue partagée : la réussite dépend de ta maîtrise du rythme et des appuis."
            OracleVerdictTone.VIGILANCE -> "Temps d’épreuve : le sable recommande la retenue et la rectification avant d’agir."
        }

        val parityStr = if (m15.dotCount % 2 == 0) "paire et conforme (${m15.dotCount} pts)" else "impaire (${m15.dotCount} pts)"
        val courtVerdict = buildString {
            append("Ton Témoin de droite M13 (${rM13.primaryName}, ${m13.quality.labelFr}) montre ce que tu apportes de ton passé récent ; ")
            append("ton Témoin de gauche M14 (${rM14.primaryName}, ${m14.quality.labelFr}) montre la réponse de l’extérieur et des interlocuteurs. ")
            append("Le Juge M15 (${rM15.primaryName}, parité $parityStr) tranche : ${judgePronouncementDetail(m15)} ")
            append("Enfin le Conclave M16 (${rM16.primaryName}, ${m16.quality.labelFr}) scelle la suite des événements : ")
            append(
                when (tone) {
                    OracleVerdictTone.FAVORABLE -> "l’issue tend vers l’apaisement, l’accord et l’accomplissement si tu restes droit dans ta démarche."
                    OracleVerdictTone.MITIGE -> "l’affaire aboutira par étapes, non d’un seul coup ; évite la précipitation entre M10 (l’autorité/œuvre) et M7 (le vis-à-vis)."
                    OracleVerdictTone.VIGILANCE -> "l’obstacle est réel mais non définitif : ne force pas le passage maintenant, protège tes acquis de M2 et corrige ce qui bloque en M6/M12."
                }
            )
        }

        val dominantElem = GeomanticElement.entries.maxByOrNull { e -> houses.count { it.element == e } } ?: m15.element
        val lackingElem = GeomanticElement.entries.minByOrNull { e -> houses.count { it.element == e } } ?: GeomanticElement.TERRE
        val advice = buildString {
            append("Conseil du maître : ton thème est dominé par l’élément ${dominantElem.labelFr} ")
            append("(${houses.count { it.element == dominantElem }}/16) et manque de ${lackingElem.labelFr} (${houses.count { it.element == lackingElem }}/16). ")
            append(elementalAdviceFr(dominantElem, lackingElem))
            append(" Appuie-toi sur la solidité de M4 (${m4.nameFr}) et respecte les délais annoncés par ${m10.nameFr} (M10) et ${m7.nameFr} (M7).")
        }

        return OracleMasterPronouncement(
            masterGreetingFr = greeting,
            consultantPortraitFr = portrait,
            damirRevelationFr = damirRev,
            taskinReadingFr = taskinReading,
            courtVerdictFr = courtVerdict,
            masterAdviceFr = advice,
            verdictTone = tone,
            verdictHeadlineFr = headline
        )
    }

    private fun houseDomainNarrationFr(houseNumber: Int): String = when (houseNumber) {
        1 -> "tu t’interroges sur toi-même, ta santé, ton destin personnel ou un choix qui engage ton identité."
        2 -> "ta préoccupation touche l’argent, les gains, les ressources matérielles ou un commerce à sécuriser."
        3 -> "la question concerne un proche (frère, sœur, voisin), une démarche administrative, un contrat court ou un déplacement prochain."
        4 -> "ton cœur pense au foyer, à la famille, aux parents, à une terre/maison ou aux fondations d’un projet."
        5 -> "il s’agit des enfants, d’une nouvelle attendue, d’une joie, d’un attachement affectif ou d’une création."
        6 -> "tu portes le souci d’une fatigue physique/santé, d’une charge de travail ou d’une entrave quotidienne à lever."
        7 -> "le nœud est lié à un partenaire, un mariage, une alliance, un contrat ou un adversaire face à toi."
        8 -> "tu crains une perte, une dette, une transformation majeure, un héritage ou un événement caché."
        9 -> "ton esprit est tourné vers un grand voyage, l’étranger, la quête spirituelle, les études ou la sagesse."
        10 -> "ta préoccupation vise le statut, le métier, l’autorité, la réussite publique ou l’issue officielle d’une ambition."
        11 -> "tu attends l’aide d’un ami influent, d’un protecteur, d’une espérance ou d’une rentrée espérée."
        12 -> "tu fais face à une jalousie silencieuse, une épreuve intérieure, un blocage occulte ou un ennemi dissimulé."
        13 -> "le poids vient de ton propre vécu immédiat et de ta manière d’aborder la situation."
        14 -> "tout dépend de l’attitude d’autrui, de la réponse de ton interlocuteur ou d’un apport extérieur."
        15 -> "l’affaire réclame avant tout un arbitrage juste et une vue d’ensemble avant de trancher."
        else -> "tu cherches à connaître la fin dernière et l’aboutissement lointain de toute la démarche."
    }

    private fun judgePronouncementDetail(judge: GeomanticFigure): String = when (judge.quality) {
        GeomanticQuality.SAD -> "${judge.nameFr} est une sentence heureuse qui lève les doutes et confirme l’issue positive."
        GeomanticQuality.NAHS -> "${judge.nameFr} signale une résistance sérieuse : avance avec prudence et sans précipitation."
        GeomanticQuality.MUMTAZIJ -> "${judge.nameFr} est une sentence équilibrée : le résultat dépendra de la patience et de la justesse des actes."
    }

    private fun elementalAdviceFr(dominant: GeomanticElement, lacking: GeomanticElement): String = when (lacking) {
        GeomanticElement.TERRE -> "Cultive l’ancrage concret, vérifie les écrits et consolide tes bases matérielles pour équilibrer l’excès de ${dominant.labelFr}."
        GeomanticElement.EAU -> "Introduit du calme, de la diplomatie et du recueillement spirituel (Zikr apaisant) pour tempérer l’élan de ${dominant.labelFr}."
        GeomanticElement.AIR -> "Échange davantage avec des personnes de conseil, clarifie tes intentions par la parole posée pour compenser le manque d’Air."
        GeomanticElement.FEU -> "Prends une initiative franche et courageuse sans rester dans l’hésitation, afin de ranimer la flamme d’action face à l’excès de ${dominant.labelFr}."
    }

    fun computeDuelAnalysis(
        houses: List<GeomanticFigure>,
        taskin: TaskinDefinition,
        camp1Name: String,
        camp2Name: String,
        silentIntention: String = "",
        model: NotationModel = NotationModel.SAHEL,
        alQawlData: AlQawlBookData? = null,
        bulughData: BulughBookData? = null
    ): OracleDuelAnalysis {
        val c1Name = camp1Name.trim().ifBlank { "Équipe 1 (Domicile)" }
        val c2Name = camp2Name.trim().ifBlank { "Équipe 2 (Extérieur)" }
        val m1 = houses[0]
        val m7 = houses[6]

        // --- ETHICAL GUARDRAIL : REDIRECTION TO PEACEFUL SPORTS COMPETITION ---
        val violentPatterns = listOf(
            "guerre", "guerres", "bataille", "batailles", "arme", "armes",
            "tuer", "mort", "armée", "armee", "armées", "armees",
            "troupe", "troupes", "soldat", "soldats", "militaire", "militaires",
            "massacre", "fusil", "bombe", "bombes", "missile", "grenade",
            "combat armé", "affrontement armé", "conflit armé", "duel à mort",
            "belligérant", "belligérants", "assassinat", "siège",
            "war", "battle", "weapon", "weapons", "army", "kill"
        ).map { term ->
            Regex("(?iu)(?:^|[^\\p{L}])${Regex.escape(term)}(?:$|[^\\p{L}])")
        }
        val combinedQuery = "$camp1Name $camp2Name $silentIntention"
        val hasViolentIntent = violentPatterns.any { it.containsMatchIn(combinedQuery) }
        val peacefulRedirection = if (hasViolentIntent) {
            "[ADAPTATION ÉTHIQUE ET PACIFIQUE] Redirection automatique : conformément aux principes éthiques de l'application et à la tradition pacifique du Raml, toute consultation sur des guerres, conflits armés ou violences est formellement proscrite. L'Oracle a converti cette analyse en pronostic de compétition sportive pacifique (match de football / confrontation loyale, débat ou concours entre deux équipes)."
        } else null

        val resM1 = NotationModelResolver.resolveFigure(m1, model, alQawlData, bulughData).primaryName
        val resM7 = NotationModelResolver.resolveFigure(m7, model, alQawlData, bulughData).primaryName

        // --- MÉTHODE 1 : DUEL DIRECT (M1 vs M7) [Al-Fulk, imp. 152–153 / PDF pp. 154–155 ; Aide-mémoire p. 41] ---
        val seat1 = taskin.figureIds.indexOf(m1.id).takeIf { it >= 0 }?.plus(1) ?: 1
        val seat7 = taskin.figureIds.indexOf(m7.id).takeIf { it >= 0 }?.plus(1) ?: 7
        val rel1 = ((1 - seat1 + 16) % 16) + 1
        val rel7 = ((7 - seat7 + 16) % 16) + 1

        // Exact printed quality/movement hierarchy (Al-Fulk, imp. 153 / PDF p. 155) :
        // faste entrante > faste fixe > faste sortante > faste changeante
        //   > [mixte — non classée explicitement dans ce verset, À VÉRIFIER]
        //   > néfaste sortante > néfaste changeante > néfaste entrante > néfaste fixe
        // House ranking (Al-Fulk, imp. 153 / PDF p. 155) : 1 > 10 > 7 > 4 > 5 > 11 > 2 > 9 > 15 > 3 > 6 > 8 > 12 > 14 > 16 (M13 non listée).
        val houseStrengthScore = mapOf(
            1 to 30, 10 to 27, 7 to 24, 4 to 21, 5 to 18,
            11 to 16, 2 to 14, 9 to 12, 15 to 11, 3 to 10,
            6 to 8, 8 to 6, 12 to 4, 14 to 2, 16 to 1
        )

        fun calculateFigurePower(fig: GeomanticFigure, relHouse: Int): Pair<Int, String> {
            val dignityRank = when (fig.quality) {
                GeomanticQuality.SAD -> when (fig.movement) {
                    GeomanticMovement.DAKHIL -> 90 to "Faste entrante"
                    GeomanticMovement.THABIT -> 80 to "Faste fixe"
                    GeomanticMovement.KHARIJ -> 70 to "Faste sortante"
                    GeomanticMovement.MUNQALIB -> 60 to "Faste changeante"
                }
                GeomanticQuality.MUMTAZIJ -> 50 to "Mixte [À VÉRIFIER]"
                GeomanticQuality.NAHS -> when (fig.movement) {
                    GeomanticMovement.KHARIJ -> 40 to "Néfaste sortante"
                    GeomanticMovement.MUNQALIB -> 30 to "Néfaste changeante"
                    GeomanticMovement.DAKHIL -> 20 to "Néfaste entrante"
                    GeomanticMovement.THABIT -> 10 to "Néfaste fixe"
                }
            }
            val houseBonus = houseStrengthScore[relHouse] ?: 0
            val houseLabel = if (relHouse == 13) "13e relative [non listée, À VÉRIFIER]" else "${relHouse}e relative (+$houseBonus)"
            return (dignityRank.first + houseBonus) to "${dignityRank.second} (${dignityRank.first}), $houseLabel"
        }

        val (p1, traits1) = calculateFigurePower(m1, rel1)
        val (p7, traits7) = calculateFigurePower(m7, rel7)
        val hasDirectPassation = (m1.id == m7.id)

        val directVictor = when {
            hasDirectPassation -> DuelVictor.PEACE_DRAW
            p1 > p7 -> DuelVictor.CAMP_1
            p7 > p1 -> DuelVictor.CAMP_2
            else -> DuelVictor.PEACE_DRAW
        }
        val directExpl = buildString {
            append("$c1Name (M1 $resM1) : $p1 pts [$traits1]. ")
            append("$c2Name (M7 $resM7) : $p7 pts [$traits7]. ")
            when {
                hasDirectPassation -> append(
                    "Passation directe M1 = M7 : absence de rivalité décisive, tendance à la paix blanche / match nul (Aide-mémoire p. 41, §6-3-1 e)."
                )
                directVictor == DuelVictor.CAMP_1 -> append(
                    "M1 domine M7 selon la hiérarchie de dignité et de maison relative du Taskīn (Al-Fulk, imp. 152–153 / PDF pp. 154–155)."
                )
                directVictor == DuelVictor.CAMP_2 -> append(
                    "M7 surclasse M1 selon la hiérarchie de dignité et de maison relative du Taskīn (Al-Fulk, imp. 152–153 / PDF pp. 154–155)."
                )
                else -> append(
                    "Égalité stricte entre M1 et M7 dans ce Taskīn : tendance au partage des points (Al-Fulk, imp. 153 / PDF p. 155)."
                )
            }
        }
        val directResult = DuelDirectCombatResult(
            camp1Figure = m1,
            camp2Figure = m7,
            camp1RelativeHouse = rel1,
            camp2RelativeHouse = rel7,
            camp1PowerScore = p1,
            camp2PowerScore = p7,
            victor = directVictor,
            explanationFr = directExpl
        )

        // --- MÉTHODE 2 : ILTIQĀ' AL-JAYSHAYN (MAISONS IMPAIRES vs PAIRES) [Al-Fulk, imp. 156–157 / PDF pp. 158–159] ---
        val oddFigs = listOf(0, 2, 4, 6, 8, 10, 12, 14).map { houses[it] } // M1, M3, M5, M7, M9, M11, M13, M15
        val evenFigs = listOf(1, 3, 5, 7, 9, 11, 13, 15).map { houses[it] } // M2, M4, M6, M8, M10, M12, M14, M16

        val fastes1 = oddFigs.count { it.quality == GeomanticQuality.SAD }
        val fastes2 = evenFigs.count { it.quality == GeomanticQuality.SAD }
        val nefSort1 = oddFigs.count { it.quality == GeomanticQuality.NAHS && it.movement == GeomanticMovement.KHARIJ }
        val nefSort2 = evenFigs.count { it.quality == GeomanticQuality.NAHS && it.movement == GeomanticMovement.KHARIJ }

        val armiesVictor = when {
            nefSort1 > 0 && nefSort2 == 0 -> DuelVictor.CAMP_2
            nefSort2 > 0 && nefSort1 == 0 -> DuelVictor.CAMP_1
            fastes1 > fastes2 -> DuelVictor.CAMP_1
            fastes2 > fastes1 -> DuelVictor.CAMP_2
            else -> DuelVictor.PEACE_DRAW
        }
        val armiesExpl = buildString {
            append("Maisons impaires ($c1Name, ṭālib) : $fastes1 figure(s) faste(s)")
            if (nefSort1 > 0) append(", $nefSort1 néfaste(s) sortante(s) (al-nuḥūs al-khawārij)")
            append(". ")
            append("Maisons paires ($c2Name, maṭlūb) : $fastes2 figure(s) faste(s)")
            if (nefSort2 > 0) append(", $nefSort2 néfaste(s) sortante(s) (al-nuḥūs al-khawārij)")
            append(". ")
            if (nefSort1 > 0 && nefSort2 > 0) {
                append("[À VÉRIFIER] Les deux camps portent au moins une néfaste sortante ; départage par le nombre de fastes. ")
            }
            when (armiesVictor) {
                DuelVictor.CAMP_1 -> append("Avantage aux lignes impaires de $c1Name (Al-Fulk, imp. 156–157 / PDF pp. 158–159).")
                DuelVictor.CAMP_2 -> append("Supériorité des lignes paires au profit de $c2Name (Al-Fulk, imp. 156–157 / PDF pp. 158–159).")
                DuelVictor.PEACE_DRAW -> append("Égalité des fastes : accord et match nul (ṣulḥ ; Al-Fulk, imp. 156 / PDF p. 158 ; Kitāb, imp. 58–59 / PDF pp. 61–62).")
            }
        }
        val armiesResult = DuelArmiesResult(
            oddHousesFigures = oddFigs,
            evenHousesFigures = evenFigs,
            camp1FasteCount = fastes1,
            camp2FasteCount = fastes2,
            camp1NefasteSortanteCount = nefSort1,
            camp2NefasteSortanteCount = nefSort2,
            victor = armiesVictor,
            explanationFr = armiesExpl
        )

        // --- MÉTHODE 3 : AL-GHĀLIB WA-L-MAGHLŪB (POINTS OUVERTS & RESTE PAR 9) [Al-Fulk, imp. 154–156 / PDF pp. 156–158] ---
        // Mères et ce qui est sous elles + M15 (Balance) vs Filles et ce qui est sous elles + M16 (Bulūgh, imp. 96 / PDF p. 97)
        val c1Figs = listOf(0, 1, 2, 3, 8, 9, 12, 14).map { houses[it] } // M1..M4, M9, M10, M13, M15
        val c2Figs = listOf(4, 5, 6, 7, 10, 11, 13, 15).map { houses[it] } // M5..M8, M11, M12, M14, M16
        val dots1 = c1Figs.sumOf { f -> f.rows.count { !it } }
        val dots2 = c2Figs.sumOf { f -> f.rows.count { !it } }

        val rem1 = (dots1 % 9).let { if (it == 0) 9 else it }
        val rem2 = (dots2 % 9).let { if (it == 0) 9 else it }
        val par1 = if (rem1 % 2 == 0) "Pair" else "Impair"
        val par2 = if (rem2 % 2 == 0) "Pair" else "Impair"

        val verses = "« Je vois que [entre deux] pairs ou [entre deux] impairs, le plus petit surpasse [l’autre],\nEt en cas de parité opposée (pair contre impair), le plus grand est vainqueur.\nL’adversaire (maṭlūb) l’emporte lorsque les deux pairs sont égaux,\nEt en cas d’égalité de deux impairs, le demandeur (ṭālib) l’emporte. »"

        val (mod9Victor, ruleText) = when {
            par1 == par2 -> {
                if (rem1 == rem2) {
                    if (rem1 % 2 == 0) {
                        DuelVictor.CAMP_2 to "Égalité de deux pairs ($rem1 = $rem2) : victoire de l'équipe extérieure ($c2Name, maṭlūb) selon le verset [VARIANTE : ṣulḥ / match nul selon Al-Fulk, imp. 164 / PDF p. 166]."
                    } else {
                        DuelVictor.CAMP_1 to "Égalité de deux impairs ($rem1 = $rem2) : victoire de l'équipe à domicile ($c1Name, ṭālib) selon le verset [VARIANTE : ṣulḥ / match nul selon Al-Fulk, imp. 164 / PDF p. 166]."
                    }
                } else if (rem1 < rem2) {
                    DuelVictor.CAMP_1 to "Même parité ($par1) : le plus petit reste ($rem1 pour $c1Name) surpasse le plus grand ($rem2 pour $c2Name)."
                } else {
                    DuelVictor.CAMP_2 to "Même parité ($par1) : le plus petit reste ($rem2 pour $c2Name) surpasse le plus grand ($rem1 pour $c1Name)."
                }
            }
            else -> {
                if (rem1 > rem2) {
                    DuelVictor.CAMP_1 to "Parité opposée ($par1 vs $par2) : le plus grand reste ($rem1 pour $c1Name) l'emporte sur le plus petit ($rem2 pour $c2Name)."
                } else {
                    DuelVictor.CAMP_2 to "Parité opposée ($par1 vs $par2) : le plus grand reste ($rem2 pour $c2Name) l'emporte sur le plus petit ($rem1 pour $c1Name)."
                }
            }
        }
        val mod9Expl = "$dots1 points ouverts (fard •) pour $c1Name (reste 9 = $rem1, $par1) contre $dots2 points pour $c2Name (reste 9 = $rem2, $par2). $ruleText (Al-Fulk, imp. 154–156 / PDF pp. 156–158 ; concordance côté droit/gauche : Bulūgh, imp. 96 / PDF p. 97)."
        val mod9Result = DuelModuloNineResult(
            camp1OpenDots = dots1,
            camp2OpenDots = dots2,
            camp1Remainder = rem1,
            camp2Remainder = rem2,
            camp1Parity = par1,
            camp2Parity = par2,
            ruleAppliedFr = ruleText,
            poeticVersesFr = verses,
            victor = mod9Victor,
            explanationFr = mod9Expl
        )

        // --- MÉTHODE 4 : CLÉS TACTIQUES & M3×M9 [Al-Fulk, imp. 154, 157–158 & 161 / PDF pp. 156, 159–160 & 163] ---
        val terrainM4 = houses[3]
        val arbiterM10 = houses[9]
        val allianceM11 = houses[10]
        val durationM12 = houses[11]

        val allianceBeneficiary = when {
            allianceM11.id == houses[0].id || allianceM11.element == houses[0].element -> "Au profit de $c1Name (supporters et banc ; fidèle si faste)"
            allianceM11.id == houses[6].id || allianceM11.element == houses[6].element -> "Au profit de $c2Name (supporters et banc ; fidèle si faste)"
            else -> "Neutre / Pression partagée"
        }

        // Issue finale de la rencontre : (M1×M7)×(M10×M15) indique bonne/mauvaise ambiance, PAS un vainqueur A vs B.
        val f17 = GeomancyEngine.combineFigures(houses[0], houses[6])
        val f18 = GeomancyEngine.combineFigures(houses[9], houses[14])
        val meetingFig = GeomancyEngine.combineFigures(f17, f18)

        // Règle M3×M9 (Al-Fulk, imp. 154 / PDF p. 156) :
        // mélange (mumāzaja) avec M3 -> le demandeur (Équipe 1) est vaincu ; avec M9 -> le demandeur est vainqueur.
        val m3m9 = GeomancyEngine.combineFigures(houses[2], houses[8])
        val m3m9Victor = when {
            m3m9.id == houses[2].id -> DuelVictor.CAMP_2
            m3m9.id == houses[8].id -> DuelVictor.CAMP_1
            m3m9.element == houses[2].element && m3m9.element != houses[8].element -> DuelVictor.CAMP_2
            m3m9.element == houses[8].element && m3m9.element != houses[2].element -> DuelVictor.CAMP_1
            else -> DuelVictor.PEACE_DRAW
        }

        // Respect strict de la source : seule la règle M3×M9 désigne un vainqueur ; (M1×M7)×(M10×M15) décrit la qualité de l'issue.
        val synthVictor = m3m9Victor

        val issueToneLabel = when (meetingFig.quality) {
            GeomanticQuality.SAD -> "bonne ambiance / fair-play"
            GeomanticQuality.NAHS -> "rencontre tendue ou disputée"
            GeomanticQuality.MUMTAZIJ -> "issue contrastée"
        }
        val synthExpl = buildString {
            append("Terrain / Stade M4 (${terrainM4.nameFr}, ${terrainM4.element.labelFr}) [Al-Fulk, imp. 157]. ")
            append("Arbitrage & climat M10 (${arbiterM10.nameFr}, ${arbiterM10.quality.labelFr}) : ")
            append(if (arbiterM10.quality == GeomanticQuality.SAD) "paix et décisions claires (ṣulḥ). " else "tension ou contestations (mushāghaba). ")
            append("Soutien / banc M11 (${allianceM11.nameFr}, sahm al-sa‘āda) : $allianceBeneficiary. ")
            append("Rythme du match M12 (${durationM12.nameFr}) : ")
            append(if (durationM12.quality == GeomanticQuality.SAD) "déroulement fluide (durée courte). " else "match long / fermé. ")
            append("Mélange M3×M9 (${m3m9.nameFr}) [Al-Fulk, imp. 154 / PDF p. 156 ; critère mumāzaja À VÉRIFIER] : ")
            when (synthVictor) {
                DuelVictor.CAMP_1 -> append("affinité avec M9 → avantage $c1Name. ")
                DuelVictor.CAMP_2 -> append("affinité avec M3 → avantage $c2Name. ")
                DuelVictor.PEACE_DRAW -> append("affinité partagée ou neutre → partage des points. ")
            }
            append("Issue finale (M1×M7)×(M10×M15) (${meetingFig.nameFr}) [Al-Fulk, imp. 161 / PDF p. 163] : $issueToneLabel (ne désigne pas de camp gagnant à elle seule).")
        }
        val tacticalResult = DuelTacticalSynthesis(
            terrainHouse4 = terrainM4,
            arbiterHouse10 = arbiterM10,
            allianceHouse11 = allianceM11,
            allianceBeneficiary = allianceBeneficiary,
            durationHouse12 = durationM12,
            combinedMeetingFigure = meetingFig,
            m3TimesM9Figure = m3m9,
            m3TimesM9Victor = m3m9Victor,
            victor = synthVictor,
            explanationFr = synthExpl
        )

        // --- CONSENSUS & VERDICT FINAL DU MAÎTRE ---
        var c1Votes = 0
        var c2Votes = 0
        listOf(directResult.victor, armiesResult.victor, mod9Result.victor, tacticalResult.victor).forEach {
            if (it == DuelVictor.CAMP_1) c1Votes++
            if (it == DuelVictor.CAMP_2) c2Votes++
        }

        val consensusVictor = when {
            c1Votes > c2Votes -> DuelVictor.CAMP_1
            c2Votes > c1Votes -> DuelVictor.CAMP_2
            else -> DuelVictor.PEACE_DRAW
        }
        val maxVotes = maxOf(c1Votes, c2Votes)
        val cert = when {
            maxVotes == 4 -> 100
            maxVotes == 3 -> 75
            maxVotes == 2 && c1Votes != c2Votes -> 65
            else -> 50
        }

        val masterVerdict = buildString {
            append("Pronostic géomantique pacifique du match entre $c1Name et $c2Name :\n")
            when (consensusVictor) {
                DuelVictor.CAMP_1 -> {
                    append("Le consensus des 4 méthodes canoniques désigne la victoire de $c1Name ($c1Votes vs $c2Votes ; Al-Fulk, imp. 152–161 / PDF pp. 154–163). ")
                    append("L'avantage du domicile ou la cohésion des lignes impaires prend le dessus.")
                }
                DuelVictor.CAMP_2 -> {
                    append("Le consensus des 4 méthodes canoniques désigne la victoire de $c2Name ($c2Votes vs $c1Votes ; Al-Fulk, imp. 152–161 / PDF pp. 154–163). ")
                    append("L'équipe extérieure domine par sa solidité ou ses lignes paires.")
                }
                DuelVictor.PEACE_DRAW -> {
                    append("Les forces s'équilibrent entre les deux équipes ($c1Votes vs $c2Votes). ")
                    append("L'issue penche vers un match nul et le partage des points (ṣulḥ ; Al-Fulk, imp. 156 / PDF p. 158 ; Aide-mémoire p. 41).")
                }
            }
        }

        val factors = listOf(
            "Duel direct M1 vs M7 [Al-Fulk, imp. 152–153 / PDF pp. 154–155 ; Aide-mémoire p. 41] : ${directResult.victor.labelFr}",
            "Lignes d'équipes impaires vs paires [Al-Fulk, imp. 156–157 / PDF pp. 158–159 ; Kitāb, imp. 58–59 / PDF pp. 61–62] : ${armiesResult.victor.labelFr}",
            "Reste par 9 (Al-Ghālib wa-l-Maghlūb) [Al-Fulk, imp. 154–156 & 164 / PDF pp. 156–158 & 166] : ${mod9Result.victor.labelFr}",
            "Clés tactiques, M3×M9 & issue finale [Al-Fulk, imp. 154, 157–158 & 161 / PDF pp. 156, 159–160 & 163] : ${tacticalResult.victor.labelFr}"
        )

        val regionalNote = "[VARIANTE RÉGIONALE] Selon le Taskīn retenu (${taskin.nameFr}), l'assignation des sièges au repos modifie les maisons relatives (1re, 10e, 7e, 4e…). De plus, Al-Fulk (imp. 164 / PDF p. 166) rapporte une variante en cas d'égalité du reste par 9 : paix/match nul (ṣulḥ) plutôt que départage par parité."
        val limitsNote = "Non couvert par la base documentaire : scores exacts (nombre de buts), prolongations, tirs au but, cartons/blessures individuelles et remplacements tactiques ne figurent pas dans les manuscrits du Raml. [À VÉRIFIER] Les scores numériques de M1 vs M7 sont une transposition déterministe de la hiérarchie qualitative d'Al-Fulk (imp. 153 / PDF p. 155), et le mélange mumāzaja (M3×M9) est approché par identité de figure ou élément commun."

        return OracleDuelAnalysis(
            camp1Name = c1Name,
            camp2Name = c2Name,
            directCombat = directResult,
            armiesComparison = armiesResult,
            moduloNineRule = mod9Result,
            tacticalSynthesis = tacticalResult,
            consensusVictor = consensusVictor,
            consensusScoreCamp1 = c1Votes,
            consensusScoreCamp2 = c2Votes,
            certaintyPercentage = cert,
            masterVerdictFr = masterVerdict,
            keyFactorsFr = factors,
            peacefulRedirectionNote = peacefulRedirection,
            regionalVariantNote = regionalNote,
            documentaryLimitsNote = limitsNote
        )
    }

    data class TaskinComparisonRow(
        val taskin: TaskinDefinition,
        val restMatchHouses: List<Int>,
        val heartHouse: Int,
        val wayHouse: Int?,
        val topDamirHouse: Int,
        val topDamirName: String,
        val camp1RelativeSeat: Int,
        val camp2RelativeSeat: Int,
        val duelAdvantageHint: String
    )

    /**
     * Compares the active cast (4 Mothers) simultaneously across all 9 Taskīns so users can
     * inspect how houses at rest, heart seat of M1, Ḍamīr focus, and M1 vs M7 Duel seats shift.
     */
    fun compareAcrossAllTaskins(
        mothers: List<GeomanticFigure>,
        model: NotationModel = NotationModel.SAHEL,
        alQawlData: AlQawlBookData? = null,
        bulughData: BulughBookData? = null
    ): List<TaskinComparisonRow> {
        if (mothers.size < 4) return emptyList()
        val normalizedMothers = mothers.take(4)
        val houses = GeomancyEngine.buildShieldFromMothers(
            normalizedMothers[0], normalizedMothers[1], normalizedMothers[2], normalizedMothers[3]
        )
        val m1 = houses[0]
        val m7 = houses[6]
        val damirReport = DamirEngine.analyze(houses)
        val way = damirReport.wayOfPoint

        return allOracleTaskins.map { taskin ->
            val restHouses = houses.mapIndexedNotNull { idx, fig ->
                if (taskin.figureIds.getOrNull(idx) == fig.id) idx + 1 else null
            }
            val heartHouse = (taskin.figureIds.indexOf(m1.id).takeIf { it >= 0 } ?: 0) + 1
            val m7Seat = (taskin.figureIds.indexOf(m7.id).takeIf { it >= 0 } ?: 6) + 1

            val wayHouse = if (way.isBlockedAlJamaa) null else {
                val landedH = way.landedBaseHouse
                val landedFig = way.landedBaseFigure
                when {
                    landedH != null && landedFig != null &&
                        taskin.figureIds.getOrNull(landedH - 1) == landedFig.id -> landedH
                    way.combinedOccurrencesInShield.any { it in 1..12 } ->
                        way.combinedOccurrencesInShield.first { it in 1..12 }
                    way.combinedFigure != null ->
                        (taskin.figureIds.indexOf(way.combinedFigure.id).takeIf { it >= 0 }?.plus(1))
                            ?: way.resolvedDamirHouse
                    else -> way.resolvedDamirHouse
                }
            }

            // Compute top Ḍamīr house under this Taskīn
            val scores = (1..16).associateWith { 0 }.toMutableMap()
            damirReport.convergenceRanking.forEach { base ->
                scores[base.houseNumber] = (scores[base.houseNumber] ?: 0) + base.score
            }
            restHouses.forEach { h -> scores[h] = (scores[h] ?: 0) + 4 }
            if (wayHouse != null && wayHouse in 1..16) {
                val landedAtRestHere = way.landedBaseHouse == wayHouse &&
                    way.landedBaseFigure?.id == taskin.figureIds.getOrNull(wayHouse - 1)
                scores[wayHouse] = (scores[wayHouse] ?: 0) + if (landedAtRestHere) 5 else 3
            }
            val topDamirHouse = scores.entries
                .sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })
                .firstOrNull()?.key ?: 1
            val topDamirName = NotationModelResolver.resolveFigure(
                houses[topDamirHouse - 1], model, alQawlData, bulughData
            ).primaryName

            val strongSeats = setOf(1, 4, 7, 10)
            val c1Strong = heartHouse in strongSeats
            val c2Strong = m7Seat in strongSeats
            val duelHint = when {
                c1Strong && !c2Strong -> "Angle favorable à M1"
                c2Strong && !c1Strong -> "Angle favorable à M7"
                heartHouse == m7Seat -> "Passation directe (M1 = M7)"
                else -> "Équilibre relatif"
            }

            TaskinComparisonRow(
                taskin = taskin,
                restMatchHouses = restHouses,
                heartHouse = heartHouse,
                wayHouse = wayHouse,
                topDamirHouse = topDamirHouse,
                topDamirName = topDamirName,
                camp1RelativeSeat = heartHouse,
                camp2RelativeSeat = m7Seat,
                duelAdvantageHint = duelHint
            )
        }
    }
}
