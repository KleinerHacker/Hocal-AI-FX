package org.pcsoft.app.hocal.app

import javafx.application.Application
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.startup.Startup
import org.pcsoft.app.hocal.app.startup.StartupContext

/** Simplified template of `HocalApplication`: the only caller of [Startup.run]. */
class TemplateApplication : Application() {
    override fun start(stage: Stage) {
        // Show the splash, then:
        Startup.run(
            StartupContext(TODO()),
            onProgress = { _, _ -> /* hand text and progress to the splash, null as indeterminate */ },
            onDone = { /* hand the results to the first window, show it, fade the splash out */ },
            onError = { /* report it and stop the application */ },
        )
    }
}
