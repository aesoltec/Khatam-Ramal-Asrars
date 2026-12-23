package com.example.geomancy

enum class GeomanticElement(
    val labelFr: String,
    val labelAr: String,
    val colorHex: Long
) {
    FEU("Feu", "نار", 0xFFC63D2F),
    AIR("Air", "هواء", 0xFF2E7D5B),
    EAU("Eau", "ماء", 0xFF28649C),
    TERRE("Terre", "تراب", 0xFF9C6B2C);

    companion object {
        fun fromKeyOrNull(raw: String): GeomanticElement? = when (raw.trim().uppercase()) {
            "FEU", "FIRE", "NAR", "نار" -> FEU
            "AIR", "HAWA", "هواء" -> AIR
            "EAU", "WATER", "MA", "ماء" -> EAU
            "TERRE", "EARTH", "TURAB", "تراب" -> TERRE
            else -> null
        }
    }
}

enum class GeomanticQuality(val labelFr: String, val labelAr: String) {
    SAD("Heureux (Sa'd)", "سعد"),
    NAHS("Néfastes (Nahs)", "نحس"),
    MUMTAZIJ("Mixte (Mumtazij)", "ممتزج")
}

enum class GeomanticMovement(val labelFr: String, val labelAr: String) {
    DAKHIL("Entrant (Dākhil)", "داخل"),
    KHARIJ("Sortant (Khārij)", "خارج"),
    THABIT("Fixe (Thābit)", "ثابت"),
    MUNQALIB("Mobile (Munqalib)", "منقلب")
}

/**
 * Provenance explicite d'une classification ou règle géomantique.
 * Ordre de priorité strict : BOOK_EXPLICIT > UNIVERSAL_FALLBACK > UNKNOWN.
 */
enum class DataProvenance(val labelFr: String) {
    BOOK_EXPLICIT("Classification explicite du livre"),
    UNIVERSAL_FALLBACK("Classification universelle de secours (provisoire)"),
    UNKNOWN("Inconnue / correspondance non établie")
}

enum class VerificationStatus(val labelFr: String) {
    VERIFIED("Vérifié visuellement sur l'original"),
    PROVISIONAL("Provisoire (valeur de secours)"),
    UNVERIFIED("Non vérifié"),
    PRINTING_ANOMALY("Anomalie d'impression / doublon signalé")
}

data class ElementClassification(
    val figureId: Int,
    val element: GeomanticElement?,
    val provenance: DataProvenance,
    val status: VerificationStatus,
    val sourceRef: String,
    val note: String = ""
)

data class BookTaskinSpec(
    val id: String,
    val nameAr: String,
    val nameFr: String,
    val figureIds: List<Int>,
    val printedFigureIds: List<Int> = figureIds,
    val constructionRule: String,
    val usageRule: String,
    val pdfPages: List<Int>,
    val printedPages: List<String>,
    val verificationStatus: VerificationStatus,
    val notes: String = ""
)

data class PendingVerification(
    val id: String,
    val description: String,
    val pdfPages: List<Int>,
    val printedPages: List<String>
)

data class FallbackDiscrepancy(
    val figureId: Int,
    val figureNameFr: String,
    val legacyTradName: String,
    val legacyElement: GeomanticElement,
    val fallbackElement: GeomanticElement?,
    val issueFr: String
)

data class GeomanticFigure(
    val id: Int,
    val nameAr: String,
    val nameFr: String,
    val tradName: String,
    val lettersAr: String,
    val element: GeomanticElement,
    val planetAr: String,
    val planetFr: String,
    val zodiacAr: String,
    val zodiacFr: String,
    val quality: GeomanticQuality,
    val movement: GeomanticMovement,
    val isMasculine: Boolean,
    val bazdahValue: Int,
    val bodyPartFr: String,
    val bodyPartAr: String,
    val rows: List<Boolean>, // [Feu, Air, Eau, Terre] : false = 1 point (Fard •), true = 2 points / trait (Zouj —)
    val canonicalName: String = "",
    val aliases: List<String> = emptyList()
) {
    val dotCount: Int get() = rows.sumOf { if (it) 2 else 1 }
    val binaryCode: String get() = rows.joinToString("") { if (it) "2" else "1" }
}

data class HouseMeta(
    val number: Int,
    val nameAr: String,
    val nameFr: String,
    val shortFr: String,
    val element: GeomanticElement,
    val tierLabelFr: String
)

data class TaskinDefinition(
    val id: String,
    val nameFr: String,
    val nameAr: String,
    val sourceRef: String,
    val ruleSummaryFr: String,
    val figureIds: List<Int> // 16 figure IDs in house order 1..16
)

data class GeomanticShieldTheme(
    val id: String,
    val titleFr: String,
    val titleAr: String,
    val sourceRef: String,
    val descriptionFr: String,
    val interpretationBullets: List<String>,
    val houses: List<GeomanticFigure> // M1..M16 (size 16)
)

data class AbjadLetter(
    val letter: String,
    val nameFr: String,
    val value: Int,
    val figureId: Int
)

/**
 * Référentiel géométrique universel commun à tous les ouvrages.
 * Contient les 16 figures canoniques (IDs 1..16 et codes binaires 1/2),
 * les 16 maisons de référence et la classification élémentaire de secours provisoire.
 */
object GeomancyData {

