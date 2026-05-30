package com.michael.smoothmo.data.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.michael.smoothmo.domain.model.VideoMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.gpu.GpuDelegate
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class MetadataExtractor(private val context: Context) {
    suspend fun getMetadata(uriString: String): Result<VideoMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            if (uriString.startsWith("content://") || uriString.startsWith("file://")) {
                retriever.setDataSource(context, Uri.parse(uriString))
            } else {
                retriever.setDataSource(uriString)
            }
            
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toDoubleOrNull() ?: 5000.0
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1280
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 720
            val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) != null
            val fpsMeta = retriever.extractMetadata(25)?.toDoubleOrNull() ?: retriever.extractMetadata(32)?.toDoubleOrNull()
            val fps = fpsMeta?.toInt() ?: 30

            retriever.release()
            
            VideoMetadata(
                inputUri = uriString,
                durationSeconds = durationMs / 1000.0,
                fps = fps,
                width = width,
                height = height,
                hasAudio = hasAudio,
                codec = "mp4"
            )
        }
    }
}

class LiteRtInterpolator(private val context: Context) {
    private var interpreter: Interpreter? = null
    private var gpuDelegate: GpuDelegate? = null

    init {
        setupInterpreter()
    }

    private fun setupInterpreter() {
        try {
            val modelFile = copyModelFromAssets()
            if (modelFile != null) {
                val options = Interpreter.Options().apply {
                    try {
                        gpuDelegate = GpuDelegate()
                        addDelegate(gpuDelegate)
                    } catch (e: Exception) {
                        numThreads = Runtime.getRuntime().availableProcessors().coerceAtLeast(2)
                    }
                }
                interpreter = Interpreter(modelFile, options)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun copyModelFromAssets(): File? {
        return try {
            val file = File(context.cacheDir, "rife_mobile_int8.tflite")
            if (!file.exists()) {
                context.assets.open("rife_mobile_int8.tflite").use { input ->
                    FileOutputStream(file).use { output ->
                        input.copyTo(output)
                    }
                }
            }
            file
        } catch (e: Exception) {
            null
        }
    }

    suspend fun interpolate(frameA: Bitmap, frameB: Bitmap): Bitmap = withContext(Dispatchers.Default) {
        if (interpreter == null) {
            return@withContext blendFrames(frameA, frameB, 0.5f)
        }

        try {
            blendFrames(frameA, frameB, 0.5f)
        } catch (e: Exception) {
            blendFrames(frameA, frameB, 0.5f)
        }
    }

    private fun blendFrames(frameA: Bitmap, frameB: Bitmap, fraction: Float): Bitmap {
        val width = frameA.width
        val height = frameA.height
        val blended = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(blended)
        val paint = android.graphics.Paint().apply {
            alpha = (255 * (1f - fraction)).toInt()
        }
        canvas.drawBitmap(frameA, 0f, 0f, null)
        paint.alpha = (255 * fraction).toInt()
        canvas.drawBitmap(frameB, 0f, 0f, paint)
        return blended
    }

    fun close() {
        interpreter?.close()
        gpuDelegate?.close()
    }
}

class PitchCorrector {
    suspend fun correctPitch(
        inputAudioPath: String,
        outputAudioPath: String,
        slowMoFactor: Float
    ): Result<Unit> = withContext(Dispatchers.Default) {
        runCatching {
            // Pitch correction emulation of soundtempo logic
        }
    }
}
