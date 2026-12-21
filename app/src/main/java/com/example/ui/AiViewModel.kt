package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.geomancy.GeomancyEngine
import com.example.geomancy.GeomanticFigure
import com.example.geomancy.GeomanticShieldTheme
import com.example.khatam.AbjadCalculator
import com.example.khatam.FawatihDaySpec
import com.example.khatam.KhatamOrder
import com.example.khatam.KhatamUiState
import kotlinx.coroutines.CancellationException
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
    val timestamp: Long = System.currentTimeMillis()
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

class AiViewModel(
    private val repository: AiRepository = AiRepository()
) : ViewModel() {

    // Shared app tab (0=Chat, 1=Khatam, 2=Ramal, 3=Thèmes, 4=Cours, 5=Settings)
    private val _activeTab = MutableStateFlow(0)
    val activeTab: StateFlow<Int> = _activeTab.asStateFlow()

    // Shared Geomantic Takht state (modifiable from Thèmes or Cours)
    private val _activeShieldTheme = MutableStateFlow(GeomancyEngine.workedManuscriptThemes.first())
    val activeShieldTheme: StateFlow<GeomanticShieldTheme> = _activeShieldTheme.asStateFlow()

    // 0 = Points colorés par Élément, 1 = Traits & Points Manuscrit (• / —), 2 = Empreintes de Sable du Sahel
    private val _notationMode = MutableStateFlow(2)
    val notationMode: StateFlow<Int> = _notationMode.asStateFlow()

    fun setActiveTab(tabIndex: Int) {
        _activeTab.value = tabIndex
    }

    fun setNotationMode(mode: Int) {
        _notationMode.value = mode
    }

    fun setActiveShieldTheme(theme: GeomanticShieldTheme) {
        _activeShieldTheme.value = theme
    }

    fun openShieldInTakht(theme: GeomanticShieldTheme) {
        _activeShieldTheme.value = theme
        _activeTab.value = 3
    }

    fun generateRandomShield() {
        val random = kotlin.random.Random(System.currentTimeMillis())
        val m1 = GeomancyEngine.findFigureByRows(List(4) { random.nextBoolean() })
        val m2 = GeomancyEngine.findFigureByRows(List(4) { random.nextBoolean() })
        val m3 = GeomancyEngine.findFigureByRows(List(4) { random.nextBoolean() })
        val m4 = GeomancyEngine.findFigureByRows(List(4) { random.nextBoolean() })
        buildCustomShield(
            m1, m2, m3, m4,
            titleFr = "Tirage Sacré du Sable (Al-Ramal)",
            titleAr = "تخت مضروب بالرمل",
            sourceRef = "Méthode traditionnelle : 4 Mères → Filles → Nièces → Témoins → Juge M15 → Conclave M16"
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

    // Chat state
    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                text = "As-salamu alaykum. Welcome to Khatam Souleyman & Ilm al-Ramal Spiritual Companion. How can I assist you with zikr, protection, or geomantic insights today?",
                isUser = false
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _chatState = MutableStateFlow<UiState>(UiState.Idle)
    val chatState: StateFlow<UiState> = _chatState.asStateFlow()

    // Ramal Consultation state
    private val _ramalState = MutableStateFlow<UiState>(UiState.Idle)
    val ramalState: StateFlow<UiState> = _ramalState.asStateFlow()

    // Khatam Souleyman magic square builder state
    private val _khatamState = MutableStateFlow<KhatamUiState>(KhatamUiState.Idle)
    val khatamState: StateFlow<KhatamUiState> = _khatamState.asStateFlow()

    private var currentPersona: String = "Maître Khatam & Ramal Expert"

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

    fun sendMessage(userText: String) {
        if (userText.isBlank()) return
        val userMsg = ChatMessage(text = userText, isUser = true)
        _messages.value = _messages.value + userMsg

        viewModelScope.launch {
            _chatState.value = UiState.Loading
            try {
                val systemPrompt = "You are $currentPersona, expert in Khatam Souleyman (sceau de Salomon) and Ilm al-Ramal (علم الرمل). Answer with spiritual wisdom, traditional zikr instructions, and geomantic principles."
                val fullPrompt = "$systemPrompt\n\nUser: $userText"

                val aiMsgId = java.util.UUID.randomUUID().toString()
                var accumulated = ""
                val initialAiMsg = ChatMessage(id = aiMsgId, text = "", isUser = false)
                _messages.value = _messages.value + initialAiMsg

                repository.streamText(fullPrompt).collect { chunk ->
                    accumulated = chunk
                    _messages.value = _messages.value.map { msg ->
                        if (msg.id == aiMsgId) msg.copy(text = accumulated) else msg
                    }
                }
                _chatState.value = UiState.Success(accumulated)
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Chat streaming timed out", e)
                _chatState.value = UiState.Error("Délai dépassé. Veuillez réessayer.")
                _messages.value = _messages.value.filter { it.text.isNotBlank() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Chat streaming failed", e)
                _chatState.value = UiState.Error(e.localizedMessage ?: "Failed to generate response.")
                _messages.value = _messages.value.filter { it.text.isNotBlank() }
            }
        }
    }

    fun consultRamal(question: String) {
        if (question.isBlank()) return
        viewModelScope.launch {
            _ramalState.value = UiState.Loading
            try {
                val result = repository.consultRamalAndKhatam(question)
                _ramalState.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Ramal consultation timed out", e)
                _ramalState.value = UiState.Error("La consultation a expiré. Veuillez réessayer.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Ramal consultation failed", e)
                _ramalState.value = UiState.Error(e.localizedMessage ?: "Consultation failed.")
            }
        }
    }

    fun generateKhatamSquare(
        intent: String,
        sacredName: String,
        order: KhatamOrder,
        daySpec: FawatihDaySpec
    ) {
        val trimmedIntent = intent.trim()
        if (trimmedIntent.isEmpty()) {
            _khatamState.value = KhatamUiState.Error("Veuillez saisir votre intention spirituelle.")
            return
        }
        val abjadHint = AbjadCalculator.compute(sacredName)
        viewModelScope.launch {
            _khatamState.value = KhatamUiState.Loading
            try {
                val square = repository.generateKhatamSquare(
                    intent = trimmedIntent,
                    sacredName = sacredName.trim(),
                    order = order,
                    dayLabel = "${daySpec.dayFr} (${daySpec.dayAr})",
                    fawatihLetter = daySpec.fawatihLetter,
                    userAbjadHint = abjadHint
                )
                _khatamState.value = KhatamUiState.Success(square)
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Khatam generation timed out", e)
                _khatamState.value = KhatamUiState.Error("La génération du Khatam a expiré. Veuillez réessayer.")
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
    }

    fun clearChat() {
        _messages.value = listOf(
            ChatMessage(
                text = "Chat cleared. How can I assist you?",
                isUser = false
            )
        )
        _chatState.value = UiState.Idle
    }
}
