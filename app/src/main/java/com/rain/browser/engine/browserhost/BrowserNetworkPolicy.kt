package com.rain.browser.engine.browserhost

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

enum class BrowserUrlError {
    INVALID_URL,
    UNSUPPORTED_SCHEME,
    MISSING_HOST,
    CREDENTIALS_FORBIDDEN,
    LOCAL_HOST_FORBIDDEN,
    INVALID_PORT,
    CROSS_ORIGIN_RESOURCE,
    UNSUPPORTED_RESOURCE
}

data class BrowserOrigin(
    val scheme: String,
    val host: String,
    val port: Int
) {
    companion object {
        fun from(url: HttpUrl): BrowserOrigin =
            BrowserOrigin(url.scheme, url.host.lowercase(), url.port)
    }
}

enum class BrowserResourceKind {
    DOCUMENT,
    STYLESHEET,
    IMAGE,
    FONT,
    MEDIA,
    SCRIPT,
    OTHER
}

/**
 * Central URL/origin/address policy for the B7 Browser Host.
 *
 * This policy deliberately does not execute scripts, forward credentials, or grant
 * Renderer direct network authority. DNS answers are checked by the network broker
 * immediately before OkHttp uses them.
 */
object BrowserNetworkPolicy {
    fun parseAndValidateUrl(value: String): Result<HttpUrl> {
        if (value.isBlank() || value.length > MAX_URL_LENGTH) {
            return Result.failure(PolicyException(BrowserUrlError.INVALID_URL))
        }
        val url = value.toHttpUrlOrNull()
            ?: return Result.failure(PolicyException(BrowserUrlError.INVALID_URL))
        val error = validateUrl(url)
        return if (error == null) Result.success(url)
        else Result.failure(PolicyException(error))
    }

    fun validateUrl(url: HttpUrl): BrowserUrlError? {
        if (url.toString().length > MAX_URL_LENGTH) return BrowserUrlError.INVALID_URL
        if (url.scheme != "http" && url.scheme != "https") {
            return BrowserUrlError.UNSUPPORTED_SCHEME
        }
        if (url.host.isBlank()) return BrowserUrlError.MISSING_HOST
        if (url.username.isNotEmpty() || url.password.isNotEmpty()) {
            return BrowserUrlError.CREDENTIALS_FORBIDDEN
        }
        if (url.port !in 1..65_535) return BrowserUrlError.INVALID_PORT
        val host = url.host.lowercase()
        if (host == "localhost" || host.endsWith(".localhost") ||
            host.endsWith(".local") || host.endsWith(".internal") ||
            host.endsWith(".home.arpa")
        ) return BrowserUrlError.LOCAL_HOST_FORBIDDEN

        // IP literals bypass DNS lookup in OkHttp, so enforce the same address policy here.
        val ipv4Literal = host.matches(Regex("\\d{1,3}(\\.\\d{1,3}){3}"))
        if (ipv4Literal || host.contains(':')) {
            val address = try {
                InetAddress.getByName(host)
            } catch (_: Exception) {
                return BrowserUrlError.INVALID_URL
            }
            if (!isPubliclyRoutable(address)) return BrowserUrlError.LOCAL_HOST_FORBIDDEN
        }
        return null
    }

    fun validateSubresource(
        documentUrl: HttpUrl,
        resourceUrl: HttpUrl,
        kind: BrowserResourceKind
    ): BrowserUrlError? {
        validateUrl(resourceUrl)?.let { return it }
        if (kind == BrowserResourceKind.SCRIPT || kind == BrowserResourceKind.OTHER) {
            return BrowserUrlError.UNSUPPORTED_RESOURCE
        }
        if (BrowserOrigin.from(documentUrl) != BrowserOrigin.from(resourceUrl)) {
            return BrowserUrlError.CROSS_ORIGIN_RESOURCE
        }
        return null
    }

    fun validateRedirect(from: HttpUrl, to: HttpUrl): BrowserUrlError? {
        validateUrl(to)?.let { return it }
        if (BrowserOrigin.from(from) != BrowserOrigin.from(to)) {
            return BrowserUrlError.CROSS_ORIGIN_RESOURCE
        }
        return null
    }

    /**
     * Rejects non-global, special-purpose, local, and transition addresses.
     * The DNS adapter fails the entire lookup if any returned address is unsafe.
     */
    fun isPubliclyRoutable(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress || address.isLoopbackAddress ||
            address.isLinkLocalAddress || address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) return false

        val bytes = address.address
        return when (address) {
            is Inet4Address -> isPublicIpv4(bytes)
            is Inet6Address -> isPublicIpv6(bytes)
            else -> false
        }
    }

    private fun isPublicIpv4(bytes: ByteArray): Boolean {
        if (bytes.size != 4) return false
        val a = bytes[0].toInt() and 0xff
        val b = bytes[1].toInt() and 0xff
        val c = bytes[2].toInt() and 0xff
        return when {
            a == 0 || a == 10 || a == 127 || a >= 224 -> false
            a == 100 && b in 64..127 -> false
            a == 169 && b == 254 -> false
            a == 172 && b in 16..31 -> false
            a == 192 && b == 168 -> false
            a == 192 && b == 0 -> false
            a == 192 && b == 2 -> false
            a == 192 && b == 88 && c == 99 -> false
            a == 198 && b in 18..19 -> false
            a == 198 && b == 51 && c == 100 -> false
            a == 203 && b == 0 && c == 113 -> false
            else -> true
        }
    }

    private fun isPublicIpv6(bytes: ByteArray): Boolean {
        if (bytes.size != 16) return false

        // IPv4-mapped IPv6 addresses must pass the IPv4 policy too.
        val mappedPrefix = bytes.take(10).all { it == 0.toByte() } &&
            bytes[10] == 0xff.toByte() && bytes[11] == 0xff.toByte()
        if (mappedPrefix) {
            return isPublicIpv4(bytes.copyOfRange(12, 16))
        }

        // Only global-unicast 2000::/3 is eligible.
        val first = bytes[0].toInt() and 0xff
        if (first !in 0x20..0x3f) return false

        // Documentation, ORCHID, and 6to4 transition ranges are not accepted.
        val second = bytes[1].toInt() and 0xff
        if (first == 0x20 && second == 0x01) {
            val third = bytes[2].toInt() and 0xff
            val fourth = bytes[3].toInt() and 0xff
            if (third <= 0x01) return false // 2001:0000::/23 special-purpose
            if (third == 0x0d && fourth == 0xb8) return false // 2001:db8::/32 documentation
            if (third == 0x00 && fourth == 0x10) return false // 2001:10::/28 ORCHID
            if (third == 0x00 && fourth == 0x20) return false // 2001:20::/28 ORCHIDv2
        }
        if (first == 0x20 && second == 0x02) return false // 2002::/16
        if (first == 0x3f && second == 0xff) return false // 3fff::/20 documentation
        return true
    }

    const val MAX_URL_LENGTH = 4_096
}

class PolicyException(val policyError: BrowserUrlError) :
    IllegalArgumentException(policyError.name)
