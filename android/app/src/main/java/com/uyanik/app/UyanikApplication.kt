package com.uyanik.app

import android.app.Application
import android.content.ComponentCallbacks2
import com.uyanik.app.ml.LocalAiDiagnosticEvent
import com.uyanik.app.ml.LocalAiDiagnostics
import com.uyanik.app.ml.LocalAiEngine
import com.uyanik.app.ml.ModelIdleCoordinator

/**
 * Application entry point handling system memory pressure callbacks.
 * Releases idle native ML sessions (`seda-v0.2` or `clf4` ONNX) when the UI is hidden
 * or the OS signals low memory, keeping background VmRSS minimal on 3-4 GB devices.
 */
class UyanikApplication : Application() {
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            ModelIdleCoordinator.shared.cancelPending()
            LocalAiDiagnostics.record(
                event = LocalAiDiagnosticEvent.TRIM_MEMORY,
                model = LocalAiEngine.shared.activeModel,
                durationMs = level.toLong(),
            )
            LocalAiEngine.shared.releaseIdleAsync()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        ModelIdleCoordinator.shared.cancelPending()
        LocalAiDiagnostics.record(
            event = LocalAiDiagnosticEvent.LOW_MEMORY,
            model = LocalAiEngine.shared.activeModel,
        )
        LocalAiEngine.shared.releaseIdleAsync()
    }
}
