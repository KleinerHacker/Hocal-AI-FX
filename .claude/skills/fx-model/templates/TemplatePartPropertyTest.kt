package org.pcsoft.app.hocal.fx.model.template

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.fx.model.ChangeRecorder
import org.pcsoft.app.hocal.model.template.TemplatePart
import java.util.UUID

/**
 * Tests of [TemplatePartProperty], watched the way a view and the parent model watch it.
 */
class TemplatePartPropertyTest {

    /** Stands for the object carrying the part. */
    private class Holder(var part: TemplatePart?)

    private val holder = Holder(part())
    private val property = TemplatePartProperty()
    private val recorder = ChangeRecorder()
    private var parentEvents = 0

    /** Sets up the parent stand-in and the bindings of a view. */
    @BeforeEach
    fun setUp() {
        property.addListener { _ -> parentEvents++ }
        property.addListener { _, _, value -> holder.part = value }
        property.set(holder.part)
        recorder.watch("part", property)
        recorder.watch("id", property.idProperty)
        recorder.watch("name", property.nameProperty)
        recorder.watch("count", property.countProperty)
        recorder.watch("active", property.activeProperty)
        recorder.watch("tags", property.tagsProperty)
        recorder.watch("parts", property.partsProperty)
        parentEvents = 0
    }

    /**
     * Use case: every plain field is read and written through property and binding and reaches the parent.
     */
    @Test
    fun `plain fields are written through property and binding`() {
        val pojo = holder.part!!
        val root = ChangeRecorder().also { it.watch("part", property) }

        root.assertField(property.idProperty, { pojo.id }, uuid(2), uuid(3))
        root.assertField(property.nameProperty, { pojo.name }, "First", "Second")
        root.assertField(property.countProperty, { pojo.count }, 5, 6)
        root.assertField(property.activeProperty, { pojo.active }, true, false)

        assertEquals(12, parentEvents)
    }

    /**
     * Use case: entries added through the lists land in the lists of the object itself, each nested part
     * gets a model of its own, and a change inside such a model reaches the parent.
     */
    @Test
    fun `lists are written into the lists of the object`() {
        val pojo = holder.part!!
        val tags = pojo.tags
        val parts = pojo.parts

        property.tagsProperty.add("Portrait")
        property.partsProperty.add(TemplatePart(uuid(4), "Child"))
        property.partModels[0].name = "Renamed"
        property.parts = property.parts

        assertSame(tags, pojo.tags)
        assertSame(parts, pojo.parts)
        assertEquals(listOf("Portrait"), tags)
        assertEquals("Renamed", parts.single().name)
        assertEquals(3, parentEvents)
    }

    /**
     * Use case: writes made on the object itself are shown after refreshing, which reports once.
     */
    @Test
    fun `refresh shows writes made on the object`() {
        holder.part!!.apply {
            id = uuid(5)
            name = "Past"
            count = 7
            active = true
            tags.add("Portrait")
            parts.add(TemplatePart(uuid(6), "Child"))
        }
        recorder.reset()

        property.refresh()

        recorder.assertAllFired()
        assertEquals("Past", property.name)
        assertEquals(1, property.partModels.size)
        assertEquals(1, parentEvents)
    }

    /**
     * Use case: another object updates every field and reports once to the parent.
     */
    @Test
    fun `exchange updates all fields`() {
        val other = TemplatePart(
            uuid(7), "Other", 3, true, mutableListOf("Landscape"), mutableListOf(TemplatePart(uuid(8), "Child"))
        )
        recorder.reset()

        property.set(other)

        recorder.assertAllFired()
        assertSame(other, holder.part)
        assertEquals("Other", property.name)
        assertEquals(1, parentEvents)
    }

    /**
     * Use case: an equal object keeps the fields quiet, later writes reach the new object only.
     */
    @Test
    fun `exchange with equal values keeps the fields quiet`() {
        val former = holder.part!!
        val equal = part()
        recorder.reset()

        property.set(equal)

        recorder.assertNoneFired()
        property.name = "New"
        assertEquals("New", equal.name)
        assertEquals("Initial", former.name)
    }

    private fun part() = TemplatePart(uuid(1), "Initial")

    private fun uuid(number: Int) = UUID(0L, number.toLong())
}
