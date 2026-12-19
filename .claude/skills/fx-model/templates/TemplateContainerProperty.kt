package org.pcsoft.app.hocal.fx.model.template

import javafx.beans.Observable
import javafx.beans.property.ListProperty
import javafx.collections.ObservableList
import org.pcsoft.app.hocal.model.template.TemplatePart

/** The property model of a `TemplateContainer`, so a consumer binds one type for the root and a part. */
sealed interface TemplateContainerProperty : Observable {

    /** Parts directly in this container; a view onto the list of the wrapped object, never `null`. */
    val partsProperty: ListProperty<TemplatePart>

    /** Value of [partsProperty]; assigning writes the entries into the list of the wrapped object. */
    var parts: List<TemplatePart>

    /** Read-only models of [parts], in the same order. */
    val partModels: ObservableList<TemplatePartProperty>
}
