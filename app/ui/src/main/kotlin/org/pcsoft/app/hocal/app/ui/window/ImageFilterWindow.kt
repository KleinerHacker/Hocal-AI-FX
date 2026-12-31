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
import javafx.application.Platform
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.event.EventHandler
import javafx.scene.image.Image
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.WindowEvent
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.app.ui.component.ImageEditEvent
import org.pcsoft.app.hocal.app.ui.component.provider.editor.FilterRuntime
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageFilter
import org.pcsoft.app.hocal.app.ui.util.useChromeFrame
import java.util.ResourceBundle

/**
 * The tool window of one image filter (Window, View, ViewModel): on the left a small preview of the picture with the
 * filter, on the right the settings of the filter, below them "Apply" and "Cancel".
 *
 * A change of the settings computes the preview only. "Apply" reports the request for the whole picture with the
 * settings chosen to [onApply] and closes the window; "Cancel" closes it and reports nothing. The window itself changes
 * no picture.
 *
 * The window has a fixed size of 720 x 480, is modal for its owner and appears over the middle of it; the caller sets
 * the owner and the [filter] before the window is shown. It can only be closed: it is not resized, and a maximized or
 * minimized state is taken back at once. Its content lives in `ImageFilterWindowView.fxml`.
 *
 * @param runtime Computes the preview and applies the filter; only tests pass it.
 */
class ImageFilterWindow(runtime: FilterRuntime = FilterRuntime.shared) : Stage() {
    private val viewModel: ImageFilterWindowViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val tuple = FluentViewLoader.fxmlView(ImageFilterWindowView::class.java).resourceBundle(bundle).load()
        viewModel = tuple.viewModel
        viewModel.runtime = runtime
        // The frame of PaneliumFX draws the window itself; this has to happen before the window is shown.
        useChromeFrame(tuple.view)
        titleProperty().bind(viewModel.title)
        width = WIDTH
        height = HEIGHT
        isResizable = false
        icons.setAll(HocalIcons.application())
        initModality(Modality.WINDOW_MODAL)
        // The caption bar offers no button for it, but the window system or a double click on the bar still may ask.
        maximizedProperty().addListener { _, _, maximized -> if (maximized) Platform.runLater { isMaximized = false } }
        iconifiedProperty().addListener { _, _, iconified -> if (iconified) Platform.runLater { isIconified = false } }
        addEventHandler(WindowEvent.WINDOW_SHOWING) {
            owner?.let {
                x = it.x + (it.width - WIDTH) / 2
                y = it.y + (it.height - HEIGHT) / 2
            }
        }
    }

    /** The property of [filter]. */
    val filterProperty: ObjectProperty<ImageFilter?> get() = viewModel.filter

    /** The filter of the window; set before the window is shown. */
    var filter: ImageFilter?
        get() = filterProperty.get()
        set(value) = filterProperty.set(value)

    /** The picture the filter is meant for; the preview follows it, without one nothing can be applied. */
    val imageProperty: ObjectProperty<Image?> get() = viewModel.image

    /** Value of [imageProperty]. */
    var image: Image?
        get() = imageProperty.get()
        set(value) = imageProperty.set(value)

    /** Whether the picture must not be changed at the moment; "Apply" is disabled then. */
    val editingLockedProperty: BooleanProperty get() = viewModel.editingLocked

    /** Value of [editingLockedProperty]. */
    var isEditingLocked: Boolean
        get() = editingLockedProperty.get()
        set(value) = editingLockedProperty.set(value)

    /** The property of [onApply]. */
    val onApplyProperty: ObjectProperty<EventHandler<ImageEditEvent>?> get() = viewModel.onApply

    /** What happens with the request of "Apply". */
    var onApply: EventHandler<ImageEditEvent>?
        get() = onApplyProperty.get()
        set(value) = onApplyProperty.set(value)

    private companion object {
        const val WIDTH = 720.0
        const val HEIGHT = 480.0
    }
}
