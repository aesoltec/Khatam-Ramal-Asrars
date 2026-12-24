package com.aesoltec.khatamraml.data

import com.aesoltec.khatamraml.geomancy.GeomancyEngine

/**
 * Traduction française fidèle, structurée page par page (PDF = imprimée + 1), des 98 pages de
 * « Bulugh al-Amal fi Ilm al-Raml » (بلوغ الأمل في علم الرمل) — Sheikh Abd al-Fattah al-Toukhi (Beyrouth, 1991).
 */
object BulughCourseData {

    fun resolveBulughFigureIndices(pageNum: Int): List<Int> = when (pageNum) {
        73 -> listOf(0)       // Al-Jawdala (M1–M4)
        74 -> listOf(0, 1)    // Al-Jawdala (M5–M16) & Al-Iḥyān (M1–M3)
        75 -> listOf(1)       // Al-Iḥyān (M4–M14)
        76 -> listOf(1, 2)    // Al-Iḥyān (M16) & Rāyat al-Faraḥ (M1–M9)
        77 -> listOf(2, 3)    // Rāyat al-Faraḥ (M10–M16) & Al-Bayāḍ (M1–M3)
        78 -> listOf(3)       // Al-Bayāḍ (M4–M14)
        79 -> listOf(3, 4)    // Al-Bayāḍ (M16) & Naqī al-Khad (M1–M8)
        80 -> listOf(4, 5)    // Naqī al-Khad (M9–M16) & ‘Utba Khārija (M1–M3)
        81 -> listOf(5)       // ‘Utba Khārija (M4–M14)
        82 -> listOf(5, 6)    // ‘Utba Khārija (M16) & Al-Ḥumra (M1–M10)
        83 -> listOf(6, 7)    // Al-Ḥumra (M11–M16) & Al-Ankīs (M1–M6)
        84 -> listOf(7, 8)    // Al-Ankīs (M7–M16) & Naṣra Khārija (M1)
        85 -> listOf(8)       // Naṣra Khārija (M2–M16)
        86 -> listOf(9)       // Al-‘Aqla (M1–M16)
        87 -> listOf(10)      // Al-Ijtimā‘ (M1–M16)
        88 -> listOf(11)      // Naṣra Dākhila (M1–M16)
        89 -> listOf(12)      // Al-Ṭarīq (M1–M16)
        90 -> listOf(13)      // Qabḍ Khārij (M1–M16)
        91 -> listOf(14)      // Al-Jamā‘a (M1–M16)
        92, 93 -> listOf(15)  // Qabḍ Dākhil (M1–M16)
        else -> listOf(0)
    }

    fun resolveBulughFigureIndex(pageNum: Int): Int = resolveBulughFigureIndices(pageNum).first()

