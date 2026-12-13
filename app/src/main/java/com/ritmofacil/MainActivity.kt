package com.ritmofacil

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.io.File

data class AudioTrack(val id: Int, val title: String, val filePath: String? = null)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RitmoFacilScreen() }
    }
}

@Composable
fun RitmoFacilScreen() {
    val context = LocalContext.current
    val tracks = remember { mutableStateListOf(AudioTrack(1, "Track 1")) }
    var nextId by remember { mutableStateOf(2) }
    var recordingTrack by remember { mutableStateOf<Int?>(null) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var permissionGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> permissionGranted = granted }

    fun stopRecording() {
        try {
            recorder?.apply { stop(); reset(); release() }
        } catch (_: Exception) { }
        recorder = null
        recordingTrack = null
    }

    DisposableEffect(Unit) { onDispose { stopRecording() } }

    fun startRecording(trackId: Int) {
        if (!permissionGranted) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        if (recordingTrack != null) stopRecording()
        val output = File(context.getExternalFilesDir(null), "track_${trackId}_${System.currentTimeMillis()}.m4a")
        try {
            val newRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
            newRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            newRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            newRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            newRecorder.setOutputFile(output.absolutePath)
            newRecorder.prepare()
            newRecorder.start()
            recorder = newRecorder
            recordingTrack = trackId
            val index = tracks.indexOfFirst { it.id == trackId }
            if (index >= 0) tracks[index] = tracks[index].copy(filePath = output.absolutePath)
        } catch (_: Exception) {
            try { recorder?.release() } catch (_: Exception) { }
            recorder = null
            recordingTrack = null
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF10121A)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("RITMO FÁCIL", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
            Text("ESTÚDIO MUSICAL", color = Color(0xFFB5A6FF), style = MaterialTheme.typography.labelLarge)
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF202432)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Gravação por pistas", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Grava a voz em faixas separadas e constrói a música camada por camada.", color = Color(0xFFB8BDCC))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("AS MINHAS TRACKS", color = Color.White, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = {
                    tracks.add(AudioTrack(nextId, "Track $nextId"))
                    nextId++
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Adicionar track", modifier = Modifier.size(18.dp))
                    Text(" Nova track")
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                items(tracks, key = { it.id }) { track ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202432)), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Column {
                                    Text(track.title, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text(if (track.filePath != null) "Gravação guardada nesta sessão" else "Ainda sem gravação", color = Color(0xFFADB4C5), style = MaterialTheme.typography.bodySmall)
                                }
                                if (recordingTrack == track.id) {
                                    Text("A GRAVAR", color = Color(0xFFFF7777), fontWeight = FontWeight.Bold)
                                }
                            }
                            Button(
                                onClick = { if (recordingTrack == track.id) stopRecording() else startRecording(track.id) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(if (recordingTrack == track.id) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null)
                                Text(if (recordingTrack == track.id) " Parar gravação" else " Gravar nesta track")
                            }
                        }
                    }
                }
            }
            Text("Dica: cada track guarda uma gravação independente. A mistura e os efeitos serão adicionados nas próximas etapas.", color = Color(0xFF9DA5B8), style = MaterialTheme.typography.bodySmall)
        }
    }
}
