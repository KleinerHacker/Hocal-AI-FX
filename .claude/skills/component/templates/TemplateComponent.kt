package org.pcsoft.app.hocal.app.ui.component

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.scene.control.Control

/**
 * Simplified template for a Java FX component (Component, View, ViewModel).
 *
 * The component owns no data of its own: [dataProperty] is bound from outside to the property model
 * it shows, and [selectionProperty] reports what the user chose back out. Extend whatever base class
 * fits the content; integration always happens through `root`.
 */
class TemplateComponent : Control() {
    private val viewModel: TemplateComponentViewModel

    init {
        // fx:root: this instance is both the node and the root of its own FXML file.
        viewModel = FluentViewLoader.fxmlView(TemplateComponentView::class.java).root(this).load().viewModel
    }

    /** Single interface for the data the component shows; bind it to the property model from outside. */
    fun dataProperty(): ObjectProperty<Any?> = viewModel.data

    /** What the user selected, read-only from outside. */
    fun selectionProperty(): ReadOnlyObjectProperty<Any?> = viewModel.selection
}
