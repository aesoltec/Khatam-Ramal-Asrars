package com.aesoltec.khatamraml.data

import com.aesoltec.khatamraml.geomancy.ExpertAnalysisEngine
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.GeomanticElement
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.NotationModel
import com.aesoltec.khatamraml.geomancy.OracleConsultationEngine
import com.aesoltec.khatamraml.geomancy.OracleConsultationResult
import com.aesoltec.khatamraml.geomancy.WestAfricanFigureNames
import com.aesoltec.khatamraml.khatam.AbjadCalculator
import com.aesoltec.khatamraml.khatam.FawatihDaySpec
import com.aesoltec.khatamraml.khatam.KhatamOrder
import com.aesoltec.khatamraml.khatam.KhatamSquareResult
import com.aesoltec.khatamraml.khatam.khatamWeekSpecs

/**
 * Structured response produced by the embedded offline divination engine.
 */
data class OfflineDivinationResponse(
    val text: String,
    val citations: List<KnowledgeCitation>
)

/**
 * Embedded offline reasoning engine for complete divination, Solomonic seals
 * (Khatam Souleyman / Awfāq), and spiritual companion Q&A.
 *
 * Works 100% offline with zero network calls by combining:
 * - Deterministic geomantic math ([GeomancyEngine], [OracleConsultationEngine], [AbjadCalculator])
 * - Live semantic/alias retrieval over the 10 bundled JSON manuscripts ([CourseKnowledgeIndex])
 * - Notation-aware West African / classical figure naming ([WestAfricanFigureNames])
 */
object OfflineDivinationEngine {

    private val FATIHAT_VERSES: List<Pair<String, String>> = listOf(
        "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ" to "Louange à Allah, Seigneur des mondes",
        "الرَّحْمَٰنِ الرَّحِيمِ" to "Le Tout Miséricordieux, le Très Miséricordieux",
        "مَالِكِ يَوْمِ الدِّينِ" to "Maître du Jour de la Rétribution",
        "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ" to "C'est Toi seul que nous adorons et c'est Toi seul dont nous implorons secours",
        "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ" to "Guide-nous dans le droit chemin",
        "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ" to "Le chemin de ceux que Tu as comblés de faveurs",
        "غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ" to "Non pas de ceux qui ont encouru Ta colère, ni des égarés"
    )

    private val BASE_SQUARES: Map<Int, List<Int>> by lazy {
        mapOf(
            3 to listOf(4, 9, 2, 3, 5, 7, 8, 1, 6),
            4 to listOf(16, 3, 2, 13, 5, 10, 11, 8, 9, 6, 7, 12, 4, 15, 14, 1),
            5 to listOf(17, 24, 1, 8, 15, 23, 5, 7, 14, 16, 4, 6, 13, 20, 22, 10, 12, 19, 21, 3, 11, 18, 25, 2, 9),
            6 to listOf(
                35, 1, 6, 26, 19, 24,
                3, 32, 7, 21, 23, 25,
                31, 9, 2, 22, 27, 20,
                8, 28, 33, 17, 10, 15,
                30, 5, 34, 12, 14, 16,
                4, 36, 29, 13, 18, 11
            ),
            7 to com.aesoltec.khatamraml.khatam.PlanetaryHoursCalculator.siameseMagicSquare(7)
        )
    }

    /** Formats a figure label honoring the active [NotationModel]. */
    fun figureLabel(figure: GeomanticFigure, model: NotationModel): String = when (model) {
        NotationModel.SAHEL -> {
            val wa = WestAfricanFigureNames.nameForId(figure.id)
            "$wa [${figure.binaryCode}]"
        }
        NotationModel.AL_QAWL -> "${figure.nameAr} (${figure.nameFr} · ${figure.binaryCode})"
        NotationModel.TRADITIONAL_TASKIN -> "${figure.nameFr} (${figure.nameAr} · ${figure.binaryCode})"
    }

    private fun figureSummaryFr(figure: GeomanticFigure): String =
        "${figure.quality.labelFr}, ${figure.movement.labelFr}, ${if (figure.isMasculine) "masculine" else "féminine"} • " +
            "Corps : ${figure.bodyPartFr} • Valeur Bazdaḥ : ${figure.bazdahValue}."

