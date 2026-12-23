package com.factflow.ai

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabel
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class RecognizedImageLabel(
    val text: String,
    val confidence: Float
)

/**
 * On-device image labelling using ML Kit's bundled base model.
 * Images are processed locally; this class does not upload image bytes.
 * Labels are broad visual categories, not a full understanding of story context.
 */
object ImageUnderstanding {
    suspend fun analyze(context: Context, uri: Uri): List<RecognizedImageLabel> =
        suspendCancellableCoroutine { continuation ->
            val labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
            try {
                val input = InputImage.fromFilePath(context, uri)
                labeler.process(input)
                    .addOnSuccessListener { labels: List<ImageLabel> ->
                        if (continuation.isActive) {
                            continuation.resume(
                                labels.sortedByDescending { it.confidence }
                                    .map { RecognizedImageLabel(it.text, it.confidence) }
                            )
                        }
                        labeler.close()
                    }
                    .addOnFailureListener { error ->
                        if (continuation.isActive) continuation.resumeWithException(error)
                        labeler.close()
                    }
            } catch (error: Exception) {
                labeler.close()
                if (continuation.isActive) continuation.resumeWithException(error)
            }
        }
}

@Composable
fun ImageUnderstandingPanel(
    images: List<Pair<Uri, String>>,
    onLabelsReady: (Map<Uri, List<RecognizedImageLabel>>) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var analyzing by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<List<Pair<String, List<RecognizedImageLabel>>>>(emptyList()) }
    var message by remember { mutableStateOf("Image analysis runs on this phone. No image upload is used.") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("ON-DEVICE AI IMAGE UNDERSTANDING", style = MaterialTheme.typography.titleMedium)
        Text(
            "Identify likely subjects in imported story images using a bundled ML model. Labels are broad categories, not full scene or story comprehension.",
            style = MaterialTheme.typography.bodySmall
        )
        Button(
            onClick = {
                analyzing = true
                report = emptyList()
                message = "Analysing ${images.size} image(s) on this device…"
                scope.launch {
                    val results = mutableListOf<Pair<String, List<RecognizedImageLabel>>>()
                    val byUri = mutableMapOf<Uri, List<RecognizedImageLabel>>()
                    var failures = 0
                    images.forEach { (uri, name) ->
                        try {
                            val labels = ImageUnderstanding.analyze(context, uri)
                            results += name to labels
                            byUri[uri] = labels
                        } catch (_: Exception) {
                            failures++
                        }
                    }
                    report = results
                    onLabelsReady(byUri)
                    analyzing = false
                    message = "Finished: ${results.size} analysed, ${failures} failed."
                }
            },
            enabled = images.isNotEmpty() && !analyzing,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (analyzing) "Analysing images…" else "Analyse imported images (offline)")
        }
        Text("${images.size} image(s) available • $message", style = MaterialTheme.typography.bodySmall)
        report.forEach { (name, labels) ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(name, style = MaterialTheme.typography.titleSmall)
                    if (labels.isEmpty()) {
                        Text("No confident labels returned.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text(
                            labels.take(6).joinToString(" • ") { "${it.text} (${(it.confidence * 100).toInt()}%)" },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