    /**
     * Les 16 figures universelles (IDs 1..16 stables dans toute l'application).
     * Convention : rows = [Feu, Air, Eau, Terre], false = 1 point (Fard), true = 2 points/trait (Zouj).
     * Attention : le champ [GeomanticFigure.element] conserve la valeur historique héritée de l'application ;
     * pour résoudre l'élément avec provenance explicite et priorité par livre, utiliser [resolveElement].
     */
    val allFigures: List<GeomanticFigure> = listOf(
        GeomanticFigure(
            id = 1,
            nameAr = "الجودلة",
            nameFr = "Al-Jawdala",
            tradName = "Djanfa Almami",
            lettersAr = "ط ذ",
            element = GeomanticElement.FEU,
            planetAr = "زهرة / الرأس",
            planetFr = "Vénus / Caput",
            zodiacAr = "الحمل",
            zodiacFr = "Bélier",
            quality = GeomanticQuality.SAD,
            movement = GeomanticMovement.THABIT,
            isMasculine = true,
            bazdahValue = 1,
            bodyPartFr = "Tête",
            bodyPartAr = "الرأس",
            rows = listOf(false, false, true, false),
            canonicalName = "Sedjou",
            aliases = listOf("Sédjou", "Djanfa Almami")
        ),
        GeomanticFigure(
            id = 2,
            nameAr = "الأحيان",
            nameFr = "Al-Ihyan",
            tradName = "Adama",
            lettersAr = "ا ف",
            element = GeomanticElement.FEU,
            planetAr = "المشتري",
            planetFr = "Jupiter",
            zodiacAr = "الحمل / القوس",
            zodiacFr = "Bélier",
            quality = GeomanticQuality.SAD,
            movement = GeomanticMovement.DAKHIL,
            isMasculine = true,
            bazdahValue = 3,
            bodyPartFr = "Visage & Front",
            bodyPartAr = "الجبهة",
            rows = listOf(false, true, true, true),
            canonicalName = "Adama",
            aliases = emptyList()
        ),
        GeomanticFigure(
            id = 3,
            nameAr = "راية الفرح",
            nameFr = "Rayat al-Farah",
            tradName = "Malidjou",
            lettersAr = "ز ث",
            element = GeomanticElement.AIR,
            planetAr = "المشتري / الشمس",
            planetFr = "Jupiter / Soleil",
            zodiacAr = "القوس",
            zodiacFr = "Sagittaire",
            quality = GeomanticQuality.SAD,
            movement = GeomanticMovement.KHARIJ,
            isMasculine = true,
            bazdahValue = 6,
            bodyPartFr = "Jambe gauche",
            bodyPartAr = "الساق الأيسر",
            rows = listOf(true, false, false, false),
            canonicalName = "Malidou",
            aliases = listOf("Malidjou")
        ),
        GeomanticFigure(
            id = 4,
            nameAr = "البياض",
            nameFr = "Al-Bayad",
            tradName = "Bayaro",
            lettersAr = "د ر",
            element = GeomanticElement.EAU,
            planetAr = "عطارد / القمر",
            planetFr = "Mercure / Lune",
            zodiacAr = "الحوت",
            zodiacFr = "Poissons",
            quality = GeomanticQuality.SAD,
            movement = GeomanticMovement.DAKHIL,
            isMasculine = false,
            bazdahValue = 10,
            bodyPartFr = "Main droite",
            bodyPartAr = "اليد اليمنى",
            rows = listOf(true, true, false, true),
            canonicalName = "Bayaro",
            aliases = emptyList()
        ),
        GeomanticFigure(
            id = 5,
            nameAr = "نقي الخد",
            nameFr = "Naqi al-Khad",
            tradName = "Kalalaw",
            lettersAr = "ي ض",
            element = GeomanticElement.EAU,
            planetAr = "المريخ / الزهرة",
            planetFr = "Mars / Vénus",
            zodiacAr = "الميزان",
            zodiacFr = "Balance",
            quality = GeomanticQuality.MUMTAZIJ,
            movement = GeomanticMovement.MUNQALIB,
            isMasculine = true,
            bazdahValue = 15,
            bodyPartFr = "Poitrine",
            bodyPartAr = "الصدر",
            rows = listOf(false, true, false, false),
            canonicalName = "Tontigui",
            aliases = emptyList()
        ),
        GeomanticFigure(
            id = 6,
            nameAr = "عتبة خارجة",
            nameFr = "Utba Kharija",
            tradName = "Lawsana",
            lettersAr = "ح خ",
            element = GeomanticElement.AIR,
            planetAr = "زهرة / الذنب",
            planetFr = "Vénus / Cauda",
            zodiacAr = "القوس",
            zodiacFr = "Sagittaire",
            quality = GeomanticQuality.NAHS,
            movement = GeomanticMovement.KHARIJ,
            isMasculine = false,
            bazdahValue = 21,
            bodyPartFr = "Épaule droite",
            bodyPartAr = "الكتف الأيمن",
            rows = listOf(false, false, false, true),
            canonicalName = "Lawsana",
            aliases = emptyList()
        ),
        GeomanticFigure(
            id = 7,
            nameAr = "حمرة",
            nameFr = "Humra",
            tradName = "Lomara",
            lettersAr = "ج ق",
            element = GeomanticElement.AIR,
            planetAr = "المريخ",
            planetFr = "Mars",
            zodiacAr = "العقرب",
            zodiacFr = "Scorpion",
            quality = GeomanticQuality.NAHS,
            movement = GeomanticMovement.DAKHIL,
            isMasculine = true,
            bazdahValue = 28,
            bodyPartFr = "Cuisse droite",
            bodyPartAr = "الفخذ الأيمن",
            rows = listOf(true, false, true, true),
            canonicalName = "Lomara",
            aliases = emptyList()
        ),
        GeomanticFigure(
            id = 8,
            nameAr = "انكيس",
            nameFr = "Ankis",
            tradName = "Mangoussi",
            lettersAr = "ب ص",
            element = GeomanticElement.TERRE,
            planetAr = "زحل",
            planetFr = "Saturne",
            zodiacAr = "الجدي",
            zodiacFr = "Capricorne",
            quality = GeomanticQuality.NAHS,
            movement = GeomanticMovement.KHARIJ,
            isMasculine = false,
            bazdahValue = 36,
            bodyPartFr = "Dos & Reins",
            bodyPartAr = "الظهر",
            rows = listOf(true, true, true, false),
            canonicalName = "Mangouchi",
            aliases = listOf("Mangoussi")
        ),
        GeomanticFigure(
            id = 9,
            nameAr = "نصرة خارجة",
            nameFr = "Nusra Kharija",
            tradName = "Solomani",
            lettersAr = "ه ش",
            element = GeomanticElement.FEU,
            planetAr = "الشمس",
            planetFr = "Soleil",
            zodiacAr = "الأسد",
            zodiacFr = "Lion",
            quality = GeomanticQuality.SAD,
            movement = GeomanticMovement.KHARIJ,
            isMasculine = true,
            bazdahValue = 45,
            bodyPartFr = "Épaule gauche",
            bodyPartAr = "الكتف الأيسر",
            rows = listOf(false, false, true, true),
            canonicalName = "Kalalaw",
            aliases = emptyList()
        ),
        GeomanticFigure(
            id = 10,
            nameAr = "عقلة",
            nameFr = "Uqla",
            tradName = "Tontigui",
            lettersAr = "ن",
            element = GeomanticElement.EAU,
            planetAr = "زحل",
            planetFr = "Saturne",
            zodiacAr = "الدلو",
            zodiacFr = "Verseau",
            quality = GeomanticQuality.NAHS,
            movement = GeomanticMovement.THABIT,
            isMasculine = false,
            bazdahValue = 55,
            bodyPartFr = "Ventre & Flancs",
            bodyPartAr = "البطن والأضلاع",
            rows = listOf(false, true, true, false),
            canonicalName = "Solomana",
            aliases = listOf("Solomani")
        ),
        GeomanticFigure(
            id = 11,
            nameAr = "اجتماع",
            nameFr = "Ijtima'",
            tradName = "Badra Ali",
            lettersAr = "س",
            element = GeomanticElement.AIR,
            planetAr = "الذنب / عطارد",
            planetFr = "Cauda / Mercure",
            zodiacAr = "الجوزاء",
            zodiacFr = "Gémeaux",
            quality = GeomanticQuality.MUMTAZIJ,
            movement = GeomanticMovement.THABIT,
            isMasculine = true,
            bazdahValue = 66,
            bodyPartFr = "Ventre & Cœur",
            bodyPartAr = "القلب",
            rows = listOf(true, false, false, true),
            canonicalName = "Badra",
            aliases = listOf("Saw Badra", "Badra Ali")
        ),
        GeomanticFigure(
            id = 12,
            nameAr = "نصرة داخلة",
            nameFr = "Nusra Dakhila",
            tradName = "Nouhoun",
            lettersAr = "و ت",
            element = GeomanticElement.TERRE,
            planetAr = "الشمس / المشتري",
            planetFr = "Soleil / Jupiter",
            zodiacAr = "الثور",
            zodiacFr = "Taureau",
            quality = GeomanticQuality.SAD,
            movement = GeomanticMovement.DAKHIL,
            isMasculine = false,
            bazdahValue = 78,
            bodyPartFr = "Pied droit",
            bodyPartAr = "القدم الأيمن",
            rows = listOf(true, true, false, false),
            canonicalName = "Nouhkoro",
            aliases = listOf("Nouhoun")
        ),
        GeomanticFigure(
            id = 13,
            nameAr = "طريق",
            nameFr = "Tariq",
            tradName = "Taliki",
            lettersAr = "ع",
            element = GeomanticElement.EAU,
            planetAr = "القمر",
            planetFr = "Lune",
            zodiacAr = "السرطان",
            zodiacFr = "Cancer",
            quality = GeomanticQuality.MUMTAZIJ,
            movement = GeomanticMovement.MUNQALIB,
            isMasculine = true,
            bazdahValue = 91,
            bodyPartFr = "Cou & Gorge",
            bodyPartAr = "الرقبة",
            rows = listOf(false, false, false, false),
            canonicalName = "Taliki",
            aliases = emptyList()
        ),
        GeomanticFigure(
            id = 14,
            nameAr = "قبض خارج",
            nameFr = "Qabd Kharij",
            tradName = "Inzan",
            lettersAr = "ل غ",
            element = GeomanticElement.TERRE,
            planetAr = "القمر / الرأس",
            planetFr = "Lune / Caput",
            zodiacAr = "الجوزاء",
            zodiacFr = "Gémeaux",
            quality = GeomanticQuality.NAHS,
            movement = GeomanticMovement.KHARIJ,
            isMasculine = true,
            bazdahValue = 105,
            bodyPartFr = "Main gauche",
            bodyPartAr = "اليد اليسرى",
            rows = listOf(false, true, false, true),
            canonicalName = "Inzan",
            aliases = emptyList()
        ),
        GeomanticFigure(
            id = 15,
            nameAr = "جماعة",
            nameFr = "Jama'a",
            tradName = "Moussa",
            lettersAr = "م",
            element = GeomanticElement.TERRE,
            planetAr = "عطارد",
            planetFr = "Mercure",
            zodiacAr = "العذراء",
            zodiacFr = "Vierge",
            quality = GeomanticQuality.MUMTAZIJ,
            movement = GeomanticMovement.THABIT,
            isMasculine = false,
            bazdahValue = 120,
            bodyPartFr = "Corps entier",
            bodyPartAr = "سائر الجسد",
            rows = listOf(true, true, true, true),
            canonicalName = "Siké",
            aliases = listOf("Sigué", "Moussa")
        ),
        GeomanticFigure(
            id = 16,
            nameAr = "قبض داخل",
            nameFr = "Qabd Dakhil",
            tradName = "Ousmana",
            lettersAr = "ك ظ",
            element = GeomanticElement.FEU,
            planetAr = "زهرة / القمر",
            planetFr = "Vénus / Lune",
            zodiacAr = "السرطان",
            zodiacFr = "Cancer",
            quality = GeomanticQuality.SAD,
            movement = GeomanticMovement.DAKHIL,
            isMasculine = false,
            bazdahValue = 136,
            bodyPartFr = "Cuisse gauche",
            bodyPartAr = "الفخذ الأيسر",
            rows = listOf(true, false, true, false),
            canonicalName = "Ousmana",
            aliases = listOf("Zounana")
        )
    )

