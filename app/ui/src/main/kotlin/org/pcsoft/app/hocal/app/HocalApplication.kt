/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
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
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.ui.window.MainWindow
import org.slf4j.LoggerFactory

/**
 * The Java FX application: shows the main window.
 */
class HocalApplication : Application() {

    /**
     * Shows the main window. The primary stage of the toolkit stays unused, because the main window is a stage of
     * its own; the application ends with the last window.
     *
     * @param primaryStage the stage the toolkit provides
     */
    override fun start(primaryStage: Stage) {
        logger.info("Starting Hocal AI")
        MainWindow().show()
    }

    private companion object {
        private val logger = LoggerFactory.getLogger(HocalApplication::class.java)
    }
}
