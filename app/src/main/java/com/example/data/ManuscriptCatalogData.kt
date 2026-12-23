package com.example.data

import android.content.Context
import com.example.geomancy.GeomancyEngine
import com.example.geomancy.GeomanticFigure
import com.example.geomancy.GeomanticShieldTheme
import com.example.geomancy.TaskinDefinition

enum class ManuscriptId(
    val shortLabel: String,
    val titleFr: String,
    val titleAr: String,
    val authorAndEdition: String,
    val totalPages: Int
) {
    MADAAN(
        shortLabel = "Madaan (110p)",
        titleFr = "Madaan ul Ramal",
        titleAr = "معدن الرمل",
        authorAndEdition = "Édition Lucknow, 1309 Hégire",
        totalPages = 110
    ),
    FALK(
        shortLabel = "Al-Falk (407p)",
        titleFr = "Al-Falk Al-Mashhoun",
        titleAr = "الفلك المشحون في علم الرمل المصون",
        authorAndEdition = "Sheikh Muhammad bin Shamas Al-Bahri • Oman 1431 H / 2010",
        totalPages = 407
    ),
    BULUGH(
        shortLabel = "Bulugh (98p)",
        titleFr = "Bulugh al-Amal",
        titleAr = "بلوغ الأمل في علم الرمل",
        authorAndEdition = "Sheikh Abd al-Fattah al-Toukhi • Beyrouth 1411 H / 1991",
        totalPages = 98
    ),
    KITAB_196(
        shortLabel = "Manuscrit (196p)",
        titleFr = "Kitab fi Ilm al-Ramal",
        titleAr = "مخطوط في علم الرمل",
        authorAndEdition = "Manuscrit calligraphié à l'encre noire & rouge (196 folios)",
        totalPages = 196
    ),
    KHATAM(
        shortLabel = "Khatam (7p)",
        titleFr = "Khatam Souleyman AS",
        titleAr = "خاتم سليمان عليه السلام",
        authorAndEdition = "Traité des 7 Sceaux journaliers & Zikr de la Fatiha",
        totalPages = 7
    ),
    HEBERT(
        shortLabel = "Hébert (94p)",
        titleFr = "Analyse structurale des géomancies",
        titleAr = "التحليل البنيوي للرمل الإفريقي والملغاشي",
        authorAndEdition = "J. C. Hébert • Journal de la Société des Africanistes, 1961",
        totalPages = 94
    ),
    KASSIBO(
        shortLabel = "Kassibo (57p)",
        titleFr = "La géomancie ouest-africaine",
        titleAr = "علم الرمل في غرب إفريقيا",
        authorAndEdition = "Bréhima Kassibo • Cahiers d'études africaines, 1992",
        totalPages = 57
    ),
    QAWL_JAMI(
        shortLabel = "Cheikh Sās (58p)",
        titleFr = "Al-Qawl al-Jami' fi 'Ilm al-Raml",
        titleAr = "القول الجامع في علم الرمل",
        authorAndEdition = "Cheikh Mohammed Sās (الشيخ محمد ساس)",
        totalPages = 58
    ),
    AIDE_GEOMANCIE(
        shortLabel = "Guide Pratique (45p)",
        titleFr = "Aide à la Géomancie",
        titleAr = "دليل وتفسير علم الرمل",
        authorAndEdition = "Guide pratique (Khamballah, Duval & Fludd)",
        totalPages = 45
    ),
    AMALI_RAML(
        shortLabel = "Amali Raml (125p)",
        titleFr = "‘Amali Kitab Raml",
        titleAr = "عملی کتاب رمل",
        authorAndEdition = "Pandit Krishan Kumar Jaiteley Lahoria • Amritsar",
        totalPages = 125
    ),
    KHULASAT_RAML(
        shortLabel = "Khulāṣa (61p)",
        titleFr = "Khulāṣat al-Raml (Fālnāmeh)",
        titleAr = "خلاصة الرمل (مجموعة فالنامه رمل)",
        authorAndEdition = "Recueil classique indo-persan de géomancie",
        totalPages = 61
    ),
    MANBA_USUL(
        shortLabel = "Al-Būnī (170p)",
        titleFr = "Manba' Uṣūl al-Ḥikmah",
        titleAr = "منبع أصول الحكمة",
        authorAndEdition = "Imam Abū al-‘Abbās Aḥmad ibn ‘Alī al-Būnī • Le Caire",
        totalPages = 170
    )
}

data class TocSection(
    val startPage: Int,
    val endPage: Int,
    val arabicTitle: String,
    val frenchTitle: String
)

sealed interface PageVisual {
    data class WorkedShield(val theme: GeomanticShieldTheme) : PageVisual
    data class TaskinStrip(val taskin: TaskinDefinition) : PageVisual
    data object FiguresPlate : PageVisual
    data object NisabMatrixPreview : PageVisual
    data object AbjadPlate : PageVisual
    data object BazdahNumbersPlate : PageVisual
    data object KhatamGridPlate : PageVisual
    data object KhatamSevenDaysPlate : PageVisual
    data object HouseClassificationPlate : PageVisual
    data object CardinalDirectionsPlate : PageVisual
    data object DamirExtractionSchema : PageVisual
    data object AddadPairsPlate : PageVisual
    data object MuthallathDamirPlate : PageVisual
    data object SahihKadhibPlate : PageVisual
    data object KhusumaTrialSchema : PageVisual
    data object FourNaturesPlate : PageVisual
    data object WitnessesSchema : PageVisual
    data object WitnessesAndNaturesPlate : PageVisual
    data object KassiboEzZenatiTable : PageVisual
    data object KassiboComparativeTablesP10 : PageVisual
    data class LetterGridPlate(
        val titleAr: String,
        val titleFr: String,
        val caption: String,
        val rows: List<List<Pair<String, Int>>>
    ) : PageVisual
    data class FigureSpotlight(val figures: List<GeomanticFigure>, val caption: String) : PageVisual
}

