package com.aesoltec.khatamraml.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale

/**
 * Composable holder for Android on-device TextToSpeech configured for French readout.
 */
class TtsSpeakerController(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var isReady by mutableStateOf(false)
    var isSpeaking by mutableStateOf(false)
        private set

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext, this)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val res = tts?.setLanguage(Locale.FRENCH)
            isReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
        }
    }

    fun speak(text: String) {
        if (!isReady || text.isBlank()) return
        val cleaned = text
            .replace(Regex("""[*#`•]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(3500)
        isSpeaking = true
        tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "khatam_raml_tts")
    }

    fun stop() {
        tts?.stop()
        isSpeaking = false
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isReady = false
        isSpeaking = false
    }
}

@Composable
fun rememberTtsSpeaker(): TtsSpeakerController {
    val context = LocalContext.current
    val controller = remember(context) { TtsSpeakerController(context) }
    DisposableEffect(controller) {
        onDispose { controller.shutdown() }
    }
    return controller
}

/**
 * Reusable 48dp touch-target speaker button to listen to Master pronouncements or AI messages.
 */
@Composable
fun TtsReadAloudButton(
    text: String,
    tts: TtsSpeakerController,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = {
            if (tts.isSpeaking) tts.stop() else tts.speak(text)
        },
        modifier = modifier
    ) {
        Icon(
            imageVector = if (tts.isSpeaking) Icons.Default.Stop else Icons.Default.VolumeUp,
            contentDescription = if (tts.isSpeaking) "Arrêter la lecture vocale" else "Écouter à voix haute",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Reusable 48dp voice dictation button using Android's standard `RecognizerIntent`
 * (zero `RECORD_AUDIO` dangerous permission needed in the app).
 */
@Composable
fun VoiceDictationButton(
    onTextRecognized: (String) -> Unit,
    modifier: Modifier = Modifier,
    prompt: String = "Parlez votre question géomantique…"
) {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim()
            if (!spoken.isNullOrBlank()) {
                onTextRecognized(spoken)
            }
        }
    }

    IconButton(
        onClick = {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
                putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            }
            runCatching { launcher.launch(intent) }
        },
        modifier = modifier
    ) {
        Icon(
            imageVector = Icons.Default.Mic,
            contentDescription = "Dictée vocale",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
    }
}
