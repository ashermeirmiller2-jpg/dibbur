package com.dibbur.app.asr

import android.util.Log
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * On-device NVIDIA Parakeet TDT 0.6B v3 inference engine powered by sherpa-onnx (`nemo_transducer`).
 * Supports Yeshivish, Hebrew, and English code-switching models exported to INT8 ONNX.
 */
class ParakeetEngine(private val modelManager: ModelManager) {
    companion object {
        private const val TAG = "ParakeetEngine"
        private const val SAMPLE_RATE = 16_000
        private const val FEATURE_DIM = 128 // Parakeet TDT 0.6B v2/v3 uses 128-bin mel spectrograms
    }

    private val mutex = Mutex()
    private var recognizer: OfflineRecognizer? = null
    private var loadedEncoderPath: String? = null

    fun isModelAvailable(): Boolean = modelManager.getReadyFiles() != null

    suspend fun warmUp(): Boolean = withContext(Dispatchers.Default) {
        mutex.withLock {
            ensureLoadedLocked() != null
        }
    }

    suspend fun reload() = withContext(Dispatchers.Default) {
        mutex.withLock {
            releaseLocked()
            ensureLoadedLocked()
        }
    }

    suspend fun transcribe(samples: FloatArray): Result<String> = withContext(Dispatchers.Default) {
        if (samples.size < SAMPLE_RATE / 5) { // < 200ms audio
            return@withContext Result.success("")
        }
        mutex.withLock {
            runCatching {
                val rec = ensureLoadedLocked()
                    ?: throw IllegalStateException("Parakeet model not installed. Download or import it in Dibbur.")

                val stream = rec.createStream()
                try {
                    stream.acceptWaveform(samples, SAMPLE_RATE)
                    rec.decode(stream)
                    val rawText = rec.getResult(stream).text.trim()
                    rawText
                } finally {
                    stream.release()
                }
            }
        }
    }

    suspend fun release() = withContext(Dispatchers.Default) {
        mutex.withLock {
            releaseLocked()
        }
    }

    private fun ensureLoadedLocked(): OfflineRecognizer? {
        val files = modelManager.getReadyFiles() ?: return null
        if (recognizer != null && loadedEncoderPath == files.encoder.absolutePath) {
            return recognizer
        }
        releaseLocked()

        val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
        Log.i(TAG, "Loading Parakeet TDT model from ${files.encoder.parent} with $threads threads")

        val config = OfflineRecognizerConfig(
            featConfig = FeatureConfig(
                sampleRate = SAMPLE_RATE,
                featureDim = FEATURE_DIM,
            ),
            modelConfig = OfflineModelConfig(
                transducer = OfflineTransducerModelConfig(
                    encoder = files.encoder.absolutePath,
                    decoder = files.decoder.absolutePath,
                    joiner = files.joiner.absolutePath,
                ),
                tokens = files.tokens.absolutePath,
                modelType = "nemo_transducer",
                numThreads = threads,
                provider = "cpu",
                debug = false,
            ),
            decodingMethod = "greedy_search",
        )

        return try {
            OfflineRecognizer(assetManager = null, config = config).also {
                recognizer = it
                loadedEncoderPath = files.encoder.absolutePath
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to initialize sherpa-onnx Parakeet recognizer", e)
            null
        }
    }

    private fun releaseLocked() {
        runCatching { recognizer?.release() }
        recognizer = null
        loadedEncoderPath = null
    }
}
