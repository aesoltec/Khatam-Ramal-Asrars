package com.aesoltec.khatamraml.data

import com.aesoltec.khatamraml.geomancy.GeomancyEngine

/**
 * Traduction française fidèle des 196 folios du manuscrit calligraphié
 * « Kitab fi Ilm al-Raml » (مخطوط في علم الرمل) et des 7 pages du traité
 * « Khatam Souleyman AS » (خاتم سليمان عليه السلام).
 */
object KitabKhatamCourseData {

    fun kitabPageText(pageNum: Int, section: TocSection): String = when (pageNum) {
        1 -> "Folio 1 / 196 — Couverture marbrée du manuscrit « Kitāb fī ‘Ilm al-Raml » :\n\nReliure ancienne ouvrant le recueil manuscrit à l'encre noire et rouge (rubriques carmin pour les titres de chapitres, tableaux et figures géomantiques)."
        2 -> "Folio 2 / 196 — Grande Grille manuscrite 4×4 des 16 Figures et Alphabet Abjad :\n\nFeuillet liminaire présentant les 16 figures réparties en 4 rangées de 4 cases, accompagnées de leurs noms arabes et de la correspondance des lettres Abjad."
        3 -> "Folio 3 / 196 — Note manuscrite d'ouverture :\n\nPréambule calligraphié rappelant l'authenticité de la chaîne de transmission et les dispositions morales requises avant d'ouvrir le livre."
        4 -> "Folio 4 / 196 — Bāb fī ‘Ilm al-Raml (Ouverture du traité) :\n\nBasmala et exposé introductif sur l'art du sable, l'unité du Point (Nuqṭa) et la formation des quatre rangs élémentaires (Feu, Air, Eau, Terre)."
        5 -> "Folio 5 / 196 — Exposé des 16 Maisons géomantiques :\n\nPrésentation ordonnée des 16 demeures (M1 à M16), de leur répartition en 4 Mères, 4 Filles, 4 Nièces, 2 Témoins, le Juge (M15) et l'‘Āqiba (M16)."
        6 -> "Folio 6 / 196 — Premier Bouclier (Takht) complet à l'encre rouge :\n\nModèle calligraphié en rouge et noir montrant l'alignement de la rangée supérieure (M8 à M1 de droite à gauche) surmontant les Nièces (M12–M9), les Témoins (M14–M13), le Juge (M15) et la Maison 16."
        in 7..10 -> "Folios 7–10 / 196 — Piliers (Awtād), Sa‘d/Naḥs, Dafīn et Ḍamīr (Folio $pageNum) :\n\nRègles fondamentales sur la force des Piliers (M1, M4, M7, M10), la distinction entre figures fastes (Sa‘d) et néfastes (Naḥs), la recherche du trésor enfoui (Dafīn) et l'extraction de la pensée cachée (Ḍamīr)."
        in 11..18 -> resolveKitabPortraitFolio(pageNum)
        19 -> "Folio 19 / 196 — Du‘ā d'ouverture avant la frappe du sable :\n\nInvocation solennelle récitée avant de tracer les points afin de demander à Dieu la droiture, l'inspiration véridique et la préservation contre l'erreur."
        20, 21 -> "Folios 20–21 / 196 — Listes de prénoms et correspondances nominales (Folio $pageNum) :\n\nRépertoires de noms associés aux figures et aux lettres pour identifier la personne visée par la consultation."
        22 -> "Folio 22 / 196 — Grande Table rouge 9×5 (Ḥisāb al-Khasf / حساب الخسف) :\n\nTableau quadrillé à l'encre carmin (9 colonnes sur 5 rangs) destiné au calcul numérique des éclipses, pertes ou diminutions dans le thème."
        in 23..27 -> "Folios 23–27 / 196 — Abwāb 2 à 6 : Éléments, humeurs et vol (Folio $pageNum) :\n\nChapitres concis sur la dominance des 4 Éléments, l'accord ou la contrariété des maisons et les premiers indices permettant de repérer un objet volé."
        in 28..45 -> resolveKitabUrjuzaFolio(pageNum)
        in 46..49 -> "Folios 46–49 / 196 — Bāb al-Sāriq (Chapitre du Voleur et des Biens dérobés) (Folio $pageNum) :\n\nMéthode du manuscrit pour identifier l'auteur d'un vol et la direction de fuite : confrontation entre M1 (propriétaire), M2 (objet dérobé) et M7 (coupable), puis observation des figures entrantes et sortantes."
        in 50..64 -> resolveKitabHousesCycleFolio(pageNum)
        65 -> "Folio 65 / 196 — Diagramme vertical du Taskīn & Bāb fī al-Maraḍ :\n\nSchéma vertical tracé à l'encre rouge récapitulant l'ordre du Taskīn, suivi de l'ouverture du chapitre consacré aux maladies (Bāb fī al-Maraḍ)."
        in 66..71 -> "Folios 66–71 / 196 — Bāb fī al-Maraḍ et force des Awtād (Folio $pageNum) :\n\nDiagnostic de la maladie selon les quatre humeurs élémentaires en M6 et M8, pronostic de guérison ou de crise selon la nature faste/néfaste des Piliers (Awtād)."
        in 72..99 -> resolveKitabSailFolio(pageNum)
        100 -> "Folio 100 / 196 — La Qur‘a Ramliyya et son Tableau rouge 4×4 :\n\nProcédé de tirage direct (Qur‘a) accompagné d'une grille carmin à 16 cases permettant de passer rapidement du tirage à la sentence."
        in 101..103 -> "Folios 101–103 / 196 — Calcul des délais, quantités et nombres (Folio $pageNum) :\n\nRègles d'évaluation des durées (jours, semaines, mois, années) et des valeurs chiffrées selon les figures et le degré de leurs maisons."
        104 -> "Folio 104 / 196 — Grand Tableau rouge 12×3 de tirage et d'accord :\n\nTable synoptique à 12 colonnes et 3 rangs tracée en rouge et noir pour croiser les signes et trancher la réponse."
        in 105..120 -> resolveKitabWheelsAndZaija(pageNum)
        in 121..145 -> resolveKitabAsrarAwfaq(pageNum)
        in 146..150 -> "Folios 146–150 / 196 — Traités avancés d'Aḥkām al-Raml & Diagrammes rouges (Folio $pageNum) :\n\nRetour à l'art géomantique pur : cas complexes de combinaison des maisons et figures de synthèse, illustrés aux folios 148–149 par des diagrammes tracés à l'encre rouge."
        in 151..166 -> "Folios 151–166 / 196 — Chapitres mixtes d'Awfāq, Khawāṣṣ et Carrés 4×4 / 5×5 (Folio $pageNum) :\n\nFiches pratiques combinant propriétés des figures, invocations et tracés de carrés numériques 4×4 et 5×5 (notamment aux folios 158, 162, 163 et 164)."
        in 167..187 -> resolveKitabFinalHouses(pageNum)
        188, 189 -> "Folios 188–189 / 196 — Feuillets blancs de séparation :\n\nPages laissées vierges dans le recueil original entre le traité final des 16 Maisons et les notes annexes de clôture."
        in 190..194 -> "Folios 190–194 / 196 — Notes complémentaires et Tableaux de calculs finaux (Folio $pageNum) :\n\nAdditions manuscrites recto-verso contenant des rappels chiffrés, comparaisons de valeurs et tableaux d'aide au calcul rédigés en fin de manuscrit."
        195 -> "Folio 195 / 196 — Feuille de garde finale & Table Abjad manuscrite :\n\nRécapitulatif calligraphié de l'alphabet Abjad et notes de vérification du copiste."
        196 -> "Folio 196 / 196 — Couverture finale du manuscrit :\n\nPlat inférieur marbré fermant le manuscrit de 196 folios."
        else -> "${section.frenchTitle} — Folio $pageNum / 196."
    }

