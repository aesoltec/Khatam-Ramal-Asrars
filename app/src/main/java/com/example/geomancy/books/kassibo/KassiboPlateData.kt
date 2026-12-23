package com.example.geomancy.books.kassibo

import com.example.geomancy.GeomancyEngine
import com.example.geomancy.GeomanticElement
import com.example.geomancy.GeomanticFigure

/**
 * Entrée fidèle de la planche des 16 figures de Kassibo (1992), PDF p. 13 / imp. 552.
 *
 * - [sourceNumber] conserve strictement le numéro imprimé M1..M16 (indépendant de l'ID interne).
 * - [sourceName] conserve le nom exact imprimé sous la planche p. 13 (ex. « Nunkoro », « Lusiné »).
 * - [sourceVariants] conserve les variantes relevées dans les autres pages/tableaux de Kassibo.
 * - [canonicalName] et [canonicalAliases] reflètent le référentiel commun (Liste A) sans remplacer [sourceName].
 * - [verifiedFourLevelPattern] conserve toujours les quatre niveaux (ex. « 2211 » pour M12 Nunkoro).
 * - [verifiedFigureId] désigne l'ID géométrique interne uniquement si la correspondance binaire est vérifiée.
 * - [element] et [orientation] proviennent exclusivement d'Ali Kaïtina (Kassibo pp. 34–36 / imp. 573–575).
 * - [printingAnomalyNote] documente toute omission typographique du scan sans altérer le tracé à 4 niveaux.
 */
data class KassiboPlateFigureEntry(
    val sourceNumber: Int,
    val sourceName: String,
    val sourceVariants: List<String> = emptyList(),
    val canonicalName: String,
    val canonicalAliases: List<String> = emptyList(),
    val verifiedFourLevelPattern: String,
    val verifiedFigureId: Int?,
    val element: GeomanticElement?,
    val orientation: String?,
    val elementSourceRef: String,
    val sourcePageRef: String,
    val printingAnomalyNote: String? = null,
    val note: String = ""
)

/**
 * Ligne du Tableau I d'Ez Zenati (Kassibo, PDF p. 9 / imp. 548).
 * Totalement distinct de la planche p. 13 et des tableaux p. 10.
 */
data class KassiboEzZenatiRow(
    val romanNumber: String,
    val orderNumber: Int,
    val fourLevelPattern: String,
    val verifiedFigureId: Int?,
    val signName: String,
    val houseNameAndMeaning: String,
    val elementAndOrientation: String,
    val zodiac: String,
    val planetDayMetal: String,
    val arabicTraditionName: String,
    val note: String = ""
)

/**
 * Ligne des Tableaux II & III (Kassibo, PDF p. 10 / imp. 549).
 * Totalement distincts du tableau p. 9 et de la planche p. 13.
 */
data class KassiboPage10Row(
    val orderNumber: Int,
    val latinName: String,
    val sissokoKhassoName: String,
    val bamananLabouretName: String,
    val aliKaitinaCol2Name: String,
    val astrologicalHouse: String,
    val aliKaitinaHouse: String,
    val aliKaitinaCol3Name: String
)

object KassiboPlateData {

    const val PLATE_13_SOURCE_REF = "PDF p. 13 / imp. 552"
    const val TABLE_9_SOURCE_REF = "PDF p. 9 / imp. 548"
    const val TABLE_10_SOURCE_REF = "PDF p. 10 / imp. 549"
    const val SARAKAS_PP_34_36_REF = "PDF pp. 34–36 / imp. 573–575"

    const val DISTINCT_TABLES_PP_9_10_NOTE =
        "Les pages physiques 9 (Tableau I d’Ez Zenati) et 10 (Tableau II « Noms des signes » " +
            "et Tableau III « Tableau d’Ali Kaïtina ») constituent des tableaux distincts " +
            "et ne sont fusionnées ni entre elles ni avec la planche 13 (p. imp. 552)."

    const val M12_PRINTING_OMISSION_NOTE =
        "Omission d’impression sur la planche p. 13 / imp. 552 : le cadre 12 n’imprime que " +
            "trois niveaux (2-2-1, cinq points, dernier point manquant). Le tracé complet à " +
            "quatre niveaux 2211 (Nuṣra Dākhila) est directement confirmé sur la page 9 / imp. 548, " +
            "ligne XII (Nacrat ed dakhel / Nouhoun)."

