package org.pcsoft.app.hocal.app.ui.component

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Label
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`).
 *
 * Binds the controls and nested components to the view model with `bind`; a value is never copied by a listener. The
 * model is bound from outside by the view of the caller - never copy it into a field of the view or the view model.
 */
class TemplateComponentView : FxmlView<TemplateComponentViewModel>, Initializable {
    @FXML
    private lateinit var lblName: Label

    @InjectViewModel
    private lateinit var viewModel: TemplateComponentViewModel

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        lblName.textProperty().bind(viewModel.name)
        // A nested component gets its model the same way: component.modelProperty().bind(viewModel.model)
    }
}
