package org.pcsoft.app.hocal.app.ui.component

import de.saxsys.mvvmfx.ViewModel
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.SimpleObjectProperty

/** Holds the single data property bound from outside, and the selection the component reports back. */
class TemplateComponentViewModel : ViewModel {
    private val selectionWrapper = ReadOnlyObjectWrapper<Any?>(this, "selection")

    /** Bound from outside to the property model the component shows. A new binding replaces the old one. */
    val data: ObjectProperty<Any?> = SimpleObjectProperty(this, "data")

    /** What the user selected, read-only from outside. */
    val selection: ReadOnlyObjectProperty<Any?> = selectionWrapper.readOnlyProperty

    fun select(value: Any?) {
        selectionWrapper.set(value)
    }
}
