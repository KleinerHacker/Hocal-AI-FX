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
import javafx.beans.property.ObjectProperty
import javafx.stage.Screen
import javafx.stage.Stage
import javafx.stage.Window
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.app.ui.util.useChromeFrame
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.util.ResourceBundle

/**
 * The editor window of one medium (Window, View, ViewModel): the image in the middle, the tools on its left, filters,
 * AI functions and the history of the medium on its right.
 *
 * Every change of the image becomes a new version of the medium at once; the window shows the newest one. The window
 * has no owner and is not modal, so it has an entry of its own in the task bar. The [media] is set before the window is
 * shown.
 *
 * Its content lives in `ImageEditorWindowView.fxml`.
 */
class ImageEditorWindow : Stage() {
    private val viewModel: ImageEditorWindowViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val tuple = FluentViewLoader.fxmlView(ImageEditorWindowView::class.java).resourceBundle(bundle).load()
        viewModel = tuple.viewModel
        // The frame of PaneliumFX draws the window itself; this has to happen before the window is shown.
        useChromeFrame(tuple.view)
        titleProperty().bind(viewModel.title)
        val (limitedWidth, limitedHeight) = WindowPlacement.limitSize(
            DEFAULT_WIDTH,
            DEFAULT_HEIGHT,
            MIN_WIDTH,
            MIN_HEIGHT,
            screens(),
        )
        width = limitedWidth
        height = limitedHeight
        minWidth = MIN_WIDTH
        minHeight = MIN_HEIGHT
        isResizable = true
        icons.setAll(HocalIcons.application())
    }

    /** The medium that is edited; set before the window is shown. */
    val mediaProperty: ObjectProperty<ProjectMediaModel?> get() = viewModel.media

    /** Value of [mediaProperty]. */
    var media: ProjectMediaModel?
        get() = mediaProperty.get()
        set(value) = mediaProperty.set(value)

    /**
     * Places the window over the middle of [anchor] without making [anchor] its owner; called before the window is
     * shown. If the window could not be reached there, it keeps its default place.
     */
    fun centerOver(anchor: Window) {
        val left = anchor.x + (anchor.width - width) / 2
        val top = anchor.y + (anchor.height - height) / 2
        if (WindowPlacement.isReachable(left, top, width, screens())) {
            x = left
            y = top
        }
    }

    private fun screens() = Screen.getScreens().map { it.visualBounds }

    private companion object {
        const val DEFAULT_WIDTH = 1200.0
        const val DEFAULT_HEIGHT = 800.0
        const val MIN_WIDTH = 900.0
        const val MIN_HEIGHT = 600.0
    }
}
