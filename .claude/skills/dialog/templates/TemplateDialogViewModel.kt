package org.pcsoft.app.hocal.app.ui.dialog

import de.saxsys.mvvmfx.ViewModel
import javafx.beans.binding.BooleanBinding
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty

/** Holds the input of the dialog and the result the user chose. */
class TemplateDialogViewModel : ViewModel {

    /** The data shown in the dialog, bound from outside. */
    val data: ObjectProperty<Any?> = SimpleObjectProperty(this, "data")

    /** The result the user chose, or `null` while none is chosen. */
    val result: ObjectProperty<Any?> = SimpleObjectProperty(this, "result")

    /** `true` while no result is chosen, so the OK button of the dialog is disabled. */
    val okDisabled: BooleanBinding = result.isNull
}
