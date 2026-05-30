package com.michael.smoothmo.data.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VideoOutputWriterTest {

    @Test
    fun `slow motion sample time is stretched by selected factor`() {
        assertEquals(1_000_000L, scaleVideoSampleTimeUs(250_000L, 4f))
    }

    @Test
    fun `copyVideoInputToOutput writes source bytes to result file`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = File(context.cacheDir, "source-video.mp4").apply {
            writeBytes(byteArrayOf(0, 1, 2, 3, 4, 5))
        }
        val output = File(context.cacheDir, "result-video.mp4")

        copyVideoInputToOutput(context, source.absolutePath, output)

        assertTrue(output.exists())
        assertEquals(source.readBytes().toList(), output.readBytes().toList())
    }
}
