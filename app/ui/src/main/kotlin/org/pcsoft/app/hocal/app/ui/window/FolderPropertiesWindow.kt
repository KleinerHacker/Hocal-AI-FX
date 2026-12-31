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
import javafx.beans.property.ObjectProperty
import javafx.beans.property.StringProperty
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.WindowEvent
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.app.ui.util.keepNormalState
import org.pcsoft.app.hocal.app.ui.util.useChromeFrame
import org.pcsoft.app.hocal.fx.model.FolderStatistics
import java.util.ResourceBundle

/**
 * The window of the properties of a folder (Component, View, ViewModel): the number of folders and media files below it
 * and their rough size, in one tab for the current versions and one for all versions, each by the kind of the media.
 *
 * A window of the fixed size 444 x 458 with the frame of PaneliumFX, which offers the close button only, modal to its
 * owner: the caller calls `initOwner` before `show()`. It is centered over its owner when it is shown; without an owner
 * it stays where Java FX puts it. It can only be closed: it is not resized, and a maximized or minimized state is taken
 * back at once. It shows what [statisticsProperty] holds and changes nothing; the button "Close", Escape and the close
 * button close it. Its content lives in `FolderPropertiesWindowView.fxml`.
 */
class FolderPropertiesWindow : Stage() {
    private val viewModel: FolderPropertiesWindowViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val tuple =
            FluentViewLoader.fxmlView(FolderPropertiesWindowView::class.java).resourceBundle(bundle).load()
        viewModel = tuple.viewModel
        initModality(Modality.WINDOW_MODAL)
        useChromeFrame(tuple.view)
        titleProperty().bind(viewModel.title)
        width = WIDTH
        height = HEIGHT
        isResizable = false
        keepNormalState()
        icons.setAll(HocalIcons.image("properties", 32))
        addEventHandler(WindowEvent.WINDOW_SHOWING) { centerOnOwner() }
    }

    /** The name of the folder, shown in the title; written from outside. */
    val nameProperty: StringProperty get() = viewModel.name

    /** What the folder holds; written from outside before the window is shown. */
    val statisticsProperty: ObjectProperty<FolderStatistics?> get() = viewModel.statistics

    private fun centerOnOwner() {
        val parent = owner ?: return
        x = parent.x + (parent.width - WIDTH) / 2
        y = parent.y + (parent.height - HEIGHT) / 2
    }

    private companion object {
        // The content needs 420 x 400; the frame adds its caption bar and the margin of its shadow around it.
        const val WIDTH = 444.0
        const val HEIGHT = 458.0
    }
}
