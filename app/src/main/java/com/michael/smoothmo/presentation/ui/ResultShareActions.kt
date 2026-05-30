package com.michael.smoothmo.presentation.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.michael.smoothmo.domain.model.VideoJob
import java.io.File

internal fun buildShareVideoIntent(context: Context, job: VideoJob): Intent {
    val outputUri = requireNotNull(job.outputUri) { "Cannot share a result without an output video." }
    val streamUri = shareableVideoUri(context, outputUri)

    return Intent(Intent.ACTION_SEND).apply {
        type = "video/mp4"
        putExtra(Intent.EXTRA_STREAM, streamUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

internal fun playbackUri(outputUri: String): Uri {
    val parsed = Uri.parse(outputUri)
    return when {
        parsed.scheme == "content" || parsed.scheme == "file" -> parsed
        else -> Uri.fromFile(File(outputUri))
    }
}

private fun shareableVideoUri(context: Context, outputUri: String): Uri {
    val parsed = Uri.parse(outputUri)
    return when (parsed.scheme) {
        "content" -> parsed
        "file" -> FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            requireNotNull(parsed.path).let(::File)
        )
        else -> FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            File(outputUri)
        )
    }
}