data class ManuscriptPageContent(
    val pageNumber: Int,
    val manuscript: ManuscriptId,
    val section: TocSection,
    val arabicTitle: String,
    val frenchTitle: String,
    val originalReference: String,
    val bodyText: String,
    val visual: PageVisual?
)

object ManuscriptCatalog {

    val tocByManuscript: Map<ManuscriptId, List<TocSection>> = mapOf(
        ManuscriptId.MADAAN to listOf(
            TocSection(1, 3, "الغلاف وفهرس المطبعة", "Couverture & catalogue de l'éditeur (Lucknow)"),
            TocSection(4, 4, "صفحة العنوان — معدن الرمل", "Page de titre officielle (p. 1 imp. / 1309 H)"),
            TocSection(5, 14, "المقدمة والفوائد الثلاث", "Muqaddima : Adam (AS), Daniel (AS) & les 3 Fā’ida"),
            TocSection(15, 24, "الباب ١: الضرب والانقلاب والجدول", "Bāb 1 : Frappe, Inqilāb, figures muettes & Tableau (p. 24)"),
            TocSection(25, 39, "البيوت والسير والتكرار والصدور", "16 Maisons (Al-Ṭūsī), Sayr, Takrār & lexique Q/R"),
            TocSection(40, 47, "الباب ٢: التساكين الستة", "Bāb 2 : Les 6 Cercles de Taskīn (Zinātī p. 41 → Abjad)"),
            TocSection(48, 50, "الباب ٣: أحكام الطوسي على البيوت", "Bāb 3 : Jugements généraux d'Al-Ṭūsī sur les 12 Maisons"),
            TocSection(51, 93, "الباب ٤: أحكام الأشكال ١٦ (ترتيب الزناتي)", "Bāb 4 : Dictionnaire des 16 Figures (ordre Al-Zinātī)"),
            TocSection(94, 103, "الباب ٥: الشواهد والنواظر والضمير", "Bāb 5 : Shawāhid, Nawāẓir, Ḍamīr & cas pratiques"),
            TocSection(104, 106, "تخت تطبيقي كامل (ص ١٠١ مطبوع / ١٠٤ PDF)", "Étude de cas complète — Takht p. 101 imp. (PDF 104)"),
            TocSection(107, 110, "الخاتمة وطبع لكناؤ وصفحات ختامية", "Khātima, colophon de Lucknow (1309 H) & garde finale")
        ),
        ManuscriptId.FALK to listOf(
            TocSection(1, 10, "الغلاف والصورة وصفحة التقديم", "Couverture, portrait d'Al-Baḥrī & page Taqdīm"),
            TocSection(11, 20, "تقديم البوسعيدي والمحروقي ومقدمة البحري", "Préfaces Al-Busa‘īdī / Al-Maḥrūqī & Muqaddima"),
            TocSection(21, 30, "التمهيد والقصيدة والأشكال ووضع الخط", "Tamhīd (Qaṣīda d'Al-Bādī), 16 Figures & Waḍ‘ al-Khaṭṭ"),
            TocSection(31, 35, "تخت ص ٢٩ وشروط الكمال والأقسام", "Takht modèle (p. 29 imp. / PDF 31) & Shurūṭ al-Kamāl"),
            TocSection(36, 59, "تساكين الطبيعة والحروف وبزدح وأبدح", "Taskīn al-Ṭabī‘a (PDF 36), Ḥurūf, Bazdaḥ & Abdaḥ"),
            TocSection(60, 90, "البروج والطبائع والمعادن وتخصص البيوت", "Burūj, métaux, climats, mois & spécialisation M1–M16"),
            TocSection(91, 147, "الأحكام: الصدق والزواج والحمل والتجارة", "Aḥkām : Ṣidq/Kadhib, mariage, grossesse & négoce"),
            TocSection(148, 226, "السلطان والخصومة والسرقة والسفر والضمير", "Litiges, armées, vol, trésors, voyages, malade & Ḍamīr"),
            TocSection(227, 267, "النظر والنطق والاتصال والعدد والمدة", "Naẓar, Nuṭq, Ittiṣāl, Infiṣāl & calcul des Délais"),
            TocSection(268, 318, "استخراج الضمير والزايرجة (ص ٢٩٥)", "Extraction du Ḍamīr, Zaïrja (PDF 297) & cas avancés"),
            TocSection(319, 355, "أقوال أرسطاطاليس في الأشكال الستة عشر", "Dits d'Aristote sur les 16 Figures (ordre du Fihrist)"),
            TocSection(356, 390, "المفردات وتخت ص ٣٦٠ والترحيل والقرعة", "Mufradāt, Takht (PDF 362), Tarḥīl & 28 Tables Qur‘a"),
            TocSection(391, 403, "فهرست الكتاب الأصلي", "Fihrist — Table des matières originale complète"),
            TocSection(404, 407, "خاتمة الطبع العمانية (٢٥٧ / ٢٠٠٩)", "Colophon officiel d'Oman (تمت بحمد الله)")
        ),
        ManuscriptId.BULUGH to listOf(
            TocSection(1, 5, "الغلاف وصورة الطوخي وبيانات الطبع", "Couverture, portrait d'Al-Tūkhī & édition Beyrouth 1991"),
            TocSection(6, 13, "الباب ١–٨: الضرب والأوتاد والعدد والمدد", "Bāb 1–8 : Frappe, Awtād, 4 Éléments, Directions & Bazdaḥ"),
            TocSection(14, 27, "الباب ٩–١٦: الضمير وتسكين الحروف والخبيئة", "Bāb 9–16 : Ḍamīr, Taskīn al-Ḥurūf, Khabī’a & Aḍdād"),
            TocSection(28, 49, "الباب ١٧–٤٠: أحكام الرمل وفصل المدينة", "Bāb 17–40 : Vol, Voyage, Mariage, Ville assiégée & Ḍamīr"),
            TocSection(50, 51, "لوحة الأشكال (ص ٤٩) وأعداد بزدح (ص ٥٠)", "Planche 16 Figures (PDF 50) & Nombres Bazdaḥ (PDF 51)"),
            TocSection(52, 62, "قواعد الضمير والتساكين وأمثلة تطبيقية", "Ḍamīr, Qalb al-Ramal, Bayān al-Taskīn & cas appliqués"),
            TocSection(63, 72, "فصل الحلي والملامح والأعداء والسرقة", "Maladie, Portraits des 16 Figures, Noms, Vol & Marques"),
            TocSection(73, 93, "حلول الأشكال الستة عشر في البيوت", "Ḥulūl al-Ashkāl : les 16 Figures × 16 Maisons (ordre Bulūgh)"),
            TocSection(94, 98, "النسب الكبرى (ص ٩٣) والتربيع والخصومة", "Al-Nisab al-Kubrā (PDF 94), Tarbī‘, Ṣidq & Khuṣūma")
        ),
        ManuscriptId.KITAB_196 to listOf(
            TocSection(1, 6, "الغلاف والشبكة (٤×٤) وأول تخت أحمر", "Couverture, Grille 4×4 + Abjad (fol. 2) & Takht rouge (fol. 6)"),
            TocSection(7, 27, "الأوتاد والملامح والدعاء وجدول الخسف", "Awtād, Portraits (11–18), Du‘ā (19) & Table 9×5 (22)"),
            TocSection(28, 45, "الأرجوزة الرملية المنظومة", "Poème didactique (Urjūza en rajaz à 2 hémistiches)"),
            TocSection(46, 71, "باب السارق ودورة الأشكال وباب المرض", "Bāb al-Sāriq (46–49), Cycle 16 Figures (50–64) & Maraḍ (65–71)"),
            TocSection(72, 104, "حكم السائل والقرعة والجدول الكبير", "Encyclopédie du Consultant (72–99), Qur‘a (100) & Table 12×3 (104)"),
            TocSection(105, 120, "الأحكام والدوائر الثلاث (١١٢، ١١٣، ١١٥) والزايجة", "Jugements, 3 Roues circulaires (fol. 112, 113, 115) & Table 120"),
            TocSection(121, 166, "كنز الأسرار والأوفاق ورسوم الحمر", "Kanz al-Asrār, Awfāq 4×4/5×5, Zodiaque & diagrammes (148–149)"),
            TocSection(167, 196, "رسالة البيوت النهائية والملاحق الختامية", "Grand Traité des 16 Maisons (167–187), notes & garde Abjad (188–196)")
        ),
        ManuscriptId.KHATAM to listOf(
            TocSection(1, 1, "تقديم خاتم سليمان وأم الكتاب (الفاتحة)", "Présentation de Khatam Souleyman AS & Ummul Kitāb (Fātiḥa)"),
            TocSection(2, 3, "الطرق الثلاث وأوراد الأسبوع والخواتم (٧×٧)", "Les 3 Pratiques, Zikr 7 jours (100×), Khawātim 7×7 & Heures"),
            TocSection(4, 6, "الأسئلة والأجوبة: البخور والغسل والمدة والخاتم", "Questions & Réponses : fumigation, lavage, durée, RTL & bague"),
            TocSection(7, 7, "الملاحق والإشارات الختامية", "Notes finales et références annexes du recueil")
        ),
        ManuscriptId.HEBERT to listOf(
            TocSection(1, 2, "الغلاف وبيانات النشر والفهرس", "Page de titre, notice bibliographique & sommaire"),
            TocSection(3, 7, "المقدمة وتاريخ الرمل وأنظمة الكتابة", "Introduction : Astromancie, origine arabe & écritures africaines"),
            TocSection(8, 12, "القسم ١: الرموز المصورة وأشكال فلكور", "Section I : Idéogrammes des 16 figures & Flacourt (1658)"),
            TocSection(13, 26, "القسم ٢: البيوت الستة عشر وهيئة المحكمة", "Section II : Les 16 Maisons, Tribunal & Sikidy malgache (16–32)"),
            TocSection(27, 34, "القسم ٣ (أ): الترتيب الفلكي البروجي في القمر", "Section III A : Classement zodiacal aux Comores & constellations"),
            TocSection(35, 47, "القسم ٣ (ب–و): الترتيبات الزوجية وإيفا والرياضيات", "Section III B–F : Pairs/Impairs, Ifa/Fa, mathématiques & prophètes"),
            TocSection(48, 50, "القسم ٤: تشريح جسد الإنسان بالأشكال", "Section IV : Correspondance anatomique (Hermès Trismégiste)"),
            TocSection(51, 55, "القسم ٥: الأنظمة المبسطة في إفريقيا", "Section V : Systèmes simplifiés (Sara, Agûmaga, Touareg, Sikidy joria)"),
            TocSection(56, 58, "القسم ٦: أصل الرمل بين العرب واليونان", "Section VI : Origine arabe ou grecque (Évangile, Pythagore, Idriss)"),
            TocSection(59, 74, "القسم ٧: التطور البنيوي والحساب الثنائي", "Section VII : Évolution structurale, Yi-King, algèbre modulo 2 & écriture"),
            TocSection(75, 90, "الوثائق: دراسة مقارنة للأشكال الستة عشر", "Documents : Étude philologique comparée des 16 figures"),
            TocSection(91, 94, "فهرس الجداول الخمسة والعشرين والمراجع", "Inventaire des 25 tableaux & bibliographie historique (1845–1961)")
        ),
        ManuscriptId.KASSIBO to listOf(
            TocSection(1, 5, "المقدمة وأصل الرمل الكلاسيكي", "Introduction & origine de la géomancie classique (pp. 540–544)"),
            TocSection(6, 8, "الأنظمة الغرب-إفريقية والدراسة المقارنة", "Les systèmes ouest-africains & étude comparative (pp. 545–547)"),
            TocSection(9, 11, "الجداول المقارنة للزناتي وكايتينا", "Tableaux comparatifs (Ez Zenati p. 9, Noms & Ali Kaïtina p. 10)"),
            TocSection(12, 20, "تاريخ البيوت والأشكال ولوحة ص ١٣", "Histoire des maisons et des figures & planche au repos p. 13 (pp. 551–559)"),
            TocSection(21, 28, "الأنظمة المختصرة أو المتفرعة", "Les systèmes dégradés & analyses comparées (pp. 560–567)"),
            TocSection(29, 31, "الأنظمة الإفريقية", "Les systèmes africains (pp. 568–570)"),
            TocSection(32, 43, "قوة العلامات ورمزية الأشكال والصدقات", "Pouvoir des signes, symbolisme & sarakas d’Ali Kaïtina (pp. 571–582)"),
            TocSection(44, 48, "الرمل والمجتمع الإفريقي", "Géomancie et société africaine (pp. 583–587)"),
            TocSection(49, 53, "تلاقي الثقافات", "La convergence des cultures (pp. 588–592)"),
            TocSection(54, 57, "الخاتمة والمراجع", "En guise de conclusion & bibliographie (pp. 593–596)")
        ),
        ManuscriptId.QAWL_JAMI to listOf(
            TocSection(1, 4, "المقدمة وفلسفة الرمل وشروط الضرب", "Introduction, philosophie du Raml & règles rituelles"),
            TocSection(5, 12, "صفات الأشكال وتسكين الكواكب والطبائع", "16 Figures, planètes, 4 éléments, jours & métaux"),
            TocSection(13, 19, "الأسماء والجهات والصنائع وفروع الرمل", "Noms berbères, directions, métiers & branches du Raml"),
            TocSection(20, 21, "مثلثات الرمل الـ ٣٥ ومثلثات النحوس", "Étude des 35 Triplicités & triades maléfiques"),
            TocSection(22, 29, "صفات البيوت الستة عشر والممازجة والاتصال", "Les 16 Maisons, allégorie de la Cité, aspects & jonctions"),
            TocSection(30, 31, "تساكين الرمل (أبدح، الحروف، الزناتي، الحسان)", "Taskīn Abdaḥ, Ḥurūf Ṭamṭam, Zinātī, Ḥassān & Ṭabī‘a"),
            TocSection(32, 34, "طرق استخراج الأمهات وقوانين الضرب", "Tirage des 4 Mères, Filles, Nièces & exemple complet"),
            TocSection(35, 38, "حكم التخت ومساحته واستخراج الضمير", "Analyse du Thème (96 points) & extraction du Ḍamīr"),
            TocSection(39, 42, "أحكام السفر والتجارة والمرض والأعمار", "Jugements du voyageur, commerce, santé & longévité"),
            TocSection(43, 46, "أحكام الزواج والمرأة وتحليف الرمل", "Mariage, fidélité de l'épouse, serment & tribunal"),
            TocSection(47, 49, "أحكام السرقة وهوية السارق واسترجاع المال", "Enquête sur les vols, profil du voleur & restitution"),
            TocSection(50, 52, "أحكام قضاء الحاجة والوظيفة وتغلب السعود", "Accomplissement des vœux, travail & arbitrage"),
            TocSection(53, 55, "الملوك والحكام وأحوال المسجون والخروج", "Destin des gouvernants, captivité & libération"),
            TocSection(56, 58, "المدة، والاسم، والسحر والمس وخاتمة الكتاب", "Calcul du délai, détection des maléfices & conclusion")
        ),
        ManuscriptId.AIDE_GEOMANCIE to listOf(
            TocSection(1, 2, "الفهرس وتاريخ علم الرمل", "Sommaire général & Histoire de la géomancie"),
            TocSection(3, 6, "إجراءات القرعة وتكوين التخت والمراجع", "Procédure du tirage (16 lignes), Mères, Filles, Nièces & sources"),
            TocSection(7, 9, "دليل الاستخدام والبيوت الاثني عشر", "Mode d'emploi : Consultant, question & Maisons 01 à 12"),
            TocSection(10, 25, "دراسة الأشكال الستة عشر بالتفصيل", "Les 16 Figures géomantiques détaillées (Via à Fortuna Minor)"),
            TocSection(26, 32, "الاتصالات والتكرار وسهم السعادة ومسار النقطة", "Aspects, Passations, Réactions mutuelles, Part de Fortune & Voie du Point"),
            TocSection(33, 35, "تفسير الشهود والقاضي وقواعد التحكيم", "Interprétation des Témoins et du Juge & Organisation"),
            TocSection(36, 40, "الأسئلة العامة والخاصة والطبائع الغالبة", "Questions Générales & Particulières (Maisons de la question)"),
            TocSection(41, 45, "الأسئلة الاستثنائية والخصومة والأشياء الضائعة", "Questions Spéciales : Dualité, objets perdus, santé & durée de vie")
        ),
        ManuscriptId.AMALI_RAML to listOf(
            TocSection(1, 10, "مقدمة علم رمل وتاريخه عند القدماء", "Histoire & fondements du Raml indo-persan"),
            TocSection(11, 30, "سولہ اشکال رمل کے خواص، عناصر اور بروج", "Traité des 16 Figures géomantiques & planètes"),
            TocSection(31, 50, "سولہ بیوت رمل اور ان کے احکام و دلالت", "Traité des 16 Maisons & domaines d'existence"),
            TocSection(51, 70, "طریقہ قرعہ رمل اور تختہ زائچہ کی تیاری", "Tirage du Zaïcha, Mères, Filles et Tribunal"),
            TocSection(71, 90, "استخراج ضمیر اور سوالات و جوابات", "Extraction du Damir et réponses aux questions"),
            TocSection(91, 110, "احکام سفر، بیماری و شفا، تجارت اور رشتہ ناطہ", "Jugements pratiques (voyage, santé, mariage, commerce)"),
            TocSection(111, 125, "خاص عملیات رمل اور خاتمہ کتاب", "Opérations avancées, remèdes et conclusion de l'ouvrage")
        ),
        ManuscriptId.KHULASAT_RAML to listOf(
            TocSection(1, 4, "الغلاف ومقدمة فالنامه وفهرس المضامين", "Couverture, Khuṭba & Sommaire général (Fālnāmeh)"),
            TocSection(5, 12, "فالنامه ۱۶ سوال کا — أسئلة الرمل الأساسية", "Fālnāmeh des 16 questions fondamentales du Raml"),
            TocSection(13, 20, "استخراج الضمير وكشف مسائل السائل", "Extraction du Ḍamīr & interrogations du consultant"),
            TocSection(21, 30, "فالنامه الأنبياء وأحكام الحمل والمرض", "Fālnāmeh prophétique, grossesse et consultation du malade"),
            TocSection(31, 40, "أحكام الغائب والسفر والتجارة وضياع المال", "L'absent, les voyages, le commerce et biens perdus"),
            TocSection(41, 50, "فالنامه حافظ شيرازي وأحكام الزراعة والصلح", "Fālnāmeh de Ḥāfiẓ Shīrāzī, agriculture & conciliation"),
            TocSection(51, 61, "مسائل المحاكمة والأعداء وخاتمة الطبع", "Litiges, procès, ennemis & colophon de clôture")
        ),
        ManuscriptId.MANBA_USUL to listOf(
            TocSection(1, 15, "مقدمة أصول الحكمة وأسرار الحروف الـ ٢٨", "Introduction aux sciences cachées & mystère des 28 lettres"),
            TocSection(16, 35, "علم الأوفاق والمربعات العددية والروحانية", "Science des Carrés harmoniques (Awfāq 3×3, 4×4, 5×5)"),
            TocSection(36, 60, "الفلك ودورات الكواكب ومنازل القمر", "Astrologie sacrée, 12 constellations & 28 demeures lunaires"),
            TocSection(61, 90, "أصول علم الرمل والأشكال الستة عشر وتوليدها", "Fondements du Raml, les 16 figures & les 4 Mères"),
            TocSection(91, 120, "تسكين البيوت وأحكام الضمير والكشف عن الخبيئة", "Taskīn des 16 Maisons, Ḍamīr & détection des trésors"),
            TocSection(121, 150, "الدعوات المستجابة والأقسام الروحانية العظمى", "Invocations théurgiques majeures & serments spirituels"),
            TocSection(151, 170, "الطلاسم الوقائية والأسرار وخاتمة الطبع", "Talismans de protection, remèdes & colophon d'Al-Bābī")
        )
    )