    /**
     * Answers a spiritual / geomantic / Solomonic seal question completely offline,
     * grounded directly in excerpts from the 10 manuscript JSONs.
     */
    fun answerSpiritualQuestion(
        question: String,
        persona: String,
        activeHouses: List<GeomanticFigure>?,
        notationModel: NotationModel,
        index: CourseKnowledgeIndex
    ): OfflineDivinationResponse {
        val preferred = preferredManuscriptsFor(question, persona)
        val castQueryHint = if (!activeHouses.isNullOrEmpty() && activeHouses.size >= 16) {
            " ${figureLabel(activeHouses[0], notationModel)} ${figureLabel(activeHouses[14], notationModel)}"
        } else ""
        val excerpts = index.search(
            query = "$question$castQueryHint",
            topK = 4,
            preferredManuscripts = preferred,
            notationModel = notationModel
        )
        val citations = excerpts.map { it.citation }

        val norm = CourseKnowledgeIndex.normalizeText(question)
        val detectedFigures = detectMentionedFigures(norm)
        val detectedHouseNumbers = Regex("""\bm(\d{1,2})\b""").findAll(norm)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .filter { it in 1..16 }
            .distinct()
            .toList()
        val isKhatamQuery = persona.contains("Khatam", ignoreCase = true) ||
            listOf("khatam", "khatim", "wafq", "awfaq", "sceau", "salomon", "souleyman", "carre", "buduh", "fawatih", "zikr", "fatiha")
                .any { it in norm }
        val isDamirQuery = listOf("damir", "cache", "intention", "khabia", "pensee").any { it in norm }
        val isDuelQuery = listOf("duel", "match", "equipe", "ghalib", "maghlub", "proces", "litige").any { it in norm }
        val isAbjadQuery = persona.contains("Abjad", ignoreCase = true) || "abjad" in norm || "huruf" in norm

        val body = buildString {
            appendLine("Réponse raisonnée hors-ligne (Corpus des manuscrits · $persona)")
            appendLine()

            if (detectedFigures.isNotEmpty()) {
                appendLine("1. Figures reconnues dans votre question :")
                detectedFigures.take(3).forEach { fig ->
                    appendLine(
                        "• ${figureLabel(fig, notationModel)} — Élément : ${fig.element.labelFr}, " +
                            "Qualité : ${fig.quality.labelFr}, Mouvement : ${fig.movement.labelFr}, " +
                            "Astre : ${fig.planetFr}, Signe : ${fig.zodiacFr} (${fig.dotCount} points)."
                    )
                    val opp = GeomancyEngine.oppositeFigure(fig)
                    appendLine("  Opposé : ${figureLabel(opp, notationModel)} · ${figureSummaryFr(fig)}")
                }
                appendLine()
            }

            if (detectedHouseNumbers.isNotEmpty()) {
                appendLine("Maisons géomantiques concernées :")
                detectedHouseNumbers.take(4).forEach { hNum ->
                    val meta = GeomancyEngine.housesMeta[hNum - 1]
                    val activeFigNote = activeHouses?.getOrNull(hNum - 1)?.let { f ->
                        " — figure active : ${figureLabel(f, notationModel)}"
                    }.orEmpty()
                    appendLine("• M${meta.number} (${meta.nameFr} / ${meta.nameAr})$activeFigNote : ${meta.shortFr} (${meta.tierLabelFr})")
                }
                appendLine()
            }

            if (activeHouses != null && activeHouses.size >= 16) {
                val m1 = activeHouses[0]
                val m15 = activeHouses[14]
                val m16 = activeHouses[15]
                val counts = GeomanticElement.entries.associateWith { e -> activeHouses.count { it.element == e } }
                val dominant = counts.maxByOrNull { it.value }?.key ?: GeomanticElement.FEU
                val parityNote = if (m15.dotCount % 2 == 0) "paire conforme" else "impaire (vigilance)"
                appendLine("Lien avec votre tirage actif :")
                appendLine(
                    "• M1 (Consultant) : ${figureLabel(m1, notationModel)} | " +
                        "Juge M15 : ${figureLabel(m15, notationModel)} (${m15.dotCount} pts, $parityNote) | " +
                        "Conclave M16 : ${figureLabel(m16, notationModel)}."
                )
                appendLine("• Élément dominant du Takht : ${dominant.labelFr} (${counts[dominant]} maisons / 16).")
                appendLine()
            }

            if (isAbjadQuery) {
                val quoted = Regex("""[«"']([^»"']+)[»"']""").find(question)?.groupValues?.get(1)
                    ?: question.replace(Regex("""(?i)abjad|calcul|valeur|lettres?|de|du|la|le"""), "").trim()
                val abjadVal = AbjadCalculator.compute(quoted)
                if (abjadVal > 0 && quoted.length in 1..40) {
                    val daySpec = khatamWeekSpecs[abjadVal % 7]
                    appendLine("Calcul Abjad Kabīr estimé pour « $quoted » : $abjadVal")
                    appendLine("• Jour résonnant (modulo 7) : ${daySpec.dayFr} (${daySpec.fawatihLetter} — ${daySpec.divineNameFr}).")
                    appendLine()
                }
            }

            if (isDamirQuery) {
                appendLine("Méthode synthétique d'extraction du Ḍamīr :")
                appendLine("• Vérifiez d'abord le siège naturel de la Mère M1 dans le Taskīn actif (où se porte le cœur du consultant).")
                appendLine("• Croisez la Voie du Point (Nuqṭa / M15 → M1), les Figures au repos (Taskīn) et la convergence M13–M14.")
                appendLine("• Ouvrez le Guide du Ḍamīr ou l'onglet Oracle pour exécuter ce calcul automatiquement sur vos 4 Mères.")
                appendLine()
            }

            if (isDuelQuery) {
                appendLine("Lecture classique d'un Duel (Al-Ghālib wa-l-Maghlūb) :")
                appendLine("• M1 représente le premier camp (demandeur/domicile) et M7 le second camp (adversaire/extérieur).")
                appendLine("• Comparez la force intrinsèque de M1/M10 face à M7/M4, les témoins M13 (demandeur) et M14 (adversaire), puis l'arbitrage de M15 (Juge) et M16 (issue finale).")
                appendLine()
            }

            if (isKhatamQuery) {
                val daySpec = suggestDaySpec(norm)
                appendLine("Guidance Khatam Souleyman & Zikr (d'après le traité) :")
                appendLine("• Lettre Fawātiḥ suggérée : ${daySpec.fawatihLetter} (${daySpec.letterName}) — ${daySpec.dayFr} (${daySpec.planetFr}).")
                appendLine("• Nom Divin associé : ${daySpec.divineNameAr} (${daySpec.divineNameFr}) · Récitation traditionnelle : 100× matin ou soir.")
                appendLine("• Règle mathématique : un carré parfait d'ordre N s'obtient en appliquant base[i] + k (constante = baseSum + N × k).")
                appendLine()
            }

            if (excerpts.isNotEmpty()) {
                appendLine("Passages extraits des manuscrits de votre bibliothèque :")
                excerpts.forEachIndexed { idx, ex ->
                    appendLine("${idx + 1}. ${ex.citation.shortBadge} — « ${ex.citation.frenchTitle} »")
                    appendLine("   ${ex.snippet}")
                }
                appendLine()
            } else {
                appendLine("Aucun passage littéral précis n'a été isolé dans les manuscrits pour ces termes exacts ; essayez avec le nom d'une figure (ex. Sedjou, Adama, Tontigui, Kalalaw, Solomana), une maison (M1–M16), « Khatam », « Ḍamīr » ou « Taskīn ».")
                appendLine()
            }

            val dayAdvice = suggestDaySpec(norm)
            append("Conseil spirituel sobre : accompagnez votre étude d'une intention claire, de sérénité et de la récitation modérée de ${dayAdvice.divineNameFr} (${dayAdvice.divineNameAr}).")
        }

        return OfflineDivinationResponse(text = body.trim(), citations = citations)
    }

