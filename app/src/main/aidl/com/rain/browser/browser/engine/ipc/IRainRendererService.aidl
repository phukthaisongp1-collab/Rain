package com.rain.browser.browser.engine.ipc;

import com.rain.browser.browser.engine.ipc.RendererProtocolEnvelope;
import com.rain.browser.browser.engine.ipc.RendererProtocolInfo;

interface IRainRendererService {
    RendererProtocolInfo negotiateSession(in RendererProtocolEnvelope hello);
    void validateEnvelope(in RendererProtocolEnvelope message);
}
