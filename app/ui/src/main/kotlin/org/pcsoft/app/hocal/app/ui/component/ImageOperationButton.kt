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

package org.pcsoft.app.hocal.app.ui.component

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.beans.property.ObjectProperty
import javafx.scene.control.ToggleButton
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageOperation
import java.util.ResourceBundle

/**
 * The button of one image operation (Component, View, ViewModel): the icon of the [operation] without text, its name
 * as tooltip.
 *
 * Within a toggle group a selected button is not deselected by firing it, as with a radio button.
 *
 * The graphic and the tooltip belong to the component and must not be set from outside. Its content lives in
 * `ImageOperationButtonView.fxml`.
 */
class ImageOperationButton : ToggleButton() {
    private val viewModel: ImageOperationButtonViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        viewModel = FluentViewLoader.fxmlView(ImageOperationButtonView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
            .viewModel
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /** The operation the button stands for; `null` shows neither icon nor tooltip. */
    var operation: ImageOperation?
        get() = viewModel.operation.get()
        set(value) = viewModel.operation.set(value)

    /** The property of [operation]. */
    val operationProperty: ObjectProperty<ImageOperation?> get() = viewModel.operation

    /** Fires the button, unless it is the selected one of a toggle group. */
    override fun fire() {
        if (toggleGroup == null || !isSelected) super.fire()
    }
}
