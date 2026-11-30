package com.example.lib

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

private const val TAG = "SpeechController"

class SpeechController(
    private val context: Context,
    private val geminiService: GeminiService,
    private val scope: CoroutineScope
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var ttsReady = false
    private var activeMediaPlayer: MediaPlayer? = null
    private var activeAudioTrack: AudioTrack? = null
    private var speechJob: Job? = null

    private var queueItems: List<String> = emptyList()
    private var queueIndex: Int = 0
    private var queueLang: String = "en-IN"
    private var pendingResume: ((Boolean) -> Unit)? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isReadingQueue = MutableStateFlow(false)
    val isReadingQueue: StateFlow<Boolean> = _isReadingQueue.asStateFlow()

    private val _currentQueueIndex = MutableStateFlow(-1)
    val currentQueueIndex: StateFlow<Int> = _currentQueueIndex.asStateFlow()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts?.setSpeechRate(0.92f)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                    pendingResume?.invoke(true)
                    pendingResume = null
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                    pendingResume?.invoke(false)
                    pendingResume = null
                }
            })
        } else {
            ttsReady = false
            Log.w(TAG, "Android TextToSpeech init failed with status=$status")
        }
    }

    fun speak(text: String, languageCode: String) {
        val safeText = SafetyFilter.sanitizeFreeText(text, "")
        if (safeText.isBlank()) return
        stop()
        speechJob = scope.launch {
            speakSingleAndAwait(safeText, languageCode)
        }
    }

    fun speakQueue(items: List<String>, languageCode: String) {
        if (items.isEmpty()) return
        stop()
        queueItems = items.map { SafetyFilter.sanitizeFreeText(it, "") }.filter { it.isNotBlank() }
        if (queueItems.isEmpty()) return
        queueIndex = 0
        queueLang = languageCode
        _isReadingQueue.value = true
        playCurrentQueueItem()
    }

    fun nextInQueue() {
        if (!_isReadingQueue.value) return
        stopCurrentAudioOnly()
        queueIndex++
        if (queueIndex < queueItems.size) {
            playCurrentQueueItem()
        } else {
            stop()
        }
    }

    private fun playCurrentQueueItem() {
        val idx = queueIndex
        if (idx !in queueItems.indices) {
            stop()
            return
        }
        _currentQueueIndex.value = idx
        speechJob?.cancel()
        speechJob = scope.launch {
            speakSingleAndAwait(queueItems[idx], queueLang)
            if (_isReadingQueue.value && queueIndex == idx) {
                queueIndex++
                if (queueIndex < queueItems.size) {
                    playCurrentQueueItem()
                } else {
                    _isReadingQueue.value = false
                    _currentQueueIndex.value = -1
                }
            }
        }
    }

    fun stop() {
        speechJob?.cancel()
        speechJob = null
        _isReadingQueue.value = false
        _currentQueueIndex.value = -1
        stopCurrentAudioOnly()
    }

    private fun stopCurrentAudioOnly() {
        pendingResume?.invoke(false)
        pendingResume = null
        runCatching { tts?.stop() }
        runCatching { activeMediaPlayer?.stop(); activeMediaPlayer?.release() }
        activeMediaPlayer = null
        runCatching { activeAudioTrack?.stop(); activeAudioTrack?.release() }
        activeAudioTrack = null
        _isSpeaking.value = false
    }

    private suspend fun speakSingleAndAwait(text: String, languageCode: String) {
        val engine = tts
        val locale = Locale.forLanguageTag(languageCode)
        val localSupported = ttsReady && engine != null &&
            engine.isLanguageAvailable(locale) >= TextToSpeech.LANG_AVAILABLE

        if (localSupported && engine != null) {
            engine.language = locale
            val ok = suspendCancellableCoroutine<Boolean> { cont ->
                val utteranceId = UUID.randomUUID().toString()
                pendingResume = { success ->
                    if (cont.isActive) cont.resume(success)
                }
                _isSpeaking.value = true
                val res = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                if (res != TextToSpeech.SUCCESS) {
                    _isSpeaking.value = false
                    pendingResume = null
                    if (cont.isActive) cont.resume(false)
                }
                cont.invokeOnCancellation {
                    pendingResume = null
                    runCatching { engine.stop() }
                    _isSpeaking.value = false
                }
            }
            if (ok) return
        }

        // Fallback to Gemini TTS audio output
        _isSpeaking.value = true
        try {
            val audio = geminiService.generateTtsAudio(text, languageCode)
            if (audio != null) {
                playGeminiAudioBytes(audio.first, audio.second)
            }
        } finally {
            _isSpeaking.value = false
        }
    }

    private suspend fun playGeminiAudioBytes(bytes: ByteArray, mimeType: String) =
        withContext(Dispatchers.IO) {
            if (mimeType.contains("pcm", ignoreCase = true) ||
                mimeType.contains("L16", ignoreCase = true)
            ) {
                val sampleRate = 24_000
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, bytes.size))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                activeAudioTrack = track
                track.write(bytes, 0, bytes.size)
                track.play()
                val durationMs = ((bytes.size / 2.0) / sampleRate * 1000.0).toLong() + 150L
                kotlinx.coroutines.delay(durationMs)
                runCatching { track.stop(); track.release() }
                activeAudioTrack = null
            } else {
                val ext = when {
                    mimeType.contains("mp3", ignoreCase = true) -> "mp3"
                    mimeType.contains("ogg", ignoreCase = true) -> "ogg"
                    else -> "wav"
                }
                val temp = File(context.cacheDir, "tts_fallback.$ext")
                temp.writeBytes(bytes)
                suspendCancellableCoroutine<Unit> { cont ->
                    val mp = MediaPlayer()
                    activeMediaPlayer = mp
                    mp.setOnCompletionListener {
                        runCatching { it.release() }
                        activeMediaPlayer = null
                        if (cont.isActive) cont.resume(Unit)
                    }
                    mp.setOnErrorListener { player, _, _ ->
                        runCatching { player.release() }
                        activeMediaPlayer = null
                        if (cont.isActive) cont.resume(Unit)
                        true
                    }
                    runCatching {
                        mp.setDataSource(temp.absolutePath)
                        mp.prepare()
                        mp.start()
                    }.onFailure {
                        runCatching { mp.release() }
                        activeMediaPlayer = null
                        if (cont.isActive) cont.resume(Unit)
                    }
                    cont.invokeOnCancellation {
                        runCatching { mp.stop(); mp.release() }
                        activeMediaPlayer = null
                    }
                }
            }
        }

    fun shutdown() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
    }
}