    /**
     * Planche p. 13 / imp. 552 — « Les seize figures géomantiques dans le système au repos ».
     * Disposition imprimée : 8 – 4 – 2 – 2, lue de droite à gauche.
     */
    val plate13Figures: List<KassiboPlateFigureEntry> = listOf(
        KassiboPlateFigureEntry(
            sourceNumber = 1,
            sourceName = "Janfa almamy",
            sourceVariants = listOf("Janfa almami", "Dianfa Almamy", "Sidjou", "Yonissa"),
            canonicalName = "Sedjou",
            canonicalAliases = listOf("Sédjou", "Djanfa Almami"),
            verifiedFourLevelPattern = "1121",
            verifiedFigureId = 1,
            element = GeomanticElement.FEU,
            orientation = "orientale",
            elementSourceRef = "PDF p. 34 / imp. 573",
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 2,
            sourceName = "Adama",
            sourceVariants = listOf("Adam"),
            canonicalName = "Adama",
            verifiedFourLevelPattern = "1222",
            verifiedFigureId = 2,
            element = GeomanticElement.FEU,
            orientation = "orientale",
            elementSourceRef = "PDF p. 34 / imp. 573",
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 3,
            sourceName = "Maleju",
            sourceVariants = listOf("Maléju", "Mahamadi", "Madi"),
            canonicalName = "Malidou",
            canonicalAliases = listOf("Malidjou"),
            verifiedFourLevelPattern = "2111",
            verifiedFigureId = 3,
            element = GeomanticElement.AIR,
            orientation = "occidentale",
            elementSourceRef = "PDF p. 34 / imp. 573",
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 4,
            sourceName = "Albayada",
            sourceVariants = listOf("Albayad", "Albâyâlou", "Idrissa"),
            canonicalName = "Bayaro",
            verifiedFourLevelPattern = "2212",
            verifiedFigureId = 4,
            element = GeomanticElement.EAU,
            orientation = "méridionale",
            elementSourceRef = "PDF p. 34 / imp. 573",
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 5,
            sourceName = "Tariki",
            sourceVariants = listOf("Tariki Ibrahima", "Tarika", "Ibrahima"),
            canonicalName = "Taliki",
            verifiedFourLevelPattern = "1111",
            verifiedFigureId = 13,
            element = GeomanticElement.EAU,
            orientation = "méridionale",
            elementSourceRef = "PDF p. 35 / imp. 574",
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 6,
            sourceName = "N’gansa",
            sourceVariants = listOf("Kalazan", "Issa"),
            canonicalName = "Inzan",
            verifiedFourLevelPattern = "1212",
            verifiedFigureId = 14,
            element = GeomanticElement.EAU,
            orientation = "méridionale",
            elementSourceRef = "PDF p. 35 / imp. 574",
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 7,
            sourceName = "Lumara",
            sourceVariants = listOf("Lomara", "Oumarou"),
            canonicalName = "Lomara",
            verifiedFourLevelPattern = "2122",
            verifiedFigureId = 7,
            element = GeomanticElement.AIR,
            orientation = "occidentale",
            elementSourceRef = "PDF p. 35 / imp. 574",
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 8,
            sourceName = "Mankusi",
            sourceVariants = listOf("Mankussi", "Mangusi", "Mangoussi", "Alimankoussi", "Almankeursi", "Yakouba"),
            canonicalName = "Mangouchi",
            canonicalAliases = listOf("Mangoussi"),
            verifiedFourLevelPattern = "2221",
            verifiedFigureId = 8,
            element = GeomanticElement.TERRE,
            orientation = "septentrionale",
            elementSourceRef = "PDF p. 35 / imp. 574",
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 9,
            sourceName = "Kalalaw",
            sourceVariants = listOf("Katalaw", "Allahoutala", "Kalantala", "Kalalahoutâlâ"),
            canonicalName = "Kalalaw",
            verifiedFourLevelPattern = "1122",
            verifiedFigureId = 9,
            element = GeomanticElement.FEU,
            orientation = "orientale",
            elementSourceRef = "PDF p. 35 / imp. 574",
            sourcePageRef = PLATE_13_SOURCE_REF,
            note = "PDF p. 17 / imp. 556 : assimilé à Allah Taala / Nacrat Al Kharija."
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 10,
            sourceName = "Mansa Solomani",
            sourceVariants = listOf("Mansa Souleymani", "Mansa Suleymane", "Térémessé dit Diamfa Almamy"),
            canonicalName = "Solomana",
            canonicalAliases = listOf("Solomani"),
            verifiedFourLevelPattern = "1221",
            verifiedFigureId = 10,
            element = GeomanticElement.TERRE,
            orientation = "septentrionale",
            elementSourceRef = "PDF p. 35 / imp. 574",
            sourcePageRef = PLATE_13_SOURCE_REF,
            note = "PDF p. 17 / imp. 556 : Kassibo signale la confusion de Sissoko entre Térémessé (M10) et Janfa almami (M1)."
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 11,
            sourceName = "Badara",
            sourceVariants = listOf("Badara Ali", "Badara Alou", "Saou", "N’Fali dit Badara Sadia", "Ali", "Kalazan"),
            canonicalName = "Badra",
            canonicalAliases = listOf("Saw Badra", "Badra Ali"),
            verifiedFourLevelPattern = "2112",
            verifiedFigureId = 11,
            element = GeomanticElement.AIR,
            orientation = "occidentale",
            elementSourceRef = "PDF p. 35 / imp. 574",
            sourcePageRef = PLATE_13_SOURCE_REF,
            note = "PDF p. 18 / imp. 557 : variantes Badara Ali, Badara Alou ou Saou."
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 12,
            sourceName = "Nunkoro",
            sourceVariants = listOf("Nouhoun", "Anabi Nouhoun", "Nouhou"),
            canonicalName = "Nouhkoro",
            canonicalAliases = listOf("Nouhoun"),
            verifiedFourLevelPattern = "2211",
            verifiedFigureId = 12,
            element = GeomanticElement.TERRE,
            orientation = "septentrionale",
            elementSourceRef = "PDF p. 35 / imp. 574",
            sourcePageRef = PLATE_13_SOURCE_REF,
            printingAnomalyNote = M12_PRINTING_OMISSION_NOTE,
            note = "Tracé complet à quatre niveaux 2211 (Nuṣra Dākhila) confirmé p. 9 / imp. 548, ligne XII."
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 13,
            sourceName = "Lusiné",
            sourceVariants = listOf("Laousina", "Hassan", "Lassina", "Lassiné", "Lusina", "Hossein", "Aluseyni"),
            canonicalName = "Lawsana",
            verifiedFourLevelPattern = "1112",
            verifiedFigureId = 6,
            element = GeomanticElement.EAU,
            orientation = "méridionale",
            elementSourceRef = "PDF p. 35 / imp. 574",
            sourcePageRef = PLATE_13_SOURCE_REF,
            note = "Orthographe « Lusiné » vérifiée sur pp. 10, 13, 19 et 35. Note : coquille imprimée « nocture » p. 35."
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 14,
            sourceName = "Tontigi",
            sourceVariants = listOf("Ladari", "Djiné Moussa", "Jiné Moussa", "Ganian", "Garian"),
            canonicalName = "Tontigui",
            verifiedFourLevelPattern = "1211",
            verifiedFigureId = 5,
            element = GeomanticElement.TERRE,
            orientation = "septentrionale",
            elementSourceRef = "PDF p. 36 / imp. 575",
            sourcePageRef = PLATE_13_SOURCE_REF,
            note = "PDF p. 20 / imp. 559 : variantes Tontigi (Korondugu), Ladari (Labouret & Travélé), Djiné Moussa / Ganian (Khasso), Garian (Bélédougou)."
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 15,
            sourceName = "Mori Sumana",
            sourceVariants = listOf("Mori Soumana", "Mori Zumana", "Ousmane", "Ansoumane", "Soumana"),
            canonicalName = "Ousmana",
            canonicalAliases = listOf("Zounana"),
            verifiedFourLevelPattern = "2121",
            verifiedFigureId = 16,
            element = GeomanticElement.AIR,
            orientation = "orientale",
            elementSourceRef = "PDF p. 36 / imp. 575",
            sourcePageRef = PLATE_13_SOURCE_REF,
            note = "PDF p. 20 / imp. 559 : Mori Soumana (Kaïtina), Ousmane (Labouret & Travélé / Bélédougou), Ansoumane (Sissoko), Soumana (Bélédougou). Orientation imprimée p. 36 : « figure d’air, orientale » (conservée telle qu’imprimée)."
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 16,
            sourceName = "Jamati Moussa",
            sourceVariants = listOf("Siké", "Moussa", "Moussa Tiké"),
            canonicalName = "Siké",
            canonicalAliases = listOf("Sigué", "Moussa"),
            verifiedFourLevelPattern = "2222",
            verifiedFigureId = 15,
            element = GeomanticElement.FEU,
            orientation = "occidentale",
            elementSourceRef = "PDF p. 36 / imp. 575",
            sourcePageRef = PLATE_13_SOURCE_REF,
            note = "Orientation imprimée p. 36 : « figure de feu, occidentale » (conservée telle qu’imprimée)."
        )
    )

