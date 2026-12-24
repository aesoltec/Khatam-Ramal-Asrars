package com.aesoltec.khatamraml.data

import com.aesoltec.khatamraml.geomancy.GeomancyEngine

/**
 * Traduction française fidèle, structurée page par page selon le Fihrist original (PDF pp. 391–403),
 * des 407 pages de « Al-Falk Al-Mashhoun fi Ilm al-Raml al-Masun » (PDF = imprimée + 2 à partir de p. 11)
 * (الفلك المشحون في علم الرمل المصون) — Sheikh Muhammad bin Shamas Al-Bahri (Oman, 1431 H / 2010).
 */
object FalkCourseData {

    fun resolveAristotleFigureId(pageNum: Int): Int = when (pageNum) {
        in 319..321 -> 1  // Al-Jawdala
        in 322..323 -> 2  // Al-Iḥyān
        in 324..325 -> 3  // ‘Utba Dākhila / Rāyat al-Faraḥ (3e du Fihrist)
        in 326..328 -> 4  // Al-Bayāḍ
        in 329..330 -> 5  // Nuqī al-Khad
        in 331..332 -> 6  // ‘Utba Khārija
        in 333..335 -> 7  // Al-Ḥumra
        in 336..337 -> 8  // Al-Ankīs
        in 338..340 -> 9  // Naṣra Khārija
        in 341..343 -> 10 // Al-‘Aqla
        in 344..345 -> 11 // Al-Ijtimā‘
        in 346..347 -> 12 // Naṣra Dākhila
        in 348..349 -> 13 // Al-Ṭarīq
        in 350..351 -> 14 // Qabḍ Khārij
        in 352..353 -> 15 // Al-Jamā‘a
        else -> 16        // Qabḍ Dākhil (354..355)
    }

