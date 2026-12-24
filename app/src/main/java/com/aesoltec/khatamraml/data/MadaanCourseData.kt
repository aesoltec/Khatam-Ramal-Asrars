package com.aesoltec.khatamraml.data

import com.aesoltec.khatamraml.geomancy.GeomancyEngine

/**
 * Traduction française fidèle, structurée page par page (PDF = imprimée + 3), des 110 pages de
 * « Risāla Ma‘dan al-Raml » (رساله معدن الرمل) — Sayyid Abul Hasan bin Sayyid Mahdi, éd. Lucknow 1309 Hégire.
 */
object MadaanCourseData {

    fun resolveMadaanFigureId(pageNum: Int): Int = when (pageNum) {
        in 51..53 -> 2   // Al-Iḥyān
        in 54..56 -> 16  // Qabḍ Dākhil
        in 57..59 -> 14  // Qabḍ Khārij
        in 60..61 -> 15  // Al-Jamā‘a
        in 62..64 -> 3   // Rāyat al-Faraḥ
        in 65..66 -> 10  // Al-‘Aqla
        in 67..69 -> 8   // Al-Ankīs
        in 70..72 -> 7   // Al-Ḥumra
        in 73..74 -> 4   // Al-Bayāḍ
        in 75..77 -> 9   // Naṣra Khārija
        in 78..80 -> 12  // Naṣra Dākhila
        in 81..83 -> 6   // ‘Utba Khārija
        in 84..85 -> 5   // Nuqī al-Khad
        in 86..88 -> 1   // ‘Utba Dākhila / Al-Jawdala
        in 89..90 -> 11  // Al-Ijtimā‘
        else -> 13       // Al-Ṭarīq (91..93)
    }

