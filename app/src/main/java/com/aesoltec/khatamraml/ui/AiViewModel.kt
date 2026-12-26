package com.aesoltec.khatamraml.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aesoltec.khatamraml.data.AiEngineMode
import com.aesoltec.khatamraml.data.AiRepository
import com.aesoltec.khatamraml.data.AppThemeMode
import com.aesoltec.khatamraml.data.CastVisionResult
import com.aesoltec.khatamraml.data.ChatTurn
import com.aesoltec.khatamraml.data.CorpusIndexStats
import com.aesoltec.khatamraml.data.CourseKnowledgeIndex
import com.aesoltec.khatamraml.data.CourseProgressStore
import com.aesoltec.khatamraml.data.KnowledgeCitation
import com.aesoltec.khatamraml.data.LocalRamlStore
import com.aesoltec.khatamraml.data.ManuscriptId
import com.aesoltec.khatamraml.data.ResponseSource
import com.aesoltec.khatamraml.data.SavedRamlReading
import com.aesoltec.khatamraml.data.cloud.CloudSyncManager
import com.aesoltec.khatamraml.data.cloud.CloudSyncUiState
import com.aesoltec.khatamraml.data.cloud.CloudUserSummary
import com.aesoltec.khatamraml.data.db.BookmarkEntity
import com.aesoltec.khatamraml.data.db.CourseAnnotationEntity
import com.aesoltec.khatamraml.data.db.DuelCalibrationEntity
import com.aesoltec.khatamraml.data.db.DuelCalibrationSummary
import com.aesoltec.khatamraml.data.db.FlashcardEntity
import com.aesoltec.khatamraml.data.db.LocalDataRepository
import com.aesoltec.khatamraml.data.db.TasbihLogEntity
import com.aesoltec.khatamraml.geomancy.DuelVictor
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.GeomanticShieldTheme
import com.aesoltec.khatamraml.geomancy.NotationModel
import com.aesoltec.khatamraml.geomancy.OracleConsultationEngine
import com.aesoltec.khatamraml.geomancy.OracleConsultationResult
import com.aesoltec.khatamraml.geomancy.books.al_qawl.AlQawlBookData
import com.aesoltec.khatamraml.geomancy.books.al_qawl.GeomancyDataAlQawl
import com.aesoltec.khatamraml.geomancy.books.bulugh.BulughBookData
import com.aesoltec.khatamraml.geomancy.books.bulugh.GeomancyDataBulugh
import com.aesoltec.khatamraml.ui.courses.CourseNavigationState
import com.aesoltec.khatamraml.khatam.AbjadCalculator
import com.aesoltec.khatamraml.khatam.FawatihDaySpec
import com.aesoltec.khatamraml.khatam.KhatamOrder
import com.aesoltec.khatamraml.khatam.KhatamUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val VM_TAG = "AiViewModel"

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val source: ResponseSource? = null,
    val citations: List<KnowledgeCitation> = emptyList()
)

data class DayZikr(
    val day: String,
    val quranVerse: String,
    val primaryZikr: String,
    val secretNames: String,
    val description: String
)

sealed interface UiState {
    data object Idle : UiState
    data object Loading : UiState
    data class Success(val result: String) : UiState
    data class Error(val message: String) : UiState
}

sealed interface RamlInterpretationState {
    data object Idle : RamlInterpretationState
    data object Loading : RamlInterpretationState
    data class Streaming(
        val partialText: String,
        val source: ResponseSource? = null,
        val citations: List<KnowledgeCitation> = emptyList()
    ) : RamlInterpretationState
    data class Success(
        val fullText: String,
        val source: ResponseSource? = null,
        val citations: List<KnowledgeCitation> = emptyList()
    ) : RamlInterpretationState
    data class Error(val message: String) : RamlInterpretationState
}

enum class MainDestination {
    COURS,
    RAML,
    ORACLE,
    TAKHT,
    MORE
}

enum class MoreSubScreen {
    NONE,
    DAMIR_GUIDE,
    REFERENCES,
    SEARCH,
    FIGURES_DICT,
    STUDY_STUDIO,
    KHATAM,
    CHAT,
    SETTINGS
}

enum class OracleConsultationMode(val labelFr: String, val badgeAr: String) {
    PERSONAL("Consultation & Ḍamīr", "استشارة وضَمير"),
    DUEL("Matchs & Équipes (Sport)", "الغالب والمغلوب")
}

