/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026-2027.
 * This work is licensed under the Apache License, Version 2.0.
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at:
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, this software is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and limitations.
 */

package org.pcsoft.app.hocal.app

import javafx.application.Application
import javafx.application.Platform
import javafx.scene.control.ProgressIndicator
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.data.MainWindowStatus
import org.pcsoft.app.hocal.app.data.ProjectTemplate
import org.pcsoft.app.hocal.app.data.Settings
import org.pcsoft.app.hocal.app.startup.ExternalToolsState
import org.pcsoft.app.hocal.app.startup.Startup
import org.pcsoft.app.hocal.app.startup.StartupContext
import org.pcsoft.app.hocal.app.ui.HocalDialog
import org.pcsoft.app.hocal.app.ui.window.MainWindow
import org.pcsoft.app.hocal.app.ui.window.SplashWindow
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.slf4j.LoggerFactory
import java.text.MessageFormat
import java.util.ResourceBundle

/**
 * The Java FX application: shows the splash while [Startup] does what has to be done first, then the main window.
 */
class HocalApplication : Application() {

    /**
     * Shows the splash and starts the jobs behind it. The primary stage of the toolkit stays unused, because both
     * windows are stages of their own; the application ends with the last window.
     *
     * @param primaryStage the stage the toolkit provides
     */
    override fun start(primaryStage: Stage) {
        logger.info("Starting Hocal AI")
        val splash = SplashWindow()
        splash.show()
        val context = StartupContext()
        val bundle = ResourceBundle.getBundle("messages/bundle")
        Startup.run(
            context,
            onProgress = {
                val text = MessageFormat.format(bundle.getString(it.messageKey), *it.arguments.toTypedArray())
                splash.messageProperty.set(text)
                splash.progressProperty.set(it.fraction ?: ProgressIndicator.INDETERMINATE_PROGRESS)
            },
            onDone = { runCatching { showMainWindow(context, splash) }.onFailure { fail(splash, it) } },
            onError = { fail(splash, it) },
        )
    }

    // The main window is shown first: closing the only window would end the application.
    private fun showMainWindow(context: StartupContext, splash: SplashWindow) {
        val window = MainWindow()
        window.restore(
            context.get<Settings>(),
            context.get<MainWindowStatus>(),
            context.get<List<ProjectTemplate>>(),
        )
        val externalTools = context.get<ExternalToolsState>()
        ProjectManager.videoTools = externalTools.videoTools
        window.videoAvailable = externalTools.videoAvailable
        window.show()
        splash.fadeOut()
    }

    private fun fail(splash: SplashWindow, cause: Throwable) {
        logger.error("The application cannot be started", cause)
        splash.isAlwaysOnTop = false
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val reason = cause.localizedMessage ?: cause.javaClass.simpleName
        HocalDialog.error(splash, MessageFormat.format(bundle.getString("window.splash.error"), reason))
        Platform.exit()
    }

    private companion object {
        private val logger = LoggerFactory.getLogger(HocalApplication::class.java)
    }
}
