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
import javafx.event.ActionEvent
import javafx.event.EventHandler
import javafx.scene.layout.VBox
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageOperation
import java.util.ResourceBundle

/**
 * The button of one image filter (Component, View, ViewModel): a button of 48 x 48 with the icon of the [operation], its
 * name below. It is not selected; pressing it reports [onAction].
 *
 * Its content lives in `ImageFilterButtonView.fxml`.
 */
class ImageFilterButton : VBox() {
    private val viewModel: ImageFilterButtonViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        viewModel = FluentViewLoader.fxmlView(ImageFilterButtonView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
            .viewModel
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /** The property of [operation]. */
    val operationProperty: ObjectProperty<ImageOperation?> get() = viewModel.operation

    /** The operation the button stands for; `null` shows neither icon nor name. */
    var operation: ImageOperation?
        get() = operationProperty.get()
        set(value) = operationProperty.set(value)

    /** What happens when the button is pressed, in an FXML file written as `onAction="#method"`. */
    val onActionProperty: ObjectProperty<EventHandler<ActionEvent>?> get() = viewModel.onAction

    /** Value of [onActionProperty]; the setter is the way an FXML file reaches the property. */
    var onAction: EventHandler<ActionEvent>?
        get() = onActionProperty.get()
        set(value) = onActionProperty.set(value)
}
