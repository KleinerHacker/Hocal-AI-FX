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
import javafx.beans.value.ObservableValue
import javafx.scene.Node
import javafx.scene.layout.VBox
import org.pcsoft.app.hocal.app.ui.component.provider.editor.FilterSettingsControls
import org.pcsoft.app.hocal.model.project.history.GrayscaleFilterSettings
import java.util.ResourceBundle

/**
 * The settings of the grayscale filter (Component, View, ViewModel): one slider for the weight of red, green and blue.
 * They start with the defaults of [GrayscaleFilterSettings].
 *
 * Its content lives in `GrayscaleSettingsView.fxml`.
 */
class GrayscaleSettings : VBox(), FilterSettingsControls<GrayscaleFilterSettings> {
    private val viewModel: GrayscaleSettingsViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        viewModel = FluentViewLoader.fxmlView(GrayscaleSettingsView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
            .viewModel
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    override val node: Node get() = this

    override val valueProperty: ObservableValue<GrayscaleFilterSettings> get() = viewModel.value
}