    /**
     * Generates a complete 5-part traditional Raml 16-house interpretation offline,
     * grounded in manuscript passages matched against the actual figures & question.
     */
    fun interpretRamlCast(
        question: String,
        houses: List<GeomanticFigure>,
        isCustomOverride: Boolean,
        notationModel: NotationModel,
        index: CourseKnowledgeIndex
    ): OfflineDivinationResponse {
        if (houses.size < 16) {
            return OfflineDivinationResponse("Tirage incomplet (moins de 16 maisons).", emptyList())
        }

        val effectiveQuestion = question.trim().ifBlank {
            "Lecture générale complète du tirage"
        }
        val m1 = houses[0]
        val m13 = houses[12]
        val m14 = houses[13]
        val m15 = houses[14]
        val m16 = houses[15]

        val queryTerms = buildString {
            append(effectiveQuestion)
            append(" ")
            append(figureLabel(m1, notationModel))
            append(" ")
            append(figureLabel(m15, notationModel))
            append(" ")
            append(figureLabel(m16, notationModel))
        }
        val excerpts = index.search(
            query = queryTerms,
            topK = 4,
            preferredManuscripts = setOf(
                ManuscriptId.BULUGH,
                ManuscriptId.FALK,
                ManuscriptId.MADAAN,
                ManuscriptId.QAWL_JAMI,
                ManuscriptId.AIDE_GEOMANCIE
            ),
            notationModel = notationModel
        )
        val citations = excerpts.map { it.citation }

        val counts = GeomanticElement.entries.associateWith { elem -> houses.count { it.element == elem } }
        val dominant = counts.maxByOrNull { it.value }?.key ?: GeomanticElement.FEU
        val weakest = counts.minByOrNull { it.value }?.key ?: GeomanticElement.TERRE
        val recurring = houses.groupingBy { it.id }
            .eachCount()
            .filterValues { it >= 2 }
            .entries
            .sortedByDescending { it.value }
        val isParityEven = m15.dotCount % 2 == 0
        val timingLabel = when (dominant) {
            GeomanticElement.FEU -> "rapide (jours / semaines)"
            GeomanticElement.AIR -> "mobile et changeant (semaines / mois)"
            GeomanticElement.EAU -> "progressif (mois / cycles lunaires)"
            GeomanticElement.TERRE -> "lent, stable et durable (saisons / long terme)"
        }
        val daySpec = daySpecForElement(weakest)

        val text = buildString {
            appendLine("Interprétation complète hors-ligne — Corpus des manuscrits")
            appendLine("Question : « $effectiveQuestion »")
            if (isCustomOverride) {
                appendLine("Note : mode Étude actif (certaines Filles ou Nièces ajustées ; Témoins, Juge et Conclave recalculés).")
            }
            appendLine()

            appendLine("1. Lecture des 4 Mères (fondement du tirage)")
            for (i in 0..3) {
                val f = houses[i]
                val meta = GeomancyEngine.housesMeta[i]
                appendLine("• M${meta.number} (${meta.nameFr}) : ${figureLabel(f, notationModel)} — ${f.quality.labelFr}, ${f.movement.labelFr} (${f.element.labelFr}). ${figureSummaryFr(f)}")
            }
            appendLine()

            appendLine("2. Dynamique des Filles (M5–M8), Nièces (M9–M12) et passations")
            appendLine("• Filles : ${(4..7).joinToString(" · ") { "M${it + 1} ${figureLabel(houses[it], notationModel)}" }}")
            appendLine("• Nièces : ${(8..11).joinToString(" · ") { "M${it + 1} ${figureLabel(houses[it], notationModel)}" }}")
            if (recurring.isEmpty()) {
                appendLine("• Passations : aucune répétition majeure — les forces évoluent de manière dispersée.")
            } else {
                val passationStr = recurring.take(4).joinToString(" ; ") { (id, count) ->
                    val f = GeomancyEngine.figureById(id)
                    val positions = houses.indices.filter { houses[it].id == id }.joinToString("+") { "M${it + 1}" }
                    "${figureLabel(f, notationModel)} ×$count [$positions]"
                }
                appendLine("• Passations notables : $passationStr")
            }
            appendLine()

            appendLine("3. Sentence de la Cour (Témoins, Juge & Conclave)")
            appendLine("• Témoin droit M13 (passé / demandeur) : ${figureLabel(m13, notationModel)} (${m13.quality.labelFr}).")
            appendLine("• Témoin gauche M14 (futur / issue adverse ou alliée) : ${figureLabel(m14, notationModel)} (${m14.quality.labelFr}).")
            appendLine(
                "• Juge M15 : ${figureLabel(m15, notationModel)} — ${m15.dotCount} points " +
                    "(${if (isParityEven) "parité paire conforme à la règle classique" else "parité impaire : résultat d'étude à reconsidérer"}). " +
                    "Orientation : ${m15.quality.labelFr}, ${m15.movement.labelFr}."
            )
            appendLine("• Conclave M16 (M15 + M1) : ${figureLabel(m16, notationModel)} — ${figureSummaryFr(m16)}")
            appendLine()

            appendLine("4. Équilibre élémentaire & synthèse")
            appendLine(
                "Feu : ${counts[GeomanticElement.FEU]} · Air : ${counts[GeomanticElement.AIR]} · " +
                    "Eau : ${counts[GeomanticElement.EAU]} · Terre : ${counts[GeomanticElement.TERRE]}."
            )
            appendLine("• Tempérament dominant : ${dominant.labelFr} (rythme estimé : $timingLabel). Élément le plus discret : ${weakest.labelFr}.")
            val positiveScore = listOf(m1, m13, m14, m15, m16).count {
                it.quality.labelFr.contains("Favorable", ignoreCase = true) ||
                    it.quality.labelFr.contains("Bénéfique", ignoreCase = true) ||
                    it.quality.labelFr.contains("Fort", ignoreCase = true)
            }
            val verdict = when {
                positiveScore >= 4 -> "Tendance nettement favorable : la conjonction des figures maîtresses soutient l'initiative."
                positiveScore >= 2 -> "Tendance nuancée : le résultat dépend de la constance, de la clarté des intentions et du bon moment."
                else -> "Tendance exigeant prudence et patience : évitez la précipitation et consolidez vos appuis avant d'agir."
            }
            appendLine("• Synthèse : $verdict")
            appendLine()

            val expert = ExpertAnalysisEngine.analyzeCast(houses, notationModel)
            appendLine(ExpertAnalysisEngine.formatExpertSection(expert, notationModel))
            appendLine()

            if (excerpts.isNotEmpty()) {
                appendLine("Références puisées dans vos manuscrits :")
                excerpts.forEachIndexed { idx, ex ->
                    appendLine("${idx + 1}. ${ex.citation.shortBadge} — ${ex.snippet}")
                }
                appendLine()
            }

            appendLine("5. Recommandation spirituelle sobre")
            append("Pour équilibrer la discrétion de l'élément ${weakest.labelFr}, privilégiez la mesure, l'aumône discrète et le Zikr ${daySpec.divineNameFr} (${daySpec.divineNameAr}, lettre ${daySpec.fawatihLetter} — ${daySpec.dayFr}).")
        }

        return OfflineDivinationResponse(text = text.trim(), citations = citations)
    }

