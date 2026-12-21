package org.pcsoft.app.hocal.fx.model.template

import javafx.beans.InvalidationListener
import javafx.beans.property.ListProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.SimpleListProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.collections.ObservableList
import org.pcsoft.app.hocal.fx.model.internal.BeanFields
import org.pcsoft.app.hocal.fx.model.internal.ModelList
import org.pcsoft.app.hocal.model.template.Template
import org.pcsoft.app.hocal.model.template.TemplatePart

/**
 * The holder of a [Template], the root of a model tree and the one object that is exchanged.
 *
 * @param template the object wrapped from the start.
 */
class TemplateProperty(template: Template) : SimpleObjectProperty<Template?>(template), TemplateContainerModel {

    private val fields = BeanFields<Template> { fireValueChangedEvent() }

    private val headerWrapper = ReadOnlyObjectWrapper<TemplatePartModel?>()

    /** Model of [Template.header]; a new model after the header object was exchanged, `null` without an object. */
    val headerProperty: ReadOnlyObjectProperty<TemplatePartModel?> = headerWrapper.readOnlyProperty

    override val partsProperty: ListProperty<TemplatePart> = SimpleListProperty()

    private val partList = ModelList(partsProperty, ::TemplatePartModel)

    override val partModels: ObservableList<TemplatePartModel> = partList.models

    /** Value of [headerProperty]. */
    val header: TemplatePartModel?
        get() = headerProperty.get()

    override var parts: List<TemplatePart>
        get() = partsProperty.get()
        set(value) {
            // A copy, so that assigning the list to itself does not clear it.
            partsProperty.setAll(ArrayList(value))
        }

    init {
        // Registration in field declaration order.
        fields.model(headerWrapper, "header", ::TemplatePartModel)
        fields.modelList(partList, "parts")
        // An invalidation listener: a change listener would miss the exchange against an equal object.
        addListener(InvalidationListener { fields.rebind(get()) })
        fields.rebind(get())
    }

    /** Reads the whole tree again after it was written past this model and reports once on this model. */
    fun refresh() {
        fields.refresh()
    }
}
