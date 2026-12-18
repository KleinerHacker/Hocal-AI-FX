package org.pcsoft.app.hocal.app.ui.splash

import javafx.scene.Scene
import javafx.scene.layout.StackPane
import javafx.scene.paint.Color
import javafx.stage.Stage
import javafx.stage.StageStyle

/**
 * Simplified template for the splash shown while the application starts.
 *
 * Borderless and transparent, so only its own content is seen; animated for as long as it is on
 * screen. [fadeOut] is called once every startup step has returned, to hand over to the first window.
 */
class SplashStage : Stage(StageStyle.TRANSPARENT) {
    init {
        scene = Scene(StackPane(/* splash content */), Color.TRANSPARENT)
        isAlwaysOnTop = true
    }

    /** Fades the splash out and closes it. Called once, on the FX thread, when startup is done. */
    fun fadeOut(onFinished: () -> Unit) {
        // Play the fade-out animation here, then call onFinished() and close().
        onFinished()
        close()
    }
}