    /**
     * Produces a complete Master Geomancer reading offline for the Oracle screen,
     * covering M1 heart seat, Taskīn rest matches, Ḍamīr revelation, Duel verdict, and corpus excerpts.
     */
    fun consultOracleMaster(
        oracleResult: OracleConsultationResult,
        consultantName: String,
        silentIntention: String,
        notationModel: NotationModel,
        index: CourseKnowledgeIndex
    ): OfflineDivinationResponse {
        val houses = oracleResult.houses
        val taskin = oracleResult.selectedTaskin
        val m1 = houses[0]
        val m15 = houses[14]
        val m16 = houses[15]
        val damir = oracleResult.primaryDamir
        val duel = oracleResult.duelAnalysis

        val searchQuery = "${taskin.nameFr} ${damir.houseMeta.nameFr} ${figureLabel(m1, notationModel)} ${figureLabel(damir.figure, notationModel)} $silentIntention"
        val excerpts = index.search(
            query = searchQuery,
            topK = 4,
            preferredManuscripts = setOf(
                ManuscriptId.BULUGH,
                ManuscriptId.FALK,
                ManuscriptId.KASSIBO,
                ManuscriptId.MADAAN,
                ManuscriptId.QAWL_JAMI
            ),
            notationModel = notationModel
        )
        val citations = excerpts.map { it.citation }

        val counts = GeomanticElement.entries.associateWith { elem -> houses.count { it.element == elem } }
        val weakest = counts.minByOrNull { it.value }?.key ?: GeomanticElement.EAU
        val daySpec = daySpecForElement(weakest)
        val greeting = if (consultantName.isNotBlank()) "Mon cher $consultantName," else "Assieds-toi calmement devant le sable,"

        val text = buildString {
            appendLine("$greeting voici ce que révèlent le ${taskin.nameFr} et les manuscrits (analyse hors-ligne).")
            appendLine()

            appendLine("1. Ce que montre ta présence (M1 & siège du cœur)")
            appendLine(
                "En Maison 1 s'est inscrite ${figureLabel(m1, notationModel)} (${m1.quality.labelFr}, ${m1.movement.labelFr}). " +
                    "Dans le ${taskin.nameFr}, son siège naturel se porte vers M${oracleResult.consultantHeartHouseInTaskin} " +
                    "(${GeomancyEngine.housesMeta[oracleResult.consultantHeartHouseInTaskin - 1].nameFr}) : c'est là que ton esprit place aujourd'hui son principal souci."
            )
            appendLine()

            appendLine("2. Révélation du Ḍamīr (la question secrète)")
            appendLine(
                "Par convergence, ton Ḍamīr désigne M${damir.houseNumber} (${damir.houseMeta.nameFr} / ${damir.aliKaitinaLabel}) " +
                    "portée par ${figureLabel(damir.figure, notationModel)}."
            )
            if (damir.reasonsFr.isNotEmpty()) {
                appendLine("Preuves convergentes : ${damir.reasonsFr.joinToString(" ; ")}.")
            }
            if (silentIntention.isNotBlank()) {
                appendLine("Comparaison avec ton intention exprimée (« $silentIntention ») : le sable met l'accent sur le domaine de M${damir.houseNumber}.")
            }
            appendLine()

            appendLine("3. Lecture propre au ${taskin.nameFr}")
            appendLine("Règle : ${taskin.ruleSummaryFr}")
            if (oracleResult.restMatchesInTaskin.isEmpty()) {
                appendLine("Aucune figure ne repose chez elle dans ce Taskīn : la situation reste en mouvement et appelle vigilance.")
            } else {
                val rests = oracleResult.restMatchesInTaskin.joinToString(", ") {
                    "M${it.houseNumber} (${figureLabel(it.figure, notationModel)})"
                }
                appendLine("Figures au repos (ancrage fort) : $rests.")
            }
            appendLine("Indice spécifique : ${oracleResult.taskinSpecificMetricLabelFr}")
            appendLine()

            if (duel != null) {
                appendLine("4. Arbitrage du Duel (${duel.camp1Name} vs ${duel.camp2Name})")
                appendLine("Verdict convergent : ${duel.consensusVictor.labelFr} (${duel.certaintyPercentage}% de convergence).")
                appendLine("Équilibre : M1/M10 pour ${duel.camp1Name} face à M7/M4 pour ${duel.camp2Name}, tranché par la Cour M13–M16.")
                appendLine()
            } else {
                appendLine("4. Verdict de la Cour (M13–M16)")
                appendLine(
                    "Les Témoins M13 (${figureLabel(houses[12], notationModel)}) et M14 (${figureLabel(houses[13], notationModel)}) " +
                        "confient la sentence au Juge M15 ${figureLabel(m15, notationModel)} (${m15.quality.labelFr}). " +
                        "Le Conclave M16 ${figureLabel(m16, notationModel)} scelle l'aboutissement : ${figureSummaryFr(m16)}"
                )
                appendLine()
            }

            val expert = ExpertAnalysisEngine.analyzeCast(houses, notationModel)
            appendLine(ExpertAnalysisEngine.formatExpertSection(expert, notationModel))
            appendLine()

            if (excerpts.isNotEmpty()) {
                appendLine("Appui des manuscrits consultés hors-ligne :")
                excerpts.forEachIndexed { idx, ex ->
                    appendLine("${idx + 1}. ${ex.citation.shortBadge} — ${ex.snippet}")
                }
                appendLine()
            }

            appendLine("5. Prescription du Maître")
            append("Avance avec droiture sans précipitation. Pour fortifier l'élément le plus discret (${weakest.labelFr}), récite sobrement ${daySpec.divineNameFr} (${daySpec.divineNameAr}) le ${daySpec.dayFr} et garde mesure dans tes paroles.")
        }

        return OfflineDivinationResponse(text = text.trim(), citations = citations)
    }

