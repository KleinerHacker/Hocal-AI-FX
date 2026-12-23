package org.pcsoft.app.hocal.app.ui.dialog

import de.saxsys.mvvmfx.ViewModel
import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.beans.value.ObservableValue
import org.pcsoft.app.hocal.fx.model.template.TemplatePartModel

/** Holds the input of the dialog and the result the user chose. */
class TemplateDialogViewModel : ViewModel {

    /** The model shown in the dialog; written from outside before the dialog is shown. */
    val data: ObjectProperty<TemplatePartModel?> = SimpleObjectProperty(this, "data")

    /** The name of the current model; follows from [data], so it is a binding and not a property. */
    val name: ObservableValue<String> = data.flatMap<String> { it?.nameProperty }

    /** The text of the input field; written by the user. */
    val value: StringProperty = SimpleStringProperty(this, "value", "")

    /** `true` while OK is not allowed, here while the input is empty; follows from [value]. */
    val okDisabled: BooleanBinding = Bindings.isEmpty(value)

    private val resultWrapper = ReadOnlyObjectWrapper<String?>(this, "result")

    /** The outcome, `null` until [confirm] ran. */
    val result: ReadOnlyObjectProperty<String?> = resultWrapper.readOnlyProperty

    /** Builds the result from the current input and empties the field. */
    fun confirm(): String {
        val text = value.get()
        value.set("")
        resultWrapper.set(text)
        return text
    }

    /** Empties the field and sets the result to `null`. */
    fun discard() {
        value.set("")
        resultWrapper.set(null)
    }
}
