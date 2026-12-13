package com.ritmofacil

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.LaunchedEffect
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

data class VoiceTrack(val id: Int, val title: String, val filePath: String? = null)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RitmoFacilScreen() }
    }
}

@Composable
fun RitmoFacilScreen() {
    val context = LocalContext.current
    val tracks = remember { mutableStateListOf(VoiceTrack(1, "Track 1")) }
    var nextId by remember { mutableStateOf(2) }
    var recordingTrack by remember { mutableStateOf<Int?>(null) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var vocalIdeaTrackId by remember { mutableStateOf<Int?>(null) }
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
                    Text("Cria a tua música por camadas", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Grava a voz e cria batidas e melodias no próprio aplicativo.", color = Color(0xFFB8BDCC))
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("AS MINHAS TRACKS", color = Color.White, fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = {
                            tracks.add(VoiceTrack(nextId, "Track $nextId"))
                            nextId++
                        }) {
                            Icon(Icons.Default.Add, contentDescription = "Adicionar track", modifier = Modifier.size(18.dp))
                            Text(" Nova track")
                        }
                    }
                }
                items(tracks, key = { it.id }) { track ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202432)), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Column {
                                    Text(track.title, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text(if (track.filePath != null) "Gravação guardada nesta sessão" else "Ainda sem gravação", color = Color(0xFFADB4C5), style = MaterialTheme.typography.bodySmall)
                                }
                                if (recordingTrack == track.id) Text("A GRAVAR", color = Color(0xFFFF7777), fontWeight = FontWeight.Bold)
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
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202432)), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("IDEIA VOCAL", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("Canta uma melodia ou faz um ritmo com a voz. A gravação fica guardada numa track separada.", color = Color(0xFFB8BDCC), style = MaterialTheme.typography.bodySmall)
                            Button(
                                onClick = {
                                    val existing = vocalIdeaTrackId
                                    if (existing != null && recordingTrack == existing) {
                                        stopRecording()
                                    } else {
                                        val id = nextId
                                        nextId++
                                        tracks.add(VoiceTrack(id, "Ideia vocal"))
                                        vocalIdeaTrackId = id
                                        startRecording(id)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(if (vocalIdeaTrackId != null && recordingTrack == vocalIdeaTrackId) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null)
                                Text(if (vocalIdeaTrackId != null && recordingTrack == vocalIdeaTrackId) " Parar ideia vocal" else " Gravar ideia vocal")
                            }
                            Text("A conversão automática da voz em notas, batidas ou instrumentos por IA ainda precisa de um motor de análise ligado ao aplicativo. Esta etapa prepara e guarda a gravação; não simula uma conversão que ainda não existe.", color = Color(0xFFFFD18A), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item { VirtualPianoKeyboard() }
                item { VoiceMelodyAnalyzer(permissionGranted = permissionGranted, onRequestPermission = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }) }
                item { InstrumentSequencer() }
            }
            Text("As gravações de voz ficam em faixas separadas. O sequenciador permite criar um padrão instrumental de 8 passos.", color = Color(0xFF9DA5B8), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun VirtualPianoKeyboard() {
    val notes = listOf(
        "Dó" to 261.63, "Ré" to 293.66, "Mi" to 329.63, "Fá" to 349.23,
        "Sol" to 392.00, "Lá" to 440.00, "Si" to 493.88, "Dó+" to 523.25
    )
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202432)), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("TECLADO DE MELODIAS", color = Color.White, fontWeight = FontWeight.Bold)
            Text("Toca nas notas para experimentar melodias.", color = Color(0xFFB8BDCC), style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                notes.forEach { (name, frequency) ->
                    Button(
                        onClick = { playSynth("tone", frequency) },
                        modifier = Modifier.weight(1f).size(38.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) { Text(name, style = MaterialTheme.typography.labelSmall) }
                }
            }
            Text("Próxima evolução: gravar a sequência tocada e transformá-la numa pista MIDI.", color = Color(0xFFADB4C5), style = MaterialTheme.typography.bodySmall)
        }
    }
}

private val instrumentNames = listOf("Bombo", "Caixa", "Chimbal", "Piano")
private val instrumentKinds = listOf("kick", "snare", "hat", "piano")


