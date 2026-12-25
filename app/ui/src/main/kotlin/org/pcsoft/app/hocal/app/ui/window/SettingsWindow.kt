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
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.StageStyle
import javafx.stage.WindowEvent
import org.pcsoft.app.hocal.app.HocalIcons
import java.util.ResourceBundle

/**
 * The window of the settings (Component, View, ViewModel).
 *
 * A utility window of the fixed size 640 x 420, modal to its owner: the caller calls `initOwner` before `show()`. It is
 * centered over its owner when it is shown; without an owner it stays where Java FX puts it.
 *
 * The window works on a copy of the values of `AppSettings`, taken when it is created. Only OK hands the copy over;
 * Cancel, the close button and Escape discard it. Its content lives in `SettingsWindowView.fxml`.
 */
class SettingsWindow : Stage() {

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val tuple = FluentViewLoader.fxmlView(SettingsWindowView::class.java).resourceBundle(bundle).load()
        initStyle(StageStyle.UTILITY)
        initModality(Modality.WINDOW_MODAL)
        scene = Scene(tuple.view)
        titleProperty().bind(tuple.viewModel.title)
        width = WIDTH
        height = HEIGHT
        isResizable = false
        icons.setAll(HocalIcons.application())
        addEventHandler(WindowEvent.WINDOW_SHOWING) { centerOnOwner() }
    }

    private fun centerOnOwner() {
        val parent = owner ?: return
        x = parent.x + (parent.width - WIDTH) / 2
        y = parent.y + (parent.height - HEIGHT) / 2
    }

    private companion object {
        const val WIDTH = 640.0
        const val HEIGHT = 420.0
    }
}
