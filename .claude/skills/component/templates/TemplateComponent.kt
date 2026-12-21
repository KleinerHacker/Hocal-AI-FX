package org.pcsoft.app.hocal.app.ui.component

import de.saxsys.mvvmfx.FluentViewLoader
import de.saxsys.mvvmfx.ViewTuple
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.scene.control.Control

/**
 * Simplified template for a Java FX component (Component, View, ViewModel).
 *
 * The component owns no data of its own: [dataProperty] is bound from outside to the model
 * it shows, and [selectionProperty] reports what the user chose back out. The constructor has NO parameters, so an
 * FXML file can declare it (`<TemplateComponent fx:id="component"/>`, no attribute for the model); the view of the
 * caller binds the properties in its `initialize`. Extend whatever base class fits the content; integration always
 * happens through `root`.
 */
class TemplateComponent : Control() {
    // Kept as a field for the life of the component: a showing binding lives in the view and its observers hold it
    // only weakly, so a view nobody references would be collected and its registration would be lost.
    private val tuple: ViewTuple<TemplateComponentView, TemplateComponentViewModel>
    private val viewModel: TemplateComponentViewModel

    init {
        // fx:root: this instance is both the node and the root of its own FXML file.
        tuple = FluentViewLoader.fxmlView(TemplateComponentView::class.java).root(this).load()
        viewModel = tuple.viewModel
    }

    /** Single interface for the data the component shows; the view of the caller binds it in `initialize`. */
    fun dataProperty(): ObjectProperty<Any?> = viewModel.data

    /** What the user selected, read-only from outside. */
    fun selectionProperty(): ReadOnlyObjectProperty<Any?> = viewModel.selection
}