    /**
     * Generates a mathematically perfect Khatam magic square offline using
     * canonical base matrices (`base[i] + k`) and grounds its guidance in `khatam.json`.
     */
    fun generateOfflineKhatamSquare(
        intent: String,
        sacredName: String,
        order: KhatamOrder,
        daySpec: FawatihDaySpec,
        userAbjadHint: Int,
        index: CourseKnowledgeIndex
    ): Pair<KhatamSquareResult, List<KnowledgeCitation>> {
        val n = order.size
        val base = BASE_SQUARES[n] ?: BASE_SQUARES.getValue(3)
        val divineAbjad = AbjadCalculator.compute(daySpec.divineNameAr)
        val abjadTotal = when {
            userAbjadHint > 0 -> userAbjadHint
            divineAbjad > 0 -> divineAbjad
            else -> order.baseSum
        }
        val k = ((abjadTotal - order.baseSum) / n).coerceAtLeast(1)
        val cells = base.map { it + k }
        val magicConstant = order.baseSum + n * k
        val dayIdx = khatamWeekSpecs.indexOfFirst { it.dayFr == daySpec.dayFr }.coerceAtLeast(0)
        val (verseAr, verseFr) = FATIHAT_VERSES[dayIdx]

        val excerpts = index.search(
            query = "khatam fawatih ${daySpec.dayFr} $intent ${order.labelFr}",
            topK = 3,
            preferredManuscripts = setOf(ManuscriptId.KHATAM, ManuscriptId.KITAB_196, ManuscriptId.BULUGH),
            notationModel = NotationModel.SAHEL
        )
        val citations = excerpts.map { it.citation }
        val sourceLine = if (citations.isNotEmpty()) {
            "Sources hors-ligne : ${citations.joinToString(", ") { it.shortBadge }}."
        } else {
            "Méthode canonique des Awfāq (${order.labelFr}, base ${order.baseSum} + décalage k=$k)."
        }

        val result = KhatamSquareResult(
            titleFr = "Wafq ${order.labelFr} — ${daySpec.dayFr} (${daySpec.fawatihLetter})",
            titleAr = "وفق ${order.labelAr} — ${daySpec.divineNameAr}",
            intent = intent,
            divineNameAr = daySpec.divineNameAr,
            divineNameTranslit = daySpec.divineNameFr,
            fawatihLetterAr = daySpec.fawatihLetter,
            abjadTotal = abjadTotal,
            magicConstant = magicConstant,
            gridSize = n,
            cells = cells,
            sacredVerseAr = verseAr,
            sacredVerseFr = verseFr,
            recommendedDay = "${daySpec.dayFr} (${daySpec.dayAr})",
            recommendedTime = "Après la prière de Fajr ou avant le coucher",
            recommendedZikrCount = 100,
            incenseNote = "Lubān (oliban) ou bois d'aloès léger (selon Khatam Souleyman p. 4).",
            ritualInstructions = "Écrire de droite à gauche sur une feuille blanche sans lignes avec une intention pure (niyya). Choisir une seule pratique : port sur soi, fumigation douce ou lavage (mā’).",
            spiritualCommentary = "Carré parfait généré hors-ligne : chaque ligne, chaque colonne et les deux diagonales totalisent exactement $magicConstant (${order.baseSum} + $n×$k). $sourceLine" +
                if (sacredName.isNotBlank()) " Personnalisé sur la valeur Abjad de « $sacredName » ($abjadTotal)." else ""
        )
        return result to citations
    }

