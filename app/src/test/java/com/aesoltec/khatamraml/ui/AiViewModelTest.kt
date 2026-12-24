package com.aesoltec.khatamraml.ui

import com.aesoltec.khatamraml.data.AiRepository
import com.aesoltec.khatamraml.data.AiService
import com.aesoltec.khatamraml.data.AppThemeMode
import com.aesoltec.khatamraml.geomancy.NotationModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit tests for [AiViewModel] state transitions using [StandardTestDispatcher]
 * and a fake [AiService] injected via [AiRepository].
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class StubAiService(
        var chunks: List<String> = listOf("Paix ", "Paix et lumière."),
        var shouldThrow: Boolean = false
    ) : AiService {
        override suspend fun generateText(prompt: String): String =
            if (shouldThrow) error("Network error") else chunks.lastOrNull().orEmpty()

        override fun streamText(prompt: String): Flow<String> = flow {
            if (shouldThrow) throw RuntimeException("Service indisponible")
            chunks.forEach { emit(it) }
        }

        override suspend fun generateKhatamJson(prompt: String): String =
            if (shouldThrow) error("JSON error") else "{}"
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `navigation theme and notation model update state flows`() {
        val vm = AiViewModel(repository = AiRepository(StubAiService()))
        assertEquals(MainDestination.COURS, vm.currentDestination.value)

        vm.navigateTo(MainDestination.RAML)
        assertEquals(MainDestination.RAML, vm.currentDestination.value)
        assertEquals(2, vm.activeTab.value)

        vm.setThemeMode(AppThemeMode.DARK)
        assertEquals(AppThemeMode.DARK, vm.themeMode.value)

        vm.setNotationModel(NotationModel.AL_QAWL)
        assertEquals(NotationModel.AL_QAWL, vm.notationModel.value)
    }

    @Test
    fun `sendMessage streams AI response and reaches Success state`() = runTest(testDispatcher) {
        val vm = AiViewModel(repository = AiRepository(StubAiService(chunks = listOf("Salam", "Salam alaykoum"))))
        val initialCount = vm.messages.value.size

        vm.sendMessage("Explique Al-Tariq")
        advanceUntilIdle()

        assertTrue(vm.chatState.value is UiState.Success)
        assertEquals("Salam alaykoum", (vm.chatState.value as UiState.Success).result)
        assertEquals(initialCount + 2, vm.messages.value.size)
        assertEquals("Salam alaykoum", vm.messages.value.last().text)
    }

    @Test
    fun `sendMessage transitions to Error and drops blank AI placeholder on failure`() = runTest(testDispatcher) {
        val vm = AiViewModel(repository = AiRepository(StubAiService(shouldThrow = true)))
        val initialCount = vm.messages.value.size

        vm.sendMessage("Question test")
        advanceUntilIdle()

        assertTrue(vm.chatState.value is UiState.Error)
        assertEquals(initialCount + 1, vm.messages.value.size) // Blank AI placeholder removed; user message kept
        assertEquals("Question test", vm.messages.value.last().text)
    }

    @Test
    fun `interpretActiveCast handles success and blank stream error`() = runTest(testDispatcher) {
        val okVm = AiViewModel(repository = AiRepository(StubAiService(chunks = listOf("Synthèse ", "Synthèse finale"))))
        okVm.interpretActiveCast("Voyage prochain")
        advanceUntilIdle()

        assertTrue(okVm.ramlInterpretationState.value is RamlInterpretationState.Success)
        assertEquals("Synthèse finale", (okVm.ramlInterpretationState.value as RamlInterpretationState.Success).fullText)

        val emptyVm = AiViewModel(repository = AiRepository(StubAiService(chunks = listOf("   "))))
        emptyVm.interpretActiveCast("Voyage prochain")
        advanceUntilIdle()

        assertTrue(emptyVm.ramlInterpretationState.value is RamlInterpretationState.Error)
    }
}
