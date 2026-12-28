package org.pcsoft.app.hocal.app.ui.window

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.stage.Stage
import javafx.stage.WindowEvent
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.app.ui.util.useChromeFrame
import java.util.ResourceBundle

/**
 * Simplified template for a Java FX window (Component, View, ViewModel); `MainWindow` is the built example.
 *
 * The constructor has NO required parameter (a parameter only with a default value, for tests only); what the window
 * needs from outside (a file, a parent, a start state) is a property or a method that is used before the window is
 * shown. Sized by its FXML
 * content, integration always happens via the `scene`. The window is framed by a `ChromePane`. Title, modality, size,
 * position and icon are set here, after the scene is assigned; its content lives in `TemplateWindowView.fxml`.
 */
class TemplateWindow : Stage() {
    /** The view model of the window; internal, so the tests of the window can change what it holds. */
    internal val viewModel: TemplateWindowViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        FluentViewLoader.fxmlView(TemplateWindowView::class.java).resourceBundle(bundle).load().apply {
            // The frame of the application, without a ribbon; the root of the FXML is a ChromePane.
            useChromeFrame(view)
            this@TemplateWindow.viewModel = viewModel
        }

        titleProperty().bind(viewModel.title)
        // "Exit", the close button and Alt+F4 all end in the close request.
        viewModel.onExit = { fireEvent(WindowEvent(this, WindowEvent.WINDOW_CLOSE_REQUEST)) }
        // initModality, initOwner, minimum and start size, position: set as asked by the user.
        isResizable = true
        icons.setAll(HocalIcons.application())
    }
}
