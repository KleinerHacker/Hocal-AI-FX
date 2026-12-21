package org.pcsoft.app.hocal.app.ui.dialog

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.layout.Pane
import java.net.URL
import java.util.ResourceBundle

/** View of the dialog content; wires its controls to the view model's data and result. */
class TemplateDialogView : FxmlView<TemplateDialogViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: Pane

    @InjectViewModel
    private lateinit var viewModel: TemplateDialogViewModel

    override fun initialize(location: URL?, resources: ResourceBundle?) {
        // Bind the controls and the components of this FXML to viewModel.data (with bind, never through the FXML) and
        // report the user's choice to viewModel.result.
    }
}
