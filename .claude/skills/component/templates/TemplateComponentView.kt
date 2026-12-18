package org.pcsoft.app.hocal.app.ui.component

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Control
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the control itself (`fx:root`).
 *
 * Rebuilds the shown content whenever the bound data changes, and reports the user's choice back to
 * the view model. The binding to outside data is released and rebuilt whenever the bound object is
 * exchanged - never copy it into a field of the view or the view model.
 */
class TemplateComponentView : FxmlView<TemplateComponentViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: Control

    @InjectViewModel
    private lateinit var viewModel: TemplateComponentViewModel

    override fun initialize(location: URL?, resources: ResourceBundle?) {
        viewModel.data.addListener { _, _, value -> applyData(value) }
        applyData(viewModel.data.get())
    }

    private fun applyData(value: Any?) {
        // Rebuild the shown content from `value` here.
    }
}