    private fun preferredManuscriptsFor(question: String, persona: String): Set<ManuscriptId> {
        val norm = CourseKnowledgeIndex.normalizeText("$question $persona")
        val set = mutableSetOf<ManuscriptId>()
        if (listOf("khatam", "wafq", "awfaq", "sceau", "salomon", "fawatih", "fatiha", "zikr").any { it in norm }) {
            set.add(ManuscriptId.KHATAM)
            set.add(ManuscriptId.KITAB_196)
        }
        if (listOf("damir", "cache", "khabia", "bazdah", "jawdala").any { it in norm }) {
            set.add(ManuscriptId.BULUGH)
            set.add(ManuscriptId.FALK)
        }
        if (listOf("sahel", "africain", "kassibo", "bambara", "sedjou", "adama", "tontigui", "kalalaw", "solomana").any { it in norm }) {
            set.add(ManuscriptId.KASSIBO)
            set.add(ManuscriptId.HEBERT)
        }
        if (listOf("madaan", "zinati", "lucknow").any { it in norm }) set.add(ManuscriptId.MADAAN)
        if (listOf("qawl", "sas").any { it in norm }) set.add(ManuscriptId.QAWL_JAMI)
        if (listOf("vol", "voleur", "sariq", "buni", "manba").any { it in norm }) {
            set.add(ManuscriptId.MANBA_USUL)
            set.add(ManuscriptId.BULUGH)
        }
        if (listOf("amali", "lahoria", "mujanni").any { it in norm }) set.add(ManuscriptId.AMALI_RAML)
        if (set.isEmpty()) {
            set.addAll(listOf(ManuscriptId.BULUGH, ManuscriptId.MADAAN, ManuscriptId.KASSIBO, ManuscriptId.KHATAM, ManuscriptId.MANBA_USUL))
        }
        return set
    }

