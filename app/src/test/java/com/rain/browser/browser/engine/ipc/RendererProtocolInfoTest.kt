package com.rain.browser.browser.engine.ipc

import android.os.Parcel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RendererProtocolInfoTest {

    @Test
    fun parcelRoundTripPreservesProtocolMetadata() {
        val expected = RendererProtocolInfo(
            protocolMajor = RendererProtocolInfo.PROTOCOL_MAJOR,
            protocolMinor = RendererProtocolInfo.PROTOCOL_MINOR,
            supportedFeatureBits = 0x05L,
        )
        val parcel = Parcel.obtain()

        try {
            expected.writeToParcel(parcel, 0)
            parcel.setDataPosition(0)

            val actual = RendererProtocolInfo.CREATOR.createFromParcel(parcel)

            assertEquals(expected, actual)
        } finally {
            parcel.recycle()
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveProtocolMajor() {
        RendererProtocolInfo(
            protocolMajor = 0,
            protocolMinor = 0,
            supportedFeatureBits = 0L,
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeProtocolMinor() {
        RendererProtocolInfo(
            protocolMajor = RendererProtocolInfo.PROTOCOL_MAJOR,
            protocolMinor = -1,
            supportedFeatureBits = 0L,
        )
    }
}
