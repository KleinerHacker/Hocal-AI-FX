package org.pcsoft.app.hocal.app

import javafx.application.Application
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.startup.Startup
import org.pcsoft.app.hocal.app.ui.splash.SplashStage
import org.pcsoft.app.hocal.app.ui.window.MainWindow

/** Simplified template: the only caller of [Startup.run]. */
class TemplateApplication : Application() {
    override fun start(stage: Stage) {
        val splash = SplashStage().apply { show() }

        Startup.run(this) {
            splash.fadeOut {
                MainWindow().show()
            }
        }
    }
}
