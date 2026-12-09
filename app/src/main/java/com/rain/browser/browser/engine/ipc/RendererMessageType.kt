package com.rain.browser.browser.engine.ipc

/**
 * Closed v1 message registry. Adding a new wire value requires a protocol
 * compatibility review; unknown values are rejected.
 */
enum class RendererMessageType(val wireCode: Int) {
    HELLO(1),
    NAVIGATION_REQUESTED(2),
    RESOURCE_REQUESTED(3),
    STORAGE_OPERATION_REQUESTED(4),
    PERMISSION_REQUESTED(5),
    FRAME_READY(6),
    PAGE_TITLE(7),
    PROGRESS(8),
    LIFECYCLE(9),
    SAFE_MEDIA_OR_DOWNLOAD_INTENT(10),
    RENDERER_ERROR(11),
    CREATE_PAGE(20),
    LOAD_DOCUMENT(21),
    DELIVER_RESOURCE_RESPONSE(22),
    DELIVER_STORAGE_RESULT(23),
    DELIVER_PERMISSION_RESULT(24),
    UPDATE_VIEWPORT(25),
    DISPATCH_INPUT(26),
    SET_VISIBILITY(27),
    CANCEL_REQUEST(28),
    CLOSE_PAGE(29),
    SHUTDOWN(30);

    val isHostToRenderer: Boolean
        get() = wireCode in 20..30

    companion object {
        fun fromWireCode(code: Int): RendererMessageType =
            entries.firstOrNull { it.wireCode == code }
                ?: throw RendererProtocolViolation("Unknown Renderer message type.")
    }
}

class RendererProtocolViolation(message: String) : IllegalArgumentException(message)
