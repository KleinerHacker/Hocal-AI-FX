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

package org.pcsoft.app.hocal.app.ui.window

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.WindowEvent
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.app.ui.util.keepNormalState
import org.pcsoft.app.hocal.app.ui.util.useChromeFrame
import java.util.ResourceBundle

/**
 * The window of the settings (Component, View, ViewModel).
 *
 * A window of 664 x 478 with the frame of PaneliumFX, which offers the close button only, modal to its owner: the
 * caller calls `initOwner` before `show()`. It is centered over its owner when it is shown; without an owner it stays
 * where Java FX puts it. It can be resized, but not below that size; a maximized or minimized state is taken back at
 * once.
 *
 * The window works on a copy of the values of `AppSettings`, taken when it is created. Only OK hands the copy over;
 * Cancel, the close button and Escape discard it. Its content lives in `SettingsWindowView.fxml`.
 */
class SettingsWindow : Stage() {

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val tuple = FluentViewLoader.fxmlView(SettingsWindowView::class.java).resourceBundle(bundle).load()
        initModality(Modality.WINDOW_MODAL)
        useChromeFrame(tuple.view)
        titleProperty().bind(tuple.viewModel.title)
        width = WIDTH
        height = HEIGHT
        minWidth = WIDTH
        minHeight = HEIGHT
        keepNormalState()
        icons.setAll(HocalIcons.application())
        addEventHandler(WindowEvent.WINDOW_SHOWING) { centerOnOwner() }
    }

    private fun centerOnOwner() {
        val parent = owner ?: return
        x = parent.x + (parent.width - WIDTH) / 2
        y = parent.y + (parent.height - HEIGHT) / 2
    }

    private companion object {
        // The content needs 640 x 420; the frame adds its caption bar and the margin of its shadow around it.
        const val WIDTH = 664.0
        const val HEIGHT = 478.0
    }
}
