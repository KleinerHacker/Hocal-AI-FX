package org.pcsoft.app.hocal.app.ui.component

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.beans.property.ObjectProperty
import javafx.scene.layout.StackPane
import org.pcsoft.app.hocal.fx.model.template.TemplatePartModel
import java.util.ResourceBundle

/**
 * Simplified template for a Java FX component (Component, View, ViewModel); `GalleryItem` is the built example.
 *
 * The component owns no data of its own: [modelProperty] is written from outside, bound by the view of the caller,
 * and may be exchanged at any time; `null` leaves the component empty. The constructor has NO required parameter (a
 * parameter only with a default value, for tests only), so an FXML file can declare it
 * (`<TemplateComponent fx:id="component"/>`, no attribute for the model). Extend whatever base class fits the content;
 * its content lives in `TemplateComponentView.fxml`, the integration happens via the component as a node.
 */
class TemplateComponent : StackPane() {
    private val viewModel: TemplateComponentViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        viewModel = FluentViewLoader.fxmlView(TemplateComponentView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
            .viewModel
    }

    /** The model shown; written from outside, `null` shows nothing. The component never copies its data. */
    val modelProperty: ObjectProperty<TemplatePartModel?> get() = viewModel.model
}
