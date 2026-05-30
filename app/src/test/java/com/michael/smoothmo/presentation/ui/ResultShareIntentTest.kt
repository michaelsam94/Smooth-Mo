package com.michael.smoothmo.presentation.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.michael.smoothmo.domain.model.InterpolationConfig
import com.michael.smoothmo.domain.model.JobStatus
import com.michael.smoothmo.domain.model.VideoJob
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ResultShareIntentTest {

    @Test
    fun `share intent sends exported video with read permission`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val outputFile = File(context.cacheDir, "share-test.mp4").apply {
            parentFile?.mkdirs()
            writeText("video")
        }
        val job = VideoJob(
            id = "job123456",
            inputUri = "content://input",
            outputUri = outputFile.absolutePath,
            config = InterpolationConfig(
                targetFps = 60,
                slowMoFactor = 1f,
                algorithm = "FrameBlending"
            ),
            status = JobStatus.Done,
            progress = 1f,
            timestamp = 0L
        )

        val intent = buildShareVideoIntent(context, job)

        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("video/mp4", intent.type)
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals(
            "content",
            intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)?.scheme
        )
    }
}
