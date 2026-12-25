package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.*
import android.media.audiofx.AcousticEchoCanceler
import android.os.Bundle
import android.util.Base64
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import okhttp3.*
import okio.ByteString
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors

/** Live camera and voice conversation with Gemini. */
class LiveCameraActivity : ComponentActivity() {
    private var status by mutableStateOf("Connecting...")
    private var caption by mutableStateOf("")
    @Volatile private var muted = false
    @Volatile private var ready = false
    @Volatile private var running = false
    @Volatile private var turn = 0
    private var socket: WebSocket? = null
    private var recorder: AudioRecord? = null
    private var player: AudioTrack? = null
    private var front = false
    private var lastFrame = 0L
    private val client = OkHttpClient()
    private val speaker = Executors.newSingleThreadExecutor()
    private val frames = Executors.newSingleThreadExecutor()
    private val models = listOf("gemini-live-1", "gemini-4-live")
    private val preview by lazy { PreviewView(this) }
    private val needed = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
    private val ask = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.all { it }) begin() else status = "Allow camera and microphone in phone Settings."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            var isMuted by remember { mutableStateOf(false) }
            MaterialTheme(colorScheme = darkColorScheme()) {
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    AndroidView({ preview }, Modifier.fillMaxSize())
                    Column(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0xAA000000)).navigationBarsPadding().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(status, color = Color.White)
                        if (caption.isNotEmpty()) Text(caption.takeLast(200), color = Color.LightGray)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(onClick = { isMuted = !isMuted; muted = isMuted }) { Text(if (isMuted) "Unmute" else "Mute") }
                            Button(onClick = { front = !front; startCamera() }) { Text("Flip") }
                            Button(onClick = { finish() }) { Text("Close") }
                        }
                    }
                }
            }
        }
        if (needed.all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) begin() else ask.launch(needed)
    }

    private fun begin() {
        val key = getSharedPreferences("gemini", 0).getString("key", "").orEmpty()
        if (key.isBlank()) { status = "Add your Gemini API key in Settings."; return }
        running = true
        startCamera()
        connect(key, 0)
    }

    private fun connect(key: String, index: Int) {
        val url = "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key=$key"
        socket = client.newWebSocket(Request.Builder().url(url).build(), object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val setup = JSONObject()
                    .put("model", "models/" + models[index])
                    .put("generationConfig", JSONObject().put("responseModalities", JSONArray().put("AUDIO")))
                    .put("outputAudioTranscription", JSONObject())
                    .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text",
                        "You are Liquid AI. Talk briefly about what the camera shows. Reply in the user's language, such as English, Hindi or Gujarati."))))
                webSocket.send(JSONObject().put("setup", setup).toString())
            }
            override fun onMessage(webSocket: WebSocket, text: String) = handle(text)
            override fun onMessage(webSocket: WebSocket, bytes: ByteString) = handle(bytes.utf8())
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                ended("$code $reason")
            }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) =
                ended(response?.code?.toString() ?: t.message.orEmpty())

            private fun ended(why: String) = runOnUiThread {
                if (!running) return@runOnUiThread
                if (!ready && index + 1 < models.size) connect(key, index + 1)
                else { ready = false; status = "Disconnected: ${why.replace(key, "***")}. Close and open again." }
            }
        })
    }

    private fun handle(text: String) {
        val message = JSONObject(text)
        if (message.has("setupComplete")) {
            ready = true
            runOnUiThread { status = "Listening. Point the camera and speak."; if (running) startAudio() }
            return
        }
        val content = message.optJSONObject("serverContent") ?: return
        if (content.optBoolean("interrupted")) {
            turn++
            player?.pause(); player?.flush(); player?.play()
        }
        content.optJSONObject("outputTranscription")?.optString("text")?.let { runOnUiThread { caption += it } }
        if (content.optBoolean("turnComplete")) runOnUiThread { caption += " " }
        val parts = content.optJSONObject("modelTurn")?.optJSONArray("parts") ?: return
        for (i in 0 until parts.length()) {
            val data = parts.getJSONObject(i).optJSONObject("inlineData")?.optString("data") ?: continue
            val pcm = Base64.decode(data, Base64.DEFAULT)
            val mine = turn
            if (running) speaker.execute { if (mine == turn && running) player?.write(pcm, 0, pcm.size) }
        }
    }

    private fun send(kind: String, mime: String, data: ByteArray) {
        val blob = JSONObject().put("mimeType", mime).put("data", Base64.encodeToString(data, Base64.NO_WRAP))
        socket?.send(JSONObject().put("realtimeInput", JSONObject().put(kind, blob)).toString())
    }

    @Suppress("MissingPermission", "DEPRECATION")
    private fun startAudio() {
        val audio = getSystemService(AudioManager::class.java)
        audio.mode = AudioManager.MODE_IN_COMMUNICATION
        audio.isSpeakerphoneOn = true
        player = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(24000).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(AudioTrack.getMinBufferSize(24000, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT) * 2)
            .build().apply { play() }
        val size = maxOf(AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT), 3200)
        val mic = AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, 16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size * 2)
        recorder = mic
        if (AcousticEchoCanceler.isAvailable()) AcousticEchoCanceler.create(mic.audioSessionId)?.enabled = true
        mic.startRecording()
        Thread {
            val buffer = ByteArray(3200)
            while (running && ready) {
                val n = mic.read(buffer, 0, buffer.size)
                if (n <= 0) break
                if (!muted) send("audio", "audio/pcm;rate=16000", buffer.copyOf(n))
            }
        }.start()
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            val provider = future.get()
            val view = Preview.Builder().build().also { it.setSurfaceProvider(preview.surfaceProvider) }
            val analysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
            analysis.setAnalyzer(frames, ::sendFrame)
            try {
                provider.unbindAll()
                provider.bindToLifecycle(this, if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA, view, analysis)
            } catch (e: Exception) { status = "Camera unavailable." }
        }, ContextCompat.getMainExecutor(this))
    }

    /** Sends one picture per second. */
    private fun sendFrame(image: ImageProxy) {
        image.use {
            val now = System.currentTimeMillis()
            if (!ready || now - lastFrame < 1000) return
            lastFrame = now
            val raw = it.toBitmap()
            val scale = minOf(1f, 768f / maxOf(raw.width, raw.height))
            val matrix = Matrix().apply { postScale(scale, scale); postRotate(it.imageInfo.rotationDegrees.toFloat()) }
            val out = ByteArrayOutputStream()
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).compress(Bitmap.CompressFormat.JPEG, 70, out)
            send("video", "image/jpeg", out.toByteArray())
        }
    }

    // Leaving the screen ends the session, so camera and microphone never run in the background.
    override fun onStop() {
        super.onStop()
        if (running) finish()
    }

    @Suppress("DEPRECATION")
    override fun onDestroy() {
        running = false
        ready = false
        socket?.close(1000, null)
        recorder?.let { it.stop(); it.release() }
        player?.pause()
        speaker.execute { player?.release() }
        speaker.shutdown()
        frames.shutdown()
        getSystemService(AudioManager::class.java).apply { isSpeakerphoneOn = false; mode = AudioManager.MODE_NORMAL }
        super.onDestroy()
    }
}
