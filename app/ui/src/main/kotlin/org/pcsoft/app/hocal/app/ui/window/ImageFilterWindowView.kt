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

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.beans.InvalidationListener
import javafx.beans.binding.Bindings
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.image.ImageView
import javafx.scene.layout.VBox
import org.pcsoft.app.hocal.app.ui.util.window
import java.net.URL
import java.util.ResourceBundle

/**
 * View of [ImageFilterWindow]; its content lives in `ImageFilterWindowView.fxml`. The controls of the settings come from
 * the filter itself, see `ImageFilter.createSettings`.
 */
class ImageFilterWindowView : FxmlView<ImageFilterWindowViewModel>, Initializable {
    @FXML
    private lateinit var imgPreview: ImageView

    @FXML
    private lateinit var boxSettings: VBox

    @FXML
    private lateinit var lblNoSettings: Label

    @FXML
    private lateinit var btnApply: Button

    @InjectViewModel
    private lateinit var viewModel: ImageFilterWindowViewModel

    private lateinit var bundle: ResourceBundle

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        bundle = requireNotNull(resources) { "The view is loaded with the bundle of the application" }
        viewModel.filter.addListener(InvalidationListener { showSettings() })
        lblNoSettings.visibleProperty().bind(Bindings.isEmpty(boxSettings.children))
        lblNoSettings.managedProperty().bind(lblNoSettings.visibleProperty())
        imgPreview.imageProperty().bind(viewModel.preview)
        btnApply.disableProperty().bind(viewModel.applyDisabled)
    }

    private fun showSettings() {
        val settings = viewModel.filter.get()?.createSettings()
        boxSettings.children.setAll(listOfNotNull(settings?.node))
        viewModel.follow(settings?.valuesProperty)
    }

    /** Called by the FXML loader for "Apply". */
    @FXML
    private fun apply() {
        val filter = checkNotNull(viewModel.filter.get()) { "The window has no filter" }
        viewModel.apply(bundle.getString(filter.textKey))
        btnApply.window?.hide()
    }

    /** Called by the FXML loader for "Cancel". */
    @FXML
    private fun cancel() {
        btnApply.window?.hide()
    }
}
