package com.dibbur.app.asr

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Captures 16 kHz mono 16-bit PCM audio for Parakeet TDT and streams smoothed RMS amplitude
 * to drive the floating gold waveform animation in real time.
 */
class AudioCapture {
    companion object {
        const val SAMPLE_RATE = 16_000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        private const val CHUNK_SAMPLES = 512 // ~32ms per update (~31Hz, interpolated smoothly at 60fps)
    }

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _elapsedMs = MutableStateFlow(0L)
    val elapsedMs: StateFlow<Long> = _elapsedMs.asStateFlow()

    private var recordJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private val sampleChunks = mutableListOf<FloatArray>()
    private var startTimeMs: Long = 0L

    @Volatile
    private var recording = false

    @SuppressLint("MissingPermission")
    fun start(scope: CoroutineScope): Boolean {
        if (recording) return true

        val minBufBytes = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
            .coerceAtLeast(CHUNK_SAMPLES * 4)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                minBufBytes * 2,
            )
        }.getOrNull()?.takeIf { it.state == AudioRecord.STATE_INITIALIZED }
            ?: runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    SAMPLE_RATE,
                    CHANNEL_CONFIG,
                    AUDIO_FORMAT,
                    minBufBytes * 2,
                )
            }.getOrNull()?.takeIf { it.state == AudioRecord.STATE_INITIALIZED }
            ?: return false

        synchronized(sampleChunks) {
            sampleChunks.clear()
        }
        audioRecord = recorder
        recording = true
        startTimeMs = System.currentTimeMillis()
        _elapsedMs.value = 0L
        _amplitude.value = 0.08f

        recorder.startRecording()

        recordJob = scope.launch(Dispatchers.IO) {
            val shortBuf = ShortArray(CHUNK_SAMPLES)
            var smoothed = 0.08f
            while (isActive && recording) {
                val read = recorder.read(shortBuf, 0, shortBuf.size)
                if (read > 0) {
                    val floats = FloatArray(read)
                    var sumSq = 0.0
                    for (i in 0 until read) {
                        val norm = shortBuf[i] / 32768f
                        floats[i] = norm
                        sumSq += norm * norm
                    }
                    synchronized(sampleChunks) {
                        sampleChunks.add(floats)
                    }
                    val rms = sqrt(sumSq / read).toFloat()
                    // Perceptual loudness curve so normal speech gives lively golden wave motion
                    val visual = ((rms * 6.5f).coerceIn(0f, 1f))
                    smoothed = smoothed * 0.45f + visual * 0.55f
                    _amplitude.value = smoothed.coerceIn(0.06f, 1f)
                    _elapsedMs.value = System.currentTimeMillis() - startTimeMs
                }
            }
        }
        return true
    }

    /**
     * Stops recording and returns the captured mono 16kHz float samples along with total duration.
     */
    fun stopAndCollect(): Pair<FloatArray, Long> {
        val duration = if (startTimeMs > 0L) System.currentTimeMillis() - startTimeMs else 0L
        recording = false
        recordJob?.cancel()
        recordJob = null

        runCatching {
            audioRecord?.stop()
        }
        runCatching {
            audioRecord?.release()
        }
        audioRecord = null
        _amplitude.value = 0f

        val combined = synchronized(sampleChunks) {
            val total = sampleChunks.sumOf { it.size }
            val out = FloatArray(total)
            var offset = 0
            for (chunk in sampleChunks) {
                chunk.copyInto(out, offset)
                offset += chunk.size
            }
            sampleChunks.clear()
            out
        }
        return combined to duration
    }

    fun cancel() {
        stopAndCollect()
    }

    /**
     * Writes captured float samples to a standard 16-bit PCM WAV file for optional user export.
     */
    fun writeWavFile(samples: FloatArray, targetFile: File): Boolean {
        return runCatching {
            targetFile.parentFile?.mkdirs()
            val pcmBytes = ByteArray(samples.size * 2)
            val bb = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)
            for (s in samples) {
                val clamped = (s.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                bb.putShort(clamped)
            }
            FileOutputStream(targetFile).use { fos ->
                fos.write(buildWavHeader(pcmBytes.size, SAMPLE_RATE, 1, 16))
                fos.write(pcmBytes)
            }
            true
        }.getOrDefault(false)
    }

    private fun buildWavHeader(
        pcmDataSize: Int,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int,
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + pcmDataSize)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16)
        header.putShort(1) // PCM
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort(blockAlign)
        header.putShort(bitsPerSample.toShort())
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(pcmDataSize)
        return header.array()
    }
}