    /**
     * Tableau I — PDF p. 9 / imp. 548 : « Tableau d’Ez Zenati ».
     * Conservé séparément de la planche p. 13 et des tableaux p. 10.
     */
    val ezZenatiTableP9: List<KassiboEzZenatiRow> = listOf(
        KassiboEzZenatiRow("I", 1, "1121", 1, "Al Kousadji", "Ioussoufou — maison du demandeur", "feu et est", "Gémeaux ou Vierge", "Mercure / mercredi / vif argent", "Al kausaji (qui a la barbe rare)"),
        KassiboEzZenatiRow("II", 2, "1222", 2, "Dahika", "Adama — maison des biens", "feu et est", "Sagittaire ou Poissons", "Jupiter / jeudi / étain", "Adaika (le rire)"),
        KassiboEzZenatiRow("III", 3, "2111", 3, "Otba ed dakhel", "Mahdiou — maison de la famille, des frères et sœurs", "vent et est", "Sagittaire ou Poissons", "Jupiter / jeudi / étain", "Utuba dahili (le seuil intérieur de l’entrée)", "Libellé et orientation « vent et est » conservés tels qu’imprimés p. 9."),
        KassiboEzZenatiRow("IV", 4, "2212", 4, "Al Bayada", "Idrissa — maison du pays", "eau et nord", "Écrevisse", "Lune / lundi / argent", "Al bayada (la blancheur)"),
        KassiboEzZenatiRow("V", 5, "1111", 13, "Et Tariqi", "Ibrahima — maison des enfants et des nouvelles", "eau et nord", "Écrevisse", "Lune / lundi / argent", "Et tariqi (le chemin, la route)"),
        KassiboEzZenatiRow("VI", 6, "1212", 14, "Gabda el Khakhidja", "Issa — maison des maladies et des esclaves", "eau et nord", "Scorpion et Bélier", "Mars / mardi / fer", "Kabula haraji (la poignée entrante)"),
        KassiboEzZenatiRow("VII", 7, "2122", 7, "Al Omra", "Oumarou — maison du mariage et des époux", "vent et sud", "Scorpion et Bélier", "Mars / mardi / fer", "Al humura ou el omra (la rougeur)"),
        KassiboEzZenatiRow("VIII", 8, "2221", 8, "Al Mangoussi", "Ayouba — maison de la mort et des angoisses", "terre et ouest", "Scorpion et Bélier", "Mars / mardi / fer", "Al mankusu (le renversé)"),
        KassiboEzZenatiRow("IX", 9, "1122", 9, "Nacrat al Kharidja", "Allah Taala — maison des voyages", "feu et est", "Lion", "Soleil / dimanche / or", "Nasara haraji (la victoire sortante)"),
        KassiboEzZenatiRow("X", 10, "1221", 10, "Et Tiqaf", "Souleymani — maison de la puissance publique et de l’autorité", "terre et ouest", "Capricorne et Verseau", "Saturne / samedi / plomb", "Ackaf et thaqâfa (l’intelligence, l’instruction)"),
        KassiboEzZenatiRow("XI", 11, "2112", 11, "Al Radjah", "Ali — maison de la tutelle et de la protection des grands sur les humbles", "vent et sud", "Capricorne et Verseau", "Saturne / samedi / plomb", "Ijitimay (l’union, la rencontre)"),
        KassiboEzZenatiRow("XII", 12, "2211", 12, "Nacrat ed dakhel", "Nouhoun — maison des ennemis", "terre et ouest", "Taureau et Balance", "Vénus / vendredi / cuivre", "Nasara dahili (la victoire)", "Confirme le tracé complet à quatre niveaux 2211."),
        KassiboEzZenatiRow("XIII", 13, "1112", 6, "Otba el kakhidja", "Housseini — maison des renseignements divers", "eau et nord", "Bélier et Scorpion", "Mars / mercredi / fer", "Utaba haraji (le seuil extérieur : de sortie)"),
        KassiboEzZenatiRow("XIV", 14, "1211", 5, "Naqi el khaddi", "Iounous — maison des renseignements divers", "terre et ouest", "Taureau et Balance", "Vénus / vendredi / cuivre", "Nakiya Liuda (l’imberbe, celui dont la force est pure)"),
        KassiboEzZenatiRow("XV", 15, "2121", 16, "Gabda ed dakhel", "Ousmani — maison du juge", "vent et sud", "Lion", "Soleil / dimanche / or", "Habula dahili (la poignée entrante)"),
        KassiboEzZenatiRow("XVI", 16, "2222", 15, "Al Djemaa", "Moussa — maison des nouvelles de toute nature", "feu et est", "Vierge et Gémeaux", "Mercure / mercredi / vif argent", "Jamaa al Jamaa (l’assemblée, la foule)")
    )