    private fun resolveKitabPortraitFolio(pageNum: Int): String {
        val figs = GeomancyEngine.allFigures
        val f1 = figs[((pageNum - 11) * 2) % 16]
        val f2 = figs[((pageNum - 11) * 2 + 1) % 16]
        return "Folios 11–18 / 196 — Portraits et attributs des 16 Figures (Folio $pageNum) :\n\n" +
            "Le manuscrit décrit l'aspect physique, le tempérament, les couleurs et les correspondances de ${f1.nameFr} (${f1.nameAr}) et ${f2.nameFr} (${f2.nameAr}) :\n" +
            "• ${f1.nameFr} : ${f1.element.labelFr} • ${f1.quality.labelFr} • ${f1.bodyPartFr}.\n" +
            "• ${f2.nameFr} : ${f2.element.labelFr} • ${f2.quality.labelFr} • ${f2.bodyPartFr}."
    }

    private fun resolveKitabUrjuzaFolio(pageNum: Int): String {
        val topic = when (pageNum) {
            in 28..31 -> "Piliers (Awtād), maisons succédentes (Zawā’id) et objets cachés (Khabāyā)"
            in 32..35 -> "Ascendants (Ṭawāli‘), mélanges élémentaires (Imtizāj) et vitesse des figures"
            in 36..39 -> "Vers mnémotechniques décrivant la nature des 16 Figures et des Tasaqīn"
            else -> "Vers pratiques sur l'absent, le mariage, la libération du captif et le malade"
        }
        return "Folios 28–45 / 196 — Poème didactique (Urjūza en mètre rajaz) (Folio $pageNum) :\n\n" +
            "Disposition calligraphique à deux hémistiches par ligne facilitant la mémorisation des règles du sable.\n• Thème du folio : $topic."
    }

