package org.pcsoft.app.hocal.fx.model.template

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
import org.pcsoft.app.hocal.fx.model.project.ProjectPartModel
import org.pcsoft.app.hocal.model.template.TemplatePart
import java.util.UUID

/**
 * The model of a [TemplatePart]: the fixed wrapper of one part. Only this module creates it.
 *
 * @param part the wrapped part.
 */
class TemplatePartModel internal constructor(part: TemplatePart) :
    ProjectPartModel<TemplatePart>(part), TemplateContainerModel {

    private val fields = BeanFields<TemplatePart> { fireChanged() }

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

    private val partList = ModelList(partsProperty, ::TemplatePartModel)

    override val partModels: ObservableList<TemplatePartModel> = partList.models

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
        // Registration in field declaration order, then one binding to the fixed object. No rebinding listener.
        fields.reference(idProperty, "id")
        fields.string(nameProperty, "name")
        fields.integer(countProperty, "count")
        fields.boolean(activeProperty, "active")
        fields.list(tagsProperty, "tags")
        fields.modelList(partList, "parts")
        fields.rebind(part)
    }

    override fun refresh() = fields.refresh()
}