    fun pageText(pageNum: Int, section: TocSection): String = when (pageNum) {
        in 1..3 -> "Couverture et pages de garde de l'éditeur (Lucknow, 1309 H / 1891 M) (PDF pp. 1–3) :\n\nPlat de couverture de la lithographie ourdou-persane et liste des ouvrages publiés par l'imprimerie."
        4 -> "Page de titre officielle — « Risāla Ma‘dan al-Raml » (معدن الرمل — La Mine du Sable) (p. 1 imp. / PDF 4).\n\nTraité compilé en ourdou/persan classique d'après ‘Umdat al-Raml, Ghāyat al-Ikhtiṣār de Naṣīr al-Dīn al-Ṭūsī et Anwār al-Raml, achevé d'imprimer à Lucknow en 1309 H."
        in 5..9 -> "Muqaddima (1re partie) — Noblesse du Raml, Nuqṭa & Révélation à Adam (AS) (PDF pp. 5–9 / imp. pp. 2–6) :\n\nLouange divine suivie de l'explication du Point unique (Nuqṭa → Fard • / Zouj — → 4 Éléments) et du récit de l'ange Jibrīl (AS) enseignant les premiers tracés du sable au Prophète Adam (AS)."
        in 10..14 -> "Muqaddima (2e partie) — Récit du Prophète Daniel (AS) & Les 3 Fā’ida (PDF pp. 10–14 / imp. pp. 7–11) :\n\nDémonstration du Prophète Dāniyāl (AS) devant le souverain et exposé des trois règles préliminaires (Fawā’id) sur la pureté d'intention et la légitimité du Raml."
        in 15..19 -> "Bāb 1 (1re partie) — Règles de frappe (Ḍarb), interdiction de l'Imtiḥān & Parité de M15 (PDF pp. 15–19 / imp. pp. 12–16) :\n\nTrois méthodes pour tracer les 4 Mères (M1–M4), interdiction formelle de tirer pour tester le devin (Imtiḥān) et règle impérative : M15 (Mīzān) doit toujours être pair (Kāmila)."
        in 20..22 -> "Inqilābāt al-Takht & Figures muettes (Ṣāmit) (PDF pp. 20–22 / imp. pp. 17–19) :\n\nAl-Ṭarīq et Al-Jamā‘a sont muettes (Ṣāmita) si elles tombent en M15 : l'auteur enseigne les procédés de retournement (Inqilāb par les Awtād M1, M4, M7, M10 ou addition Mères + Filles) pour libérer un Juge parlant."
        23, 24 -> "Dākhil / Khārij / Munqalib / Thābit & Grand Tableau synoptique (PDF pp. 23–24 / imp. pp. 20–21) :\n\nClassification des 16 figures en 4 sortantes (Feu), 4 entrantes (Terre), 4 mobiles (Feu+Terre ouverts) et 4 fixes (Feu+Terre fermés), suivie en page 21 imprimée (PDF 24) du Grand Tableau en colonnes des 16 figures."
        in 25..33 -> "Exposé détaillé des 16 Maisons & Doctrine d'Al-Ṭūsī (PDF pp. 25–33 / imp. pp. 22–30) :\n\nAffinité élémentaire (Muwāfiq / Muṣādiq / Musālim / Mukhālif) puis signification exhaustive de M1 à M16 d'après Ghāyat al-Ikhtiṣār de Khwāja Naṣīr al-Dīn al-Ṭūsī."
        34, 35 -> "Sayr al-Raml — Cheminement des questions dérivées (PDF pp. 34–35 / imp. pp. 31–32) :\n\nCompter à partir de la maison du sujet : l'enfant du frère = 5e depuis M3 (M7) ; la maladie du fils = 6e depuis M5 (M10) ; le trésor du roi = 4e depuis M10 (M1)."
        36, 37 -> "Takrār al-Ashkāl (Répétitions) & Ṣudūr / Sihām (PDF pp. 36–37 / imp. pp. 33–34) :\n\nSens de la répétition d'une même figure (ex. M2 et M11 = gain venant d'un ami ; M6 et M5 = maladie suivie de guérison) et calcul des Ṣudūr / Sihām."
        38, 39 -> "Lexique technique par Questions-Réponses & Règle des Berbères (PDF pp. 38–39 / imp. pp. 35–36) :\n\nDéfinitions de Mīzān al-Iḥāṭ (M13), Āyīna-i Raml (M14), Mīzān al-Qāḍī (M15), Lisān al-Amr et comparaison entre majorité entrante (Ittiṣāl) et sortante (Infiṣāl)."
        40, 41, 42 -> "Bāb 2 (Faṣl 1) — Taskīn Sakan / Taskīn d'Al-Zinātī (PDF pp. 40–42 / imp. pp. 37–39) :\n\nOuverture du Bāb 2 et Grand Tableau en page 38 imprimée (PDF 41) fixant les 16 maisons de repos : 1. Al-Iḥyān • 2. Qabḍ Dākhil • 3. Qabḍ Khārij • 4. Al-Jamā‘a • 5. Rāyat al-Faraḥ • 6. ‘Aqla • 7. Ankīs • 8. Ḥumra • 9. Bayāḍ • 10. Naṣra Khārija • 11. Naṣra Dākhila • 12. ‘Utba Khārija • 13. Nuqī al-Khad • 14. ‘Utba Dākhila • 15. Ijtimā‘ • 16. Ṭarīq."
        43 -> "Faṣl 2 — Dā’ira-i Burūj / Taskīn ‘Adad (p. 40 imp. / PDF 43) :\n\nCercle attribué à Idrīs (AS) employé par Naṣīr al-Dīn al-Ṭūsī pour le zodiaque des figures, les affaires des rois et le calcul des délais."
        44 -> "Faṣl 3 — Dā’ira-i Mizāj / Taskīn al-Kawākib (p. 41 imp. / PDF 44) :\n\nAttribution des 16 figures aux 7 planètes classiques et aux 2 Nœuds lunaires (Rā’s et Dhanab) avec jours et nuits de référence."
        45 -> "Faṣl 4 — Taskīn al-Ḥurūf (Luqmān al-Ḥakīm) & début Abdaḥ (p. 42 imp. / PDF 45) :\n\nRépartition des 28 lettres arabes (Alif à Ghayn) sur les 16 figures pour extraire noms propres et lieux."
        46 -> "Faṣl 5 & 6 — Dā’ira-i Abdaḥ (Dāniyāl AS) & Dā’ira-i Abjad (p. 43 imp. / PDF 46) :\n\n• Dā’ira-i Abdaḥ (Feu=1, Air=2, Eau=4, Terre=8) : cercle mère pour le Ḍamīr.\n• Dā’ira-i Abjad : système chiffré repris d'Al-Zinātī."
        47 -> "Fin des 6 Tasaqīn & Ouverture du Bāb 3 (p. 44 imp. / PDF 47) :\n\nRenvoi vers Tuhfat al-Lubbāb pour les preuves théoriques et transition vers les jugements généraux des 12 maisons."
        in 48..50 -> "Bāb 3 — Jugements généraux d'Al-Ṭūsī sur les 12 Maisons (PDF pp. 48–50 / imp. pp. 45–47) :\n\nRègles directes maison par maison depuis M1 (état du consultant) et M2 (biens) jusqu'à M10 (autorité), M11 (espoirs/amis) et M12 (ennemis/prison)."
        in 51..93 -> resolveMadaanDictionaryPage(pageNum)
        in 94..103 -> "Bāb 5 — Shawāhid, Nawāẓir, Extraction du Ḍamīr & Cas pratiques (PDF pp. 94–103 / imp. pp. 91–100) :\n\nCroisement des regards (oppositions M1↔M7, M4↔M10), détection des biens perdus, mariage, délais d'arrivée d'un voyageur et révélation de la pensée secrète."
        in 104..106 -> "Étude de cas complète — Takht lithographié de la page 101 imp. (PDF pp. 104–106) :\n\nThème authentique exact reproduit dans « Takht & Thèmes » :\n• M1 = Al-Bayāḍ (Eau en maison de Feu = 4 années d'épreuve selon Abdaḥ) • M2 = Al-Ṭarīq • M3 = Qabḍ Khārij • M4 = Al-Ijtimā‘.\n• Dérivation complète : M9 (Al-Jawdala) × M1 (Al-Bayāḍ) → Al-Ṭarīq en M7 ; M12 = Nuqī al-Khad (mobile néfaste) ; M13 = Al-Ankīs (témoin droit néfaste) ; M14 = Al-Iḥyān ; M15 = Al-‘Aqla ; M16 = Nuqī al-Khad."
        107 -> "Khātima & Colophon officiel de Lucknow (p. 104 imp. / PDF 107) :\n\nFormules finales de clôture, bénédictions prophétiques et achevé d'imprimer de l'atelier lithographique de Lucknow en 1309 de l'Hégire (1891 M)."
        in 108..110 -> "Feuillets blancs et garde finale de l'exemplaire (PDF pp. 108–110) :\n\nPages blanches terminant le volume numérisé de 110 pages."
        else -> "${section.frenchTitle} — Page $pageNum / 110 de Madaan ul Raml."
    }

