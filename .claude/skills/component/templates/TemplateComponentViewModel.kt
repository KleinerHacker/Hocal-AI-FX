package org.pcsoft.app.hocal.app.ui.component

import de.saxsys.mvvmfx.ViewModel
import javafx.beans.binding.BooleanBinding
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.SimpleObjectProperty

/** Holds the single data property bound from outside, and the selection the component reports back. */
class TemplateComponentViewModel : ViewModel {
    private val selectionWrapper = ReadOnlyObjectWrapper<Any?>(this, "selection")

    /** The model the component shows; the view of the caller binds it in `initialize`, nobody else writes it. */
    val data: ObjectProperty<Any?> = SimpleObjectProperty(this, "data")

    /** What the user selected, read-only from outside; a state set by an action, so it stays a property. */
    val selection: ReadOnlyObjectProperty<Any?> = selectionWrapper.readOnlyProperty

    /** `true` while something is selected; follows from [selection], so it is a binding and not a property. */
    val hasSelection: BooleanBinding = selection.isNotNull

    fun select(value: Any?) {
        selectionWrapper.set(value)
    }
}
