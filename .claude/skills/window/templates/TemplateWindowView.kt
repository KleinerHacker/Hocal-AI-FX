package org.pcsoft.app.hocal.app.ui.window

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.layout.BorderPane
import java.net.URL
import java.util.ResourceBundle

/** View of the window content; wires its controls and components to the view model. */
class TemplateWindowView : FxmlView<TemplateWindowViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: BorderPane

    @InjectViewModel
    private lateinit var viewModel: TemplateWindowViewModel

    override fun initialize(location: URL?, resources: ResourceBundle?) {
        // Bind the components of this FXML to the view model, e.g.
        // tree.projectProperty().bind(Bindings.createObjectBinding({ ProjectManager.projectProperty }))
        // tree.selectedFolderProperty().bindBidirectional(viewModel.selectedFolder)
        // The model is never handed over by the FXML or by a constructor argument.
    }
}
