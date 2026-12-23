package org.pcsoft.app.hocal.app.ui.dialog

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Label
import javafx.scene.control.TextField
import javafx.scene.layout.Pane
import java.net.URL
import java.util.ResourceBundle

/**
 * View of the dialog content; binds its controls and components to the view model with `bind` and `bindBidirectional`,
 * never by a listener that copies a value.
 */
class TemplateDialogView : FxmlView<TemplateDialogViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: Pane

    @FXML
    private lateinit var lblData: Label

    @FXML
    private lateinit var txtValue: TextField

    @InjectViewModel
    private lateinit var viewModel: TemplateDialogViewModel

    /** Called by the FXML loader; wires the controls to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        lblData.textProperty().bind(viewModel.name)
        txtValue.textProperty().bindBidirectional(viewModel.value)
        // A component of this FXML gets its model the same way: component.modelProperty().bind(viewModel.data)
    }
}
