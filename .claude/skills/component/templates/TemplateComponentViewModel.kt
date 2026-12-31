package org.pcsoft.app.hocal.app.ui.component

import de.saxsys.mvvmfx.ViewModel
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ObservableValue
import org.pcsoft.app.hocal.fx.model.template.TemplatePartModel

/**
 * View model of the component.
 *
 * Holds the model written from outside. What the view shows is derived from it: an observable that follows the
 * current model and moves along when the model is exchanged. It holds the model weakly, so nothing has to be
 * registered or released along with the screen state; a component that registers itself at a long-lived model keeps
 * that registration in here, see `fx-component-lifecycle`.
 */
class TemplateComponentViewModel : ViewModel {

    private val controller = TemplateComponentController()

    /** The model shown; writable from outside, `null` for none. */
    val model: ObjectProperty<TemplatePartModel?> = SimpleObjectProperty(this, "model")

    /** The name of the current model; `null` if there is no model. It follows from [model], so it is no property. */
    val name: ObservableValue<String> = model.flatMap<String> { it?.nameProperty }

    /** Renames the current model; the controller carries it out. */
    fun rename(name: String) {
        model.get()?.let { controller.rename(it, name) }
    }
}