    fun buildPage(context: Context, manuscript: ManuscriptId, pageNum: Int): ManuscriptPageContent {
        val sections = tocByManuscript[manuscript].orEmpty()
        val section = sections.firstOrNull { pageNum in it.startPage..it.endPage } ?: sections.last()
        val jsonEntry = CourseAssetRepository.getPage(context, manuscript, pageNum)
        val visual = resolveVisualForPage(manuscript, pageNum)

        val arabicTitle = jsonEntry?.arabicTitle?.takeIf { it.isNotBlank() }
            ?: "${section.arabicTitle} — صفحة $pageNum"
        val frenchTitle = jsonEntry?.frenchTitle?.takeIf { it.isNotBlank() }
            ?: section.frenchTitle
        val printedSuffix = jsonEntry?.printedPage?.takeIf { it.isNotBlank() }
            ?.let { " • Page imprimée $it" } ?: ""
        val bodyText = jsonEntry?.translation?.takeIf { it.isNotBlank() }
            ?: resolveBodyText(manuscript, pageNum, section)

        return ManuscriptPageContent(
            pageNumber = pageNum,
            manuscript = manuscript,
            section = section,
            arabicTitle = arabicTitle,
            frenchTitle = frenchTitle,
            originalReference = "${manuscript.titleFr} (${manuscript.authorAndEdition}) • Page PDF $pageNum / ${manuscript.totalPages}$printedSuffix",
            bodyText = bodyText,
            visual = visual
        )
    }

