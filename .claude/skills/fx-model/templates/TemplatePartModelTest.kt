package org.pcsoft.app.hocal.fx.model.template

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.fx.model.ChangeRecorder
import org.pcsoft.app.hocal.model.template.TemplatePart
import java.util.UUID

/**
 * Tests of [TemplatePartModel], watched the way a view and the parent model watch it. A model wraps one
 * object for good, so there is no test of an exchange here; that belongs to the holder.
 */
class TemplatePartModelTest {

    private val pojo = part()
    private val model = TemplatePartModel(pojo)
    private val recorder = ChangeRecorder()
    private var parentEvents = 0

    /** Sets up the parent stand-in and the bindings of a view. */
    @BeforeEach
    fun setUp() {
        model.addListener { _ -> parentEvents++ }
        // A model is no observable value, so the recorder is told which plain object to show.
        recorder.watch("part", model) { pojo }
        recorder.watch("id", model.idProperty)
        recorder.watch("name", model.nameProperty)
        recorder.watch("count", model.countProperty)
        recorder.watch("active", model.activeProperty)
        recorder.watch("tags", model.tagsProperty)
        recorder.watch("parts", model.partsProperty)
        parentEvents = 0
    }

    /**
     * Use case: every plain field is read and written through property and binding and reaches the parent.
     */
    @Test
    fun `plain fields are written through property and binding`() {
        val root = ChangeRecorder().also { it.watch("part", model) { pojo } }

        root.assertField(model.idProperty, { pojo.id }, uuid(2), uuid(3))
        root.assertField(model.nameProperty, { pojo.name }, "First", "Second")
        root.assertField(model.countProperty, { pojo.count }, 5, 6)
        root.assertField(model.activeProperty, { pojo.active }, true, false)

        assertEquals(12, parentEvents)
    }

    /**
     * Use case: entries added through the lists land in the lists of the object itself, each nested part
     * gets a model of its own, and a change inside such a model reaches the parent.
     */
    @Test
    fun `lists are written into the lists of the object`() {
        val tags = pojo.tags
        val parts = pojo.parts

        model.tagsProperty.add("Portrait")
        model.partsProperty.add(TemplatePart(uuid(4), "Child"))
        model.partModels[0].name = "Renamed"
        model.parts = model.parts

        assertSame(tags, pojo.tags)
        assertSame(parts, pojo.parts)
        assertEquals(listOf("Portrait"), tags)
        assertEquals("Renamed", parts.single().name)
        assertEquals(3, parentEvents)
    }

    /**
     * Use case: an entry added gets a model, one removed loses it, the models of the others stay, and an
     * entry replaced by another object gets a new model.
     */
    @Test
    fun `entry models follow the entries`() {
        model.partsProperty.add(TemplatePart(uuid(4), "First"))
        model.partsProperty.add(TemplatePart(uuid(5), "Second"))
        val first = model.partModels[0]
        val second = model.partModels[1]

        model.partsProperty.removeAt(0)
        assertSame(second, model.partModels.single())

        model.partsProperty[0] = TemplatePart(uuid(6), "Replacement")
        assertNotSame(second, model.partModels.single())
        assertSame(pojo.parts.single(), model.partModels.single().pojo)
        assertEquals("First", first.name)
    }

    /**
     * Use case: writes made on the object itself are shown after refreshing, which reports once.
     */
    @Test
    fun `refresh shows writes made on the object`() {
        pojo.apply {
            id = uuid(5)
            name = "Past"
            count = 7
            active = true
            tags.add("Portrait")
            parts.add(TemplatePart(uuid(6), "Child"))
        }
        recorder.reset()

        model.refresh()

        recorder.assertAllFired()
        assertEquals("Past", model.name)
        assertEquals(1, model.partModels.size)
        assertEquals(1, parentEvents)
    }

    private fun part() = TemplatePart(uuid(1), "Initial")

    private fun uuid(number: Int) = UUID(0L, number.toLong())
}
