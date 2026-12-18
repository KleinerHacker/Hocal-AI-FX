package org.pcsoft.app.hocal.app.ui.window

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.scene.Scene
import javafx.stage.Stage

/**
 * Simplified template for a Java FX window (Component, View, ViewModel).
 *
 * Sized by its FXML content, integration always happens via the `scene`. Title, modality, size,
 * position and icon are set here, after the scene is assigned.
 */
class TemplateWindow : Stage() {
    private val viewModel: TemplateWindowViewModel

    init {
        FluentViewLoader.fxmlView(TemplateWindowView::class.java).load().apply {
            scene = Scene(view)
            this@TemplateWindow.viewModel = viewModel
        }

        title = "Template"
        // isResizable, initModality, initOwner, width/height, icons: set as asked by the user.
    }
}