    private fun resolveVisualForPage(manuscript: ManuscriptId, pageNum: Int): PageVisual? {
        val taskins = GeomancyEngine.allTaskins
        val themes = GeomancyEngine.workedManuscriptThemes
        val figures = GeomancyEngine.allFigures

        return when (manuscript) {
            ManuscriptId.MADAAN -> when (pageNum) {
                24 -> PageVisual.FiguresPlate
                25 -> PageVisual.FourNaturesPlate
                in 26..39 -> PageVisual.WorkedShield(themes[0]) // Zinati canonical layout
                40, 41, 42 -> PageVisual.TaskinStrip(taskins[0]) // Zinati
                43 -> PageVisual.TaskinStrip(taskins[1]) // Bazdah / Buruj
                44 -> PageVisual.TaskinStrip(taskins[2]) // Kawakib / Da'ira
                45 -> PageVisual.TaskinStrip(taskins[6]) // Huruf
                46 -> PageVisual.TaskinStrip(taskins[3]) // Abdah
                47 -> PageVisual.TaskinStrip(taskins[7]) // Addad
                in 51..92 -> {
                    val fig = GeomancyEngine.figureById(MadaanCourseData.resolveMadaanFigureId(pageNum))
                    PageVisual.FigureSpotlight(
                        figures = listOf(fig, GeomancyEngine.oppositeFigure(fig)),
                        caption = "Figure maîtresse du chapitre (ordre Zinātī) : ${fig.nameAr} (${fig.nameFr}) & son opposé"
                    )
                }
                93 -> PageVisual.WitnessesSchema
                in 104..106 -> PageVisual.WorkedShield(themes[4]) // Madaan p.101 imp. / PDF 104 case study
                else -> PageVisual.FigureSpotlight(
                    figures = figures.subList(((pageNum - 1) % 4) * 4, ((pageNum - 1) % 4) * 4 + 4),
                    caption = "Quatuor élémentaire étudié sur ce feuillet"
                )
            }

            ManuscriptId.FALK -> when (pageNum) {
                27 -> PageVisual.FiguresPlate
                in 31..32 -> PageVisual.WorkedShield(themes[1]) // Al-Falk p. 29 imp.
                36, 37 -> PageVisual.WorkedShield(themes[2]) // Al-Falk p. 34 imp. Nature
                38, 39 -> PageVisual.AbjadPlate
                40, 41 -> PageVisual.FourNaturesPlate
                in 42..45 -> PageVisual.NisabMatrixPreview
                in 46..59 -> PageVisual.TaskinStrip(taskins[(pageNum - 46) % taskins.size])
                69 -> PageVisual.WitnessesSchema
                in 295..297 -> PageVisual.WorkedShield(themes[5]) // Takht Zairja p. 295 imp. / PDF 297
                in 319..355 -> {
                    val fig = GeomancyEngine.figureById(FalkCourseData.resolveAristotleFigureId(pageNum))
                    PageVisual.FigureSpotlight(
                        figures = listOf(fig, GeomancyEngine.oppositeFigure(fig)),
                        caption = "Dits d'Aristote (Fihrist d'Al-Falk) : ${fig.nameAr} (${fig.nameFr}) & son opposé"
                    )
                }
                in 360..362 -> PageVisual.WorkedShield(themes[6]) // Takht Damir p. 360 imp. / PDF 362
                in 369..390 -> PageVisual.AbjadPlate
                else -> {
                    val start = ((pageNum - 1) % 4) * 4
                    PageVisual.FigureSpotlight(
                        figures = figures.subList(start, start + 4),
                        caption = "Figures de référence de la section (Al-Falk Al-Mashhoun)"
                    )
                }
            }

            ManuscriptId.BULUGH -> when (pageNum) {
                in 6..8 -> PageVisual.WorkedShield(themes[3]) // Bulugh Bāb 1 formation
                9 -> PageVisual.HouseClassificationPlate // Bāb 2 & 3: Awtād, Mā'il, Sawāqiṭ, Mawāzīn
                10 -> PageVisual.WitnessesAndNaturesPlate // Témoins (Shawāhid) & Bāb 5: Quatre Natures
                in 11..12 -> PageVisual.CardinalDirectionsPlate // Bāb 6 & 7: 4 Éléments, 4 Directions, 4 Délais
                13 -> PageVisual.TaskinStrip(taskins[1]) // Taskīn Bazdaḥ
                in 14..17 -> PageVisual.DamirExtractionSchema // Bāb 10: Extraction du Ḍamīr (7 méthodes)
                18 -> PageVisual.LetterGridPlate(
                    titleAr = "جدول تسكين الحروف (نسخة الناسخ — ص ١٧ مطبوع / ١٨ PDF)",
                    titleFr = "Bāb 11 : Grille des 28 Lettres (version du copiste)",
                    caption = "Lecture de droite à gauche sur 2 rangées de 8 figures (p. 17 imp.)",
                    rows = listOf(
                        listOf("ح خ" to 6, "ز ث" to 3, "و ت" to 12, "هـ ش" to 9, "د ر" to 4, "ج ق" to 7, "ب ص" to 8, "ا ف" to 2),
                        listOf("ع" to 13, "س" to 11, "ن" to 10, "م" to 15, "ل غ" to 14, "ك ظ" to 16, "ي ض" to 5, "ط ذ" to 1)
                    )
                )
                19 -> PageVisual.LetterGridPlate(
                    titleAr = "تسكين الجودلة — نسخة المؤلف (ص ١٨ مطبوع / ١٩ PDF)",
                    titleFr = "Bāb 11 : Grille des 28 Lettres — Taskīn al-Jawdala (auteur)",
                    caption = "Ordre officiel de l'auteur (28 lettres réparties sur les 16 figures, p. 18 imp.)",
                    rows = listOf(
                        listOf("ب ص" to 8, "ج ق" to 7, "ح خ" to 6, "ي ض" to 5, "د ر" to 4, "ز ث" to 3, "ا ف" to 2, "ط ذ" to 1),
                        listOf("ك ظ" to 16, "م" to 15, "ل غ" to 14, "ع" to 13, "و ت" to 12, "س" to 11, "ن" to 10, "هـ ش" to 9)
                    )
                )
                in 20..23 -> PageVisual.FigureSpotlight(
                    figures = listOf(figures[0], figures[1], figures[2], figures[3]),
                    caption = "Détermination du Ḍamīr dans les 4 Mères (Bāb 12–14)"
                )
                in 24..27 -> PageVisual.AddadPairsPlate // Bāb 15 & 16: Les 8 Paires d'Opposés (Al-Aḍdād)
                31 -> PageVisual.FigureSpotlight(
                    figures = listOf(figures[2], figures[3]),
                    caption = "Bāb 17 : Figures de la sortie — Rāyat al-Faraḥ [fig:3] & Al-Bayāḍ [fig:4]"
                )
                in 43..48 -> PageVisual.FigureSpotlight(
                    figures = listOf(figures[(pageNum - 43) * 2 % 16], figures[((pageNum - 43) * 2 + 1) % 16]),
                    caption = "Figures directrices du Ḍamīr (Bāb 30–35)"
                )
                50 -> PageVisual.FiguresPlate // Planche p. 49 imp.
                51 -> PageVisual.BazdahNumbersPlate // Tableau des nombres Bazdaḥ (p. 50 imp.)
                in 53..54 -> PageVisual.MuthallathDamirPlate // Khātam Muthallath 3×3 du Ḍamīr (p. 52–53 imp.)
                57 -> PageVisual.TaskinStrip(taskins[0]) // Taskīn al-Shaknā d'Al-Zinātī (p. 56 imp.)
                58 -> PageVisual.TaskinStrip(taskins[3]) // Taskīn Abdaḥ / Dā'ira (p. 57 imp.)
                in 59..62 -> PageVisual.WorkedShield(themes[7]) // Thème appliqué du Malade & du Commerce (p. 58 imp.)
                in 63..68 -> PageVisual.FigureSpotlight(
                    figures = listOf(figures[(pageNum - 63) * 2 % 16], figures[((pageNum - 63) * 2 + 1) % 16]),
                    caption = "Mufradāt & natures des figures dans les maladies"
                )
                in 69..72 -> PageVisual.FigureSpotlight(
                    figures = listOf(
                        figures[(pageNum - 69) * 4 % 16],
                        figures[((pageNum - 69) * 4 + 1) % 16],
                        figures[((pageNum - 69) * 4 + 2) % 16],
                        figures[((pageNum - 69) * 4 + 3) % 16]
                    ),
                    caption = "Portraits physiques, voleurs & marques corporelles"
                )
                in 73..93 -> {
                    val indices = BulughCourseData.resolveBulughFigureIndices(pageNum)
                    val pageFigs = indices.map { figures[it] }
                    val displayFigs = if (pageFigs.size == 1) {
                        val fig = pageFigs.first()
                        listOf(fig, GeomancyEngine.nazar(fig), GeomancyEngine.nutq(fig))
                    } else {
                        pageFigs
                    }
                    val titleJoined = pageFigs.joinToString(" & ") { "${it.nameAr} (${it.nameFr})" }
                    PageVisual.FigureSpotlight(
                        figures = displayFigs,
                        caption = if (pageFigs.size == 1) {
                            "$titleJoined • Regard (Naẓar) & Parole (Nuṭq)"
                        } else {
                            "Transition de chapitre sur cette page : $titleJoined"
                        }
                    )
                }
                94 -> PageVisual.NisabMatrixPreview // Grande Table Al-Nisab al-Kubrā (p. 93 imp.)
                in 95..96 -> PageVisual.SahihKadhibPlate // Figures du récit véridique et mensonger
                in 97..98 -> PageVisual.KhusumaTrialSchema // Schéma du Procès & de la Dispute (Al-Khuṣūma)
                else -> null
            }

            ManuscriptId.KITAB_196 -> when (pageNum) {
                2 -> PageVisual.FiguresPlate
                5 -> PageVisual.WitnessesSchema
                6 -> PageVisual.WorkedShield(themes[1])
                31 -> PageVisual.FourNaturesPlate
                in 50..64 -> {
                    val idx = ((pageNum - 50) * 16 / 15).coerceIn(0, 15)
                    val fig = figures[idx]
                    PageVisual.FigureSpotlight(
                        figures = listOf(fig, GeomancyEngine.oppositeFigure(fig)),
                        caption = "Cycle des 16 Figures (fol. 50–64) : ${fig.nameAr} (${fig.nameFr})"
                    )
                }
                65 -> PageVisual.TaskinStrip(taskins[0])
                100, 104, 120 -> PageVisual.NisabMatrixPreview
                112, 113, 115 -> PageVisual.TaskinStrip(taskins[(pageNum - 112).coerceIn(0, taskins.lastIndex)])
                118 -> PageVisual.WitnessesSchema
                195 -> PageVisual.AbjadPlate
                else -> {
                    val idx = (pageNum - 1) % 16
                    val fig = figures[idx]
                    PageVisual.FigureSpotlight(
                        figures = listOf(fig, GeomancyEngine.oppositeFigure(fig)),
                        caption = "Folio manuscrit $pageNum/196 — Figure associée : ${fig.nameAr} (${fig.nameFr})"
                    )
                }
            }

            ManuscriptId.KHATAM -> when (pageNum) {
                in 1..2 -> PageVisual.KhatamSevenDaysPlate // Les 7 Sceaux journaliers avec Jours, Anges, Planètes, et Lettres
                in 3..7 -> PageVisual.KhatamGridPlate // Grille 7×7 des 7 Lettres Fawātiḥ
                else -> null
            }

            ManuscriptId.HEBERT -> when (pageNum) {
                8 -> PageVisual.FiguresPlate
                12 -> PageVisual.WorkedShield(themes[1])
                16, 23 -> PageVisual.HouseClassificationPlate
                29 -> PageVisual.CardinalDirectionsPlate
                37 -> PageVisual.AddadPairsPlate
                43 -> PageVisual.FourNaturesPlate
                else -> {
                    val idx = (pageNum - 1) % 16
                    val fig = figures[idx]
                    PageVisual.FigureSpotlight(
                        figures = listOf(fig, GeomancyEngine.oppositeFigure(fig)),
                        caption = "Analyse comparative Hébert (1961) — Figure ${fig.nameAr} (${fig.nameFr})"
                    )
                }
            }

            ManuscriptId.KASSIBO -> when (pageNum) {
                9 -> PageVisual.KassiboEzZenatiTable // Tableau I d'Ez Zenati, PDF p. 9 / imp. 548
                10 -> PageVisual.KassiboComparativeTablesP10 // Tableaux II & III, PDF p. 10 / imp. 549
                13 -> PageVisual.FiguresPlate // Planche au repos, PDF p. 13 / imp. 552
                else -> null // Ne pas fabriquer un thème ou une figure d'après le numéro de page.
            }

            ManuscriptId.QAWL_JAMI -> when (pageNum) {
                5 -> PageVisual.FiguresPlate
                in 15..16 -> PageVisual.FourNaturesPlate
                20, 21 -> PageVisual.MuthallathDamirPlate
                23 -> PageVisual.TaskinStrip(taskins[6])
                26, 28 -> PageVisual.HouseClassificationPlate
                30 -> PageVisual.TaskinStrip(taskins[3])
                31 -> PageVisual.TaskinStrip(taskins[0])
                34 -> PageVisual.WorkedShield(themes[0])
                37 -> PageVisual.DamirExtractionSchema
                else -> {
                    val idx = (pageNum - 1) % 16
                    val fig = figures[idx]
                    PageVisual.FigureSpotlight(
                        figures = listOf(fig, GeomancyEngine.oppositeFigure(fig)),
                        caption = "Al-Qawl al-Jami' (Cheikh Sās) — Figure : ${fig.nameAr} (${fig.nameFr})"
                    )
                }
            }

            ManuscriptId.AIDE_GEOMANCIE -> when (pageNum) {
                4 -> PageVisual.WorkedShield(themes[0])
                in 10..25 -> {
                    val idx = (pageNum - 10).coerceIn(0, 15)
                    val fig = figures[idx]
                    PageVisual.FigureSpotlight(
                        figures = listOf(fig, GeomancyEngine.oppositeFigure(fig)),
                        caption = "Guide Pratique — Figure ${fig.nameFr} (${fig.nameAr})"
                    )
                }
                26 -> PageVisual.HouseClassificationPlate
                32 -> PageVisual.WitnessesSchema
                33 -> PageVisual.WitnessesAndNaturesPlate
                37 -> PageVisual.FourNaturesPlate
                else -> {
                    val idx = (pageNum - 1) % 16
                    val fig = figures[idx]
                    PageVisual.FigureSpotlight(
                        figures = listOf(fig, GeomancyEngine.oppositeFigure(fig)),
                        caption = "Aide à la Géomancie — Figure ${fig.nameFr} (${fig.nameAr})"
                    )
                }
            }

            ManuscriptId.AMALI_RAML -> when (pageNum) {
                20 -> PageVisual.FiguresPlate
                40 -> PageVisual.HouseClassificationPlate
                60 -> PageVisual.WorkedShield(themes[1])
                80 -> PageVisual.WitnessesSchema
                else -> {
                    val idx = (pageNum - 1) % 16
                    val fig = figures[idx]
                    PageVisual.FigureSpotlight(
                        figures = listOf(fig, GeomancyEngine.oppositeFigure(fig)),
                        caption = "‘Amali Kitab Raml (Urdu) — Figure : ${fig.nameAr} (${fig.nameFr})"
                    )
                }
            }

            ManuscriptId.KHULASAT_RAML -> when (pageNum) {
                4 -> PageVisual.FiguresPlate
                12 -> PageVisual.WorkedShield(themes[0])
                20 -> PageVisual.WitnessesSchema
                35 -> PageVisual.FourNaturesPlate
                else -> {
                    val idx = (pageNum - 1) % 16
                    val fig = figures[idx]
                    PageVisual.FigureSpotlight(
                        figures = listOf(fig, GeomancyEngine.oppositeFigure(fig)),
                        caption = "Khulāṣat al-Raml — Figure associée : ${fig.nameAr} (${fig.nameFr})"
                    )
                }
            }

            ManuscriptId.MANBA_USUL -> when (pageNum) {
                15 -> PageVisual.AbjadPlate
                35 -> PageVisual.KhatamGridPlate
                60 -> PageVisual.TaskinStrip(taskins[1])
                75 -> PageVisual.FiguresPlate
                90 -> PageVisual.FourNaturesPlate
                105 -> PageVisual.WorkedShield(themes[1])
                120 -> PageVisual.DamirExtractionSchema
                else -> {
                    val idx = (pageNum - 1) % 16
                    val fig = figures[idx]
                    PageVisual.FigureSpotlight(
                        figures = listOf(fig, GeomancyEngine.oppositeFigure(fig)),
                        caption = "Manba' Uṣūl al-Ḥikmah (Al-Būnī) — Figure : ${fig.nameAr} (${fig.nameFr})"
                    )
                }
            }
        }
    }