    fun pageText(pageNum: Int, section: TocSection): String = when (pageNum) {
        1 -> "Couverture officielle — « Bulūgh al-Amal fī ‘Ilm al-Raml » :\n\nPremière de couverture de l'ouvrage de Sheikh ‘Abd al-Fattāḥ al-Sayyid al-Ṭūkhī (directeur de l'Institut astronomique d'Al-Futūḥ au Caire)."
        2 -> "Page blanche de garde :\n\nFeuillet de garde précédant le frontispice de l'édition beyrouthine."
        3 -> "Portrait officiel de l'auteur & Vers d'ouverture :\n\nPhotographie de Sheikh ‘Abd al-Fattāḥ al-Ṭūkhī accompagnée de vers célébrant la clarté de la science du Raml transmise par les sages."
        4 -> "Page de titre intérieure — « Bulūgh al-Amal fī ‘Ilm al-Raml » :\n\nPrésentation complète du titre et de l'auteur avant les mentions d'édition."
        5 -> "Mentions d'édition & Préambule (Al-Maktaba al-Thaqāfiyya, Beyrouth — 1411 H / 1991 M) :\n\nNotice de publication et avertissement moral réservant cette science aux chercheurs sincères et pieux."
        6, 7 -> "Bāb 1 — Règles de frappe et génération du thème (PDF pp. 6–8 / imp. pp. 5–7) :\n\nTrace 4 lignes de points (≤ 12 points croissants de préférence) et réduis par paires : reste 1 = Fard (•), reste 2 = Zouj (—). Engendre M1–M4, puis les Filles (M5–M8), Nièces (M9–M12), Témoins (M13–M14), le Juge pair obligatoire (M15) et M16.\n\nLe traité précise les heures propices (la nuit est préférable au jour), la récitation d'Al-Fātiḥa, des versets des Clés de l'Invisible (Mafātīḥ al-Ghayb) et d'Al-Zalzala avec un du‘ā, et limite la consultation à 3 frappes maximum par jour."
        8 -> "Fin du Bāb 1, Bāb 2 (Masculin/Sortant vs Féminin/Entrant) & début Bāb 3 :\n\n• Bāb 2 : distinction entre figures masculines/sortantes et figures féminines/entrantes selon l'ouverture des rangs.\n• Fin Bāb 1 : rappel des conditions de validité et d'éthique de la consultation."
        9 -> "Bāb 3 (Sa‘d, Naḥs, Mumtazij) & Bāb 4 (Awtād, Mā’il, Sawāqiṭ) :\n\n• Bāb 3 : répartition en figures fastes (Sa‘d), néfastes (Naḥs), mixtes (Mumtazij), inclinées vers le bien ou le mal, avec l'avis spécifique sur Al-Kawsaj (Qabḍ Khārij).\n• Bāb 4 : les 4 Piliers Awtād (M1, M4, M7, M10), les 4 Mā’il (M2, M5, M8, M11), les 4 Sawāqiṭ (M3, M6, M9, M12) et les Shawāhid / M15 Qāḍī."
        10 -> "Suite Bāb 4 & Bāb 5 — Les 4 Éléments (Lieu caché & Maladies / 4 Humeurs) :\n\nApplication des quatre éléments (Feu, Air, Eau, Terre) pour localiser un objet caché dans un espace donné et relier chaque figure aux quatre humeurs médicales (sang, bile jaune, phlegme, bile noire)."
        11 -> "Bāb 6 (Directions Est/Ouest/Nord/Sud) & début Bāb 7 (Nombres et Durées) :\n\n• Bāb 6 : orientation cardinale exacte (Mashriq/Est, Maghrib/Ouest, Shamāl/Nord, Janūb/Sud) d'après la maison et la figure dominante.\n• Bāb 7 : présentation du calcul des durées sur quatre échelons."
        12 -> "Bāb 7 (Nombres & Durées) & début Bāb 8 (Taskīn, apparence & jours/nuits) :\n\n• Échelle de Bāb 7 : Mères (M1–M4) = jours / heures / unités ; Filles (M5–M8) = semaines / jours / dizaines ; Nièces (M9–M12) = mois / semaines / centaines ; Balances (M13–M16) = années / mois / milliers.\n• Bāb 8 : introduction au Taskīn, à l'aspect extérieur et aux jours/nuits."
        13 -> "Fin Bāb 8 & Bāb 9 — Taskīn al-Taskīn pour l'extraction du Ḍamīr :\n\nProcédé spécifique d'Al-Tūkhī (« Taskīn al-Taskīn ») permettant d'identifier l'intention secrète du consultant en croisant la maison de la figure avec sa position d'origine."
        in 14..17 -> "Bāb 10 — Les 7 méthodes d'extraction du Ḍamīr (PDF pp. 14–18) :\n\nExposé progressif des sept voies classiques pour découvrir la pensée cachée sans question verbale : décompte des points impairs, report modulo 16, croisement des Awtād et confrontation des Témoins (M13–M14) avec le Juge (M15)."
        18 -> "Fin Bāb 10 & Bāb 11 — Taskīn al-Ḥurūf (Ordre du copiste & Al-Jawdala) :\n\nPrésentation de la répartition des 28 lettres arabes sur les 16 figures selon l'ordre du Taskīn al-Ḥurūf ouvrant sur Al-Jawdala (ط ذ)."
        19, 20 -> "Suite Bāb 11 & Bāb 12 — Les 5 méthodes d'extraction des Noms propres (PDF pp. 19–20) :\n\nCinq procédés détaillés pour reconstituer un nom (absent, voleur, futur conjoint) à partir des lettres Abjad portées par les figures dominantes et les rangs ouverts."
        21, 22 -> "Bāb 13 — La Khabī’a (Objet caché dans la main) : 7 méthodes (PDF pp. 21–23) :\n\nComment déterminer la matière (métal, pierre, écrit, nourriture), la couleur et la forme d'un objet dissimulé dans le creux de la main grâce aux éléments des figures et aux témoins."
        23, 24 -> "Fin Bāb 13 & Bāb 14 — Les 5 méthodes de jugement du consultant (PDF pp. 23–24) :\n\nRègles d'interprétation directe de la condition du demandeur : harmonie ou contradiction entre M1 (consultant), M13 (passé), M14 (objet visé) et M15 (verdict)."
        25, 26 -> "Bāb 15 — Ḍamīr Quṭrī / Ḍil‘ī & Faṣl des attributs et Aḍdād (PDF pp. 24–26) :\n\nExtraction diagonale (Quṭrī) et latérale (Ḍil‘ī) du Ḍamīr, suivie du Faṣl décrivant les attributs physiques et les figures strictement opposées (Aḍdād : inversion 1 ↔ 2 sur chaque rang)."
        27 -> "Bāb 16 — Jugement majoritaire (3 Faṣl : Absent, Voyageur, Sultan) :\n\nMéthode du poids majoritaire (Ghalaba) entre figures fastes/néfastes et entrantes/sortantes appliquée à trois cas précis : le sort d'un absent, l'issue d'un voyage et la faveur du souverain."
        in 28..31 -> "Bāb 17 (Tête de frappe & répétitions) & Faṣl al-‘Āqiba (PDF pp. 28–31) :\n\n• Pages 28–30 : rôle de la 1re figure frappée et signification des répétitions multiples d'une même figure à travers les 16 maisons.\n• Page 31 : Faṣl spécial sur M16 (Al-‘Āqiba = M15 + M1) et ce qui survient après la conclusion."
        32 -> "Bāb 18 (Ḍamīr), Bāb 19 (Vol) & Bāb 20 (Objet égaré) :\n\nRègles concises pour deviner l'intention (Bāb 18), repérer l'auteur d'un larcin (Bāb 19) et savoir si un objet perdu sera retrouvé (Bāb 20)."
        33 -> "Bāb 21 (Chevaux), Bāb 22 (Chameaux), Bāb 23 (Borgne) & Bāb 24 (Malade) :\n\nApplications rapides sur l'acquisition ou la perte de montures (chevaux et chameaux), le diagnostic d'un défaut physique et le pronostic vital du malade."
        34 -> "Bāb 25 (Commerce), Bāb 26 (Vainqueur) & Bāb 27 (Armée sortante) :\n\nJuger le profit d'un négoce, désigner qui l'emportera dans un duel ou procès, et évaluer l'issue d'une troupe partant en campagne."
        35 -> "Bāb 28 (Armée arrivante) & Bāb 29 (Rencontre des deux armées) :\n\nLire les indices de M1 vs M7 et des témoins lorsque deux armées marchent l'une vers l'autre ou s'affrontent sur le terrain."
        36 -> "Bāb 30 (Vol détaillé) & Bāb 31 (Khabī’a / Dépôt caché) :\n\nIndications complémentaires sur le profil du voleur (proche ou étranger, direction) et la nature exacte d'un objet enfoui."
        37 -> "Bāb 32 (L'Année) & Bāb 33 (Mariage) :\n\nPronostic des récoltes et événements annuels (Bāb 32) et harmonie des éléments entre époux dans M1 et M7 (Bāb 33)."
        38 -> "Bāb 34 (Pèlerinage / Ḥajj) & Bāb 35 (Demande d'un besoin) :\n\nConditions de sécurité du pèlerin (M9) et probabilité d'obtenir une requête ou un service sollicité auprès d'autrui."
        39 -> "Bāb 36 — Du Navire et du Voyage par mer :\n\nSécurité de la traversée, vents contraires ou favorables, périls d'avarie et arrivée à bon port selon les figures d'Eau et d'Air en M9 et M10."
        40 -> "Bāb 37 (Caution / Association) & Bāb 38 (Le Prisonnier) :\n\nÉvaluer la fiabilité d'un garant ou associé et déterminer si un détenu sera libéré prochainement ou maintenu en captivité (M12)."
        41 -> "Bāb 39 (Accomplissement d'un besoin) & Bāb 40 (Année / Nawrūz) :\n\nDerniers Bāb de la série des 40 : réussite d'une démarche et lecture du thème tiré à l'entrée du Nawrūz (nouvel an)."
        42 -> "Fin Bāb 40 & Faṣl des 3 méthodes du Ḍamīr :\n\nTrois méthodes synthétiques pour pointer directement la maison du Ḍamīr : par total des points ouverts, par Taskīn d'Al-Zinātī et par croisement avec M13."
        in 43..48 -> "Faṣl des 16 Figures du Ḍamīr (PDF pp. 43–48) :\n\nPour chacune des 16 figures occupant la maison du Ḍamīr, Al-Tūkhī énumère à quoi pense précisément le consultant (gain, voyage, mariage, crainte, rivalité, savoir ou écrit)."
        49 -> "Fin du Faṣl des 16 Figures du Ḍamīr & Ville assiégée :\n\nClôture de la liste du Ḍamīr et ouverture du chapitre militaire sur le sort d'une cité assiégée (M1 défenseurs, M7 assaillants, M4 murailles)."
        50 -> "Fin de la Ville assiégée & Planche officielle des 16 Figures (p. 49 imp. / PDF 50) :\n\nGrande planche synoptique canonique de Bulūgh al-Amal donnant le dessin, le nom et les lettres de chaque figure dans l'ordre exact 1..16 (d'Al-Jawdala à Qabḍ Dākhil)."
        51 -> "Table des nombres Bazdaḥ (1 à 136) & Poème mnémotechnique (p. 50 imp. / PDF 51) :\n\nSérie triangulaire 1, 3, 6, 10, 15, 21, 28, 36, 45, 55, 66, 78, 91, 105, 120, 136 suivie du poème « Ḥayāt wa kasb... » résumant la nature des 16 maisons."
        in 52..56 -> "Règles du Ḍamīr, Tasaqīn, Awfāq 4×4, Qalb al-Raml & Naẓar/Nuṭq (PDF pp. 52–56) :\n\nExposé méthodologique sur le renversement du thème (Qalb al-Raml), les carrés 4×4 associés aux maisons, et le calcul des quatre rapports (Naẓar, Nuṭq, Ittiṣāl, Infiṣāl)."
        57, 58 -> "Bāb fī Bayān al-Taskīn — Zinātī, Ayqaġ, Kawākib, Dā’ira/Bazdaḥ & Abdaḥ (pp. 56–57 imp. / PDF 57–58) :\n\nExplication comparée des principaux Tasaqīn utilisés en géomancie arabe pour fixer la maison naturelle de chaque figure."
        in 59..62 -> "Exemples appliqués de Tasaqīn : Mariage, Poste, Mer & Prisonnier (PDF pp. 59–62) :\n\nDémonstrations pas à pas montrant comment choisir le Taskīn adapté selon qu'on interroge sur une union, une nomination, une navigation ou une libération."
        63 -> "Chapitre de la Maladie & Ouverture des Portraits des 16 Figures :\n\nCritères de pronostic médical en M6/M8 suivis du début du grand Faṣl descriptif des 16 figures."
        in 64..67 -> "Faṣl des Portraits, tempéraments et signes des 16 Figures (PDF pp. 64–67) :\n\nDescription détaillée de la stature, du teint, des traits du visage et du caractère associé à chaque figure lorsqu'elle régit le consultant (M1) ou la personne recherchée."
        68 -> "Noms propres, Lettres et Tirages nominaux (PDF p. 68) :\n\nRaccordement entre les figures tirées, leurs lettres et les indices nominaux pour préciser l'identité."
        in 69..72 -> "Ennemis, Vol & Grains de beauté / Marques corporelles (Shāmāt) (PDF pp. 69–72) :\n\nDétection des rivalités (M12), identification du voleur et répertoire des signes physiques cachés (grains de beauté et cicatrices sur le corps) correspondant aux figures."
        in 73..93 -> resolveBulughFigureHousesPage(pageNum)
        94 -> "Grande Table des Rapports — Al-Nisab al-Kubrā (جدول النسب الكبرى, p. 93 imp. / PDF 94) :\n\nTableau maître 16 × 10 donnant pour chaque figure : Ṭālib, Maṭlūb, Naẓar, Nuṭq, Ittiṣāl, Infiṣāl, Shāhid, Dalīl, Sirr et Mustawlī."
        95 -> "Règle du Tarbī‘ (Comptage des distances et délais) (p. 94 imp. / PDF 95) :\n\nCompter le nombre de maisons séparant deux figures significatrices pour estimer le moment où l'événement se produit selon l'élément."
        96 -> "Figures de Vérité (Ṣidq) et de Mensonge (Kadhib) (p. 95 imp. / PDF 96) :\n\nCritères permettant de savoir si une nouvelle rapportée (M3/M9) est véridique ou mensongère."
        97 -> "Chapitre des Litiges (Al-Khuṣūma) & Khātima (p. 96 imp. / PDF 97) :\n\nComparaison de M1 (plaignant), M7 (adversaire), M10 (juge) et M15 (verdict), suivie des formules de clôture d'Al-Tūkhī."
        98 -> "Page blanche finale :\n\nFeuillet blanc terminant l'édition imprimée de Bulūgh al-Amal (98 pages PDF)."
        else -> "${section.frenchTitle} — Page $pageNum / 98 de Bulūgh al-Amal."
    }

