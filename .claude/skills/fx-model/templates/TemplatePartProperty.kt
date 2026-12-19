package org.pcsoft.app.hocal.fx.model.template

import javafx.beans.InvalidationListener
import javafx.beans.property.BooleanProperty
import javafx.beans.property.IntegerProperty
import javafx.beans.property.ListProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.beans.property.SimpleListProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.collections.ObservableList
import org.pcsoft.app.hocal.fx.model.internal.BeanFields
import org.pcsoft.app.hocal.fx.model.internal.ModelList
import org.pcsoft.app.hocal.fx.model.project.ProjectPartProperty
import org.pcsoft.app.hocal.model.template.TemplatePart
import java.util.UUID

/** The property model of a [TemplatePart]. Only this module creates it. */
class TemplatePartProperty internal constructor() :
    ProjectPartProperty<TemplatePart>(), TemplateContainerProperty {

    private val fields = BeanFields<TemplatePart> { fireValueChangedEvent() }

    /** Property of [TemplatePart.id]. */
    val idProperty: ObjectProperty<UUID?> = SimpleObjectProperty()

    /** Property of [TemplatePart.name]. */
    val nameProperty: StringProperty = SimpleStringProperty()

    /** Property of [TemplatePart.count]. */
    val countProperty: IntegerProperty = SimpleIntegerProperty()

    /** Property of [TemplatePart.active]. */
    val activeProperty: BooleanProperty = SimpleBooleanProperty()

    /** Property of [TemplatePart.tags]; a view onto the list of the wrapped object. */
    val tagsProperty: ListProperty<String> = SimpleListProperty()

    override val partsProperty: ListProperty<TemplatePart> = SimpleListProperty()

    private val partList = ModelList(partsProperty, ::TemplatePartProperty)

    override val partModels: ObservableList<TemplatePartProperty> = partList.models

    /** Value of [idProperty]. */
    var id: UUID?
        get() = idProperty.get()
        set(value) = idProperty.set(value)

    /** Value of [nameProperty]. The JVM name differs, because `getName` is the name of the property itself. */
    var name: String?
        @JvmName("getPartName") get() = nameProperty.get()
        @JvmName("setPartName") set(value) = nameProperty.set(value)

    /** Value of [countProperty]. */
    var count: Int
        get() = countProperty.get()
        set(value) = countProperty.set(value)

    /** Value of [activeProperty]. */
    var active: Boolean
        get() = activeProperty.get()
        set(value) = activeProperty.set(value)

    /** Value of [tagsProperty]. */
    var tags: List<String>
        get() = tagsProperty.get()
        set(value) {
            tagsProperty.setAll(ArrayList(value))
        }

    override var parts: List<TemplatePart>
        get() = partsProperty.get()
        set(value) {
            partsProperty.setAll(ArrayList(value))
        }

    init {
        fields.reference(idProperty, "id")
        fields.string(nameProperty, "name")
        fields.integer(countProperty, "count")
        fields.boolean(activeProperty, "active")
        fields.list(tagsProperty, "tags")
        fields.modelList(partList, "parts")
        addListener(InvalidationListener { fields.rebind(get()) })
        fields.rebind(get())
    }

    override fun refresh() = fields.refresh()
}