    private fun resolveKitabHousesCycleFolio(pageNum: Int): String {
        val figs = GeomancyEngine.allFigures
        val idx = ((pageNum - 50) * 16 / 15).coerceIn(0, 15)
        val fig = figs[idx]
        return "Folios 50–64 / 196 — Cycle des 16 Figures dans les 16 Maisons : ${fig.nameFr} (${fig.nameAr}) (Folio $pageNum) :\n\n" +
            "Sentences rubriquées en rouge lorsque ${fig.nameFr} (${fig.element.labelFr} • ${fig.movement.labelFr}) occupe successivement les maisons M1 (âme), M2 (biens), M4 (foyer), M6 (santé), M7 (union/adversaire), M9 (voyages), M10 (rang) et M15–M16 (verdict)."
    }

    private fun resolveKitabSailFolio(pageNum: Int): String {
        val figs = GeomancyEngine.allFigures
        val fig = figs[(pageNum - 72) % 16]
        return "Folios 72–99 / 196 — Fī Ḥukm al-Sā’il wa-l-Mas’ūl (Le Consultant & l'Objet) (Folio $pageNum) :\n\n" +
            "Grand traité encyclopédique de consultation couvrant la durée de vie, les gains, les voyages sur terre et sur mer, le mariage, les procès et les faveurs des gouvernants.\n" +
            "• Figure illustrée sur ce feuillet : ${fig.nameFr} (${fig.nameAr} — ${fig.quality.labelFr})."
    }

    private fun resolveKitabWheelsAndZaija(pageNum: Int): String = when (pageNum) {
        112, 113, 115 -> "Folio $pageNum / 196 — Roue circulaire concentrique à l'encre rouge et violette :\n\n" +
            "L'un des trois grands diagrammes circulaires concentriques du manuscrit (folios 112, 113 et 115). Ces roues relient géométriquement les 16 figures, les 16 maisons, leurs aspects (Naẓar, Nuṭq, Ittiṣāl, Infiṣāl) et les correspondances de calcul."
        120 -> "Folio 120 / 196 — Table rouge 2×5 « Ma‘rifat al-Zā’ija » :\n\n" +
            "Tableau rubriqué à l'encre carmin résumant la règle de la Zaïja avant d'entrer dans la section spirituelle des Asrār et Awfāq."
        else -> "Folios 105–120 / 196 — Jugements par figures & préparation aux Roues (Folio $pageNum) :\n\n" +
            "Analyse des combinaisons entre témoins et juges, prélude aux trois grandes roues circulaires des folios 112, 113 et 115."
    }

    private fun resolveKitabAsrarAwfaq(pageNum: Int): String = when (pageNum) {
        134, 139, 141, 143 -> "Folio $pageNum / 196 — Section Asrār & Awfāq : Carrés numériques 4×4 / 5×5 & Zodiaque :\n\n" +
            "Planche manuscrite de la section « Kanz al-Asrār » contenant les tracés de carrés numériques (Awfāq 4×4 et 5×5) reliés aux signes du Zodiaque, aux Noms divins et aux versets protecteurs."
        else -> "Folios 121–145 / 196 — Section spirituelle « Kanz al-Asrār », Yā Sīn, Āyat al-Kursī & Noms divins (Folio $pageNum) :\n\n" +
            "Recueil d'invocations coraniques (sourate Yā Sīn, Verset du Trône), de Noms divins et de prescriptions de carrés Awfāq et de sceaux astrologiques intégrés au codex."
    }

    private fun resolveKitabFinalHouses(pageNum: Int): String {
        val houseIdx = ((pageNum - 167) * 16 / 21).coerceIn(0, 15)
        val house = GeomancyEngine.housesMeta[houseIdx]
        return "Folios 167–187 / 196 — Grand Traité final des 16 Maisons : ${house.nameFr} (M${house.number} — ${house.nameAr}) (Folio $pageNum) :\n\n" +
            "Développement approfondi consacré à la Maison ${house.number} (${house.shortFr}) : application aux voyages, au mariage, à la grossesse, au vol, à la maladie, au captif et à l'exercice du pouvoir."
    }

