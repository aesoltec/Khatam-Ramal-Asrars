package com.aesoltec.khatamraml.data.db

import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.NotationModel
import com.aesoltec.khatamraml.geomancy.WestAfricanFigureNames

/**
 * Generates authentic initial flashcards from the 16 canonical figures,
 * 16 houses, Taskins, and classical Damir / Raml rules.
 */
object FlashcardSeeds {

    fun defaultDeck(notationModel: NotationModel = NotationModel.SAHEL): List<FlashcardEntity> {
        val cards = mutableListOf<FlashcardEntity>()

        // 1. All 16 figures: West African / binary / classical matching
        for (fig in GeomancyEngine.allFigures) {
            val primaryName = if (notationModel == NotationModel.SAHEL) {
                WestAfricanFigureNames.nameForId(fig.id)
            } else {
                fig.nameFr
            }
            val arabName = fig.nameAr
            cards.add(
                FlashcardEntity(
                    id = "fig_code_${fig.id}",
                    category = "FIGURE",
                    prompt = "Quelle figure correspond au code binaire ${fig.binaryCode} (ordre haut→bas : 1 = point, 2 = deux points) ?",
                    answer = "$primaryName ($arabName — ${fig.nameFr})\nÉlément : ${fig.element.labelFr} • Qualité : ${fig.quality.labelFr}\nPoints : ${fig.dotCount} (${if (fig.dotCount % 2 == 0) "Paire" else "Impaire"})",
                    sourceRef = "Kassibo p. 10 (imp. 549) & Al-Falk p. 27"
                )
            )
            cards.add(
                FlashcardEntity(
                    id = "fig_opp_${fig.id}",
                    category = "FIGURE",
                    prompt = "Quel est l’opposé (Ḍidd / العكس) de la figure $primaryName (${fig.binaryCode}) ?",
                    answer = run {
                        val opp = GeomancyEngine.oppositeFigure(fig)
                        val oppName = if (notationModel == NotationModel.SAHEL) {
                            WestAfricanFigureNames.nameForId(opp.id)
                        } else {
                            opp.nameFr
                        }
                        "$oppName (${opp.nameAr} — ${opp.binaryCode})\nOpposition par retournement/inversion selon Bulūgh Bāb 15–16."
                    },
                    sourceRef = "Bulūgh al-Amal p. 24–27 (Al-Aḍdād)"
                )
            )
        }

        // 2. Key houses M1..M16
        val housePrompts = listOf(
            1 to "La Maison 1 (Al-Ṭāli‘) gouverne le consultant, son corps, son âme et l’élan initial de la question.",
            2 to "La Maison 2 (Al-Māl) gouverne l’argent, les biens mobiliers, la subsistance (Rizq) et le gain matériel.",
            4 to "La Maison 4 (Al-‘Āqiba / Al-Ab) représente le foyer, la terre, l’héritage, la fin cachée des choses et le père.",
            7 to "La Maison 7 (Al-Sābi‘) représente le conjoint, l’associé, l’adversaire, le voleur recherché et le contrat.",
            10 to "La Maison 10 (Al-Sulṭān) représente l’honneur, l’autorité, la mère, le métier, l’issue publique et le pouvoir.",
            12 to "La Maison 12 (Al-A‘dā’) représente les ennemis cachés, les épreuves, la prison, les dettes et le sacrifice.",
            13 to "La Maison 13 (Shāhid al-Sā’il) est le Témoin droit (passé / état du consultant), né de M9 + M10.",
            14 to "La Maison 14 (Shāhid al-Mas’ūl) est le Témoin gauche (futur / état de la chose demandée), né de M11 + M12.",
            15 to "La Maison 15 (Al-Qāḍī) est le Juge suprême, né de M13 + M14. Sa somme de points est toujours paire dans un thème canonique.",
            16 to "La Maison 16 (Al-‘Āqiba / Mīzān) est le Conclave / Juge du Juge, né de M15 + M1."
        )
        for ((num, ans) in housePrompts) {
            val meta = GeomancyEngine.housesMeta[num - 1]
            cards.add(
                FlashcardEntity(
                    id = "house_$num",
                    category = "HOUSE",
                    prompt = "Quel est le rôle divinatoire de la Maison M$num (${meta.nameAr}) ?",
                    answer = "${meta.nameFr}\n$ans",
                    sourceRef = "Madaan ul Raml p. 25–39 & Aide à la Géomancie p. 7–9"
                )
            )
        }

        // 3. Classical rules (Damir, Taskin, Duel, Sarakas)
        cards.add(
            FlashcardEntity(
                id = "rule_damir_nutq",
                category = "DAMIR",
                prompt = "Dans un thème canonique en 8/4/2/2, pourquoi le Juge (M15) possède-t-il toujours un nombre pair de points ?",
                answer = "Parce que chaque figure résulte d’une addition modulo 2 (XOR) : M15 = M13 ⊕ M14 = M1 ⊕ M2 ⊕ M3 ⊕ M4 ⊕ M5 ⊕ M6 ⊕ M7 ⊕ M8, et la somme de parités des 4 Mères et 4 Filles (transposées des Mères) s’annule toujours modulo 2.",
                sourceRef = "Hébert (1961) p. 59–74 & Bulūgh p. 8"
            )
        )
        cards.add(
            FlashcardEntity(
                id = "rule_taskin_zinati",
                category = "TASKIN",
                prompt = "Citez les quatre premières figures du Taskīn d’Al-Zinātī et leurs noms ouest-africains confirmés.",
                answer = "1. Al-Jawdala / Sedjou (2212)\n2. Al-Aḥyān / Adama (1222)\n3. Rāyat al-Faraḥ / Malidjou (2111)\n4. Al-Bayāḍ / Bayaro (2212) — selon le tableau d’Al-Zinātī / Kassibo p. 9 (imp. 548).",
                sourceRef = "Kassibo p. 9 & Madaan p. 41"
            )
        )
        cards.add(
            FlashcardEntity(
                id = "rule_duel_camps",
                category = "TASKIN",
                prompt = "Dans la méthode classique de Duel / Confrontation (Al-Khuṣūma), quelles maisons forment le Camp 1 (Demandeur) et le Camp 2 (Adversaire) ?",
                answer = "Camp 1 (M1, M10, M11, M13) : l’attaquant, son autorité, son espoir et son témoin.\nCamp 2 (M7, M4, M5, M14) : l’adversaire, son appui, sa force et son témoin.",
                sourceRef = "Bulūgh al-Amal p. 97–98 & Al-Falk p. 148–170"
            )
        )
        cards.add(
            FlashcardEntity(
                id = "rule_manba_p170",
                category = "DAMIR",
                prompt = "Selon Manba‘ Uṣūl al-Ḥikmah (p. 170), comment trancher le sexe du voleur lorsque Lomara (Al-Ḥumra) ou Bayaro (Al-Bayāḍ) sort en M7 ?",
                answer = "On examine toutes les figures du Takht : majorité masculine → homme ; majorité féminine → femme. Pour Bayaro, en cas d’égalité exacte, on juge que c’est un homme.",
                sourceRef = "Manba‘ Uṣūl al-Ḥikmah p. 170 (Imam al-Būnī)"
            )
        )
        cards.add(
            FlashcardEntity(
                id = "rule_sahel_confirmed",
                category = "FIGURE",
                prompt = "Quelles sont les équivalences ouest-africaines exactes des codes 1211, 1122 et 1221 ?",
                answer = "• 1211 (Naqī al-Khadd) = Tontigui\n• 1122 (Nuṣra Khārija) = Kalalaw\n• 1221 (‘Uqla) = Solomana",
                sourceRef = "Validation utilisateur & Kassibo p. 10"
            )
        )
        return cards
    }

