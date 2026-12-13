package com.rain.browser.engine.renderer

import android.os.ParcelFileDescriptor
import java.io.Closeable
import java.io.InputStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Single-owner wrapper for a Binder-transferred file descriptor.
 * A transfer uses dup(), so sender and receiver have distinct close ownership.
 */
class RendererDescriptorLease(
    private val parcelFileDescriptor: ParcelFileDescriptor
) : Closeable {
    private val closed = AtomicBoolean(false)

    val isClosed: Boolean
        get() = closed.get()

    @Synchronized
    fun duplicateForTransfer(): RendererDescriptorLease {
        check(!closed.get()) { "Renderer descriptor lease is already closed" }
        return RendererDescriptorLease(parcelFileDescriptor.dup())
    }

    /** Opens an independently owned read stream without exposing the raw descriptor. */
    @Synchronized
    fun openInputStream(): InputStream {
        check(!closed.get()) { "Renderer descriptor lease is already closed" }
        return ParcelFileDescriptor.AutoCloseInputStream(parcelFileDescriptor.dup())
    }

    @Synchronized
    internal fun writeToParcel(destination: android.os.Parcel, flags: Int) {
        check(!closed.get()) { "Renderer descriptor lease is already closed" }
        destination.writeParcelable(parcelFileDescriptor, flags)
    }

    @Synchronized
    override fun close() {
        if (closed.compareAndSet(false, true)) {
            parcelFileDescriptor.close()
        }
    }
}
