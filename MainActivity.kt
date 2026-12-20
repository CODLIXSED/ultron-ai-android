package com.ultron.ai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.ui.platform.LocalContext
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.Executors

private val Red = Color(0xFFFF2638)
private val Deep = Color(0xFF09090D)
private val Panel = Color(0xFF17171F)

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private val io = Executors.newSingleThreadExecutor()
    private val http = OkHttpClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("id", "ID")
                tts?.setSpeechRate(0.92f)
                // Voice gender/character depends on voices installed on the Android device.
            }
        }
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        }
        setContent { UltronScreen(
            onSpeak = { text -> tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ultron_reply") },
            onListen = { callback -> startListening(callback) },
            onAsk = { prompt, callback -> askBackend(prompt, callback) }
        ) }
    }

    private fun startListening(callback: (String) -> Unit) {
        val recognizer = speechRecognizer ?: run { callback("Pengenalan suara tidak tersedia di perangkat ini."); return }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Silakan bicara kepada ULTRON")
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                callback(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty())
            }
            override fun onError(error: Int) { callback("Suara tidak tertangkap. Coba tekan mikrofon lagi.") }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer.startListening(intent)
    }

    private fun askBackend(prompt: String, callback: (String) -> Unit) {
        io.execute {
            try {
                val payload = JSONObject().put("message", prompt).toString()
                val request = Request.Builder()
                    .url(BuildConfig.AI_BACKEND_URL)
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
                http.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) throw Exception("Server ${response.code}: $body")
                    val answer = JSONObject(body).optString("reply", "ULTRON menerima respons kosong.")
                    runOnUiThread { callback(answer) }
                }
            } catch (e: Exception) {
                runOnUiThread { callback("Koneksi AI belum siap. Periksa alamat backend dan koneksi internet. (${e.message})") }
            }
        }
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        tts?.shutdown()
        io.shutdown()
        super.onDestroy()
    }
}

@Composable
private fun UltronScreen(
    onSpeak: (String) -> Unit,
    onListen: ((String) -> Unit) -> Unit,
    onAsk: (String, (String) -> Unit) -> Unit
) {
    var input by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("Sistem ULTRON aktif. Ada yang bisa saya bantu?") }
    var status by remember { mutableStateOf("MENUNGGU PERINTAH") }
    var busy by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val micPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            status = "MENDENGARKAN..."
            onListen { heard ->
                input = heard
                if (heard.isNotBlank()) {
                    status = "SEDANG BERPIKIR..."
                    onAsk(heard) { result -> answer = result; status = "SIAP"; onSpeak(result) }
                } else status = "SIAP"
            }
        } else {
            answer = "Izin mikrofon diperlukan agar ULTRON dapat mendengarkan perintah suara."
            status = "IZIN MIKROFON DIPERLUKAN"
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Red, background = Deep, surface = Panel, onPrimary = Color.White
    )) {
        Column(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF21070B), Deep, Color.Black))
            ).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(22.dp))
            Text("ULTRON", color = Red, fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
            Text("PERSONAL INTELLIGENCE SYSTEM", color = Color.LightGray, fontSize = 10.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(32.dp))
            Box(
                modifier = Modifier.size(190.dp).background(
                    Brush.radialGradient(listOf(Color(0xFF8E1020), Color(0xFF3B0B13), Color(0xFF13090D))),
                    CircleShape
                ),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.size(145.dp).background(Color(0xFF260B11), CircleShape), contentAlignment = Alignment.Center) {
                    Text("U", color = Red, fontSize = 82.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(status, color = Red, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(20.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("ULTRON SAYS", color = Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(answer, color = Color.White, fontSize = 15.sp)
                }
            }
            Spacer(Modifier.weight(1f))
            OutlinedTextField(
                value = input, onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Ketik perintah untuk ULTRON...") },
                shape = RoundedCornerShape(14.dp),
                trailingIcon = {
                    IconButton(onClick = {
                        val q = input.trim()
                        if (q.isNotEmpty()) {
                            busy = true; status = "SEDANG BERPIKIR..."
                            onAsk(q) { result -> answer = result; busy = false; status = "SIAP"; onSpeak(result) }
                            input = ""
                        }
                    }, enabled = !busy) { Icon(Icons.Default.Send, "Kirim", tint = Red) }
                }
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        status = "MENDENGARKAN..."
                        onListen { heard ->
                            input = heard
                            if (heard.isNotBlank()) {
                                status = "SEDANG BERPIKIR..."
                                onAsk(heard) { result -> answer = result; status = "SIAP"; onSpeak(result) }
                            } else status = "SIAP"
                        }
                    } else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                },
                modifier = Modifier.fillMaxWidth().height(58.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Red),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Mic, "Mikrofon")
                Spacer(Modifier.width(10.dp))
                Text("BICARA DENGAN ULTRON", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Spacer(Modifier.height(12.dp))
            Text("VOICE: INDONESIAN  •  AI: ONLINE", color = Color.Gray, fontSize = 9.sp, letterSpacing = 1.sp)
        }
    }
}
