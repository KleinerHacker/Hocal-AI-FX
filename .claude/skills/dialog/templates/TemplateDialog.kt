package org.pcsoft.app.hocal.app.ui.dialog

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.scene.control.Alert
import javafx.scene.control.ButtonType
import javafx.stage.Modality
import javafx.stage.Window

/**
 * Simplified template for a Java FX dialog with content of its own (Component, View, ViewModel).
 *
 * Based on a plain [Alert] without type; the content is the FXML of [TemplateDialogView], placed into
 * the `dialogPane`, whose own header is dropped. Modal to its owner window if one is given, otherwise
 * application modal. The result is read from the view model after [showAndSelect], never from the
 * button alone - `Alert` fixes the result type to [ButtonType].
 */
class TemplateDialog(ownerWindow: Window? = null) : Alert(AlertType.NONE) {
    private val viewModel: TemplateDialogViewModel

    init {
        val tuple = FluentViewLoader.fxmlView(TemplateDialogView::class.java).load()
        viewModel = tuple.viewModel

        headerText = null
        graphic = null
        dialogPane.header = null
        dialogPane.graphic = null
        dialogPane.content = tuple.view
        dialogPane.buttonTypes.setAll(ButtonType.OK, ButtonType.CANCEL)
        isResizable = true

        // The OK button exists only after the button types are set.
        dialogPane.lookupButton(ButtonType.OK).disableProperty().bind(viewModel.okDisabled)

        if (ownerWindow != null) {
            initOwner(ownerWindow)
            initModality(Modality.WINDOW_MODAL)
        } else {
            initModality(Modality.APPLICATION_MODAL)
        }
    }

    /** Single interface for the data the dialog shows; bind it to the property model from outside. */
    fun dataProperty(): ObjectProperty<Any?> = viewModel.data

    /** The result currently chosen in the dialog. */
    fun selectedResultProperty(): ReadOnlyObjectProperty<Any?> = viewModel.result

    /**
     * Shows the dialog and waits until it is closed.
     *
     * @return the chosen result if the user confirmed with OK, `null` if cancelled, ESC or the window was closed
     */
    fun showAndSelect(): Any? {
        val answer = showAndWait().orElse(null)
        // Read before anything is torn down; the answer alone cannot carry a result.
        return if (answer == ButtonType.OK) viewModel.result.get() else null
    }
}