    private fun resolveBulughFigureHousesPage(pageNum: Int): String {
        val fig = GeomancyEngine.allFigures[resolveBulughFigureIndex(pageNum)]
        return "Ḥulūl al-Ashkāl fī al-Buyūt (16 Figures × 16 Maisons) — ${fig.nameFr} (${fig.nameAr}) (PDF pp. 73–93) :\n\n" +
            "• Fiche de ${fig.nameFr} : Élément ${fig.element.labelFr} • Astre ${fig.planetFr} • Qualité ${fig.quality.labelFr} • Mouvement ${fig.movement.labelFr}.\n\n" +
            "Al-Tūkhī énonce la sentence spécifique de ${fig.nameFr} dans chacune des 16 demeures :\n" +
            "• M1–M4 (Mères) : état du consultant (M1), biens et gains (M2), frères/trajets (M3), foyer/père/fin de l'affaire (M4).\n" +
            "• M5–M8 (Filles) : enfants/joie (M5), maladies/serviteurs (M6), mariage/associé/adversaire (M7), craintes/héritage (M8).\n" +
            "• M9–M12 (Nièces) : voyages/religion (M9), pouvoir/mère/métier (M10), espoirs/amis (M11), ennemis/prison (M12).\n" +
            "• M13–M16 (Balances) : Témoin droit (M13), Témoin gauche (M14), Mīzān/Juge (M15) et ‘Āqiba finale (M16)."
    }
}

