package com.rain.browser.browser.engine.ipc;

import android.os.ParcelFileDescriptor;
import com.rain.browser.browser.engine.ipc.RendererFrameHeader;

oneway interface IRendererFrameCallback {
    void onFrameReady(in RendererFrameHeader header, in ParcelFileDescriptor pixelStream);
}
