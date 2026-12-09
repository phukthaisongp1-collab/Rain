package com.rain.browser.browser.engine.ipc;

interface IRainRendererService {
    RendererProtocolInfo negotiateSession(in RendererProtocolEnvelope hello);
    void validateEnvelope(in RendererProtocolEnvelope message);
}
