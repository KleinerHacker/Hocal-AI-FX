package org.pcsoft.app.hocal.app.ui.window

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.beans.binding.Bindings
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.layout.BorderPane
import org.pcsoft.app.hocal.app.ui.component.TemplateComponent
import org.pcsoft.app.hocal.fx.model.template.TemplatePartModel
import java.net.URL
import java.util.ResourceBundle

/**
 * View of the window content; connects the components with the view model.
 *
 * Menu, toolbar (icons included) and all components are defined in the FXML. The components get their model and the
 * selection by bindings that this view sets up in [initialize]; a value is never copied by a listener.
 */
class TemplateWindowView : FxmlView<TemplateWindowViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: BorderPane

    @FXML
    private lateinit var component: TemplateComponent

    @InjectViewModel
    private lateinit var viewModel: TemplateWindowViewModel

    /** Called by the FXML loader; binds the components to the model and to the selection. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        // A model that never changes is a binding without dependencies, created by the view itself, never a property;
        // `TemplateModels.shared` stands for the one shared model, as `ProjectManager.projectProperty` does.
        val model = Bindings.createObjectBinding<TemplatePartModel?>({ TemplateModels.shared })
        component.modelProperty().bind(model)
        // A state that the component writes itself and the window keeps in step is bound both ways:
        // component.selectionProperty().bindBidirectional(viewModel.selection)
    }

    @FXML
    private fun onExit() {
        viewModel.exit()
    }
}
