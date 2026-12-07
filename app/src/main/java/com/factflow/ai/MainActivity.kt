package com.factflow.ai

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private var selected by mutableStateOf<List<Uri>>(emptyList())
    private val picker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        selected = uris
        uris.forEach { contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF9B8CFF), background = Color(0xFF0B0B12), surface = Color(0xFF171722))) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        Text("FACTFLOW AI", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text("Your story.\nProfessionally edited.", style = MaterialTheme.typography.headlineLarge)
                        Text("Import your footage and voiceover. FactFlow's editing workspace is being built in stages, with a focus on reliable exports and Hindi storytelling.")
                        Button(onClick = { picker.launch(arrayOf("video/*", "audio/*", "image/*")) }, modifier = Modifier.fillMaxWidth()) { Text("Import videos, audio & images") }
                        Text(if (selected.isEmpty()) "No media selected" else "${selected.size} media file(s) selected")
                        HorizontalDivider()
                        Text("AI AUTO EDIT", style = MaterialTheme.typography.titleMedium)
                        Text("The first build is a foundation, not the finished AI editor. Story analysis, intelligent cuts, subtitles, audio processing and rendering will be added and tested in subsequent builds.")
                        Button(onClick = { }, enabled = false, modifier = Modifier.fillMaxWidth()) { Text("AI Auto Edit — coming in a later build") }
                        Text("Build 0.1.0 • Preview", style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
                    }
                }
            }
        }
    }
}