    private fun detectMentionedFigures(normalizedQuery: String): List<GeomanticFigure> {
        val tokens = CourseKnowledgeIndex.tokenize(normalizedQuery).toSet()
        return GeomancyEngine.allFigures.filter { fig ->
            val keys = buildSet {
                addAll(CourseKnowledgeIndex.tokenize(CourseKnowledgeIndex.normalizeText(fig.canonicalName)))
                addAll(CourseKnowledgeIndex.tokenize(CourseKnowledgeIndex.normalizeText(fig.tradName)))
                addAll(CourseKnowledgeIndex.tokenize(CourseKnowledgeIndex.normalizeText(fig.nameFr)))
                fig.aliases.forEach { addAll(CourseKnowledgeIndex.tokenize(CourseKnowledgeIndex.normalizeText(it))) }
            }
            keys.any { it.length >= 3 && it in tokens } || normalizedQuery.contains(fig.binaryCode)
        }
    }

    private fun suggestDaySpec(normalizedQuery: String): FawatihDaySpec = when {
        listOf("protection", "ennemi", "purif", "malefice").any { it in normalizedQuery } -> khatamWeekSpecs[6] // Samedi
        listOf("ouverture", "chance", "depart", "voyage").any { it in normalizedQuery } -> khatamWeekSpecs[0] // Dimanche
        listOf("force", "desenvout", "paix").any { it in normalizedQuery } -> khatamWeekSpecs[1] // Lundi
        listOf("rizq", "commerce", "argent", "prosper").any { it in normalizedQuery } -> khatamWeekSpecs[2] // Mardi
        listOf("stabil", "etude", "examen", "reussite").any { it in normalizedQuery } -> khatamWeekSpecs[3] // Mercredi
        listOf("guidan", "clarte", "sagesse", "verite").any { it in normalizedQuery } -> khatamWeekSpecs[4] // Jeudi
        listOf("secret", "savoir", "faveur", "amour", "mariage").any { it in normalizedQuery } -> khatamWeekSpecs[5] // Vendredi
        else -> khatamWeekSpecs[0]
    }

    private fun daySpecForElement(element: GeomanticElement): FawatihDaySpec = when (element) {
        GeomanticElement.FEU -> khatamWeekSpecs[0] // Soleil
        GeomanticElement.AIR -> khatamWeekSpecs[3] // Mercure
        GeomanticElement.EAU -> khatamWeekSpecs[1] // Lune
        GeomanticElement.TERRE -> khatamWeekSpecs[6] // Saturne
    }
}