    /**
     * Tableaux II & III — PDF p. 10 / imp. 549 : « Noms des signes » et « Tableau d’Ali Kaïtina ».
     * Conservés séparément du tableau p. 9 et de la planche p. 13.
     */
    val page10ComparisonRows: List<KassiboPage10Row> = listOf(
        KassiboPage10Row(1, "Puer (le garçon)", "Sidjou", "Yonissa", "Dianfa Almamy", "maison du sujet", "Ni so — maison de la vie", "Janfa almami"),
        KassiboPage10Row(2, "Laetitia (la joie)", "Adama", "Adama", "Adama", "maison des biens", "Garigé so — maison de la chance", "Adama"),
        KassiboPage10Row(3, "Caput draconis (la tête du dragon)", "Mahamadi", "Madi", "Maleju", "maison des familiers", "Ba so — maison de la famille, des frères et sœurs utérines", "Maleju"),
        KassiboPage10Row(4, "Albus (le blanc)", "Albâyâlou", "Idrissa", "Albayada", "maison du père", "Fa so — maison du père", "Albayada"),
        KassiboPage10Row(5, "Via (la route)", "Tarika", "Ibrahima", "Tariki Ibrahima", "maison des enfants", "Den so — maison des enfants", "Tariki Ibrahima"),
        KassiboPage10Row(6, "Amissio (la perte)", "Kalazan", "Issa", "N’gansa", "maison de la servitude", "Dimi so — maison des maladies", "N’gansa"),
        KassiboPage10Row(7, "Rubeus (le rouge)", "Lomara", "Oumarou", "Lumara", "maison des adversaires", "Furu so — maison du mariage", "Lumara"),
        KassiboPage10Row(8, "Tristitia (la tristesse)", "Almankeursi", "Yakouba", "Mankussi", "maison de la mort", "Banan so — maison de la mort", "Mankusi"),
        KassiboPage10Row(9, "Fortuna minor (la petite fortune)", "Kalalahoutâlâ", "Kalantala", "Kalalaw", "maison de la religion", "Sira so — maison des voyages", "Kalalaw"),
        KassiboPage10Row(10, "Carcer (la prison)", "Térémessé dit Diamfa Almamy", "Mansa Suleymane", "Mansa Solomani", "maison des honneurs", "Mansaya so — maison de la royauté, des honneurs / autorité publique", "Mansa Souleymani"),
        KassiboPage10Row(11, "Conjunctio (la réunion)", "N’Fali dit Badara Sadia", "Ali", "Badara Ali", "maison des amis", "Jigi so — maison des amis et de la protection", "Badara Ali"),
        KassiboPage10Row(12, "Fortuna major (la grande fortune)", "Anabi Nouhoun (Noé)", "Nouhou", "Nunkoro", "maison des afflictions", "Jugu so — maison des ennemis", "Nunkoro"),
        KassiboPage10Row(13, "Cauda draconis (la queue du dragon)", "Laousina (El Hassan)", "Lassina", "Lusiné", "néant", "Siyoro so — maison des époux (foyer conjugal)", "Lusiné"),
        KassiboPage10Row(14, "Puella (la fille)", "Djiné Moussa ou Ganian", "Ladari", "Tontigi", "néant", "Nafolo so — maison de la fortune, des biens", "Tontigi"),
        KassiboPage10Row(15, "Acquisito (le gain)", "Ansoumane", "Ousmane", "Mori Zumana", "néant", "Kéné so — maison de la connaissance, de la clarté", "Mori Soumana"),
        KassiboPage10Row(16, "Populus (le peuple)", "Siké", "Moussa", "Jamati Moussa", "néant", "Laban so — maison de la fin", "Jamati Moussa")
    )

    /**
     * Retourne la figure interne uniquement lorsque la correspondance est explicitement vérifiée.
     * Aucun repli silencieux vers une autre figure n'est effectué.
     */
    fun resolveVerifiedFigure(entry: KassiboPlateFigureEntry): GeomanticFigure? =
        entry.verifiedFigureId?.let { GeomancyEngine.figureById(it) }

    fun resolveVerifiedFigureById(figureId: Int?): GeomanticFigure? =
        figureId?.let { GeomancyEngine.figureById(it) }
}
