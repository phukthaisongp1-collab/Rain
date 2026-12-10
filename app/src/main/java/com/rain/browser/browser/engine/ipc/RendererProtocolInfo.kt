package com.rain.browser.browser.engine.ipc

import android.os.Parcel
import android.os.Parcelable

/**
 * Bounded protocol handshake metadata exchanged with an isolated Renderer.
 *
 * This type intentionally carries no URLs, credentials, headers, file paths,
 * document content, or other page data.
 */
data class RendererProtocolInfo(
    val protocolMajor: Int,
    val protocolMinor: Int,
    val supportedFeatureBits: Long,
) : Parcelable {

    init {
        require(protocolMajor > 0) { "Protocol major version must be positive." }
        require(protocolMinor >= 0) { "Protocol minor version cannot be negative." }
    }

    private constructor(parcel: Parcel) : this(
        protocolMajor = parcel.readInt(),
        protocolMinor = parcel.readInt(),
        supportedFeatureBits = parcel.readLong(),
    )

    override fun writeToParcel(destination: Parcel, flags: Int) {
        destination.writeInt(protocolMajor)
        destination.writeInt(protocolMinor)
        destination.writeLong(supportedFeatureBits)
    }

    override fun describeContents(): Int = 0

    companion object {
        const val PROTOCOL_MAJOR = 1
        const val PROTOCOL_MINOR = 1

        @JvmField
        val CREATOR: Parcelable.Creator<RendererProtocolInfo> =
            object : Parcelable.Creator<RendererProtocolInfo> {
                override fun createFromParcel(source: Parcel): RendererProtocolInfo =
                    RendererProtocolInfo(source)

                override fun newArray(size: Int): Array<RendererProtocolInfo?> =
                    arrayOfNulls(size)
            }
    }
}
