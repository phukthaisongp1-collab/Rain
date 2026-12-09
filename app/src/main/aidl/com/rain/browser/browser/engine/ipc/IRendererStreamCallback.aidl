package com.rain.browser.browser.engine.ipc;

oneway interface IRendererStreamCallback {
    void onStreamStarted(String requestId);
    void onStreamComplete(String requestId, long bytesRead, int status);
}