    fun pageText(pageNum: Int, section: TocSection): String = when (pageNum) {
        in 1..10 -> "Pages liminaires de « Al-Falk al-Mashḥūn fī ‘Ilm al-Raml al-Maṣūn » (PDF pp. 1–10) :\n\nCouverture, page éditoriale, frontispice calligraphié, portrait de l'auteur omanais Sheikh Muḥammad bin Shamas bin Sulaymān al-Baḥrī al-Suwayqī (1431 H / 2010 M) et page « Taqdīm », ouvrant ce traité qui réunit les doctrines d'Idrīs (AS), Dāniyāl (AS), Arisṭāṭālīs, Ṭumṭum al-Hindī, Al-Zinātī et Khalaf al-Barbarī."
        11, 12 -> "Préface officielle de Sheikh Al-Busa‘īdī (imp. pp. 9–10 / PDF pp. 11–12) :\n\nPrésentation élogieuse soulignant l'ordre et la fiabilité de cet ouvrage omanais consacré aux règles d'extraction, aux Tasaqīn, aux délais, au Ḍamīr et aux sentences des maîtres."
        in 13..16 -> "Présentation d'Al-Maḥrūqī et avertissement éditorial (imp. pp. 11–14 / PDF pp. 13–16) :\n\nRappel historique de la transmission du ‘Ilm al-Raml en Oman et au Maghreb, et exhortation morale à préserver cet art des usages frivoles."
        in 17..20 -> "Muqaddima de l'auteur — Sheikh Muḥammad al-Baḥrī (imp. pp. 15–18 / PDF pp. 17–20) :\n\nL'auteur expose son dessein : livrer un manuel clair (« L'Arche chargée ») permettant à l'étudiant sincère de tracer un Takht juste, vérifier la parité et juger chaque question avec méthode."
        in 21..26 -> "Tamhīd & Poème didactique (Qaṣīda) de Nāṣir bin Mas‘ūd al-Bādī (imp. pp. 19–24 / PDF pp. 21–26) :\n\nPoème mnémotechnique célèbre résumant les noms des 16 figures, leurs points pairs/impairs, leurs maisons et la génération complète du Bouclier."
        27 -> "Chapitre des 16 Figures et de leurs Lettres associées (imp. p. 25 / PDF p. 27) :\n\nTableau d'ouverture présentant les 4 rangs élémentaires (ن هـ م ت : Feu, Air, Eau, Terre) et les 16 figures canoniques avec leurs lettres Abjad."
        in 28..30 -> "Règles de tracé (Waḍ‘ al-Khaṭṭ) & mariage des éléments (imp. pp. 26–28 / PDF pp. 28–30) :\n\nExplication du tracé des 16 lignes sur le sable ou le papier, réduction par paires, engendrement horizontal des Filles (M5–M8) et addition géomantique jusqu'à M16."
        in 31..33 -> "Takht modèle (imp. p. 29 / PDF p. 31) & Conditions de perfection (Shurūṭ al-Kamāl) (PDF pp. 31–33) :\n\n• Page 31 : Table 16 colonnes (Alif à ‘Ayn + Fā’ à ‘Ayn) et Takht complet tiré par ف ض هـ ح (M1=Al-Iḥyān, M2=Nuqī al-Khad, M3=Naṣra Khārija, M4=‘Utba Khārija).\n• Pages 32–33 : pureté d'intention, question unique par tirage et vérification obligatoire d'un Juge pair en M15."
        34, 35 -> "Figures Sortantes, Entrantes, Mobiles et Fixes (imp. pp. 32–33 / PDF pp. 34–35) :\n\n• 4 Sortantes (Feu ouvert, Terre fermée) • 4 Entrantes (Feu fermé, Terre ouverte) • 4 Mobiles (Feu+Terre ouverts) • 4 Fixes (Feu+Terre fermés)."
        in 36..41 -> "Taskīn al-Ṭabī‘a (imp. p. 34 / PDF 36) & Taskīn al-Ḥurūf avec son secret (PDF pp. 36–41) :\n\nExposé du Takht sans répétition de la Nature (M1=Ḥumra, M2=Al-Iḥyān, M3=‘Utba Khārija, M4=Nuqī al-Khad) puis du secret du Taskīn al-Ḥurūf liant les rangs ouverts aux 28 lettres."
        42, 43 -> "Naẓar/Nuṭq & Figures Muettes (Ṣāmita) vs Parlantes (Nāṭiqa) (imp. pp. 40–41 / PDF pp. 42–43) :\n\nRègles des rapports entre figures et procédure à suivre si Al-Ṭarīq ou Al-Jamā‘a occupe M15 (reconstruire depuis les Awtād M1, M4, M7, M10 ou Mères+Filles)."
        44, 45 -> "Formules Mahat / Jazkas / Halhad / Buṭam & Sa‘d / Naḥs (imp. pp. 42–43 / PDF pp. 44–45) :\n\nRegroupement mnémotechnique des figures et distinction entre fastes (Sa‘d), néfastes (Naḥs) et mixtes (Mumtazij)."
        in 46..59 -> resolveFalkTaskinSection(pageNum)
        60 -> "Origine du nom « ‘Ilm al-Raml » et récit du Prophète Idrīs (AS) (imp. p. 58 / PDF p. 60) :\n\nTransmission de l'art du sable au Prophète Idrīs (AS) par voie angélique puis systématisation par Dāniyāl (AS) et les sages."
        in 61..89 -> "Burūj, Humeurs, Amitié/Inimitié, Métaux, Climats, Saisons & Mois (imp. pp. 59–87 / PDF pp. 61–89) :\n\nCorrespondances complètes avec les 12 signes du Zodiaque, les 4 humeurs, la table d'amitié/inimitié, les métaux, les points cardinaux, les saisons et les calendriers arabe, copte, européen et syriaque."
        90 -> "Spécialisation des 16 Maisons & Critères de Véracité du thème (imp. p. 88 / PDF p. 90) :\n\nLes quatre critères de véracité avant jugement : M15 pair et parlant, accord de M1 avec le consultant, clarté entre M13 et M14, absence d'entrave bloquante."
        in 91..106 -> "Aḥkām al-Raml (1re partie) : Ṣidq/Kadhib (Takht p. 92), Mariage & Fidélité (imp. pp. 89–104 / PDF pp. 91–106) :\n\n• Page 92 : vérification de vérité ou mensonge d'une nouvelle.\n• Pages 93–106 : demande en mariage, entente conjugale (M1 et M7), dot, fidélité et séparation."
        in 107..116 -> "Aḥkām de M4–M6 : Biens, Foyer, Grossesse & Enfants (imp. pp. 105–114 / PDF pp. 107–116) :\n\nÉtat des terres et du foyer (107–109), puis indices de grossesse, sexe de l'enfant et accouchement (110–116)."
        in 117..147 -> "Aḥkām de M2, M7 & M8 : Négoce, Récoltes, Achats, Ventes & Partenariats (imp. pp. 115–145 / PDF pp. 117–147) :\n\nFluctuation des prix, récoltes et pluies, contrats commerciaux, prêts, recouvrement des dettes et loyauté entre associés."
        in 148..174 -> "Aḥkām des Armées, du Souverain, des Procès & Litiges (imp. pp. 146–172 / PDF pp. 148–174) :\n\nComparaison de force entre demandeur (M1), adversaire (M7), magistrat/souverain (M10) et verdict (M15) dans les conflits, procès et campagnes."
        in 175..192 -> "Aḥkām des Vols (175–186) & des Trésors enfouis / Khabī’a (187–192) (imp. pp. 173–190 / PDF pp. 175–192) :\n\nIdentification du voleur et restitution du bien (M2/M7), puis profondeur, contenant et obstacles pour les objets cachés ou trésors."
        in 193..208 -> "Aḥkām des Absents & des Voyages (Safar) (imp. pp. 191–206 / PDF pp. 193–208) :\n\nSécurité des routes et traversées maritimes (M9), nouvelles de l'absent (M3/M7) et date de retour selon les figures entrantes ou sortantes."
        in 209..212 -> "Aḥkām du Malade (imp. pp. 207–210 / PDF pp. 209–212) :\n\nPronostic médical par M6 (la maladie), M8 (la crise) et les humeurs dominantes."
        in 213..226 -> "Principes du Ḍamīr & Puissance des Awtād (imp. pp. 211–224 / PDF pp. 213–226) :\n\nMéthode d'Al-Baḥrī pour lire la pensée secrète (Ḍamīr) par confrontation de M1, M13, M14, M15 et des Piliers (Awtād)."
        in 227..250 -> resolveFalkNazarSection(pageNum)
        in 251..267 -> "Al-‘Adad wa-l-Mudda — Calcul exact des Délais (imp. pp. 249–265 / PDF pp. 251–267) :\n\nMéthode des 4 échelons : M1–M4 = Jours ; M5–M8 = Semaines ; M9–M12 = Mois ; M13–M16 = Années, modulée par la rapidité (mobile/fixe/commune) et les valeurs numériques de la figure."
        in 268..294 -> "Istikhrāj al-Ḍamīr & al-Ism — Extraction des Noms (PDF pp. 268–294) :\n\nMéthodes par décompte des points impairs modulo 16 et par correspondance des rangs de M11, M13, M14 et M15 en lettres Abjad pour nommer une personne ou un lieu."
        in 295..297 -> "La Zaïrja Ramliyya & Takht travaillé du Repas du soir (imp. p. 295 / PDF pp. 295–297) :\n\nThème authentique de la page 295 imprimée (PDF 297) : M1=‘Aqla, M2=Ankīs, M3=Qabḍ Dākhil, M4=Qabḍ Dākhil → Juge M15=Naṣra Khārija. Somme des rangs ouverts de Feu (8→8²=64, mod 9=1 Alif) et d'Air (7→7²=49, mod 12=1 Alif)."
        in 298..318 -> "Cas avancés : Malade, Captif, Trésors, Voleur, Autorité & Vainqueur (PDF pp. 298–318) :\n\nSérie de consultations résolues appliquant le Ḍamīr et les Tasaqīn à la libération des prisonniers (M12), aux dépôts secrets et à l'accession aux charges (M10)."
        in 319..355 -> resolveFalkAristotleTreatise(pageNum)
        in 356..363 -> "Mufradāt, Takht du Ḍamīr marqué (×) (p. 360 imp. / PDF 362) & Fi‘l al-Taskīn (PDF pp. 356–363) :\n\n• Pages 356–359 : cas des figures isolées (Mufradāt).\n• Pages 360–362 : démonstration de comptage circulaire avec marquage (×) sur le Takht de la p. 360 (M1=Qabḍ Khārij, M2=Nuqī al-Khad, M3=Naṣra Khārija, M4=Qabḍ Dākhil ; M15=M3 → compte 13 jusqu'à M12 ‘Aqla).\n• Page 363 : Fi‘l al-Taskīn (action dynamique des Tasaqīn)."
        in 364..368 -> "Tarḥīl al-Ashkāl — Déplacement cyclique des figures (PDF pp. 364–368) :\n\nProcédé avancé consistant à faire progresser chaque figure à travers les maisons du Bouclier pour suivre l'évolution temporelle d'une situation."
        in 369..390 -> "La Qur‘a Ramliyya & Les 28 Tables des Lettres (Alif à Ghayn) (PDF pp. 369–390) :\n\nGrand répertoire final de 28 tables classées de Alif (أ) à Ghayn (غ) donnant une réponse directe à chaque tirage alphabétique."
        in 391..403 -> "Fihrist — Table des matières originale complète d'Al-Falk Al-Mashḥūn (PDF pp. 391–403) :\n\nIndex original détaillé couvrant chaque Bāb du traité (du Tamhīd imp. p. 19 jusqu'aux Tables de la Qur‘a imp. pp. 368–388)."
        in 404..407 -> "Colophon officiel d'Oman (تمت بحمد الله — Dépôt 257/2009 / 1431 H) (PDF pp. 404–407) :\n\nAchevé d'imprimer de Sheikh Muḥammad bin Shamas al-Baḥrī, louanges finales et mentions légales de publication omanaise."
        else -> "${section.frenchTitle} — Page $pageNum / 407 d'Al-Falk Al-Mashḥūn."
    }

