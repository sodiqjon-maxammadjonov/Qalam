package com.mukhammadsodikh.uz.qalam.presentation.components

import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import com.mukhammadsodikh.uz.qalam.presentation.Ui

@Composable
fun Ui.Dictate(result: (String) -> Unit) {
    val voice =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            b.handoff = false
            it.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.let(result)
        }
    Action("voice", "mic", secondary = true) {
        runCatching {
                b.handoff = true
                voice.launch(
                    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(
                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                        )
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, t.language)
                        .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                )
            }
            .onFailure {
                b.handoff = false
                b.notice = "error"
            }
    }
}