    /**
     * Classification élémentaire universelle de secours (provisoire, tradition ouest-africaine).
     * Ne remplace JAMAIS une classification explicitement présente dans un ouvrage.
     *
     * Correspondance avec les IDs stables 1..16 (vérifiée sur les noms traditionnels `tradName`) :
     * - ID 16 (« Ousmana ») n'apparaît pas sous ce nom dans la liste de référence où #15 est « Zounana = Air » :
     *   elle est donc marquée UNVERIFIED avec element = null afin de ne pas supposer une équivalence non confirmée.
     */
    val universalFallbackElements: Map<Int, ElementClassification> = listOf(
        ElementClassification(1, GeomanticElement.FEU, DataProvenance.UNIVERSAL_FALLBACK, VerificationStatus.PROVISIONAL, "Référentiel de secours (ouest-africain #1)", "Sédjou / Djanfa Almami = Feu"),
        ElementClassification(2, GeomanticElement.FEU, DataProvenance.UNIVERSAL_FALLBACK, VerificationStatus.PROVISIONAL, "Référentiel de secours (ouest-africain #2)", "Adama = Feu"),
        ElementClassification(3, GeomanticElement.AIR, DataProvenance.UNIVERSAL_FALLBACK, VerificationStatus.PROVISIONAL, "Référentiel de secours (ouest-africain #3)", "Malidou / Malidjou = Air"),
        ElementClassification(4, GeomanticElement.EAU, DataProvenance.UNIVERSAL_FALLBACK, VerificationStatus.PROVISIONAL, "Référentiel de secours (ouest-africain #4)", "Bayaro = Eau"),
        ElementClassification(5, GeomanticElement.FEU, DataProvenance.UNIVERSAL_FALLBACK, VerificationStatus.PROVISIONAL, "Référentiel de secours (ouest-africain #9)", "Kalalaw = Feu (legacy GeomancyData = EAU)"),
        ElementClassification(6, GeomanticElement.EAU, DataProvenance.UNIVERSAL_FALLBACK, VerificationStatus.PROVISIONAL, "Référentiel de secours (ouest-africain #13)", "Lawsana = Eau (legacy GeomancyData = AIR)"),
        ElementClassification(7, GeomanticElement.AIR, DataProvenance.UNIVERSAL_FALLBACK, VerificationStatus.PROVISIONAL, "Référentiel de secours (ouest-africain #7)", "Lomara = Air"),
        ElementClassification(8, GeomanticElement.TERRE, DataProvenance.UNIVERSAL_FALLBACK, VerificationStatus.PROVISIONAL, "Référentiel de secours (ouest-africain #8)", "Mangouchi / Mangoussi = Terre"),
        ElementClassification(9, GeomanticElement.TERRE, DataProvenance.UNIVERSAL_FALLBACK, VerificationStatus.PROVISIONAL, "Référentiel de secours (ouest-africain #10)", "Solomana / Solomani = Terre (legacy GeomancyData = FEU)"),
        ElementClassification(10, GeomanticElement.TERRE, DataProvenance.UNIVERSAL_FALLBACK, VerificationStatus.PROVISIONAL, "Référentiel de secours (ouest-africain #14)", "Tontigui = Terre (legacy GeomancyData = EAU)"),
        ElementClassification(11, GeomanticElement.AIR, DataProvenance.UNIVERSAL_FALLBACK, VerificationStatus.PROVISIONAL, "Référentiel de secours (ouest-africain #11)", "Badra / Saw Badra / Badra Ali = Air"),
        ElementClassification(12, GeomanticElement.TERRE, DataProvenance.UNIVERSAL_FALLBACK, VerificationStatus.PROVISIONAL, "Référentiel de secours (ouest-africain #12)", "Nouhkoro / Nouhoun = Terre"),
        ElementClassification(13, GeomanticElement.EAU, DataProvenance.UNIVERSAL_FALLBACK, VerificationStatus.PROVISIONAL, "Référentiel de secours (ouest-africain #5)", "Taliki = Eau"),
        ElementClassification(14, GeomanticElement.EAU, DataProvenance.UNIVERSAL_FALLBACK, VerificationStatus.PROVISIONAL, "Référentiel de secours (ouest-africain #6)", "Inzan = Eau (legacy GeomancyData = TERRE)"),
        ElementClassification(15, GeomanticElement.FEU, DataProvenance.UNIVERSAL_FALLBACK, VerificationStatus.PROVISIONAL, "Référentiel de secours (ouest-africain #16)", "Sigué / Siké / Moussa = Feu (legacy GeomancyData = TERRE)"),
        ElementClassification(
            figureId = 16,
            element = null,
            provenance = DataProvenance.UNKNOWN,
            status = VerificationStatus.UNVERIFIED,
            sourceRef = "Référentiel de secours (ouest-africain #15)",
            note = "Équivalence non confirmée entre 'Ousmana' (ID 16, 2121 Qabḍ Dākhil) et 'Zounana = Air' (#15 de la liste de secours)."
        )
    ).associateBy { it.figureId }

