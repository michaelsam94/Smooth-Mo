package com.michael.smoothmo

import android.os.Build

fun shouldRequestNotificationPermission(
    sdkInt: Int = Build.VERSION.SDK_INT,
    isPermissionGranted: Boolean
): Boolean {
    return sdkInt >= Build.VERSION_CODES.TIRAMISU && !isPermissionGranted
}