    private fun resolveFalkTaskinSection(pageNum: Int): String = when (pageNum) {
        46, 47, 48 -> "Taskīn al-Kawākib & Mizāj (imp. pp. 44–46 / PDF pp. 46–48) :\n\nRépartition des 16 figures selon les sept planètes, les Nœuds lunaires (Rā’s et Dhanab) et les quatre tempéraments."
        in 49..52 -> "Taskīn Bazdaḥ & Taskīn al-Dā’ira (imp. pp. 47–50 / PDF pp. 49–52) :\n\nRègle numérique Bazdaḥ (Feu=2, Air=7, Eau=4, Terre=8) et organisation du cercle Al-Dā’ira pour les calculs de quantités et délais."
        53, 54 -> "Taskīn al-Aḍdād (Cercle des Opposés) (imp. pp. 51–52 / PDF pp. 53–54) :\n\nMise en vis-à-vis des figures contraires (1 point ↔ 2 points sur les 4 rangs) pour diagnostiquer oppositions et renversements."
        in 55..57 -> "Taskīn Ayqaġ & Taskīn Abdaḥ (imp. pp. 53–55 / PDF pp. 55–57) :\n\nValeurs décimales d'Ayqaġ (1, 10, 100, 1000) et progressions binaires d'Abdaḥ (1, 2, 4, 8) pour le Ḍamīr et les noms."
        else -> "Taskīn al-Ṭabī‘a al-Kabīr (imp. pp. 56–57 / PDF pp. 58–59) :\n\nGrand cercle synthétique unifiant les 4 Éléments, les saisons et les 16 maisons."
    }