    /**
     * Liste explicite des écarts entre la liste de secours ouest-africaine et les valeurs héritées de GeomancyData.kt.
     */
    val fallbackDiscrepancies: List<FallbackDiscrepancy> = listOf(
        FallbackDiscrepancy(5, "Naqi al-Khad", "Kalalaw", GeomanticElement.EAU, GeomanticElement.FEU, "Élément hérité EAU vs secours FEU (#9)"),
        FallbackDiscrepancy(6, "Utba Kharija", "Lawsana", GeomanticElement.AIR, GeomanticElement.EAU, "Élément hérité AIR vs secours EAU (#13)"),
        FallbackDiscrepancy(9, "Nusra Kharija", "Solomani", GeomanticElement.FEU, GeomanticElement.TERRE, "Élément hérité FEU vs secours TERRE (#10)"),
        FallbackDiscrepancy(10, "Uqla", "Tontigui", GeomanticElement.EAU, GeomanticElement.TERRE, "Élément hérité EAU vs secours TERRE (#14)"),
        FallbackDiscrepancy(14, "Qabd Kharij", "Inzan", GeomanticElement.TERRE, GeomanticElement.EAU, "Élément hérité TERRE vs secours EAU (#6)"),
        FallbackDiscrepancy(15, "Jama'a", "Moussa", GeomanticElement.TERRE, GeomanticElement.FEU, "Élément hérité TERRE vs secours FEU (#16)"),
        FallbackDiscrepancy(16, "Qabd Dakhil", "Ousmana", GeomanticElement.FEU, null, "Nom 'Zounana = Air' absent des tradName ; correspondance Ousmana ↔ Zounana à confirmer")
    )

