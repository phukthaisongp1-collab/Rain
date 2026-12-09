package com.rain.browser.browser.engine.ipc;

oneway interface IRendererStreamCallback {
    void onStreamComplete(String requestId, long bytesRead, int status);
}
