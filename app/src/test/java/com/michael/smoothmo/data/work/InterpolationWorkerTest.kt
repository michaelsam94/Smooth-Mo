package com.michael.smoothmo.data.work

import android.content.Context
import android.content.pm.ServiceInfo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class InterpolationWorkerTest {

    @Test
    fun `foreground info declares data sync service type`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val foregroundInfo = createInterpolationForegroundInfo(context, "Processing", "job-123")

        assertEquals(
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            foregroundInfo.foregroundServiceType
        )
    }

    @Test
    fun `foreground notification opens progress screen for job`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val foregroundInfo = createInterpolationForegroundInfo(context, "Processing", "job-123")

        val intent = org.robolectric.Shadows
            .shadowOf(foregroundInfo.notification.contentIntent)
            .savedIntent

        assertEquals("smoothmo://progress/job-123", intent.data.toString())
    }
}