class AiViewModel(
    private val repository: AiRepository = AiRepository()
) : ViewModel() {

    // Primary 4-tab navigation (default: Cours)
    private val _currentDestination = MutableStateFlow(MainDestination.COURS)
    val currentDestination: StateFlow<MainDestination> = _currentDestination.asStateFlow()

    private val _moreSubScreen = MutableStateFlow(MoreSubScreen.NONE)
    val moreSubScreen: StateFlow<MoreSubScreen> = _moreSubScreen.asStateFlow()

    // Backwards-compatible legacy tab index (0=Chat, 1=Khatam, 2=Raml, 3=Takht, 4=Cours)
    private val _activeTab = MutableStateFlow(4)
    val activeTab: StateFlow<Int> = _activeTab.asStateFlow()

    // Shared course navigation & scroll persistence state
    val courseNavState = CourseNavigationState()
    private var courseProgressStore: CourseProgressStore? = null

    // Shared Geomantic Takht state (modifiable from Thèmes or Cours)
    private val _activeShieldTheme = MutableStateFlow(GeomancyEngine.workedManuscriptThemes.first())
    val activeShieldTheme: StateFlow<GeomanticShieldTheme> = _activeShieldTheme.asStateFlow()

    // 0 = Points colorés par Élément, 1 = Traits & Points Manuscrit (• / —), 2 = Empreintes de Sable du Sahel
    private val _notationMode = MutableStateFlow(2)
    val notationMode: StateFlow<Int> = _notationMode.asStateFlow()

    private val _notationModel = MutableStateFlow(NotationModel.SAHEL)
    val notationModel: StateFlow<NotationModel> = _notationModel.asStateFlow()

    private val _alQawlBookData = MutableStateFlow<AlQawlBookData?>(null)
    val alQawlBookData: StateFlow<AlQawlBookData?> = _alQawlBookData.asStateFlow()

    private val _bulughBookData = MutableStateFlow<BulughBookData?>(null)
    val bulughBookData: StateFlow<BulughBookData?> = _bulughBookData.asStateFlow()

    private var localStore: LocalRamlStore? = null
    private var localDataRepo: LocalDataRepository? = null
    private var cloudSyncManager: CloudSyncManager? = null

    private val _cloudUser = MutableStateFlow<CloudUserSummary?>(null)
    val cloudUser: StateFlow<CloudUserSummary?> = _cloudUser.asStateFlow()

    private val _cloudSyncState = MutableStateFlow<CloudSyncUiState>(CloudSyncUiState.Idle)
    val cloudSyncState: StateFlow<CloudSyncUiState> = _cloudSyncState.asStateFlow()

    private val _duelCalibrations = MutableStateFlow<List<DuelCalibrationEntity>>(emptyList())
    val duelCalibrations: StateFlow<List<DuelCalibrationEntity>> = _duelCalibrations.asStateFlow()

    private val _duelCalibrationSummary = MutableStateFlow(LocalDataRepository.computeDuelSummary(emptyList()))
    val duelCalibrationSummary: StateFlow<DuelCalibrationSummary> = _duelCalibrationSummary.asStateFlow()

    private val _recentTasbihLogs = MutableStateFlow<List<TasbihLogEntity>>(emptyList())
    val recentTasbihLogs: StateFlow<List<TasbihLogEntity>> = _recentTasbihLogs.asStateFlow()

    private val _allAnnotations = MutableStateFlow<List<CourseAnnotationEntity>>(emptyList())
    val allAnnotations: StateFlow<List<CourseAnnotationEntity>> = _allAnnotations.asStateFlow()

    private val _bookmarks = MutableStateFlow<List<BookmarkEntity>>(emptyList())
    val bookmarks: StateFlow<List<BookmarkEntity>> = _bookmarks.asStateFlow()

    private val _flashcards = MutableStateFlow<List<FlashcardEntity>>(emptyList())
    val flashcards: StateFlow<List<FlashcardEntity>> = _flashcards.asStateFlow()

    private val _visionScanState = MutableStateFlow<UiState>(UiState.Idle)
    val visionScanState: StateFlow<UiState> = _visionScanState.asStateFlow()

    private val _lastVisionResult = MutableStateFlow<CastVisionResult?>(null)
    val lastVisionResult: StateFlow<CastVisionResult?> = _lastVisionResult.asStateFlow()

    private val _themeMode = MutableStateFlow(AppThemeMode.SYSTEM)
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _aiEngineMode = MutableStateFlow(AiEngineMode.AUTO)
    val aiEngineMode: StateFlow<AiEngineMode> = _aiEngineMode.asStateFlow()

    private val _corpusStats = MutableStateFlow(CourseKnowledgeIndex.shared.stats)
    val corpusStats: StateFlow<CorpusIndexStats> = _corpusStats.asStateFlow()

    private val _khatamSource = MutableStateFlow<ResponseSource?>(null)
    val khatamSource: StateFlow<ResponseSource?> = _khatamSource.asStateFlow()

    private val _khatamCitations = MutableStateFlow<List<KnowledgeCitation>>(emptyList())
    val khatamCitations: StateFlow<List<KnowledgeCitation>> = _khatamCitations.asStateFlow()

    private val _savedReadings = MutableStateFlow<List<SavedRamlReading>>(emptyList())
    val savedReadings: StateFlow<List<SavedRamlReading>> = _savedReadings.asStateFlow()

    private val _includeCastInChat = MutableStateFlow(false)
    val includeCastInChat: StateFlow<Boolean> = _includeCastInChat.asStateFlow()

    // Tracks which Daughter/Nephew indices (4..11) were manually overridden for study
    private val _overriddenHouseIndices = MutableStateFlow<Set<Int>>(emptySet())
    val overriddenHouseIndices: StateFlow<Set<Int>> = _overriddenHouseIndices.asStateFlow()

    private val _ramlInterpretationState = MutableStateFlow<RamlInterpretationState>(RamlInterpretationState.Idle)
    val ramlInterpretationState: StateFlow<RamlInterpretationState> = _ramlInterpretationState.asStateFlow()

    private var ramlInterpretationJob: Job? = null

    // ORACLE Master Consultation Module State
    private val _oracleConsultationMode = MutableStateFlow(OracleConsultationMode.PERSONAL)
    val oracleConsultationMode: StateFlow<OracleConsultationMode> = _oracleConsultationMode.asStateFlow()

    private val _oracleTaskinId = MutableStateFlow(OracleConsultationEngine.allOracleTaskins.first().id)
    val oracleTaskinId: StateFlow<String> = _oracleTaskinId.asStateFlow()

    private val _oracleMothers = MutableStateFlow(
        listOf(
            GeomancyEngine.figureById(2),
            GeomancyEngine.figureById(5),
            GeomancyEngine.figureById(9),
            GeomancyEngine.figureById(6)
        )
    )
    val oracleMothers: StateFlow<List<GeomanticFigure>> = _oracleMothers.asStateFlow()

    private val _oracleConsultantName = MutableStateFlow("")
    val oracleConsultantName: StateFlow<String> = _oracleConsultantName.asStateFlow()

    private val _oracleCamp2Name = MutableStateFlow("")
    val oracleCamp2Name: StateFlow<String> = _oracleCamp2Name.asStateFlow()

    private val _oracleSilentIntention = MutableStateFlow("")
    val oracleSilentIntention: StateFlow<String> = _oracleSilentIntention.asStateFlow()

    private val _oracleResult = MutableStateFlow<OracleConsultationResult?>(null)
    val oracleResult: StateFlow<OracleConsultationResult?> = _oracleResult.asStateFlow()

    private val _oracleMasterAiState = MutableStateFlow<RamlInterpretationState>(RamlInterpretationState.Idle)
    val oracleMasterAiState: StateFlow<RamlInterpretationState> = _oracleMasterAiState.asStateFlow()

    private var oracleAiJob: Job? = null

    fun initStorage(context: Context) {
        if (localStore != null) return
        val appCtx = context.applicationContext
        val store = LocalRamlStore(appCtx)
        localStore = store
        _themeMode.value = store.loadThemeMode()
        _notationMode.value = store.loadDefaultNotationMode()
        _notationModel.value = store.loadNotationModel()
        _aiEngineMode.value = store.loadAiEngineMode()
        _savedReadings.value = store.loadReadings()
        _alQawlBookData.value = runCatching { GeomancyDataAlQawl.load(appCtx) }.getOrNull()
        _bulughBookData.value = runCatching { GeomancyDataBulugh.load(appCtx) }.getOrNull()

        val cStore = CourseProgressStore(appCtx)
        courseProgressStore = cStore
        courseNavState.restoreFromSnapshot(cStore.load())

        val roomRepo = LocalDataRepository(appCtx)
        localDataRepo = roomRepo

        val syncMgr = runCatching { CloudSyncManager(appCtx) }.getOrNull()
        cloudSyncManager = syncMgr
        _cloudUser.value = syncMgr?.currentUserSummary()

        viewModelScope.launch {
            runCatching { roomRepo.bootstrap(store, _notationModel.value) }
            val stats = runCatching { CourseKnowledgeIndex.shared.ensureLoaded(appCtx) }.getOrNull()
            if (stats != null) {
                _corpusStats.value = stats
            }
        }
        viewModelScope.launch {
            roomRepo.savedReadingsFlow.collect { list ->
                if (list.isNotEmpty() || _savedReadings.value.isEmpty()) {
                    _savedReadings.value = list
                }
            }
        }
        viewModelScope.launch {
            roomRepo.duelCalibrationsFlow.collect { list ->
                _duelCalibrations.value = list
                _duelCalibrationSummary.value = LocalDataRepository.computeDuelSummary(list)
            }
        }
        viewModelScope.launch {
            roomRepo.recentTasbihLogsFlow.collect { _recentTasbihLogs.value = it }
        }
        viewModelScope.launch {
            roomRepo.allAnnotationsFlow.collect { _allAnnotations.value = it }
        }
        viewModelScope.launch {
            roomRepo.bookmarksFlow.collect { _bookmarks.value = it }
        }
        viewModelScope.launch {
            roomRepo.flashcardsFlow.collect { _flashcards.value = it }
        }
    }

    fun persistCourseProgress() {
        courseProgressStore?.save(courseNavState.toSnapshot())
    }

    fun setThemeMode(mode: AppThemeMode) {
        _themeMode.value = mode
        localStore?.saveThemeMode(mode)
    }

    fun setAiEngineMode(mode: AiEngineMode) {
        _aiEngineMode.value = mode
        localStore?.saveAiEngineMode(mode)
    }

    fun setIncludeCastInChat(include: Boolean) {
        _includeCastInChat.value = include
    }

    fun navigateTo(destination: MainDestination) {
        _currentDestination.value = destination
        if (destination != MainDestination.MORE) {
            _moreSubScreen.value = MoreSubScreen.NONE
        }
        _activeTab.value = when (destination) {
            MainDestination.COURS -> 4
            MainDestination.RAML -> 2
            MainDestination.ORACLE -> 6
            MainDestination.TAKHT -> 3
            MainDestination.MORE -> when (_moreSubScreen.value) {
                MoreSubScreen.CHAT -> 0
                MoreSubScreen.KHATAM -> 1
                else -> 5
            }
        }
    }

    fun openMoreSubScreen(subScreen: MoreSubScreen) {
        _currentDestination.value = MainDestination.MORE
        _moreSubScreen.value = subScreen
        _activeTab.value = when (subScreen) {
            MoreSubScreen.CHAT -> 0
            MoreSubScreen.KHATAM -> 1
            else -> 5
        }
    }

    fun openDamirGuide() {
        openMoreSubScreen(MoreSubScreen.DAMIR_GUIDE)
    }

    fun openReferencesScreen() {
        openMoreSubScreen(MoreSubScreen.REFERENCES)
    }

    fun openSearchScreen() {
        openMoreSubScreen(MoreSubScreen.SEARCH)
    }

    fun openFiguresDictionary() {
        openMoreSubScreen(MoreSubScreen.FIGURES_DICT)
    }

    fun openStudyStudio() {
        openMoreSubScreen(MoreSubScreen.STUDY_STUDIO)
    }

    fun openCourseReference(manuscript: ManuscriptId, pdfPage: Int) {
        courseNavState.jumpToPage(
            manuscript = manuscript,
            targetPage = pdfPage.coerceIn(1, manuscript.totalPages),
            restoreSavedScroll = false
        )
        navigateTo(MainDestination.COURS)
    }

    fun loadTaskinIntoOracle(taskinId: String) {
        _oracleTaskinId.value = OracleConsultationEngine.taskinById(taskinId).id
        if (_oracleResult.value != null) {
            recomputeOracleResultOnly()
        }
        openOracleSpace()
    }

    fun loadMothersIntoOracle(mothers: List<GeomanticFigure>) {
        if (mothers.size >= 4) {
            _oracleMothers.value = mothers.take(4)
            oracleAiJob?.cancel()
            _oracleMasterAiState.value = RamlInterpretationState.Idle
            recomputeOracleResultOnly()
        }
        openOracleSpace()
    }

    fun setActiveTab(tabIndex: Int) {
        when (tabIndex) {
            0 -> openMoreSubScreen(MoreSubScreen.CHAT)
            1 -> openMoreSubScreen(MoreSubScreen.KHATAM)
            2 -> navigateTo(MainDestination.RAML)
            3 -> navigateTo(MainDestination.TAKHT)
            4 -> navigateTo(MainDestination.COURS)
            5 -> openMoreSubScreen(MoreSubScreen.SETTINGS)
            else -> navigateTo(MainDestination.COURS)
        }
    }

    fun setNotationMode(mode: Int) {
        val clamped = mode.coerceIn(0, 2)
        _notationMode.value = clamped
        localStore?.saveDefaultNotationMode(clamped)
    }

    fun setNotationModel(model: NotationModel) {
        _notationModel.value = model
        localStore?.saveNotationModel(model)
    }

    fun setActiveShieldTheme(theme: GeomanticShieldTheme) {
        _activeShieldTheme.value = theme
        _overriddenHouseIndices.value = emptySet()
        resetRamlInterpretation()
    }

    fun openShieldInTakht(theme: GeomanticShieldTheme) {
        _activeShieldTheme.value = theme
        _overriddenHouseIndices.value = emptySet()
        navigateTo(MainDestination.TAKHT)
    }

    fun resetRamlInterpretation() {
        ramlInterpretationJob?.cancel()
        ramlInterpretationJob = null
        _ramlInterpretationState.value = RamlInterpretationState.Idle
    }

    fun generateRandomShield() {
        val random = kotlin.random.Random(System.nanoTime())
        val m1 = GeomancyEngine.findFigureByRows(List(4) { random.nextBoolean() })
        val m2 = GeomancyEngine.findFigureByRows(List(4) { random.nextBoolean() })
        val m3 = GeomancyEngine.findFigureByRows(List(4) { random.nextBoolean() })
        val m4 = GeomancyEngine.findFigureByRows(List(4) { random.nextBoolean() })
        buildCustomShield(
            m1, m2, m3, m4,
            titleFr = "Tirage Sacré du Sable (Al-Raml)",
            titleAr = "تخت مضروب بالرمل",
            sourceRef = "Méthode traditionnelle : 4 Mères → Filles → Nièces → Témoins → Juge M15 → Conclave M16"
        )
    }

    fun applySixteenSandStrikes(rowsByMother: List<List<Boolean>>) {
        if (rowsByMother.size < 4 || rowsByMother.any { it.size < 4 }) return
        val m1 = GeomancyEngine.findFigureByRows(rowsByMother[0].take(4))
        val m2 = GeomancyEngine.findFigureByRows(rowsByMother[1].take(4))
        val m3 = GeomancyEngine.findFigureByRows(rowsByMother[2].take(4))
        val m4 = GeomancyEngine.findFigureByRows(rowsByMother[3].take(4))
        buildCustomShield(
            m1, m2, m3, m4,
            titleFr = "Tirage par 16 Frappes de Sable",
            titleAr = "ضرب الرمل بست عشرة نقرة",
            sourceRef = "Frappes rituelles directes sur les 4 Mères (Feu, Air, Eau, Terre)"
        )
    }

    fun buildCustomShield(
        m1: GeomanticFigure,
        m2: GeomanticFigure,
        m3: GeomanticFigure,
        m4: GeomanticFigure,
        titleFr: String = "Takht Composé Manuellement",
        titleAr: String = "تخت مركب يدوياً",
        sourceRef: String = "Composition directe des 4 Mères (M1–M4)"
    ) {
        val houses = GeomancyEngine.buildShieldFromMothers(m1, m2, m3, m4)
        val judge = houses[14]
        val aqiba = houses[15]
        _overriddenHouseIndices.value = emptySet()
        resetRamlInterpretation()
        _activeShieldTheme.value = GeomanticShieldTheme(
            id = "custom_${System.currentTimeMillis()}",
            titleFr = titleFr,
            titleAr = titleAr,
            sourceRef = sourceRef,
            descriptionFr = "Mères : ${m1.nameFr}, ${m2.nameFr}, ${m3.nameFr}, ${m4.nameFr}.",
            interpretationBullets = listOf(
                "M1 (Consultant) : ${m1.nameAr} (${m1.nameFr}) — ${m1.quality.labelFr}.",
                "M13 & M14 (Témoins) : ${houses[12].nameFr} & ${houses[13].nameFr}.",
                "M15 (Juge) : ${judge.nameAr} (${judge.nameFr}) — ${judge.dotCount} points (Parité ${if (judge.dotCount % 2 == 0) "paire valide" else "impaire"}).",
                "M16 (Conclave) : ${aqiba.nameAr} (${aqiba.nameFr}) — ${aqiba.quality.labelFr}."
            ),
            houses = houses
        )
    }

    fun updateCastHouseFigure(houseIndex: Int, figure: GeomanticFigure) {
        val current = _activeShieldTheme.value.houses.toMutableList()
        if (current.size < 16 || houseIndex !in 0..13) return

        resetRamlInterpretation()

        if (houseIndex in 0..3) {
            current[houseIndex] = figure
            buildCustomShield(
                m1 = current[0],
                m2 = current[1],
                m3 = current[2],
                m4 = current[3],
                titleFr = "Tirage Sélectionné (Mères M1–M4)",
                titleAr = "تخت مختار بالأمهات",
                sourceRef = "Sélection manuelle des 4 Mères • Dérivation canonique automatique"
            )
            return
        }

        current[houseIndex] = figure
        val updatedOverrides = _overriddenHouseIndices.value.toMutableSet().apply { add(houseIndex) }

        if (houseIndex in 4..7) {
            current[10] = GeomancyEngine.combineFigures(current[4], current[5])
            current[11] = GeomancyEngine.combineFigures(current[6], current[7])
            updatedOverrides.remove(10)
            updatedOverrides.remove(11)
        }

        if (houseIndex in 4..11) {
            current[12] = GeomancyEngine.combineFigures(current[8], current[9])
            current[13] = GeomancyEngine.combineFigures(current[10], current[11])
            updatedOverrides.remove(12)
            updatedOverrides.remove(13)
        }

        current[14] = GeomancyEngine.combineFigures(current[12], current[13])
        current[15] = GeomancyEngine.combineFigures(current[14], current[0])

        val judge = current[14]
        val aqiba = current[15]
        _overriddenHouseIndices.value = updatedOverrides
        _activeShieldTheme.value = GeomanticShieldTheme(
            id = "study_${System.currentTimeMillis()}",
            titleFr = "Mode Étude — Tirage Personnalisé",
            titleAr = "تخت دراسي مخصص",
            sourceRef = "Ajustement direct de ${updatedOverrides.sorted().joinToString(", ") { "M${it + 1}" }} • Témoins & Juge recalculés",
            descriptionFr = "Mères : ${current[0].nameFr}, ${current[1].nameFr}, ${current[2].nameFr}, ${current[3].nameFr}.",
            interpretationBullets = listOf(
                "Maisons modifiées manuellement : ${updatedOverrides.sorted().joinToString(", ") { "M${it + 1}" }}.",
                "M13 & M14 (Témoins) : ${current[12].nameFr} & ${current[13].nameFr}.",
                "M15 (Juge) : ${judge.nameAr} (${judge.nameFr}) — ${judge.dotCount} points (Parité ${if (judge.dotCount % 2 == 0) "paire valide" else "impaire"}).",
                "M16 (Conclave) : ${aqiba.nameAr} (${aqiba.nameFr}) — ${aqiba.quality.labelFr}."
            ),
            houses = current
        )
    }

    fun applyDamirCalculatorShield(
        m1: GeomanticFigure,
        m2: GeomanticFigure,
        m3: GeomanticFigure,
        m4: GeomanticFigure,
        customM13: GeomanticFigure? = null,
        customM14: GeomanticFigure? = null
    ) {
        val houses = GeomancyEngine.buildShieldFromMothers(m1, m2, m3, m4).toMutableList()
        val overrides = mutableSetOf<Int>()
        if (customM13 != null && customM13.id != houses[12].id) {
            houses[12] = customM13
            overrides.add(12)
        }
        if (customM14 != null && customM14.id != houses[13].id) {
            houses[13] = customM14
            overrides.add(13)
        }
        if (overrides.isNotEmpty()) {
            houses[14] = GeomancyEngine.combineFigures(houses[12], houses[13])
            houses[15] = GeomancyEngine.combineFigures(houses[14], houses[0])
        }
        val judge = houses[14]
        val aqiba = houses[15]
        _overriddenHouseIndices.value = overrides
        resetRamlInterpretation()
        _activeShieldTheme.value = GeomanticShieldTheme(
            id = "damir_calc_${System.currentTimeMillis()}",
            titleFr = if (overrides.isEmpty()) "Tirage Calculateur du Ḍamīr" else "Calculateur Ḍamīr (Témoins ajustés)",
            titleAr = "تخت استخراج الضمير",
            sourceRef = if (overrides.isEmpty()) {
                "Sélection M1–M4 dans le Calculateur du Ḍamīr"
            } else {
                "Mères M1–M4 & Témoins ajustés (${overrides.sorted().joinToString(", ") { "M${it + 1}" }})"
            },
            descriptionFr = "Mères : ${m1.nameFr}, ${m2.nameFr}, ${m3.nameFr}, ${m4.nameFr}.",
            interpretationBullets = listOf(
                "M1 (Consultant) : ${m1.nameAr} (${m1.nameFr}).",
                "M13 & M14 (Témoins) : ${houses[12].nameFr} & ${houses[13].nameFr}.",
                "M15 (Juge) : ${judge.nameAr} (${judge.nameFr}) — ${judge.dotCount} pts.",
                "M16 (Conclave) : ${aqiba.nameAr} (${aqiba.nameFr})."
            ),
            houses = houses
        )
    }

    fun recomputeCanonicalFromMothers() {
        val current = _activeShieldTheme.value.houses
        if (current.size < 4) return
        buildCustomShield(
            m1 = current[0],
            m2 = current[1],
            m3 = current[2],
            m4 = current[3],
            titleFr = "Tirage Canonique Recalculé",
            titleAr = "تخت مشتق من الأمهات",
            sourceRef = "Dérivation canonique restaurée à partir des 4 Mères (M1–M4)"
        )
    }

    fun saveCurrentReading(question: String, interpretationText: String): SavedRamlReading? {
        val store = localStore ?: return null
        val theme = _activeShieldTheme.value
        if (theme.houses.size < 16) return null
        val reading = SavedRamlReading(
            id = "raml_${System.currentTimeMillis()}",
            timestampMs = System.currentTimeMillis(),
            titleFr = theme.titleFr,
            titleAr = theme.titleAr,
            question = question.trim(),
            houseIds = theme.houses.map { it.id },
            overriddenIndices = _overriddenHouseIndices.value,
            interpretationText = interpretationText.trim()
        )
        _savedReadings.value = store.saveReading(reading)
        localDataRepo?.let { repo -> viewModelScope.launch { repo.saveReading(reading) } }
        return reading
    }

    fun loadSavedReading(reading: SavedRamlReading) {
        if (reading.houseIds.size < 16) return
        resetRamlInterpretation()
        val houses = reading.houseIds.map { GeomancyEngine.figureById(it) }
        val judge = houses[14]
        val aqiba = houses[15]
        _overriddenHouseIndices.value = reading.overriddenIndices
        _activeShieldTheme.value = GeomanticShieldTheme(
            id = reading.id,
            titleFr = reading.titleFr.ifBlank { "Tirage Ilm al-Raml" },
            titleAr = reading.titleAr.ifBlank { "تخت الرمل" },
            sourceRef = "Chargé depuis l'historique local (${LocalRamlStore.formatTimestampFr(reading.timestampMs)})",
            descriptionFr = "Mères : ${(0..3).joinToString(", ") { houses[it].nameFr }}.",
            interpretationBullets = listOf(
                "M1 (Consultant) : ${houses[0].nameAr} (${houses[0].nameFr}) — ${houses[0].quality.labelFr}.",
                "M13 & M14 (Témoins) : ${houses[12].nameFr} & ${houses[13].nameFr}.",
                "M15 (Juge) : ${judge.nameAr} (${judge.nameFr}) — ${judge.dotCount} pts.",
                "M16 (Conclave) : ${aqiba.nameAr} (${aqiba.nameFr}) — ${aqiba.quality.labelFr}."
            ),
            houses = houses
        )
        _ramlInterpretationState.value = if (reading.interpretationText.isNotBlank()) {
            RamlInterpretationState.Success(reading.interpretationText)
        } else {
            RamlInterpretationState.Idle
        }
    }

    fun deleteSavedReading(id: String) {
        val store = localStore ?: return
        _savedReadings.value = store.deleteReading(id)
        localDataRepo?.let { repo -> viewModelScope.launch { repo.deleteReading(id) } }
    }

    fun clearAllSavedReadings() {
        val store = localStore ?: return
        _savedReadings.value = store.clearAllReadings()
        localDataRepo?.let { repo -> viewModelScope.launch { repo.clearAllReadings() } }
    }

    // Chat state
    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                text = "As-salāmu ‘alaykum. Bienvenue dans votre compagnon Khatam Souleyman (خاتم سليمان) & ‘Ilm al-Raml (علم الرمل). Comment puis-je vous guider aujourd’hui ?",
                isUser = false
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _chatState = MutableStateFlow<UiState>(UiState.Idle)
    val chatState: StateFlow<UiState> = _chatState.asStateFlow()

    // Raml Consultation state
    private val _ramlState = MutableStateFlow<UiState>(UiState.Idle)
    val ramlState: StateFlow<UiState> = _ramlState.asStateFlow()

    // Khatam Souleyman magic square builder state
    private val _khatamState = MutableStateFlow<KhatamUiState>(KhatamUiState.Idle)
    val khatamState: StateFlow<KhatamUiState> = _khatamState.asStateFlow()

    private var currentPersona: String = "Maître Raml (علم الرمل)"

    val weeklyZikrList = listOf(
        DayZikr(
            day = "Dimanche (Sunday)",
            quranVerse = "Al-hamdu lillahi rabil aalamin (100x)",
            primaryZikr = "Ya Faradu (100x)",
            secretNames = "Ya fadjashoune sazqazoune (100x)",
            description = "Ouverture, protection contre tout mauvais esprit, chance et bien-être."
        ),
        DayZikr(
            day = "Lundi (Monday)",
            quranVerse = "Arrahmanir'rahim (100x)",
            primaryZikr = "Ya djabbaru (100x)",
            secretNames = "Ya djachassun zaqzafun (100x)",
            description = "Force, désenvoûtement et tranquillité de l'esprit."
        ),
        DayZikr(
            day = "Mardi (Tuesday)",
            quranVerse = "Maliki yawmidine (100x)",
            primaryZikr = "Ya chakuru (100x)",
            secretNames = "Ya chassazun qhazafadjun (100x)",
            description = "Gratitude, prospérité et élévation spirituelle."
        ),
        DayZikr(
            day = "Mercredi (Wednesday)",
            quranVerse = "Iyyaka'na'abudu wa iyyaka'nasta'in (100x)",
            primaryZikr = "Ya sabitu (100x)",
            secretNames = "Ya sazaqhazun fadjachoune (100x)",
            description = "Stabilité, fermeté dans la foi et réussite."
        ),
        DayZikr(
            day = "Jeudi (Thursday)",
            quranVerse = "Ihdinas'sirathal mustaqima (100x)",
            primaryZikr = "Ya zahiiru (100x)",
            secretNames = "Ya zaqhazun fadjachassun (100x)",
            description = "Guidance divine, illumination et clarté."
        ),
        DayZikr(
            day = "Vendredi (Friday)",
            quranVerse = "Siratal'lezyna an amta aleyhim (100x)",
            primaryZikr = "Ya khabiru (100x)",
            secretNames = "Ya khazafune djachassazun (100x)",
            description = "Connaissance cachée, grâce et faveurs divines."
        ),
        DayZikr(
            day = "Samedi (Saturday)",
            quranVerse = "Ghayrilmaqhdubi aleyhim waladdoline (100x)",
            primaryZikr = "Ya zakiyyou (100x)",
            secretNames = "Ya zafadjun chassazakhun (100x)",
            description = "Purification, protection contre les ennemis et paix intérieure."
        )
    )

    fun setPersona(persona: String) {
        currentPersona = persona
    }

    fun sendMessage(userText: String, forceOffline: Boolean = false) {
        if (userText.isBlank()) return
        val priorHistory = _messages.value
            .drop(1) // Skip initial greeting banner
            .filter { it.text.isNotBlank() }
            .takeLast(8)
            .map { msg -> ChatTurn(role = if (msg.isUser) "user" else "model", text = msg.text) }

        val userMsg = ChatMessage(text = userText, isUser = true)
        _messages.value = _messages.value + userMsg

        val effectiveMode = if (forceOffline) AiEngineMode.OFFLINE_CORPUS else _aiEngineMode.value
        val activeHouses = if (_includeCastInChat.value && _activeShieldTheme.value.houses.size >= 16) {
            _activeShieldTheme.value.houses
        } else null

        viewModelScope.launch {
            _chatState.value = UiState.Loading
            try {
                val roleGuidance = when {
                    currentPersona.contains("Khatam") -> "Spécialiste des carrés magiques (Awfāq), du Sceau de Salomon (خاتم سليمان), des Noms Divins et des règles de construction."
                    currentPersona.contains("Fātiḥa") -> "Guide spirituel versé dans les versets de sourate Al-Fātiḥa, les Asrār et les Zikr quotidiens des sept jours."
                    currentPersona.contains("Abjad") -> "Érudit en ‘Ilm al-Ḥurūf (science des lettres arabes), calcul Abjad Kabīr / Bazdaḥ et correspondances élémentaires."
                    currentPersona.contains("Manuscrits") -> "Pédagogue fidèle aux traités classiques : Khatam Souleyman, Bulugh al-Amal, Madaan ul Raml, Al-Falk, Al-Qawl al-Jāmi‘ et Kassibo."
                    else -> "Maître érudit en ‘Ilm al-Raml (علم الرمل), lecture des 16 Maisons, figures canoniques, Témoins (M13–M14), Juge (M15) et Conclave (M16)."
                }
                val castContext = if (activeHouses != null) {
                    "\n\n" + LocalRamlStore.formatCastContextForChat(
                        titleFr = _activeShieldTheme.value.titleFr,
                        houses = activeHouses,
                        overriddenIndices = _overriddenHouseIndices.value
                    )
                } else ""
                val namingNote = if (_notationModel.value == NotationModel.SAHEL) {
                    " Emploie en priorité les noms ouest-africains des figures (Sedjou, Adama, Malidjou, Bayaro, Tontigui, Garib, Lomara, Moussa, Kalalaw, Solomana, Ali, Noussira, Inzan, Mangouchi, Massaman, Alou)."
                } else ""

                val systemPrompt = "Tu es $currentPersona. $roleGuidance Réponds toujours en français clair, respectueux et structuré, sans suites ASCII de points/tirets.$namingNote$castContext"

                val aiMsgId = java.util.UUID.randomUUID().toString()
                var accumulated = ""
                val initialAiMsg = ChatMessage(id = aiMsgId, text = "", isUser = false)
                _messages.value = _messages.value + initialAiMsg

                repository.streamChatWithMode(
                    systemInstruction = systemPrompt,
                    history = priorHistory,
                    userMessage = userText,
                    persona = currentPersona,
                    activeHouses = activeHouses,
                    notationModel = _notationModel.value,
                    engineMode = effectiveMode
                ).collect { payload ->
                    accumulated = payload.text
                    _messages.value = _messages.value.map { msg ->
                        if (msg.id == aiMsgId) {
                            msg.copy(
                                text = accumulated,
                                source = payload.source,
                                citations = payload.citations
                            )
                        } else msg
                    }
                }
                _chatState.value = UiState.Success(accumulated)
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Chat streaming timed out", e)
                _chatState.value = UiState.Error("Délai dépassé. Vous pouvez basculer en mode Hors-ligne (Manuscrits).")
                _messages.value = _messages.value.filter { it.text.isNotBlank() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Chat streaming failed", e)
                _chatState.value = UiState.Error(e.localizedMessage ?: "Échec de la génération de la réponse.")
                _messages.value = _messages.value.filter { it.text.isNotBlank() }
            }
        }
    }

    fun interpretActiveCast(question: String, forceOffline: Boolean = false) {
        val houses = _activeShieldTheme.value.houses
        if (houses.size < 16) return
        val effectiveMode = if (forceOffline) AiEngineMode.OFFLINE_CORPUS else _aiEngineMode.value
        ramlInterpretationJob?.cancel()
        ramlInterpretationJob = viewModelScope.launch {
            _ramlInterpretationState.value = RamlInterpretationState.Loading
            var accumulated = ""
            var lastSource: ResponseSource? = null
            var lastCitations: List<KnowledgeCitation> = emptyList()
            try {
                repository.streamRamlInterpretationWithMode(
                    question = question,
                    houses = houses,
                    isCustomOverride = _overriddenHouseIndices.value.isNotEmpty(),
                    notationModel = _notationModel.value,
                    engineMode = effectiveMode
                ).collect { payload ->
                    accumulated = payload.text
                    lastSource = payload.source
                    lastCitations = payload.citations
                    _ramlInterpretationState.value = RamlInterpretationState.Streaming(
                        partialText = accumulated,
                        source = lastSource,
                        citations = lastCitations
                    )
                }
                if (accumulated.isBlank()) {
                    _ramlInterpretationState.value = RamlInterpretationState.Error(
                        "Le modèle Gemini a retourné une interprétation vide. Veuillez réessayer."
                    )
                } else {
                    _ramlInterpretationState.value = RamlInterpretationState.Success(
                        fullText = accumulated,
                        source = lastSource,
                        citations = lastCitations
                    )
                    saveCurrentReading(question = question, interpretationText = accumulated)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Raml interpretation timed out", e)
                _ramlInterpretationState.value = RamlInterpretationState.Error(
                    "La consultation a expiré. Utilisez le bouton Hors-ligne (Manuscrits) pour une analyse immédiate."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Raml interpretation failed", e)
                _ramlInterpretationState.value = RamlInterpretationState.Error(
                    e.localizedMessage ?: "Impossible d'interpréter ce tirage pour le moment."
                )
            }
        }
    }

    fun consultRaml(question: String) {
        interpretActiveCast(question)
    }

    // --- ORACLE Module Actions ---

    fun selectOracleTaskin(taskinId: String) {
        _oracleTaskinId.value = taskinId
        if (_oracleResult.value != null) {
            recomputeOracleResultOnly()
            oracleAiJob?.cancel()
            _oracleMasterAiState.value = RamlInterpretationState.Idle
        }
    }

    fun setOracleMother(index: Int, figure: GeomanticFigure) {
        if (index !in 0..3) return
        val updated = _oracleMothers.value.toMutableList()
        updated[index] = figure
        _oracleMothers.value = updated
        oracleAiJob?.cancel()
        _oracleMasterAiState.value = RamlInterpretationState.Idle
        if (_oracleResult.value != null) {
            recomputeOracleResultOnly()
        }
    }

    fun randomizeOracleMothers() {
        val random = kotlin.random.Random(System.nanoTime())
        _oracleMothers.value = List(4) {
            GeomancyEngine.findFigureByRows(List(4) { random.nextBoolean() })
        }
        oracleAiJob?.cancel()
        _oracleMasterAiState.value = RamlInterpretationState.Idle
        if (_oracleResult.value != null) {
            recomputeOracleResultOnly()
        }
    }

    fun setOracleConsultationMode(mode: OracleConsultationMode) {
        _oracleConsultationMode.value = mode
        if (_oracleResult.value != null) {
            recomputeOracleResultOnly()
        }
    }

    fun setOracleConsultantName(name: String) {
        _oracleConsultantName.value = name
    }

    fun setOracleCamp2Name(name: String) {
        _oracleCamp2Name.value = name
    }

    fun setOracleSilentIntention(intention: String) {
        _oracleSilentIntention.value = intention
    }

    private fun recomputeOracleResultOnly(): OracleConsultationResult {
        val taskin = OracleConsultationEngine.taskinById(_oracleTaskinId.value)
        val isDuel = _oracleConsultationMode.value == OracleConsultationMode.DUEL
        val c2 = if (isDuel) _oracleCamp2Name.value.ifBlank { "Camp 2" } else ""
        val result = OracleConsultationEngine.analyze(
            mothers = _oracleMothers.value,
            taskin = taskin,
            consultantName = _oracleConsultantName.value,
            silentIntention = _oracleSilentIntention.value,
            camp2Name = c2,
            model = _notationModel.value,
            alQawlData = _alQawlBookData.value,
            bulughData = _bulughBookData.value
        )
        _oracleResult.value = result
        return result
    }

    fun revealOracleConsultation(): OracleConsultationResult {
        oracleAiJob?.cancel()
        _oracleMasterAiState.value = RamlInterpretationState.Idle
        return recomputeOracleResultOnly()
    }

    fun consultOracleAsMasterAi(forceOffline: Boolean = false) {
        val result = _oracleResult.value ?: recomputeOracleResultOnly()
        val effectiveMode = if (forceOffline) AiEngineMode.OFFLINE_CORPUS else _aiEngineMode.value
        oracleAiJob?.cancel()
        oracleAiJob = viewModelScope.launch {
            _oracleMasterAiState.value = RamlInterpretationState.Loading
            var accumulated = ""
            var lastSource: ResponseSource? = null
            var lastCitations: List<KnowledgeCitation> = emptyList()
            try {
                repository.streamOracleMasterConsultationWithMode(
                    oracleResult = result,
                    consultantName = _oracleConsultantName.value.trim(),
                    silentIntention = _oracleSilentIntention.value.trim(),
                    model = _notationModel.value,
                    engineMode = effectiveMode
                ).collect { payload ->
                    accumulated = payload.text
                    lastSource = payload.source
                    lastCitations = payload.citations
                    _oracleMasterAiState.value = RamlInterpretationState.Streaming(
                        partialText = accumulated,
                        source = lastSource,
                        citations = lastCitations
                    )
                }
                if (accumulated.isBlank()) {
                    _oracleMasterAiState.value = RamlInterpretationState.Error(
                        "Le Maître IA n'a retourné aucune parole. Veuillez réessayer."
                    )
                } else {
                    _oracleMasterAiState.value = RamlInterpretationState.Success(
                        fullText = accumulated,
                        source = lastSource,
                        citations = lastCitations
                    )
                    saveOracleConsultationToHistory(result, accumulated)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Oracle AI master consultation timed out", e)
                _oracleMasterAiState.value = RamlInterpretationState.Error(
                    "L'audience avec le Maître a expiré. Utilisez le mode Hors-ligne pour une consultation instantanée."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Oracle AI master consultation failed", e)
                _oracleMasterAiState.value = RamlInterpretationState.Error(
                    e.localizedMessage ?: "Audience en ligne indisponible : la sentence complète du Maître reste visible ci-dessus."
                )
            }
        }
    }

    fun saveOracleConsultationToHistory(
        result: OracleConsultationResult? = _oracleResult.value,
        customVerdictText: String? = null
    ): SavedRamlReading? {
        val oracle = result ?: return null
        val store = localStore ?: return null
        val summaryText = customVerdictText?.takeIf { it.isNotBlank() }
            ?: oracle.formatFullVerdictForShare(
                model = _notationModel.value,
                alQawlData = _alQawlBookData.value,
                bulughData = _bulughBookData.value
            )
        val readingTitle: String
        val readingQuestion: String

        if (oracle.duelAnalysis != null) {
            val duel = oracle.duelAnalysis
            readingTitle = "Duel : ${duel.camp1Name} vs ${duel.camp2Name} (${oracle.selectedTaskin.nameFr})"
            readingQuestion = "${duel.consensusVictor.labelFr} (${duel.certaintyPercentage}% conv.)"
        } else {
            val namePrefix = _oracleConsultantName.value.trim().takeIf { it.isNotBlank() }?.let { "$it — " } ?: ""
            readingTitle = "Oracle : ${namePrefix}${oracle.selectedTaskin.nameFr}"
            readingQuestion = _oracleSilentIntention.value.trim().ifBlank {
                "Révélation du Ḍamīr (M${oracle.primaryDamir.houseNumber} — ${oracle.primaryDamir.houseMeta.nameFr})"
            }
        }

        val reading = SavedRamlReading(
            id = "oracle_${System.currentTimeMillis()}",
            timestampMs = System.currentTimeMillis(),
            titleFr = readingTitle,
            titleAr = oracle.selectedTaskin.nameAr,
            question = readingQuestion,
            houseIds = oracle.houses.map { it.id },
            overriddenIndices = emptySet(),
            interpretationText = summaryText
        )
        _savedReadings.value = store.saveReading(reading)
        localDataRepo?.let { repo -> viewModelScope.launch { repo.saveReading(reading) } }
        return reading
    }

    fun openOracleSpace() {
        _moreSubScreen.value = MoreSubScreen.NONE
        _currentDestination.value = MainDestination.ORACLE
    }

    fun generateKhatamSquare(
        intent: String,
        sacredName: String,
        order: KhatamOrder,
        daySpec: FawatihDaySpec,
        forceOffline: Boolean = false
    ) {
        val trimmedIntent = intent.trim()
        if (trimmedIntent.isEmpty()) {
            _khatamState.value = KhatamUiState.Error("Veuillez saisir votre intention spirituelle.")
            return
        }
        val abjadHint = AbjadCalculator.compute(sacredName)
        val effectiveMode = if (forceOffline) AiEngineMode.OFFLINE_CORPUS else _aiEngineMode.value
        viewModelScope.launch {
            _khatamState.value = KhatamUiState.Loading
            try {
                val outcome = repository.generateKhatamSquareWithMode(
                    intent = trimmedIntent,
                    sacredName = sacredName.trim(),
                    order = order,
                    daySpec = daySpec,
                    userAbjadHint = abjadHint,
                    engineMode = effectiveMode
                )
                _khatamSource.value = outcome.source
                _khatamCitations.value = outcome.citations
                _khatamState.value = KhatamUiState.Success(outcome.result)
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Khatam generation timed out", e)
                _khatamState.value = KhatamUiState.Error("La génération du Khatam a expiré. Essayez le mode Hors-ligne.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Khatam generation failed", e)
                _khatamState.value = KhatamUiState.Error(
                    e.localizedMessage ?: "Impossible de générer le Khatam pour le moment."
                )
            }
        }
    }

    fun clearKhatamResult() {
        _khatamState.value = KhatamUiState.Idle
        _khatamSource.value = null
        _khatamCitations.value = emptyList()
    }

    fun clearChat() {
        _messages.value = listOf(
            ChatMessage(
                text = "Conversation effacée. Comment puis-je vous accompagner ?",
                isUser = false
            )
        )
        _chatState.value = UiState.Idle
    }

    // --- New Feature Actions (Calibration, Tasbih, Annotations, Bookmarks, Flashcards, Vision) ---

    fun recordDuelOutcome(actualOutcome: String, notes: String = "") {
        val oracle = _oracleResult.value ?: return
        val duel = oracle.duelAnalysis ?: return
        val repo = localDataRepo ?: return
        fun DuelVictor.key(): String = when (this) {
            DuelVictor.CAMP_1 -> "CAMP1"
            DuelVictor.CAMP_2 -> "CAMP2"
            DuelVictor.PEACE_DRAW -> "DRAW"
        }
        val entry = DuelCalibrationEntity(
            id = "duel_${System.currentTimeMillis()}",
            timestampMs = System.currentTimeMillis(),
            taskinId = oracle.selectedTaskin.id,
            taskinName = oracle.selectedTaskin.nameFr,
            camp1Name = duel.camp1Name,
            camp2Name = duel.camp2Name,
            predictedWinner = duel.consensusVictor.key(),
            actualOutcome = actualOutcome,
            certaintyPct = duel.certaintyPercentage,
            ruleDirectWinner = duel.directCombat.victor.key(),
            ruleArmiesWinner = duel.armiesComparison.victor.key(),
            ruleMod9Winner = duel.moduloNineRule.victor.key(),
            ruleM3M9Winner = duel.tacticalSynthesis.m3TimesM9Victor.key(),
            houseIdsCsv = oracle.houses.joinToString(",") { it.id.toString() },
            notes = notes.trim()
        )
        viewModelScope.launch {
            repo.recordDuelCalibration(entry)
        }
    }

    fun incrementTasbih(slot: String, delta: Int, dayLabelFr: String) {
        val repo = localDataRepo ?: return
        viewModelScope.launch {
            repo.incrementTasbih(slot = slot, delta = delta, dayLabelFr = dayLabelFr)
        }
    }

    fun resetTodayTasbih(dayLabelFr: String) {
        val repo = localDataRepo ?: return
        viewModelScope.launch {
            repo.resetTodayTasbih(dayLabelFr = dayLabelFr)
        }
    }

    fun addCourseAnnotation(
        manuscriptId: ManuscriptId,
        pdfPage: Int,
        printedPage: String,
        highlightText: String,
        noteText: String
    ) {
        val repo = localDataRepo ?: return
        if (highlightText.isBlank() && noteText.isBlank()) return
        viewModelScope.launch {
            repo.addAnnotation(manuscriptId, pdfPage, printedPage, highlightText, noteText)
        }
    }

    fun deleteAnnotation(id: String) {
        val repo = localDataRepo ?: return
        viewModelScope.launch { repo.deleteAnnotation(id) }
    }

    fun toggleBookmark(
        itemType: String,
        itemKey: String,
        titleFr: String,
        subtitle: String,
        manuscriptId: String = "",
        pdfPage: Int = 1
    ) {
        val repo = localDataRepo ?: return
        val exists = _bookmarks.value.any { it.itemType == itemType && it.itemKey == itemKey }
        viewModelScope.launch {
            repo.toggleBookmark(itemType, itemKey, titleFr, subtitle, manuscriptId, pdfPage, exists)
        }
    }

    fun deleteBookmark(id: String) {
        val repo = localDataRepo ?: return
        viewModelScope.launch { repo.deleteBookmarkById(id) }
    }

    fun reviewFlashcard(card: FlashcardEntity, quality: Int) {
        val repo = localDataRepo ?: return
        viewModelScope.launch { repo.reviewFlashcard(card, quality) }
    }

    fun scanCastPhotoWithVision(imageBytes: ByteArray) {
        viewModelScope.launch {
            _visionScanState.value = UiState.Loading
            try {
                val res = repository.recognizeCastFromImage(imageBytes)
                _lastVisionResult.value = res
                _visionScanState.value = UiState.Success(res.confidenceNote)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _visionScanState.value = UiState.Error(
                    e.localizedMessage ?: "Lecture photo impossible. Vérifiez votre connexion pour Gemini Vision."
                )
            }
        }
    }

    fun applyVisionCastResult(forOracle: Boolean) {
        val res = _lastVisionResult.value ?: return
        if (res.motherIds.size < 4) return
        val mothers = res.motherIds.take(4).map { GeomancyEngine.figureById(it) }
        if (forOracle) {
            _oracleMothers.value = mothers
            recomputeOracleResultOnly()
        } else {
            buildCustomShield(
                mothers[0], mothers[1], mothers[2], mothers[3],
                titleFr = "Tirage reconnu par photo (Gemini Vision)",
                titleAr = "تخت مستخرج بالصورة",
                sourceRef = "Lecture photo validée manuellement"
            )
        }
        dismissVisionResult()
    }

    fun dismissVisionResult() {
        _lastVisionResult.value = null
        _visionScanState.value = UiState.Idle
    }

    // --- Optional Cloud Sync (Google Sign-In + Firestore) ---

    fun signInWithGoogleForSync(uiContext: Context) {
        val mgr = cloudSyncManager ?: run {
            _cloudSyncState.value = CloudSyncUiState.Error("Synchronisation Cloud non initialisée.")
            return
        }
        viewModelScope.launch {
            _cloudSyncState.value = CloudSyncUiState.SigningIn
            val res = mgr.signInWithGoogle(uiContext)
            res.fold(
                onSuccess = { user ->
                    _cloudUser.value = user
                    _cloudSyncState.value = CloudSyncUiState.Idle
                    if (user != null) {
                        syncWithCloud()
                    }
                },
                onFailure = { err ->
                    _cloudSyncState.value = CloudSyncUiState.Error(
                        err.localizedMessage ?: "Échec de la connexion Google."
                    )
                }
            )
        }
    }

    fun signOutGoogleForSync() {
        val mgr = cloudSyncManager ?: return
        viewModelScope.launch {
            mgr.signOut()
            _cloudUser.value = null
            _cloudSyncState.value = CloudSyncUiState.Idle
        }
    }

    fun syncWithCloud() {
        val mgr = cloudSyncManager ?: return
        val repo = localDataRepo ?: return
        if (_cloudUser.value == null) {
            _cloudSyncState.value = CloudSyncUiState.Error("Connectez-vous avec Google pour synchroniser.")
            return
        }
        viewModelScope.launch {
            _cloudSyncState.value = CloudSyncUiState.Syncing
            val res = mgr.syncWithRoom(repo)
            res.fold(
                onSuccess = { report ->
                    _cloudSyncState.value = CloudSyncUiState.Success(report)
                },
                onFailure = { err ->
                    _cloudSyncState.value = CloudSyncUiState.Error(
                        err.localizedMessage ?: "Erreur lors de la synchronisation Cloud."
                    )
                }
            )
        }
    }
}