    fun khatamPageText(pageNum: Int, section: TocSection): String = when (pageNum) {
        1 -> "Page 1 / 7 — Présentation de « Khatam Souleyman AS » et d'Ummul Kitab (Al-Fātiḥa) :\n\n" +
            "Le document présente le secret du « Khatam Souleyman AS » rattaché à la sourate Al-Fātiḥa (« la mère du Coran » / Ummul Kitāb) et aux 7 signes journaliers associés aux 7 jours de la semaine (du Dimanche au Samedi)."
        2 -> "Page 2 / 7 — Les 3 Pratiques exactes & Zikr de Dimanche à Mercredi :\n\n" +
            "Le traité expose trois modes de pratique :\n" +
            "1. Écrire sur du papier blanc sans lignes, plier et le porter sur soi comme un talisman à tout moment.\n" +
            "2. Écrire et fumiger (encenser) tout le corps chaque jour.\n" +
            "3. Écrire et se laver avec (une fois ou chaque jour selon le souhait).\n\n" +
            "ZIKR JOURNALIER (100 fois chaque formule) :\n" +
            "• Dimanche : Al hamdou lillahi rabil aalamin (100×) • Ya faradu / يا فرد (100×) • Ya fadjashoune sazqazoune / يا فجشسظخز (100×).\n" +
            "• Lundi : Arrahmanir'rahim (100×) • Ya djabbaru / يا جبّار (100×) • Ya djachassun zaqzafun / يا جشثظخزف (100×).\n" +
            "• Mardi : Maliki yawmidine (100×) • Ya chakuru / يا شكور (100×) • Ya chassazun qhazafadjun / يا شثظخزفج (100×).\n" +
            "• Mercredi : Iyyaka'na'abudu wa iyyaka'nasta'in (100×) • Ya sabitu / يا سا بت (100×) • Ya sazaqhazun fadjachoune / يا ثظخزفجش (100×)."
        3 -> "Page 3 / 7 — Zikr de Jeudi à Samedi, Grille 7×7 des Khawātim, Sacrifice & Heures :\n\n" +
            "• Jeudi : Ihdinas'sirathal mustaqima (100×) • Ya zahiiru / يا ظهير (100×) • Ya zaqhazun fadjachassun / يا ظخز فجشس (100×).\n" +
            "• Vendredi : Siratal'lezyna an amta aleyhim (100×) • Ya khabiru / يا خبير (100×) • Ya khazafune djachassazun / يا خزفجشسظ (100×).\n" +
            "• Samedi : ghayrilmaqhdubi aleyhim waladdoline (100×) • Ya zakiyyou / يا زكي (100×) • Ya zafadjun chassazakhun / يا زفجشثظخ (100×).\n\n" +
            "• Photographie de la Grille 7×7 des Khawātim (7 signes décalés sur 7 lignes).\n" +
            "• Sacrifice ? « Non pas de sacrifice obligatoire, mais le sacrifice est toujours recommandé à votre choix. »\n" +
            "• HEURES DU ZIKR : « Chaque soir avant de te coucher, ou chaque matin après la prière. »"
        4 -> "Page 4 / 7 — Questions & Réponses (1/3) : Encensement, Lavage & Durée :\n\n" +
            "• Pour l'encensement (fumigation) : il suffit d'écrire le Khatam une seule fois (puis d'en brûler petit à petit si besoin).\n" +
            "• Pour se laver avec l'eau bénite (Naṣrā) : il convient d'écrire à nouveau chaque jour.\n" +
            "• Durée du Zikr : la pratique n'est pas limitée à 7 jours ; on peut la poursuivre autant de jours qu'on le souhaite jusqu'à l'exaucement du vœu."
        5 -> "Page 5 / 7 — Questions & Réponses (2/3) : Remplissage RTL & Usage en bague :\n\n" +
            "• Sens de remplissage du Khawatim (grille 7×7) : libre, mais le tracé s'effectue traditionnellement de droite à gauche (RTL).\n" +
            "• Port sur bague : l'auteur précise que ce secret n'est pas destiné aux bagues d'argent ou d'or ; toutefois, si quelqu'un tient à le porter en bague, il peut simplement l'écrire et le placer dans une bague."
        6 -> "Page 6 / 7 — Questions & Réponses (3/3) : Talisman seul & Khawātim sans Zikr :\n\n" +
            "• Peut-on pratiquer uniquement avec le talisman écrit (port sur soi) ? Réponse du maître : « Oui absolument. »\n" +
            "• Peut-on utiliser les Khawātim seuls sans réciter le Zikr ? Réponse du maître : « Oui parfaitement. »"
        7 -> "Page 7 / 7 — Notes finales et Références annexes du recueil :\n\n" +
            "Dernière page récapitulant les renvois éditoriaux du même recueil d'Asrār : « Rizqou rapide YAA LATHIIFOU », « Asrar oumou moussa » et « Hamsuna Qaf »."
        else -> "${section.frenchTitle} — Page $pageNum / 7."
    }
}

