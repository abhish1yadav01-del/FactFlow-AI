package com.factflow.ai

import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Composition
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.Effects
import androidx.media3.effect.Presentation
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private data class ClipFile(val uri: Uri, val name: String, val mime: String, val duration: Long)
private data class SubtitleCue(val id: String, val startMs: Long, val endMs: Long, val text: String)

private const val PROJECT_PREFS = "factflow_project_v1"
private const val PROJECT_KEY = "project_json"

private fun loadProject(context: android.content.Context): Pair<List<ClipFile>, List<SubtitleCue>> {
    return runCatching {
        val raw = context.getSharedPreferences(PROJECT_PREFS, 0).getString(PROJECT_KEY, null)
            ?: return@runCatching (emptyList<ClipFile>() to emptyList<SubtitleCue>())
        val root = JSONObject(raw)
        val media = mutableListOf<ClipFile>()
        val mediaArray = root.optJSONArray("media") ?: JSONArray()
        for (i in 0 until mediaArray.length()) {
            val item = mediaArray.optJSONObject(i) ?: continue
            val uri = runCatching { Uri.parse(item.getString("uri")) }.getOrNull() ?: continue
            media.add(ClipFile(uri, item.optString("name", "Media"), item.optString("mime", "application/octet-stream"), item.optLong("duration", 0L)))
        }
        val cues = mutableListOf<SubtitleCue>()
        val cueArray = root.optJSONArray("subtitles") ?: JSONArray()
        for (i in 0 until cueArray.length()) {
            val item = cueArray.optJSONObject(i) ?: continue
            cues.add(SubtitleCue(item.optString("id", UUID.randomUUID().toString()), item.optLong("startMs", 0L), item.optLong("endMs", 2000L), item.optString("text", "")))
        }
        media to cues
    }.getOrDefault(emptyList<ClipFile>() to emptyList<SubtitleCue>())
}

private fun saveProject(context: android.content.Context, media: List<ClipFile>, cues: List<SubtitleCue>) {
    val root = JSONObject()
    val mediaArray = JSONArray()
    media.forEach { clip ->
        mediaArray.put(JSONObject().put("uri", clip.uri.toString()).put("name", clip.name).put("mime", clip.mime).put("duration", clip.duration))
    }
    val cueArray = JSONArray()
    cues.forEach { cue ->
        cueArray.put(JSONObject().put("id", cue.id).put("startMs", cue.startMs).put("endMs", cue.endMs).put("text", cue.text))
    }
    root.put("media", mediaArray).put("subtitles", cueArray).put("savedAt", System.currentTimeMillis())
    context.getSharedPreferences(PROJECT_PREFS, 0).edit().putString(PROJECT_KEY, root.toString()).apply()
}

@OptIn(UnstableApi::class)
class MainActivity : ComponentActivity() {
    private var files by mutableStateOf<List<ClipFile>>(emptyList())
    private var subtitles by mutableStateOf<List<SubtitleCue>>(emptyList())

