package com.rain.browser.services.permissions

import androidx.annotation.StringRes
import javax.inject.Inject
import javax.inject.Singleton

sealed interface PermissionRequestResult {
    data object AlreadyGranted : PermissionRequestResult

    data class RationaleRequired(
        val permission: String,
        @StringRes val rationaleMessageResId: Int,
    ) : PermissionRequestResult

    data class RequestLaunched(val permission: String) : PermissionRequestResult

    data class RationaleDeclined(val permission: String) : PermissionRequestResult
}

/**
 * Keeps permission-request policy in Core while the Activity owns the Android launcher.
 * The caller displays the returned rationale resource before continuing the request.
 */
@Singleton
class CorePermissionService @Inject constructor() {
    fun request(
        permission: String,
        isGranted: Boolean,
        shouldShowRationale: Boolean,
        @StringRes rationaleMessageResId: Int,
        launchRequest: (String) -> Unit,
    ): PermissionRequestResult {
        require(permission.isNotBlank()) { "Permission must not be blank." }
        require(rationaleMessageResId != 0) { "A user-facing rationale is required." }

        if (isGranted) return PermissionRequestResult.AlreadyGranted
        if (shouldShowRationale) {
            return PermissionRequestResult.RationaleRequired(
                permission = permission,
                rationaleMessageResId = rationaleMessageResId,
            )
        }

        launchRequest(permission)
        return PermissionRequestResult.RequestLaunched(permission)
    }

    fun continueAfterRationale(
        permission: String,
        accepted: Boolean,
        launchRequest: (String) -> Unit,
    ): PermissionRequestResult {
        require(permission.isNotBlank()) { "Permission must not be blank." }
        if (!accepted) return PermissionRequestResult.RationaleDeclined(permission)
        launchRequest(permission)
        return PermissionRequestResult.RequestLaunched(permission)
    }
}
