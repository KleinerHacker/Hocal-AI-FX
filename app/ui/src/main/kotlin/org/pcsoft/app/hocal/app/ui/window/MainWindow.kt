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

package org.pcsoft.app.hocal.app.ui.window

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.scene.Scene
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.HocalIcons
import java.util.ResourceBundle

/**
 * The main window of Hocal AI (Component, View, ViewModel).
 *
 * Resizable and not modal, 1280 x 800 with a minimum of 900 x 600, centered on the primary screen.
 * Its content lives in `MainWindowView.fxml`; the integration happens via the `scene`.
 */
class MainWindow : Stage() {
    /** The view model of the window; internal, so the tests of the window can change the model it holds. */
    internal val viewModel: MainWindowViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        FluentViewLoader.fxmlView(MainWindowView::class.java).resourceBundle(bundle).load().apply {
            scene = Scene(view)
            this@MainWindow.viewModel = viewModel
        }

        titleProperty().bind(viewModel.title)
        viewModel.onExit = { close() }
        width = 1280.0
        height = 800.0
        minWidth = 900.0
        minHeight = 600.0
        isResizable = true
        icons.setAll(HocalIcons.application())
        centerOnScreen()
    }
}
