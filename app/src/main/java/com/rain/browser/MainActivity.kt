package com.rain.browser

import android.app.Activity
import android.os.Bundle
import android.widget.FrameLayout

/**
 * Minimal post-update launch target retained for UpdateGateActivity compatibility.
 */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(FrameLayout(this))
    }
}
