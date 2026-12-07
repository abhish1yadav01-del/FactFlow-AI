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
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class ClipFile(val uri:Uri,val name:String,val mime:String,val duration:Long)

@OptIn(UnstableApi::class)
class MainActivity:ComponentActivity(){
 private var files by mutableStateOf<List<ClipFile>>(emptyList())
 private val picker=registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->
  uris.forEach{runCatching{contentResolver.takePersistableUriPermission(it,Intent.FLAG_GRANT_READ_URI_PERMISSION)}}
  lifecycleScope.launch{
   val added=withContext(Dispatchers.IO){uris.map{u->
    val type=contentResolver.getType(u)?:"application/octet-stream"
    val dur=if(type.startsWith("video/")||type.startsWith("audio/"))runCatching{
     MediaMetadataRetriever().use{r->r.setDataSource(this@MainActivity,u);r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?:0L}
    }.getOrDefault(0L) else 0L
    ClipFile(u,u.lastPathSegment?.substringAfterLast('/')?:"Media",type,dur)
   }}
   files=(files+added).distinctBy{it.uri}
  }
 }
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{
  MaterialTheme(colorScheme=darkColorScheme()){Surface(Modifier.fillMaxSize()){
   Workspace(files,{picker.launch(arrayOf("video/*","audio/*","image/*"))},{f->files=files.filterNot{it.uri==f.uri}})
  }}
 }}
}

@OptIn(UnstableApi::class)
@Composable private fun Workspace(files:List<ClipFile>,import:()->Unit,remove:(ClipFile)->Unit){
 val ctx= LocalContext.current
 val videos=files.filter{it.mime.startsWith("video/")}
 var chosen by remember{mutableStateOf<Uri?>(null)}
 LaunchedEffect(videos){if(chosen==null)chosen=videos.firstOrNull()?.uri}
 val clip=videos.firstOrNull{it.uri==chosen}?:videos.firstOrNull()
 val duration=clip?.duration?:0L
 var start by remember(clip?.uri){mutableFloatStateOf(0f)}
 var end by remember(clip?.uri,duration){mutableFloatStateOf(duration.toFloat())}
 var status by remember{mutableStateOf("Import a video to begin.")}
 var busy by remember{mutableStateOf(false)}
 var result by remember{mutableStateOf<File?>(null)}
 val player=remember(clip?.uri){clip?.let{ExoPlayer.Builder(ctx).build().apply{setMediaItem(MediaItem.fromUri(it.uri));prepare()}}}
 DisposableEffect(player){onDispose{player?.release()}}
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  Text("FACTFLOW AI",style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
  Text("Your story. Your edit.",style=MaterialTheme.typography.headlineMedium)
  Text("Local-first editing workspace. Media stays on your device unless you share an export.")
  Button(onClick=import,modifier=Modifier.fillMaxWidth()){Text("Import videos, audio & images")}
  Text("${files.size} imported • ${videos.size} videos")
  if(clip!=null&&player!=null){
   AndroidView(factory={PlayerView(it).apply{this.player=player;useController=true}},update={it.player=player},modifier=Modifier.fillMaxWidth().height(210.dp))
   Text(clip.name)
   Text("Trim start: ${time(start.toLong())}")
   Slider(value=start.coerceIn(0f,(duration-500).coerceAtLeast(1).toFloat()),onValueChange={start=it;player.seekTo(it.toLong())},valueRange=0f..(duration-500).coerceAtLeast(1).toFloat())
   Text("Trim end: ${time(end.toLong())}")
   Slider(value=end.coerceIn((start+500).coerceAtMost(duration.toFloat()),duration.toFloat().coerceAtLeast(1f)),onValueChange={end=it},valueRange=1f..duration.toFloat().coerceAtLeast(1f))
   Button(enabled=!busy&&duration>1000&&end>start,onClick={
    val dir=ctx.getExternalFilesDir(Environment.DIRECTORY_MOVIES)?:ctx.cacheDir;dir.mkdirs()
    val out=File(dir,"FactFlow_${SimpleDateFormat("yyyyMMdd_HHmmss",Locale.US).format(Date())}.mp4")
    busy=true;status="Rendering trimmed MP4…"
    val item=MediaItem.Builder().setUri(clip.uri).setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setStartPositionMs(start.toLong()).setEndPositionMs(end.toLong()).build()).build()
    val tx=Transformer.Builder(ctx).addListener(object:Transformer.Listener{
     override fun onCompleted(composition:androidx.media3.transformer.Composition,exportResult:ExportResult){busy=false;result=out;status="Export complete: ${out.name}"}
     override fun onError(composition:androidx.media3.transformer.Composition,exportResult:ExportResult,exportException:ExportException){busy=false;status="Export failed: ${exportException.message?: "Unknown error"}"}
    }).build()
    runCatching{tx.start(EditedMediaItem.Builder(item).build(),out.absolutePath)}.onFailure{busy=false;status="Export could not start: ${it.message}"}
   },modifier=Modifier.fillMaxWidth()){Text(if(busy)"Rendering…" else "Export trimmed MP4")}
  }else Text("Import a video to preview and trim it.")
  result?.let{f->OutlinedButton(onClick={
   val u=FileProvider.getUriForFile(ctx,"${ctx.packageName}.fileprovider",f)
   val i=Intent(Intent.ACTION_SEND).apply{type="video/mp4";putExtra(Intent.EXTRA_STREAM,u);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)}
   ctx.startActivity(Intent.createChooser(i,"Share video"))
  },modifier=Modifier.fillMaxWidth()){Text("Share exported video")}}
  Text(status,color=MaterialTheme.colorScheme.secondary)
  HorizontalDivider()
  Text("MEDIA BIN",style=MaterialTheme.typography.titleMedium)
  files.forEach{f->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
   Column(Modifier.weight(1f)){Text(f.name);Text("${f.mime} • ${if(f.duration>0)time(f.duration) else "Image / unknown"}",style=MaterialTheme.typography.labelSmall)}
   if(f.mime.startsWith("video/"))TextButton(onClick={chosen=f.uri}){Text("Preview")}
   TextButton(onClick={ { remove(f) } }){Text("Remove")}
  }}
  HorizontalDivider()
  Text("AI AUTO EDIT",style=MaterialTheme.typography.titleMedium)
  Text("Not yet implemented: Hindi speech transcription, story analysis, automatic multi-clip assembly, B-roll matching, animated subtitles, music mixing and automated quality repair. This preview currently supports import, video preview, trim and MP4 export.")
  Text("Preview 0.2.0",style=MaterialTheme.typography.labelSmall)
 }
}
private fun time(ms:Long):String{val s=(ms/1000).coerceAtLeast(0);return String.format(Locale.US,"%02d:%02d",s/60,s%60)}