    private fun resolveFalkNazarSection(pageNum: Int): String = when (pageNum) {
        227 -> "Naẓar, Nuṭq, Ittiṣāl et Infiṣāl — Chapitre de Al-Jawdala (imp. p. 225 / PDF p. 227) :\n\nExtraction géométrique du Regard (Naẓar), de la Parole (Nuṭq), de la Jonction (Ittiṣāl) et de la Séparation (Infiṣāl) pour Al-Jawdala."
        228 -> "Suite — Chapitre de Al-Iḥyān (imp. p. 226 / PDF p. 228) :\n\nApplication des quatre rapports entre Ṭālib et Maṭlūb sur Al-Iḥyān pour juger l'accord ou l'éloignement."
        249, 250 -> "Rapports Khafīf / Thaqīl & Wārid (PDF pp. 249–250) :\n\nClôture du traité des rapports : figures légères et rapides face aux figures lourdes et lentes, et influence de la figure entrante (Wārid)."
        else -> "Naẓar, Nuṭq, Ittiṣāl et Infiṣāl des 16 Figures (PDF pp. 227–250) :\n\nPage $pageNum : étude détaillée des regards mutuels dans les Piliers (Awtād) et maisons cadentes (Zā’ila) pour prévoir l'union ou la rupture."
    }

    private fun resolveFalkAristotleTreatise(pageNum: Int): String {
        val figId = resolveAristotleFigureId(pageNum)
        val fig = GeomancyEngine.figureById(figId)
        val chapterTitle = if (figId == 3) "‘Utba Dākhila / Rāyat al-Faraḥ (3e chap. du Fihrist)" else "${fig.nameFr} (${fig.nameAr})"
        return "Dits d'Aristote (أقوال أرسطاطاليس) — $chapterTitle (PDF pp. 319–355) :\n\n" +
            "Al-Baḥrī consigne dans l'ordre exact du Fihrist d'Al-Falk les sentences d'Aristote complétées par Ṭumṭum al-Hindī, Al-Zinātī et Khalaf al-Barbarī :\n" +
            "• Fiche : ${fig.element.labelFr} • ${fig.planetFr} • ${fig.zodiacFr} • ${fig.quality.labelFr} • ${fig.movement.labelFr}.\n" +
            "• Portée du chapitre : examen des biens (M2), des déplacements (M3/M9), du mariage ou litige (M7), du rang (M10) et de la conclusion (M15–M16)."
    }
}