@Composable
fun VoiceMelodyAnalyzer(permissionGranted: Boolean, onRequestPermission: () -> Unit) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var analyzing by remember { mutableStateOf(false) }
    var detectedNotes by remember { mutableStateOf<List<String>>(emptyList()) }
    var message by remember { mutableStateOf("Canta uma nota de cada vez, de forma clara, durante alguns segundos.") }

    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202432)), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("TRANSFORMAR VOZ EM MELODIA", color = Color.White, fontWeight = FontWeight.Bold)
            Text("O app vai ouvir uma pequena amostra e estimar as notas cantadas. Usa um ambiente silencioso.", color = Color(0xFFB8BDCC), style = MaterialTheme.typography.bodySmall)
            Button(
                enabled = !analyzing,
                onClick = {
                    if (!permissionGranted) {
                        onRequestPermission()
                    } else {
                        scope.launch {
                            analyzing = true
                            message = "A ouvir e a analisar a tua voz..."
                            val result = withContext(Dispatchers.IO) { captureAndDetectNotes() }
                            detectedNotes = result
                            message = if (result.isEmpty()) "Não consegui identificar notas estáveis. Tenta cantar uma nota de cada vez, mais perto do microfone." else "Notas estimadas a partir da gravação:"
                            analyzing = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Mic, contentDescription = null)
                Text(if (analyzing) " A analisar..." else " Analisar melodia cantada")
            }
            Text(message, color = Color(0xFFB8BDCC), style = MaterialTheme.typography.bodySmall)
            if (detectedNotes.isNotEmpty()) {
                Text(detectedNotes.joinToString("  →  "), color = Color(0xFFB9A9FF), fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = {
                    detectedNotes.forEachIndexed { index, note ->
                        val frequency = noteFrequency(note)
                        scope.launch {
                            delay(index * 260L)
                            withContext(Dispatchers.IO) { playSynth("tone", frequency) }
                        }
                    }
                }) { Text("Ouvir sequência estimada") }
            }
            Text("Primeira versão: detecção de altura da voz no próprio telemóvel. Ainda não cria bateria automaticamente nem substitui uma IA musical avançada.", color = Color(0xFFFFD18A), style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun captureAndDetectNotes(): List<String> {
    val sampleRate = 16000
    val frameSize = 2048
    val minBuffer = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
    if (minBuffer <= 0) return emptyList()
    val recorder = AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuffer, frameSize * 2))
    val frame = ShortArray(frameSize)
    val notes = mutableListOf<String>()
    try {
        if (recorder.state != AudioRecord.STATE_INITIALIZED) return emptyList()
        recorder.startRecording()
        val endAt = System.currentTimeMillis() + 2800L
        while (System.currentTimeMillis() < endAt) {
            var offset = 0
            while (offset < frameSize) {
                val read = recorder.read(frame, offset, frameSize - offset)
                if (read <= 0) break
                offset += read
            }
            if (offset == frameSize) {
                val frequency = estimatePitch(frame, sampleRate)
                if (frequency != null) {
                    val note = frequencyToNote(frequency)
                    if (notes.lastOrNull() != note) notes.add(note)
                }
            }
        }
    } catch (_: SecurityException) {
        return emptyList()
    } finally {
        try { recorder.stop() } catch (_: Exception) { }
        recorder.release()
    }
    return notes.take(12)
}

private fun estimatePitch(samples: ShortArray, sampleRate: Int): Double? {
    val size = samples.size
    var mean = 0.0
    for (sample in samples) mean += sample
    mean /= size
    val values = DoubleArray(size) { (samples[it] - mean) / 32768.0 }
    var energy = 0.0
    for (v in values) energy += v * v
    if (energy / size < 0.000015) return null

    val minLag = sampleRate / 420
    val maxLag = sampleRate / 70
    var bestLag = -1
    var bestScore = 0.0
    for (lag in minLag..maxLag) {
        var correlation = 0.0
        var leftEnergy = 0.0
        var rightEnergy = 0.0
        for (i in 0 until size - lag) {
            val a = values[i]
            val b = values[i + lag]
            correlation += a * b
            leftEnergy += a * a
            rightEnergy += b * b
        }
        val score = correlation / kotlin.math.sqrt((leftEnergy * rightEnergy).coerceAtLeast(1e-12))
        if (score > bestScore) {
            bestScore = score
            bestLag = lag
        }
    }
    return if (bestLag > 0 && bestScore > 0.55) sampleRate.toDouble() / bestLag else null
}

private fun frequencyToNote(frequency: Double): String {
    val midi = (69 + 12 * (ln(frequency / 440.0) / ln(2.0))).roundToInt()
    val names = listOf("Dó", "Dó#", "Ré", "Ré#", "Mi", "Fá", "Fá#", "Sol", "Sol#", "Lá", "Lá#", "Si")
    return names[Math.floorMod(midi, 12)] + (midi / 12 - 1)
}

private fun noteFrequency(note: String): Double {
    val names = listOf("Dó", "Dó#", "Ré", "Ré#", "Mi", "Fá", "Fá#", "Sol", "Sol#", "Lá", "Lá#", "Si")
    val name = note.dropLastWhile { it.isDigit() }
    val octave = note.takeLastWhile { it.isDigit() }.toIntOrNull() ?: 4
    val midi = (octave + 1) * 12 + names.indexOf(name).coerceAtLeast(0)
    return 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
}

@Composable
fun InstrumentSequencer() {
    val patterns = remember { mutableStateListOf(0b00010001, 0b00001000, 0b01010101, 0b00010001) }
    var isPlaying by remember { mutableStateOf(false) }
    var bpm by remember { mutableStateOf(110) }
    var currentStep by remember { mutableStateOf(-1) }

    LaunchedEffect(isPlaying, bpm) {
        if (isPlaying) {
            while (true) {
                for (step in 0 until 8) {
                    currentStep = step
                    patterns.forEachIndexed { row, pattern ->
                        if ((pattern and (1 shl step)) != 0) playSynth(instrumentKinds[row])
                    }
                    delay(60000L / bpm / 2)
                }
            }
        } else {
            currentStep = -1
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF202432)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("CRIAR INSTRUMENTAL", color = Color.White, fontWeight = FontWeight.Bold)
            Text("Sequenciador de 8 passos • toca nos quadrados para ligar ou desligar cada som.", color = Color(0xFFB8BDCC), style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Tempo: $bpm BPM", color = Color.White, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { bpm = (bpm - 5).coerceAtLeast(60) }) { Text("-") }
                    OutlinedButton(onClick = { bpm = (bpm + 5).coerceAtMost(180) }) { Text("+") }
                }
            }
            instrumentNames.forEachIndexed { row, name ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(name, color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.15f))
                    (0 until 8).forEach { step ->
                        val active = (patterns[row] and (1 shl step)) != 0
                        val selected = currentStep == step
                        OutlinedButton(
                            onClick = { patterns[row] = patterns[row] xor (1 shl step) },
                            modifier = Modifier.weight(1f).size(30.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) Color(0xFF7965D8) else if (selected) Color(0xFF46506A) else Color(0xFF292F40),
                                contentColor = Color.White
                            )
                        ) { Text(if (active) "●" else "·", style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
            Button(onClick = { isPlaying = !isPlaying }, modifier = Modifier.fillMaxWidth()) {
                Text(if (isPlaying) "Parar instrumental" else "Ouvir instrumental")
            }
            Text("Sons sintetizados de demonstração. A edição de melodias, instrumentos realistas e exportação serão etapas seguintes.", color = Color(0xFFADB4C5), style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun playSynth(kind: String, toneFrequency: Double = 261.63) {
    Thread {
        val sampleRate = 44100
        val durationMs = when (kind) { "hat" -> 75; "snare" -> 130; "kick" -> 180; else -> 220 }
        val count = sampleRate * durationMs / 1000
        val samples = ShortArray(count)
        val random = Random.Default
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val envelope = (1.0 - i.toDouble() / count).coerceIn(0.0, 1.0)
            val wave = when (kind) {
                "kick" -> sin(2.0 * PI * (105.0 - 55.0 * t / (durationMs / 1000.0)) * t) * envelope
                "snare" -> (random.nextDouble(-1.0, 1.0) * 0.72 + sin(2.0 * PI * 185.0 * t) * 0.28) * envelope
                "hat" -> random.nextDouble(-1.0, 1.0) * envelope * 0.45
                "tone" -> sin(2.0 * PI * toneFrequency * t) * envelope * 0.65
                else -> sin(2.0 * PI * 261.63 * t) * envelope * 0.65
            }
            samples[i] = (wave.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        try {
            val audio = android.media.AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(android.media.AudioTrack.MODE_STATIC)
                .build()
            audio.write(samples, 0, samples.size, android.media.AudioTrack.WRITE_BLOCKING)
            audio.play()
            Thread.sleep(durationMs.toLong() + 40L)
            audio.release()
        } catch (_: Exception) { }
    }.start()
}
