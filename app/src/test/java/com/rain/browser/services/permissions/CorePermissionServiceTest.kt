package com.rain.browser.services.permissions

import com.rain.browser.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CorePermissionServiceTest {
    private val service = CorePermissionService()

    @Test
    fun alreadyGrantedPermissionDoesNotLaunchRequest() {
        var launched = false

        val result = service.request(
            permission = "android.permission.CAMERA",
            isGranted = true,
            shouldShowRationale = false,
            rationaleMessageResId = R.string.permission_rationale_generic,
        ) { launched = true }

        assertEquals(PermissionRequestResult.AlreadyGranted, result)
        assertTrue(!launched)
    }

    @Test
    fun rationaleIsReturnedBeforePlatformRequest() {
        var launched = false

        val result = service.request(
            permission = "android.permission.CAMERA",
            isGranted = false,
            shouldShowRationale = true,
            rationaleMessageResId = R.string.permission_rationale_generic,
        ) { launched = true }

        assertTrue(result is PermissionRequestResult.RationaleRequired)
        assertTrue(!launched)
    }

    @Test
    fun acceptedRationaleLaunchesPlatformRequest() {
        val requested = mutableListOf<String>()

        val result = service.continueAfterRationale(
            permission = "android.permission.CAMERA",
            accepted = true,
            launchRequest = requested::add,
        )

        assertEquals(
            PermissionRequestResult.RequestLaunched("android.permission.CAMERA"),
            result,
        )
        assertEquals(listOf("android.permission.CAMERA"), requested)
    }

    @Test
    fun declinedRationaleDoesNotLaunchPlatformRequest() {
        var launched = false

        val result = service.continueAfterRationale(
            permission = "android.permission.CAMERA",
            accepted = false,
            launchRequest = { launched = true },
        )

        assertEquals(
            PermissionRequestResult.RationaleDeclined("android.permission.CAMERA"),
            result,
        )
        assertTrue(!launched)
    }
}
