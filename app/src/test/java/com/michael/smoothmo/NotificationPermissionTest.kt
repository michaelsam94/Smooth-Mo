package com.michael.smoothmo

import android.os.Build
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPermissionTest {

    @Test
    fun `notification permission is requested on Android 13 and newer when missing`() {
        assertTrue(
            shouldRequestNotificationPermission(
                sdkInt = Build.VERSION_CODES.TIRAMISU,
                isPermissionGranted = false
            )
        )
    }

    @Test
    fun `notification permission is not requested before Android 13`() {
        assertFalse(
            shouldRequestNotificationPermission(
                sdkInt = Build.VERSION_CODES.S_V2,
                isPermissionGranted = false
            )
        )
    }

    @Test
    fun `notification permission is not requested when already granted`() {
        assertFalse(
            shouldRequestNotificationPermission(
                sdkInt = Build.VERSION_CODES.TIRAMISU,
                isPermissionGranted = true
            )
        )
    }
}
