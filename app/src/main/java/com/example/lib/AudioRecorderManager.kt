package com.example.lib

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "AudioRecorderManager"
private const val MAX_DURATION_MS = 60_000
private const val SILENCE_TIMEOUT_MS = 5_000L
private const val SILENCE_THRESHOLD = 550

class AudioRecorderManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var monitorJob: Job? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _volumeLevel = MutableStateFlow(0f)
    val volumeLevel: StateFlow<Float> = _volumeLevel.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0)
    val elapsedSeconds: StateFlow<Int> = _elapsedSeconds.asStateFlow()

    fun startRecording(onAutoStopped: (ByteArray?) -> Unit): Boolean {
        if (_isRecording.value) return false
        val file = File(context.cacheDir, "asha_voice_record.m4a")
        if (file.exists()) file.delete()
        outputFile = file

        return try {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(16_000)
            mr.setAudioEncodingBitRate(32_000)
            mr.setMaxDuration(MAX_DURATION_MS)
            mr.setOutputFile(file.absolutePath)
            mr.setOnInfoListener { _, what, _ ->
                if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                    val bytes = stopRecordingInternal()
                    onAutoStopped(bytes)
                }
            }
            mr.prepare()
            mr.start()

            recorder = mr
            _isRecording.value = true
            _elapsedSeconds.value = 0
            _volumeLevel.value = 0f

            startMonitor(onAutoStopped)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start MediaRecorder", e)
            cleanup()
            false
        }
    }

    private fun startMonitor(onAutoStopped: (ByteArray?) -> Unit) {
        monitorJob?.cancel()
        monitorJob = scope.launch(Dispatchers.Main) {
            val startTime = System.currentTimeMillis()
            var lastSoundTime = startTime
            var speechStarted = false

            while (isActive && _isRecording.value) {
                delay(100L)
                val now = System.currentTimeMillis()
                val elapsedMs = now - startTime
                _elapsedSeconds.value = (elapsedMs / 1000L).toInt()

                val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                val normalized = (amp / 18_000f).coerceIn(0f, 1f)
                _volumeLevel.value = normalized

                if (amp > SILENCE_THRESHOLD) {
                    speechStarted = true
                    lastSoundTime = now
                }

                val silenceDuration = now - lastSoundTime
                // Stop after 5s of silence (after speech started, or 5s total silence)
                if ((speechStarted && silenceDuration >= SILENCE_TIMEOUT_MS) ||
                    (!speechStarted && elapsedMs >= SILENCE_TIMEOUT_MS + 1500L) ||
                    elapsedMs >= MAX_DURATION_MS
                ) {
                    val bytes = stopRecordingInternal()
                    onAutoStopped(bytes)
                    break
                }
            }
        }
    }

    fun stopRecording(): ByteArray? = stopRecordingInternal()

    private fun stopRecordingInternal(): ByteArray? {
        monitorJob?.cancel()
        monitorJob = null
        val mr = recorder
        recorder = null
        _isRecording.value = false
        _volumeLevel.value = 0f

        if (mr != null) {
            runCatching { mr.stop() }
            runCatching { mr.release() }
        }
        val file = outputFile
        return if (file != null && file.exists() && file.length() > 0L) {
            runCatching { file.readBytes() }.getOrNull()
        } else {
            null
        }
    }

    fun cleanup() {
        monitorJob?.cancel()
        monitorJob = null
        runCatching { recorder?.release() }
        recorder = null
        _isRecording.value = false
        _volumeLevel.value = 0f
    }
}
