package com.uyanik.app

import android.app.Application
import android.content.ComponentCallbacks2
import com.uyanik.app.ml.LocalAiEngine

/**
 * Application entry point handling system memory pressure callbacks.
 * Releases idle native ML sessions (`seda-v0.2` or `clf4` ONNX) when the UI is hidden
 * or the OS signals low memory, keeping background VmRSS minimal on 3-4 GB devices.
 */
class UyanikApplication : Application() {
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL
        ) {
            LocalAiEngine.shared.releaseIdleAsync()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        LocalAiEngine.shared.releaseIdleAsync()
    }
}