    /**
     * Résolution stricte par priorité :
     * 1. Classification explicitement donnée par le livre (BOOK_EXPLICIT).
     * 2. Classification universelle de secours (UNIVERSAL_FALLBACK).
     * 3. Donnée inconnue (UNKNOWN).
     */
    fun resolveElement(
        figureId: Int,
        bookClassification: ElementClassification?
    ): ElementClassification {
        if (bookClassification != null && bookClassification.element != null) {
            return bookClassification
        }
        val fallback = universalFallbackElements[figureId]
        if (fallback != null && fallback.element != null) {
            return fallback
        }
        return ElementClassification(
            figureId = figureId,
            element = null,
            provenance = DataProvenance.UNKNOWN,
            status = VerificationStatus.UNVERIFIED,
            sourceRef = fallback?.sourceRef ?: "Non référencé",
            note = fallback?.note ?: "Aucune classification explicite ni correspondance de secours confirmée."
        )
    }

    val housesMeta: List<HouseMeta> = listOf(
        HouseMeta(1, "النفس والحياة", "La Vie / Le Consultant", "Âme, corps, intention", GeomanticElement.FEU, "Mères"),
        HouseMeta(2, "المال والكسب", "Les Biens / Finances", "Revenus, acquis", GeomanticElement.TERRE, "Mères"),
        HouseMeta(3, "الإخوة والحركة", "Frères & Trajets", "Proches, déplacements", GeomanticElement.AIR, "Mères"),
        HouseMeta(4, "الآباء والوطن", "Foyer & Parents", "Terre, demeure, fin", GeomanticElement.EAU, "Mères"),
        HouseMeta(5, "الأولاد والأفراح", "Enfants & Joie", "Projets, amour, nouvelles", GeomanticElement.FEU, "Filles"),
        HouseMeta(6, "المرض والخدم", "Maladie & Serviteurs", "Épreuves, obstacles", GeomanticElement.TERRE, "Filles"),
        HouseMeta(7, "النكاح والشريك", "Mariage & Partenaire", "Autrui, adversaire", GeomanticElement.AIR, "Filles"),
        HouseMeta(8, "الموت والخوف", "Secrets & Pertes", "Inconnu, héritage", GeomanticElement.EAU, "Filles"),
        HouseMeta(9, "السفر والدين", "Voyages & Science", "Lointain, spiritualité", GeomanticElement.FEU, "Nièces"),
        HouseMeta(10, "الملك والسلطان", "Pouvoir & Honneur", "Autorité, carrière", GeomanticElement.TERRE, "Nièces"),
        HouseMeta(11, "الرجاء والأصدقاء", "Espoirs & Alliés", "Soutien, vœux", GeomanticElement.AIR, "Nièces"),
        HouseMeta(12, "الأعداء والسجن", "Ennemis cachés", "Blocages, envie", GeomanticElement.EAU, "Nièces"),
        HouseMeta(13, "الشاهد الأيمن", "Témoin Droit (Passé)", "Saisine du demandeur", GeomanticElement.FEU, "Témoins"),
        HouseMeta(14, "الشاهد الأيسر", "Témoin Gauche (Futur)", "Aboutissement de l'objet", GeomanticElement.AIR, "Témoins"),
        HouseMeta(15, "الميزان (القاضي)", "Le Juge (Al-Qadi)", "Verdict suprême (pair)", GeomanticElement.EAU, "Juge"),
        HouseMeta(16, "عاقبة العاقبة", "Conclave (Al-Aqiba)", "Sceau final (M15 + M1)", GeomanticElement.TERRE, "Sentence")
    )

    /**
     * Les 28 lettres de l'Abjad avec leur valeur numérique et leur figure en Taskīn al-Ḥurūf (Bulugh p. 49).
     */
    val abjadLetters: List<AbjadLetter> = listOf(
        AbjadLetter("ا", "Alif", 1, 2),
        AbjadLetter("ب", "Ba", 2, 8),
        AbjadLetter("ج", "Jim", 3, 7),
        AbjadLetter("د", "Dal", 4, 4),
        AbjadLetter("ه", "Ha", 5, 9),
        AbjadLetter("و", "Waw", 6, 12),
        AbjadLetter("ز", "Zay", 7, 3),
        AbjadLetter("ح", "Hha", 8, 6),
        AbjadLetter("ط", "Ta", 9, 1),
        AbjadLetter("ي", "Ya", 10, 5),
        AbjadLetter("ك", "Kaf", 20, 16),
        AbjadLetter("ل", "Lam", 30, 14),
        AbjadLetter("م", "Mim", 40, 15),
        AbjadLetter("ن", "Nun", 50, 10),
        AbjadLetter("س", "Sin", 60, 11),
        AbjadLetter("ع", "Ayn", 70, 13),
        AbjadLetter("ف", "Fa", 80, 2),
        AbjadLetter("ص", "Sad", 90, 8),
        AbjadLetter("ق", "Qaf", 100, 7),
        AbjadLetter("ر", "Ra", 200, 4),
        AbjadLetter("ش", "Shin", 300, 9),
        AbjadLetter("ت", "Ta'", 400, 12),
        AbjadLetter("ث", "Tha", 500, 3),
        AbjadLetter("خ", "Kha", 600, 6),
        AbjadLetter("ذ", "Dhal", 700, 1),
        AbjadLetter("ض", "Dad", 800, 5),
        AbjadLetter("ظ", "Za", 900, 16),
        AbjadLetter("غ", "Ghayn", 1000, 14)
    )
}

