package org.pcsoft.app.hocal.app.ui.window

import javafx.stage.Stage
import javafx.stage.StageStyle

/**
 * Simplified template of `SplashWindow`: borderless and transparent, its content comes from an FXML like that of every
 * window.
 */
class TemplateSplashWindow : Stage(StageStyle.TRANSPARENT) {
    init {
        // Load the FXML into a scene with a transparent fill.
        isAlwaysOnTop = true
    }

    /** Fades the splash out and closes it, after the first window was shown. */
    fun fadeOut() {
        close()
    }
}
