package org.pcsoft.app.hocal.app.startup

import javafx.application.Application
import javafx.application.Platform

/**
 * What a [StartupStep] reaches the running application through - never through a constructor
 * argument, the scan cannot pass one.
 */
class StartupContext(val app: Application) {
    /** Runs [action] on the FX thread. Required for every bit of toolkit work a step has to do. */
    fun onFxThread(action: () -> Unit) {
        Platform.runLater(action)
    }
}
