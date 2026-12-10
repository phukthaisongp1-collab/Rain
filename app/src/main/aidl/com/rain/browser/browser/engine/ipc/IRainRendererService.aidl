package com.rain.browser.browser.engine.ipc;

import android.os.ParcelFileDescriptor;
import com.rain.browser.browser.engine.ipc.IRendererStreamCallback;
import com.rain.browser.browser.engine.ipc.IRendererFrameCallback;
import com.rain.browser.browser.engine.ipc.RendererProtocolEnvelope;
import com.rain.browser.browser.engine.ipc.RendererProtocolInfo;

interface IRainRendererService {
    RendererProtocolInfo negotiateSession(in RendererProtocolEnvelope hello);
    void validateEnvelope(in RendererProtocolEnvelope message);
    int getProcessId();
    void terminateForTesting();
    void setFrameCallback(IRendererFrameCallback callback);

    oneway void receiveStream(
        in RendererProtocolEnvelope message,
        in ParcelFileDescriptor stream,
        int maxBytes,
        long timeoutMillis,
        IRendererStreamCallback callback
    );

    oneway void cancelStream(in RendererProtocolEnvelope message);
}