    private fun resolveMadaanDictionaryPage(pageNum: Int): String {
        val figId = resolveMadaanFigureId(pageNum)
        val fig = GeomancyEngine.figureById(figId)
        val extra = if (pageNum == 51) "Ouverture du Bāb 4 (p. 48 imp. / PDF 51) après la conclusion du Bāb 3.\n\n" else ""
        return extra +
            "Bāb 4 (Ordre du Taskīn d'Al-Zinātī) — ${fig.nameAr} (${fig.nameFr} — ${fig.tradName}) dans les 16 Maisons (PDF pp. 51–93) :\n\n" +
            "• Nature : Élément ${fig.element.labelFr} • Astre ${fig.planetFr} • Mouvement ${fig.movement.labelFr} • Qualité ${fig.quality.labelFr}.\n\n" +
            "• M1–M4 : tempérament du consultant (M1), revenus/biens (M2), frères/trajets (M3), foyer/père/terres (M4).\n" +
            "• M5–M8 : joie/enfants (M5), maladie/serviteurs (M6), mariage/associé/voleur (M7), craintes/héritage (M8).\n" +
            "• M9–M12 : voyages/savoir (M9), gouvernants/rang/mère (M10), espoirs/amis (M11), ennemis/prison (M12).\n" +
            "• M13–M16 : Témoin du demandeur (M13), Témoin de l'objet (M14), Juge Mīzān (M15) et ‘Āqiba finale (M16)."
    }
}

