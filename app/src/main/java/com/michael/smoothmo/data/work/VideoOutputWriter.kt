package com.michael.smoothmo.data.work

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import com.michael.smoothmo.domain.model.InterpolationConfig
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.roundToLong

internal fun writeVideoOutput(
    context: Context,
    inputUri: String,
    outputFile: File,
    config: InterpolationConfig
) {
    if (!config.slowMoEnabled || config.slowMoFactor <= 1f) {
        copyVideoInputToOutput(context, inputUri, outputFile)
        return
    }

    remuxVideoWithSlowMotion(context, inputUri, outputFile, config.slowMoFactor)
}

internal fun copyVideoInputToOutput(
    context: Context,
    inputUri: String,
    outputFile: File
) {
    outputFile.parentFile?.mkdirs()

    context.openVideoInput(inputUri).use { input ->
        outputFile.outputStream().use { output ->
            input.copyTo(output)
        }
    }

    require(outputFile.length() > 0L) { "Result video file is empty." }
}

internal fun scaleVideoSampleTimeUs(sampleTimeUs: Long, slowMoFactor: Float): Long {
    return (sampleTimeUs * slowMoFactor).roundToLong()
}

private fun remuxVideoWithSlowMotion(
    context: Context,
    inputUri: String,
    outputFile: File,
    slowMoFactor: Float
) {
    outputFile.parentFile?.mkdirs()
    if (outputFile.exists()) {
        outputFile.delete()
    }

    val probeExtractor = MediaExtractor()
    var muxer: MediaMuxer? = null
    try {
        probeExtractor.setVideoDataSource(context, inputUri)

        val trackMappings = mutableListOf<TrackMapping>()
        for (trackIndex in 0 until probeExtractor.trackCount) {
            val format = probeExtractor.getTrackFormat(trackIndex)
            val outputTrackIndex = (muxer ?: MediaMuxer(
                outputFile.absolutePath,
                MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
            ).also { muxer = it }).addTrack(format)

            trackMappings += TrackMapping(
                inputTrackIndex = trackIndex,
                outputTrackIndex = outputTrackIndex,
                isVideo = format.getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true,
                maxInputSize = if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                    format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                } else {
                    DEFAULT_SAMPLE_BUFFER_SIZE
                }
            )
        }

        val activeMuxer = requireNotNull(muxer) { "Selected video has no tracks." }
        activeMuxer.start()

        trackMappings.forEach { mapping ->
            copyTrackSamples(
                context = context,
                inputUri = inputUri,
                mapping = mapping,
                muxer = activeMuxer,
                slowMoFactor = slowMoFactor
            )
        }
    } finally {
        probeExtractor.release()
        runCatching { muxer?.stop() }
        muxer?.release()
    }

    require(outputFile.length() > 0L) { "Result video file is empty." }
}

private fun copyTrackSamples(
    context: Context,
    inputUri: String,
    mapping: TrackMapping,
    muxer: MediaMuxer,
    slowMoFactor: Float
) {
    val extractor = MediaExtractor()
    try {
        extractor.setVideoDataSource(context, inputUri)
        extractor.selectTrack(mapping.inputTrackIndex)

        val buffer = ByteBuffer.allocate(mapping.maxInputSize.coerceAtLeast(DEFAULT_SAMPLE_BUFFER_SIZE))
        val bufferInfo = MediaCodec.BufferInfo()

        while (true) {
            buffer.clear()
            val sampleSize = extractor.readSampleData(buffer, 0)
            if (sampleSize < 0) {
                break
            }

            val sampleTimeUs = extractor.sampleTime
            bufferInfo.set(
                0,
                sampleSize,
                if (mapping.isVideo) scaleVideoSampleTimeUs(sampleTimeUs, slowMoFactor) else sampleTimeUs,
                extractor.sampleFlags
            )
            muxer.writeSampleData(mapping.outputTrackIndex, buffer, bufferInfo)
            extractor.advance()
        }
    } finally {
        extractor.release()
    }
}

private fun MediaExtractor.setVideoDataSource(context: Context, inputUri: String) {
    when {
        inputUri.startsWith("content://") || inputUri.startsWith("file://") -> {
            setDataSource(context, Uri.parse(inputUri), null)
        }
        else -> setDataSource(inputUri)
    }
}

private fun Context.openVideoInput(inputUri: String) =
    when {
        inputUri.startsWith("content://") -> {
            requireNotNull(contentResolver.openInputStream(Uri.parse(inputUri))) {
                "Cannot open selected video."
            }
        }
        inputUri.startsWith("file://") -> {
            requireNotNull(Uri.parse(inputUri).path) { "Invalid video file path." }
                .let(::File)
                .inputStream()
        }
        else -> File(inputUri).inputStream()
    }

private data class TrackMapping(
    val inputTrackIndex: Int,
    val outputTrackIndex: Int,
    val isVideo: Boolean,
    val maxInputSize: Int
)

private const val DEFAULT_SAMPLE_BUFFER_SIZE = 1024 * 1024