    private val picker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { uri ->
            runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        lifecycleScope.launch {
            val added = withContext(Dispatchers.IO) {
                uris.map { uri ->
                    val type = contentResolver.getType(uri) ?: "application/octet-stream"
                    val duration = if (type.startsWith("video/") || type.startsWith("audio/")) runCatching {
                        MediaMetadataRetriever().use { retriever ->
                            retriever.setDataSource(this@MainActivity, uri)
                            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                        }
                    }.getOrDefault(0L) else 0L
                    ClipFile(uri, uri.lastPathSegment?.substringAfterLast('/') ?: "Media", type, duration)
                }
            }
            files = (files + added).distinctBy { it.uri }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val restored = loadProject(this)
        files = restored.first
        subtitles = restored.second
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    Workspace(
                        files = files,
                        subtitles = subtitles,
                        import = { picker.launch(arrayOf("video/*", "audio/*", "image/*")) },
                        remove = { file -> files = files.filterNot { it.uri == file.uri } },
                        move = { file, delta ->
                            val from = files.indexOfFirst { it.uri == file.uri }
                            val to = (from + delta).coerceIn(0, files.lastIndex)
                            if (from >= 0 && to != from) files = files.toMutableList().apply { add(to, removeAt(from)) }
                        },
                        updateSubtitles = { subtitles = it },
                        onApplySuggestedOrder = { ordered ->
                            val current = files.toMutableList()
                            val positions = current.indices.filter { current[it].mime.startsWith("video/") }
                            positions.forEachIndexed { index, position -> current[position] = ordered[index] }
                            files = current
                        }
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun Workspace(
    files: List<ClipFile>,
    subtitles: List<SubtitleCue>,
    import: () -> Unit,
    remove: (ClipFile) -> Unit,
    move: (ClipFile, Int) -> Unit,
    updateSubtitles: (List<SubtitleCue>) -> Unit,
    onApplySuggestedOrder: (List<ClipFile>) -> Unit
) {
    val context = LocalContext.current
    val videos = files.filter { it.mime.startsWith("video/") }
    val stills = files.filter { it.mime.startsWith("image/") }
    var chosen by remember { mutableStateOf<Uri?>(null) }
    LaunchedEffect(videos) { if (chosen == null || videos.none { it.uri == chosen }) chosen = videos.firstOrNull()?.uri }
    val clip = videos.firstOrNull { it.uri == chosen } ?: videos.firstOrNull()
    val audioClip = files.firstOrNull { it.mime.startsWith("audio/") }
    val audioPlayer = remember(audioClip?.uri) {
        audioClip?.let { ExoPlayer.Builder(context).build().apply { setMediaItem(MediaItem.fromUri(it.uri)); prepare() } }
    }
    var audioPlaying by remember(audioClip?.uri) { mutableStateOf(false) }
    DisposableEffect(audioPlayer) { onDispose { audioPlayer?.release() } }
    val duration = clip?.duration ?: 0L
    var start by remember(clip?.uri) { mutableFloatStateOf(0f) }
    var end by remember(clip?.uri, duration) { mutableFloatStateOf(duration.toFloat()) }
    var status by remember { mutableStateOf("Import media to begin. Your project is saved on this device.") }
    var busy by remember { mutableStateOf(false) }
    var sequenceBusy by remember { mutableStateOf(false) }
    var photoExportBusy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<File?>(null) }
    var storyScript by remember { mutableStateOf(context.getSharedPreferences(PROJECT_PREFS, 0).getString("story_script", "") ?: "") }
    var planScores by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var planReady by remember { mutableStateOf(false) }
    var imageLabels by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }
    var storyPlan by remember { mutableStateOf<List<StorySceneAssignment>>(emptyList()) }
    var inspection by remember { mutableStateOf<MediaInspection?>(null) }
    var inspectionBusy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(storyScript) {
        context.getSharedPreferences(PROJECT_PREFS, 0).edit().putString("story_script", storyScript).apply()
    }

    LaunchedEffect(files, subtitles) {
        withContext(Dispatchers.IO) { saveProject(context, files, subtitles) }
    }

    val player = remember(clip?.uri) {
        clip?.let { ExoPlayer.Builder(context).build().apply { setMediaItem(MediaItem.fromUri(it.uri)); prepare() } }
    }
    DisposableEffect(player) { onDispose { player?.release() } }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("ABHISHEK YADAV STUDIO", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text("Your story. Your edit.", style = MaterialTheme.typography.headlineMedium)
        Text("Local-first workspace. Project media references and subtitle drafts are saved on this device.")
        Button(onClick = import, modifier = Modifier.fillMaxWidth()) { Text("Import videos, audio & images") }
        Text("${files.size} imported • ${videos.size} videos • ${subtitles.size} subtitle cues")

        if (clip != null && player != null) {
            AndroidView(
                factory = { PlayerView(it).apply { this.player = player; useController = true } },
                update = { it.player = player },
                modifier = Modifier.fillMaxWidth().height(210.dp)
            )
            Text(clip.name, style = MaterialTheme.typography.titleMedium)
            Text("Trim start: ${time(start.toLong())}")
            Slider(
                value = start.coerceIn(0f, (duration - 500).coerceAtLeast(1).toFloat()),
                onValueChange = { start = it; player.seekTo(it.toLong()) },
                valueRange = 0f..(duration - 500).coerceAtLeast(1).toFloat()
            )
            Text("Trim end: ${time(end.toLong())}")
            Slider(
                value = end.coerceIn((start + 500).coerceAtMost(duration.toFloat()), duration.toFloat().coerceAtLeast(1f)),
                onValueChange = { end = it },
                valueRange = 1f..duration.toFloat().coerceAtLeast(1f)
            )
            Button(
                enabled = !busy && duration > 1000 && end > start,
                onClick = {
                    val directory = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.cacheDir
                    directory.mkdirs()
                    val output = File(directory, "AbhishekYadavStudio_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4")
                    busy = true
                    status = "Rendering trimmed MP4…"
                    val item = MediaItem.Builder().setUri(clip.uri).setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder().setStartPositionMs(start.toLong()).setEndPositionMs(end.toLong()).build()
                    ).build()
                    val transformer = Transformer.Builder(context).addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: androidx.media3.transformer.Composition, exportResult: ExportResult) {
                            busy = false; result = output; status = "Export complete: ${output.name}"
                        }
                        override fun onError(composition: androidx.media3.transformer.Composition, exportResult: ExportResult, exportException: ExportException) {
                            busy = false; status = "Export failed: ${exportException.message ?: "Unknown error"}"
                        }
                    }).build()
                    runCatching { transformer.start(EditedMediaItem.Builder(item).build(), output.absolutePath) }
                        .onFailure { busy = false; status = "Export could not start: ${it.message}" }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (busy) "Rendering…" else "Export trimmed MP4") }
        } else {
            Text("Import a video to preview and trim it.")
        }

        if (clip != null) {
            OutlinedButton(
                enabled = !inspectionBusy,
                onClick = {
                    inspectionBusy = true
                    inspection = null
                    status = "Inspecting sampled video frames on this device…"
                    scope.launch {
                        try {
                            inspection = MediaIntelligence.inspect(context, clip.uri)
                            val report = inspection
                            status = if (report != null) {
                                "Inspection complete: ${report.boundaries.size} likely visual cut(s), ${report.blackLikeSamples} nearly-black sample(s)."
                            } else "Inspection did not return a report."
                        } catch (error: Exception) {
                            status = "Video inspection failed: ${error.message ?: "Unknown error"}"
                        } finally {
                            inspectionBusy = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (inspectionBusy) "Inspecting footage…" else "Inspect selected video (offline)") }
            inspection?.let { report ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("FOOTAGE INSPECTION", style = MaterialTheme.typography.titleSmall)
                        Text("Duration: ${time(report.durationMs)} • Samples: ${report.samples.size}")
                        Text("Likely scene changes: ${report.boundaries.size} • Nearly-black samples: ${report.blackLikeSamples}")
                        Text("Repeated visual-pattern runs: ${report.repeatedSampleRuns}")
                        report.warnings.forEach { warning ->
                            Text("• $warning", style = MaterialTheme.typography.bodySmall)
                        }
                        if (report.boundaries.isNotEmpty()) {
                            Text("Likely cut points", style = MaterialTheme.typography.labelLarge)
                            report.boundaries.take(20).forEach { boundary ->
                                Text("${time(boundary.timeMs)}  •  visual change ${"%.2f".format(Locale.US, boundary.visualChange)}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Text(
                            "This is visual-change detection, not AI object/action recognition or story understanding.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        if (videos.size >= 2) {
            Button(
                enabled = !busy && !sequenceBusy && videos.all { it.duration > 500L },
                onClick = {
                    val ordered = videos
                    val totalMs = ordered.sumOf { it.duration }
                    val directory = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.cacheDir
                    directory.mkdirs()
                    val output = File(directory, "AbhishekYadavStudio_Sequence_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4")
                    val freeBytes = directory.usableSpace
                    val estimatedBytes = (ordered.sumOf { it.duration } * 180L).coerceAtLeast(8_000_000L)
                    if (freeBytes < estimatedBytes / 3L) {
                        status = "Not enough free storage for a safe export. Free space and try again."
                    } else {
                        sequenceBusy = true
                        status = "Preparing ${ordered.size} clips in import order (${time(totalMs)} total)…"
                        val edited = ordered.map { source ->
                            val item = MediaItem.Builder().setUri(source.uri).build()
                            EditedMediaItem.Builder(item).build()
                        }
                        runCatching {
                            val sequence = EditedMediaItemSequence.Builder(edited).build()
                            val composition = Composition.Builder(sequence).build()
                            val transformer = Transformer.Builder(context).addListener(object : Transformer.Listener {
                                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                                    sequenceBusy = false
                                    result = output
                                    status = "Multi-clip export complete: ${output.name}"
                                }
                                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                                    sequenceBusy = false
                                    status = "Multi-clip export failed: ${exportException.message ?: "Unsupported media or encoding error"}"
                                }
                            }).build()
                            transformer.start(composition, output.absolutePath)
                        }.onFailure {
                            sequenceBusy = false
                            status = "Could not assemble clips: ${it.message ?: "Unknown error"}"
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (sequenceBusy) "Assembling clips…" else "Assemble all videos in import order") }
            Text("This creates one MP4 from all imported videos in their current order. It does not yet analyse narration or choose story order automatically.", style = MaterialTheme.typography.bodySmall)
        }

        result?.let { output ->
            OutlinedButton(onClick = {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", output)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "video/mp4"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Share video"))
            }, modifier = Modifier.fillMaxWidth()) { Text("Share exported video") }
        }


        if (audioClip != null && audioPlayer != null) {
            HorizontalDivider()
            Text("AUDIO / VOICEOVER PREVIEW", style = MaterialTheme.typography.titleMedium)
            Text(audioClip.name, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    if (audioPlaying) {
                        audioPlayer.pause()
                        audioPlaying = false
                    } else {
                        audioPlayer.play()
                        audioPlaying = true
                    }
                }) { Text(if (audioPlaying) "Pause audio" else "Play audio") }
                OutlinedButton(onClick = {
                    audioPlayer.seekTo(0)
                    audioPlayer.pause()
                    audioPlaying = false
                }) { Text("Stop / rewind") }
            }
            Text("Preview only: imported audio is not yet mixed into the exported video.")
        }

        ImageUnderstandingPanel(
            images = stills.map { it.uri to it.name },
            onLabelsReady = { labels ->
                imageLabels = labels.mapKeys { it.key.toString() }.mapValues { entry -> entry.value.map { it.text } }
                storyPlan = emptyList()
            }
        )

        HorizontalDivider()
        Text("ONE-TAP PHOTO REEL", style = MaterialTheme.typography.titleMedium)
        Text("Build a slideshow from your imported still images and place your selected voiceover underneath. Photos stay in the order you imported them; each photo is timed to share the narration duration. This is a reliable first automatic sync, not AI scene-by-scene matching.")
        Button(
            enabled = storyScript.isNotBlank() && stills.isNotEmpty() && audioClip != null && audioClip.duration > 0L,
            onClick = {
                val narrationDuration = audioClip?.duration ?: 0L
                val assets = stills.map { image ->
                    StoryImageAsset(image.uri.toString(), image.name, imageLabels[image.uri.toString()].orEmpty())
                }
                storyPlan = StoryAutoPlanner.build(storyScript, assets, narrationDuration)
                val generatedCues = StoryAutoPlanner.estimateCaptions(storyScript, narrationDuration).map { cue ->
                    SubtitleCue(UUID.randomUUID().toString(), cue.startMs, cue.endMs, cue.text)
                }
                if (storyPlan.isNotEmpty()) {
                    updateSubtitles(generatedCues)
                    planReady = true
                    status = "Story timeline created: ${storyPlan.size} scenes. Image relevance uses offline labels/name matching; caption timing is estimated from script length, not speech recognition."
                } else {
                    status = "Could not build a timeline. Add a narration script and valid images."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Build story timeline + estimated captions") }
        Text("First analyse images above, then paste the exact narration script here. This offline planner matches sentence keywords to image labels and assigns variable scene durations. It does not listen to or transcribe the audio.", style = MaterialTheme.typography.bodySmall)
        storyPlan.forEachIndexed { index, scene ->
            Text("${index + 1}. ${scene.imageName} • ${time(scene.durationMs)} • relevance ${scene.relevanceScore}${if (scene.usedVisualLabels) " (labels)" else " (fallback)"}", style = MaterialTheme.typography.bodySmall)
        }
        Button(
            enabled = stills.isNotEmpty() && audioClip != null && audioClip.duration > 0L && !photoExportBusy,
            onClick = {
                val narration = audioClip
                if (narration == null || narration.duration <= 0L || stills.isEmpty()) {
                    status = "Import one narration audio file and at least one image first."
                } else {
                    val totalMs = narration.duration
                    val baseMs = totalMs / stills.size
                    val remainderMs = totalMs % stills.size
                    val minimumSceneMs = if (storyPlan.isNotEmpty()) totalMs / storyPlan.size else baseMs
                    if (minimumSceneMs < 500L) {
                        status = "There are too many images for this short narration. Use fewer images or a longer voiceover."
                    } else {
                        val directory = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.cacheDir
                        directory.mkdirs()
                        val output = File(directory, "AbhishekYadavStudio_AutoReel_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4")
                        val estimatedBytes = (totalMs * 180L).coerceAtLeast(8_000_000L)
                        if (directory.usableSpace < estimatedBytes / 3L) {
                            status = "Not enough free storage for a safe export. Free space and try again."
                        } else {
                            photoExportBusy = true
                            status = "Preparing ${stills.size} images for ${time(totalMs)} of narration…"
                            runCatching {
                                val planned = storyPlan.takeIf { it.isNotEmpty() && it.sumOf { scene -> scene.durationMs } == totalMs }
                                val imageItems = if (planned != null) {
                                    planned.map { scene ->
                                        val mediaItem = MediaItem.Builder()
                                            .setUri(Uri.parse(scene.imageUri))
                                            .setImageDurationMs(scene.durationMs)
                                            .build()
                                        EditedMediaItem.Builder(mediaItem).setFrameRate(30).setEffects(Effects(emptyList(), listOf(Presentation.createForWidthAndHeight(720, 1280, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)))).build()
                                    }
                                } else {
                                    stills.mapIndexed { index, image ->
                                        val imageDuration = baseMs + if (index < remainderMs) 1L else 0L
                                        val mediaItem = MediaItem.Builder()
                                            .setUri(image.uri)
                                            .setImageDurationMs(imageDuration)
                                            .build()
                                        EditedMediaItem.Builder(mediaItem).setFrameRate(30).setEffects(Effects(emptyList(), listOf(Presentation.createForWidthAndHeight(720, 1280, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)))).build()
                                    }
                                }
                                val voiceItem = EditedMediaItem.Builder(MediaItem.fromUri(narration.uri))
                                    .setDurationUs(totalMs * 1000L)
                                    .build()
                                val imageSequence = EditedMediaItemSequence.Builder(imageItems).build()
                                val voiceSequence = EditedMediaItemSequence.Builder(listOf(voiceItem)).build()
                                val composition = Composition.Builder(imageSequence, voiceSequence).build()
                                val transformer = Transformer.Builder(context).addListener(object : Transformer.Listener {
                                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                                        photoExportBusy = false
                                        result = output
                                        status = "Auto photo reel exported with narration: ${output.name}"
                                    }
                                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                                        photoExportBusy = false
                                        status = "Auto reel export failed: ${exportException.message ?: "Unsupported image/audio format"}"
                                    }
                                }).build()
                                transformer.start(composition, output.absolutePath)
                            }.onFailure {
                                photoExportBusy = false
                                status = "Could not start auto reel export: ${it.message ?: "Unknown error"}"
                            }
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (photoExportBusy) "Creating your photo reel…" else "Auto-sync images + narration and export MP4") }
        Text("Auto mode: sentence-to-image suggestions from on-device image labels + narration script, variable scene timing, and estimated script captions. Captions remain editable SRT cues; they are not yet burned into the MP4. No waveform-based speech alignment is performed.", style = MaterialTheme.typography.bodySmall)

        HorizontalDivider()
        Text("STORY SCRIPT & OFFLINE EDIT PLANNER", style = MaterialTheme.typography.titleMedium)
        Text("Paste your narration. This offline planner matches meaningful words in clip filenames to your script and suggests an order. It does not analyse video pixels or recognise speech.")
        OutlinedTextField(
            value = storyScript,
            onValueChange = { storyScript = it; planReady = false },
            label = { Text("Hindi / Hinglish / English narration") },
            placeholder = { Text("Paste your complete reel script here…") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4
        )
        Button(
            enabled = storyScript.isNotBlank() && videos.isNotEmpty(),
            onClick = {
                val ranked = rankClipsForScript(videos, storyScript)
                if (ranked.any { it.second > 0 }) {
                    val ordered = ranked.sortedWith(compareByDescending<Pair<ClipFile, Int>> { it.second }.thenBy { videos.indexOf(it.first) }).map { it.first }
                    onApplySuggestedOrder(ordered)
                    planScores = ranked.associate { it.first.uri.toString() to it.second }
                    planReady = true
                    status = "Offline filename-based edit plan created. Review the clip order before exporting."
                } else {
                    planReady = false
                    status = "No filename matches found. Rename clips descriptively or arrange them manually."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Create offline edit plan") }
        if (planReady) {
            videos.forEach { item ->
                Text("${item.name}: ${planScores[item.uri.toString()] ?: 0} keyword matches", style = MaterialTheme.typography.bodySmall)
            }
            OutlinedButton(onClick = {
                val directory = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.cacheDir
                directory.mkdirs()
                val edl = File(directory, "AbhishekYadavStudio_EditPlan_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.json")
                val ranked = rankClipsForScript(videos, storyScript).sortedWith(compareByDescending<Pair<ClipFile, Int>> { it.second }.thenBy { videos.indexOf(it.first) })
                val json = JSONObject().put("script", storyScript).put("createdAt", System.currentTimeMillis())
                    .put("method", "offline_filename_keyword_matching")
                    .put("clips", JSONArray().apply {
                        ranked.forEachIndexed { index, pair ->
                            put(JSONObject().put("order", index + 1).put("name", pair.first.name)
                                .put("uri", pair.first.uri.toString()).put("durationMs", pair.first.duration)
                                .put("filenameKeywordScore", pair.second))
                        }
                    })
                runCatching { edl.writeText(json.toString(2), Charsets.UTF_8) }
                    .onSuccess { status = "Edit plan exported: ${edl.name}"; shareFile(context, edl, "application/json", "Share edit plan") }
                    .onFailure { status = "Plan export failed: ${it.message}" }
            }, modifier = Modifier.fillMaxWidth()) { Text("Export edit plan (.json)") }
        }

        HorizontalDivider()
        Text("SUBTITLE EDITOR", style = MaterialTheme.typography.titleMedium)
        Text("Create and time Hindi, Hinglish or English subtitle cues. This exports an editable .srt file; subtitles are not yet burned into the video.")
        Button(
            enabled = duration > 0,
            onClick = {
                val cueStart = start.toLong().coerceAtLeast(0L)
                val cueEnd = (cueStart + 3000L).coerceAtMost(duration).coerceAtLeast(cueStart + 500L)
                updateSubtitles(subtitles + SubtitleCue(UUID.randomUUID().toString(), cueStart, cueEnd, "अपना टेक्स्ट यहाँ लिखें"))
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Add subtitle at trim start") }

        subtitles.forEachIndexed { index, cue ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cue ${index + 1}", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = cue.text,
                        onValueChange = { value -> updateSubtitles(subtitles.map { if (it.id == cue.id) it.copy(text = value) else it }) },
                        label = { Text("Subtitle text") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = (cue.startMs / 1000.0).toString(),
                            onValueChange = { value ->
                                val ms = (value.toDoubleOrNull()?.times(1000)?.toLong() ?: cue.startMs).coerceAtLeast(0L)
                                updateSubtitles(subtitles.map { if (it.id == cue.id) it.copy(startMs = ms, endMs = maxOf(it.endMs, ms + 250L)) else it })
                            },
                            label = { Text("Start (seconds)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = (cue.endMs / 1000.0).toString(),
                            onValueChange = { value ->
                                val ms = (value.toDoubleOrNull()?.times(1000)?.toLong() ?: cue.endMs).coerceAtLeast(cue.startMs + 250L)
                                updateSubtitles(subtitles.map { if (it.id == cue.id) it.copy(endMs = ms) else it })
                            },
                            label = { Text("End (seconds)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    TextButton(onClick = { updateSubtitles(subtitles.filterNot { it.id == cue.id }) }) { Text("Delete cue") }
                }
            }
        }
        Button(
            enabled = subtitles.any { it.text.isNotBlank() },
            onClick = {
                val directory = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.cacheDir
                directory.mkdirs()
                val srt = File(directory, "AbhishekYadavStudio_Subtitles_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.srt")
                val content = subtitles.filter { it.text.isNotBlank() }.sortedBy { it.startMs }.mapIndexed { index, cue ->
                    "${index + 1}\n${srtTime(cue.startMs)} --> ${srtTime(cue.endMs)}\n${cue.text.trim()}\n"
                }.joinToString("\n")
                runCatching { srt.writeText(content, Charsets.UTF_8) }
                    .onSuccess { status = "Subtitle file exported: ${srt.name}"; result = null; shareFile(context, srt, "application/x-subrip", "Share subtitles") }
                    .onFailure { status = "Subtitle export failed: ${it.message}" }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Export subtitles (.srt)") }

        HorizontalDivider()
        Text("MEDIA BIN", style = MaterialTheme.typography.titleMedium)
        files.forEachIndexed { fileIndex, file ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text(file.name)
                    Text("${file.mime} • ${if (file.duration > 0) time(file.duration) else "Image / unknown"}", style = MaterialTheme.typography.labelSmall)
                }
                if (file.mime.startsWith("video/")) {
                    Column {
                        TextButton(onClick = { chosen = file.uri }) { Text("Preview") }
                        Row {
                            TextButton(enabled = fileIndex > 0, onClick = { move(file, -1) }) { Text("↑") }
                            TextButton(enabled = fileIndex < files.lastIndex, onClick = { move(file, 1) }) { Text("↓") }
                        }
                    }
                }
                TextButton(onClick = { remove(file) }) { Text("Remove") }
            }
        }

        Text(status, color = MaterialTheme.colorScheme.secondary)
        Text("Still not implemented: automatic audio transcription/forced alignment, full vision-language story understanding, animated camera moves/transitions, burned-in captions, music ducking/SFX, licensed B-roll retrieval, and automatic defect repair. Script timing is an estimate, not a substitute for speech recognition.", style = MaterialTheme.typography.bodySmall)
        Text("Preview 1.3.0 • Vertical 9:16 export + offline sentence/image planner, estimated caption cues, photo reel export, image labels, trim/export and SRT tools", style = MaterialTheme.typography.labelSmall)
    }
}


private fun rankClipsForScript(clips: List<ClipFile>, script: String): List<Pair<ClipFile, Int>> {
    val stopWords = setOf("और", "है", "हैं", "था", "थी", "थे", "को", "का", "की", "के", "से", "में", "पर", "एक", "यह", "वह", "तो", "भी", "कि", "इस", "उस", "the", "and", "for", "with", "that", "this", "was", "were", "are", "you", "your", "from", "into", "then", "when", "what", "how")
    fun tokens(value: String): Set<String> = Regex("[\\p{L}\\p{N}]{3,}")
        .findAll(value.lowercase(Locale.ROOT))
        .map { it.value }
        .filterNot { it in stopWords }
        .toSet()
    val scriptWords = tokens(script)
    return clips.map { clip ->
        val clipWords = tokens(clip.name.substringBeforeLast('.').replace('_', ' ').replace('-', ' '))
        clip to clipWords.intersect(scriptWords).size
    }
}

private fun shareFile(context: android.content.Context, file: File, mime: String, title: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, title))
}

private fun srtTime(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val hours = safe / 3_600_000L
    val minutes = (safe % 3_600_000L) / 60_000L
    val seconds = (safe % 60_000L) / 1000L
    val millis = safe % 1000L
    return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, minutes, seconds, millis)
}

private fun time(ms: Long): String {
    val seconds = (ms / 1000).coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60)
}