/**
 * Façade de compatibilité pour les écrans existants.
 * Délègue le référentiel universel à [GeomancyData] et les calculs géométriques à [GeometryEngine].
 */
object GeomancyEngine {

    val allFigures: List<GeomanticFigure> get() = GeomancyData.allFigures
    val housesMeta: List<HouseMeta> get() = GeomancyData.housesMeta
    val abjadLetters: List<AbjadLetter> get() = GeomancyData.abjadLetters

    fun figureById(id: Int): GeomanticFigure = GeometryEngine.figureById(id)

    fun findFigureByRows(rows: List<Boolean>): GeomanticFigure = GeometryEngine.findFigureByRows(rows)

    fun combineFigures(a: GeomanticFigure, b: GeomanticFigure): GeomanticFigure =
        GeometryEngine.combineFigures(a, b)

    fun oppositeFigure(fig: GeomanticFigure): GeomanticFigure =
        GeometryEngine.oppositeFigure(fig)

    fun buildShieldFromMothers(
        m1: GeomanticFigure,
        m2: GeomanticFigure,
        m3: GeomanticFigure,
        m4: GeomanticFigure
    ): List<GeomanticFigure> = GeometryEngine.buildShieldFromMothers(m1, m2, m3, m4)

    fun nazar(fig: GeomanticFigure): GeomanticFigure = GeometryEngine.nazar(fig)
    fun nutq(fig: GeomanticFigure): GeomanticFigure = GeometryEngine.nutq(fig)
    fun ittisal(fig: GeomanticFigure): GeomanticFigure = GeometryEngine.ittisal(fig)
    fun infisal(fig: GeomanticFigure): GeomanticFigure = GeometryEngine.infisal(fig)
    fun shahid(fig: GeomanticFigure): GeomanticFigure = GeometryEngine.shahid(fig)