    /**
     * Lightweight SM-2 spaced repetition update.
     * @param quality 0 = À revoir, 3 = Difficile, 4 = Bien, 5 = Facile
     */
    fun applyReview(card: FlashcardEntity, quality: Int, nowMs: Long = System.currentTimeMillis()): FlashcardEntity {
        val q = quality.coerceIn(0, 5)
        val dayMs = 86_400_000L
        return if (q < 3) {
            card.copy(
                repetitions = 0,
                intervalDays = 1,
                easeFactor = (card.easeFactor - 0.2f).coerceAtLeast(1.3f),
                lastReviewedMs = nowMs,
                nextReviewMs = nowMs + dayMs
            )
        } else {
            val newReps = card.repetitions + 1
            val newInterval = when (newReps) {
                1 -> 1
                2 -> 3
                else -> (card.intervalDays * card.easeFactor).toInt().coerceAtLeast(4)
            }
            val efDelta = 0.1f - (5 - q) * (0.08f + (5 - q) * 0.02f)
            card.copy(
                repetitions = newReps,
                intervalDays = newInterval,
                easeFactor = (card.easeFactor + efDelta).coerceAtLeast(1.3f),
                lastReviewedMs = nowMs,
                nextReviewMs = nowMs + newInterval * dayMs
            )
        }
    }
}
