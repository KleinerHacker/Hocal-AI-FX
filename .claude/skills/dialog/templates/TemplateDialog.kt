package org.pcsoft.app.hocal.app.ui.dialog

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.scene.control.Alert
import javafx.scene.control.ButtonType
import javafx.stage.Modality
import javafx.stage.Window
import org.pcsoft.app.hocal.fx.model.template.TemplatePartModel
import java.util.ResourceBundle

/**
 * Simplified template for a Java FX dialog with content of its own (Component, View, ViewModel);
 * `PasswordChoiceDialog` is the built example.
 *
 * Based on a plain [Alert] without type; the content is the FXML of [TemplateDialogView], placed into the
 * `dialogPane`, whose own header is dropped. Modal to its owner window if one is given, otherwise application modal.
 * A dialog is the exception to the rule that a window or a component has no constructor parameter: it is stateful
 * through its initialization, so owner and data are parameters of the constructor. The result is read from the view
 * model after [showAndSelect], never from the button alone - `Alert` fixes the result type to [ButtonType].
 *
 * @param ownerWindow the window the dialog is modal to, `null` for application modal
 * @param model the model shown in the dialog
 */
class TemplateDialog(ownerWindow: Window?, model: TemplatePartModel?) : Alert(AlertType.NONE) {
    private val viewModel: TemplateDialogViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val tuple = FluentViewLoader.fxmlView(TemplateDialogView::class.java).resourceBundle(bundle).load()
        viewModel = tuple.viewModel
        viewModel.data.set(model)

        title = bundle.getString("dialog.template.title")
        headerText = null
        graphic = null
        dialogPane.header = null
        dialogPane.graphic = null
        dialogPane.content = tuple.view
        dialogPane.buttonTypes.setAll(ButtonType.OK, ButtonType.CANCEL)
        // useIcon("<name>") sets the icon of the dialog window, the name is one of HocalIcons.

        // The OK button exists only after the button types are set.
        dialogPane.lookupButton(ButtonType.OK).disableProperty().bind(viewModel.okDisabled)

        if (ownerWindow != null) {
            initOwner(ownerWindow)
            initModality(Modality.WINDOW_MODAL)
        } else {
            initModality(Modality.APPLICATION_MODAL)
        }
    }

    /**
     * Shows the dialog and waits until it is closed; call it on the FX thread.
     *
     * @return the text the user confirmed with OK, `null` if cancelled, ESC or the window was closed
     */
    fun showAndSelect(): String? {
        val answer = showAndWait().orElse(null)
        // Read before anything is torn down; the answer alone cannot carry a result.
        return if (answer == ButtonType.OK) viewModel.confirm() else {
            viewModel.discard()
            null
        }
    }
}