    /**
     * Les 8 Tasaqīn globaux existants (conservés pour compatibilité UI en attendant la migration livre par livre).
     */
    val allTaskins: List<TaskinDefinition> = listOf(
        TaskinDefinition(
            id = "zinati_sakan",
            nameFr = "Taskīn Al-Zinātī (Au repos)",
            nameAr = "تسكين السكنى / الزناتي",
            sourceRef = "Madaan PDF p. 41 (imp. 38) • Bulugh PDF p. 58 (imp. 57)",
            ruleSummaryFr = "Ordre classique de demeure au repos : Al-Ihyan ouvre M1 (Feu), Qabd Dakhil M2 (Biens), Uqla en M6 (Épreuve) et Tariq conclut M16.",
            figureIds = listOf(2, 16, 14, 15, 3, 10, 8, 7, 4, 9, 12, 6, 5, 1, 11, 13)
        ),
        TaskinDefinition(
            id = "bazdah",
            nameFr = "Taskīn Bazdaḥ (Nombres)",
            nameAr = "تسكين بزدح / العدد والمدد",
            sourceRef = "Al-Falk Al-Mashhoun PDF pp. 49 & 52 (imp. 47 & 50)",
            ruleSummaryFr = "Règle mathématique « بزدح » : Feu=2, Air=7, Eau=4, Terre=8 (somme mod 16). Associé aux nombres triangulaires 1, 3, 6, 10 … 136 pour calculer les délais.",
            figureIds = listOf(1, 2, 3, 4, 13, 14, 7, 8, 9, 10, 11, 12, 6, 5, 16, 15)
        ),
        TaskinDefinition(
            id = "daira",
            nameFr = "Taskīn Al-Dā’ira (L'Origine)",
            nameAr = "تسكين الدائرة / الأصل",
            sourceRef = "Bulugh PDF p. 58 (imp. 57) • Al-Falk PDF p. 51 (imp. 49)",
            ruleSummaryFr = "Variante répandue dans les traités imprimés (Bulugh p. 57 imp.), inversant notamment (5↔13), (6↔14) et (15↔16) par rapport à Bazdaḥ.",
            figureIds = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16)
        ),
        TaskinDefinition(
            id = "abdah",
            nameFr = "Taskīn Abdaḥ (Cheikh Khalaf)",
            nameAr = "تسكين أبدح",
            sourceRef = "Bulugh PDF p. 58 (imp. 57) • Al-Falk PDF p. 56 (imp. 54) • Madaan PDF p. 46 (imp. 43)",
            ruleSummaryFr = "Progression binaire « أبدح » : Feu=1, Air=2, Eau=4, Terre=8 pour les points ouverts (Fard), Jama'a fermée = 16.",
            figureIds = listOf(2, 7, 9, 4, 14, 11, 6, 8, 10, 16, 1, 12, 5, 3, 13, 15)
        ),
        TaskinDefinition(
            id = "tabia",
            nameFr = "Taskīn Al-Ṭabī‘a (Nature)",
            nameAr = "تسكين الطبيعة",
            sourceRef = "Al-Falk Al-Mashhoun PDF pp. 36 & 58 (imp. 34 & 56)",
            ruleSummaryFr = "M1–M15 sont les 15 maisons uniques engendrées par les 4 Mères (Humra, Al-Ihyan, Utba Kharija, Naqi al-Khad). La 16e case (Al-Jamā‘a, ID 15) représente la somme des 15 maisons — et non M15+M1 (qui donnerait Al-Bayāḍ, ID 4, doublon de M12).",
            figureIds = listOf(7, 2, 6, 5, 3, 14, 12, 8, 9, 16, 1, 4, 10, 13, 11, 15)
        ),
        TaskinDefinition(
            id = "ayqagh",
            nameFr = "Taskīn Ayqaġ (Rangs 1–1000)",
            nameAr = "تسكين أيقغ / المراتب",
            sourceRef = "Al-Falk PDF p. 55 (imp. 53) • Bulugh PDF p. 57 (imp. 56)",
            ruleSummaryFr = "Valeur décimale « أيقغ » des points ouverts : Feu=1, Air=10, Eau=100, Terre=1000, puis réduction par 16.",
            figureIds = listOf(2, 16, 1, 4, 14, 3, 13, 8, 10, 7, 9, 12, 5, 11, 6, 15)
        ),
        TaskinDefinition(
            id = "huruf",
            nameFr = "Taskīn Al-Ḥurūf (Lettres)",
            nameAr = "تسكين الحروف",
            sourceRef = "Bulugh PDF p. 50 (imp. 49) • Al-Falk PDF p. 31 (imp. 29) • Madaan PDF p. 45 (imp. 42)",
            ruleSummaryFr = "Ordre des 28 lettres arabes de l'Abjad réparties sur les 16 figures pour l'extraction des noms (Al-Damir & Al-Ism).",
            figureIds = listOf(2, 8, 7, 4, 9, 12, 3, 6, 1, 5, 16, 14, 15, 10, 11, 13)
        ),
        TaskinDefinition(
            id = "addad",
            nameFr = "Taskīn Al-Aḍdād (Opposés)",
            nameAr = "تسكين الأضداد",
            sourceRef = "Al-Falk Al-Mashhoun PDF p. 53 (imp. 51)",
            ruleSummaryFr = "Chaque paire (M1–M2, M3–M4, …) oppose deux figures complémentaires dont tous les rangs ouverts/fermés sont inversés.",
            figureIds = listOf(1, 4, 2, 3, 14, 16, 7, 5, 9, 12, 8, 6, 13, 15, 10, 11)
        )
    )

    val workedManuscriptThemes: List<GeomanticShieldTheme> = listOf(
        GeomanticShieldTheme(
            id = "zinati_repos",
            titleFr = "Thème au repos — Taskīn Al-Zinātī",
            titleAr = "تخت السكنى للزناتي",
            sourceRef = "Madaan PDF p. 41 (imp. 38) • Bulugh PDF p. 58 (imp. 57)",
            descriptionFr = "Disposition canonique de référence attribuant à chacune des 16 maisons la figure correspondant à sa nature propre.",
            interpretationBullets = listOf(
                "M1 (Al-Ihyan) : ouverture franche et rectitude du consultant.",
                "M2 (Qabd Dakhil) : entrée des biens et conservation de l'acquis.",
                "M6 (Uqla) : entrave ou maladie attachée au lieu de l'épreuve.",
                "M15 (Ijtima') & M16 (Tariq) : réunion des preuves puis mise en mouvement."
            ),
            houses = allTaskins[0].figureIds.map { figureById(it) }
        ),
        GeomanticShieldTheme(
            id = "falk_p29",
            titleFr = "Takht complet — Exemple d'Al-Falk (p. 29 imp.)",
            titleAr = "تخت الفلك المشحون (صفحة ٢٩)",
            sourceRef = "Al-Falk Al-Mashhoun, Bāb 1, p. 29 imp. (PDF p. 31)",
            descriptionFr = "Thème complet tiré par les lettres ف ض ه ح : M1=Al-Ihyan, M2=Naqi al-Khad, M3=Nusra Kharija, M4=Utba Kharija.",
            interpretationBullets = listOf(
                "Les 4 Mères : Al-Ihyan (ف), Naqi al-Khad (ض), Nusra Kharija (ه), Utba Kharija (ح).",
                "Filles M5–M8 : Tariq (13), Nusra Dakhila (12), Qabd Dakhil (16), Humra (7).",
                "Témoins M13 (Ankis, 8) & M14 (Al-Jawdala, 1) produisent le Juge M15 (Nusra Kharija, 9 — 4 pts pairs).",
                "Conclusion M16 (M15 + M1) = Humra (7) : vigilance et force d'action."
            ),
            houses = buildShieldFromMothers(
                figureById(2),
                figureById(5),
                figureById(9),
                figureById(6)
            )
        ),
        GeomanticShieldTheme(
            id = "falk_p34_nature",
            titleFr = "Takht de la Nature — 15 uniques + M16 calculé (p. 34 imp.)",
            titleAr = "تخت تسكين الطبيعة (صفحة ٣٤)",
            sourceRef = "Al-Falk Al-Mashhoun, p. 34 imp. (PDF p. 36)",
            descriptionFr = "Bouclier calculé depuis les 4 Mères [7, 2, 6, 5] : les 15 premières maisons (M1–M15) sont uniques (Al-Jamā‘a absente), tandis que la règle M16 = M15+M1 donne Al-Bayāḍ (ID 4, doublon de M12).",
            interpretationBullets = listOf(
                "M1 (Humra, 7), M2 (Al-Ihyan, 2), M3 (Utba Kharija, 6), M4 (Naqi al-Khad, 5).",
                "M13 (Uqla, 10) et M14 (Tariq, 13) engendrent le Juge M15 = Ijtima' (11 — 4 pts pairs).",
                "Bouclier calculé : M16 = M15 + M1 (11 + 7) = Al-Bayāḍ (ID 4, doublon de M12) — 15 figures uniques.",
                "Taskīn Al-Ṭabī‘a : la 16e case imprimée est Al-Jamā‘a (ID 15, somme des 15 maisons M1–M15), distincte de M15 + M1."
            ),
            houses = buildShieldFromMothers(
                figureById(7),
                figureById(2),
                figureById(6),
                figureById(5)
            )
        ),
        GeomanticShieldTheme(
            id = "bulugh_bab1",
            titleFr = "Illustration pédagogique — Bāb 1 (Bulugh)",
            titleAr = "تخت تعليمي — بلوغ الأمل (باب ١)",
            sourceRef = "Bulugh al-Amal (Al-Toukhi), Bāb 1, pp. 5–7 imp. (PDF pp. 6–8)",
            descriptionFr = "Thème d'exercice illustrant la règle d'engendrement du Bāb 1 (4 Mères → 4 Filles → 4 Nièces → M13/M14 → M15 pair → M16).",
            interpretationBullets = listOf(
                "M1 (Al-Ihyan 1222) et M2 (Qabd Dakhil 2121) annoncent une intention droite et un gain entrant.",
                "M3 (Nusra Dakhila 2211) et M4 (Jama'a 2222) apportent soutien collectif et ancrage solide.",
                "Les Filles M5–M8 redistribuent les quatre éléments vers les Nièces M9–M12.",
                "Vérifie toujours la parité du Juge M15 (nombre pair de points total) avant de conclure sur M16."
            ),
            houses = buildShieldFromMothers(
                figureById(2),
                figureById(16),
                figureById(12),
                figureById(15)
            )
        ),
        GeomanticShieldTheme(
            id = "madaan_p101",
            titleFr = "Takht lithographié — Madaan ul Ramal (p. 101 imp.)",
            titleAr = "تخت تطبيقي — معدن الرمل (صفحة ١٠١)",
            sourceRef = "Madaan ul Ramal (Lucknow), p. 101 imp. (PDF p. 104)",
            descriptionFr = "Cas pratique exact gravé à la page 101 : M1=Al-Bayad, M2=Tariq, M3=Qabd Kharij, M4=Ijtima'.",
            interpretationBullets = listOf(
                "M1 (Al-Bayad) : figure d'Eau en maison du Feu ; valeur d'Eau en Abdaḥ = 4 (4 années d'épreuve).",
                "M7 (Tariq) : figure d'Eau forte dans la 7e maison ; M9 (Al-Jawdala) × M1 (Al-Bayad) = Tariq.",
                "M12 (Naqi al-Khad) : figure mobile néfaste confirmant l'épreuve ; M13 (Ankis) : témoin droit néfaste.",
                "M15 (Uqla) & M16 (Naqi al-Khad) : bouclier fidèle aux 16 figures de la lithographie p. 101."
            ),
            houses = buildShieldFromMothers(
                figureById(4),
                figureById(13),
                figureById(14),
                figureById(11)
            )
        ),
        GeomanticShieldTheme(
            id = "falk_p295",
            titleFr = "Takht de la Zaïrja — Repas du soir (Al-Falk, p. 295)",
            titleAr = "تخت الزايرجة — الفلك المشحون (ص ٢٩٥)",
            sourceRef = "Al-Falk Al-Mashhoun, p. 295 imp. (PDF p. 297)",
            descriptionFr = "Exemple de Zaïrja ramlique : « Quel sera notre repas ce soir ? » — M1=Uqla, M2=Ankis, M3=Qabd Dakhil, M4=Qabd Dakhil.",
            interpretationBullets = listOf(
                "Les 4 Mères : M1 (Uqla), M2 (Ankis), M3 (Qabd Dakhil), M4 (Qabd Dakhil).",
                "Somme des points de Feu ouverts = 8 (8×8=64, mod 9 → 1 = Alif) ; Air ouvert = 7 (7×7=49, mod 12 → 1 = Alif).",
                "Témoins M13 (Al-Ihyan) & M14 (Humra) → Juge M15 (Nusra Kharija) & M16 (Qabd Dakhil)."
            ),
            houses = buildShieldFromMothers(
                figureById(10),
                figureById(8),
                figureById(16),
                figureById(16)
            )
        ),
        GeomanticShieldTheme(
            id = "falk_p360",
            titleFr = "Takht du Ḍamīr marqué (×) — Al-Falk (p. 360)",
            titleAr = "تخت استخراج الضمير — الفلك المشحون (ص ٣٦٠)",
            sourceRef = "Al-Falk Al-Mashhoun, p. 360 imp. (PDF p. 362)",
            descriptionFr = "Démonstration de marquage (×) et comptage du Ḍamīr : M1=Qabd Kharij, M2=Naqi al-Khad, M3=Nusra Kharija, M4=Qabd Dakhil.",
            interpretationBullets = listOf(
                "Le Juge M15 (Nusra Kharija) est identique à M3 : on compte de M3 à M15 (= 13).",
                "En comptant 13 depuis le Juge M15 marqué (×), le compte s'arrête sur M12 qui contient Uqla.",
                "M13 (Al-Ihyan), M14 (Humra), M15 (Nusra Kharija), M16 (Ijtima')."
            ),
            houses = buildShieldFromMothers(
                figureById(14),
                figureById(5),
                figureById(9),
                figureById(16)
            )
        ),
        GeomanticShieldTheme(
            id = "bulugh_marid",
            titleFr = "Thème appliqué du Malade & du Commerce (Bulugh p. 58 imp.)",
            titleAr = "تخت المريض وكسب المال — بلوغ الأمل (ص ٥٨)",
            sourceRef = "Bulugh al-Amal, Bāb fī Bayān al-Taskīn, pp. 57–59 imp. (PDF pp. 58–60)",
            descriptionFr = "Bouclier calculé depuis les mères [1, 2, 2, 7] (M6=Al-‘Aqla, M15=Al-Ijtimā‘). Les mères exactes du scan Bulūgh pp. 58–59 restent à confirmer.",
            interpretationBullets = listOf(
                "M6 (Al-‘Aqla, 10) : reliée dans le texte (p. 59) à la 6e maison du Taskīn Abdaḥ où se trouve Al-Ijtimā‘ (ID 11).",
                "Bouclier calculé [1, 2, 2, 7] : M13 (Al-‘Aqla, 10) et M14 (Ṭarīq, 13) mènent au Juge M15 (Al-Ijtimā‘, 11 — 4 pts pairs).",
                "M16 (M15 + M1 = 11 + 1) = Naqī al-Khadd (ID 5).",
                "Note d'audit : l'ancienne description mentionnait M13=Rāyat al-Faraḥ, M14=Ankīs et M16=Naṣra Khārija (et citait à tort Zinātī M10) — à vérifier sur le scan Bulūgh pp. 58–59."
            ),
            houses = buildShieldFromMothers(
                figureById(1),
                figureById(2),
                figureById(2),
                figureById(7)
            )
        )
    )
}