    private fun resolveBodyText(manuscript: ManuscriptId, pageNum: Int, section: TocSection): String = when (manuscript) {
        ManuscriptId.MADAAN -> MadaanCourseData.pageText(pageNum, section)
        ManuscriptId.FALK -> FalkCourseData.pageText(pageNum, section)
        ManuscriptId.BULUGH -> BulughCourseData.pageText(pageNum, section)
        ManuscriptId.KITAB_196 -> KitabKhatamCourseData.kitabPageText(pageNum, section)
        ManuscriptId.KHATAM -> KitabKhatamCourseData.khatamPageText(pageNum, section)
        ManuscriptId.HEBERT -> "Consultez le texte intégral de l'Analyse structurale des géomancies de J. C. Hébert (1961)."
        ManuscriptId.KASSIBO -> "Consultez le texte intégral de La géomancie ouest-africaine de Bréhima Kassibo (1992)."
        ManuscriptId.QAWL_JAMI -> "Consultez le texte intégral d'Al-Qawl al-Jami' fi 'Ilm al-Raml de Cheikh Mohammed Sās."
        ManuscriptId.AIDE_GEOMANCIE -> "Consultez le texte intégral d'Aide à la Géomancie (Guide pratique d'interprétation)."
        ManuscriptId.AMALI_RAML -> "Consultez le texte intégral de ‘Amali Kitab Raml de Pandit Krishan Kumar Jaiteley Lahoria."
        ManuscriptId.KHULASAT_RAML -> "Consultez le texte intégral de Khulāṣat al-Raml (مجموعة فالنامه رمل)."
        ManuscriptId.MANBA_USUL -> "Consultez le texte intégral de Manba‘ Uṣūl al-Ḥikmah de l'Imam Al-Būnī."
    }
}
