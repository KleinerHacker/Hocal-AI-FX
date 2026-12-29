/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
 * This work is licensed under the Apache License, Version 2.0.
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at:
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, this software is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and limitations.
 */

package org.pcsoft.app.hocal.app.ui.component

import javafx.scene.Scene
import javafx.scene.control.Label
import javafx.scene.control.Tooltip
import javafx.scene.image.ImageView
import javafx.scene.layout.StackPane
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.TOOLTIP_KEY
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.TextMediaPreviewProvider
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.edit
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.entry
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.medium
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.project
import org.pcsoft.app.hocal.app.ui.component.provider.preview.MediaPreviewProvider
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.ResourceBundle

/**
 * Integration test of the media preview: the component is shown in a real stage on the headless toolkit and the
 * checks are made on the real node it shows.
 */
@ExtendWith(ApplicationExtension::class)
class MediaPreviewIT {

    private lateinit var stage: Stage
    private lateinit var holder: StackPane
    private lateinit var component: MediaPreview
    private lateinit var project: ProjectProperty
    private lateinit var media: List<ProjectMediaModel>

    /**
     * Shows the component, bound to the first of three media: an image, a video and a medium without history.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        this.stage = stage
        project = project(medium(1, "Picture", "png"), medium(2, "Video", "mp4"), medium(3, "Empty"))
        media = project.mediaModels
        component = MediaPreview()
        component.mediaProperty.set(media[0])
        holder = StackPane(component)
        stage.scene = Scene(holder, 200.0, 200.0)
        stage.show()
    }

    private fun icon(): Any? = (component.center as? ImageView)?.userData

    /**
     * Use case: a medium with an image extension shows the image icon.
     */
    @Test
    fun imageShowsImageIcon() {
        assertEquals("media-image", icon())
    }

    /**
     * Use case: a medium of an unknown type and a medium without history show the fallback icon with the tooltip
     * "content cannot be displayed".
     */
    @Test
    fun otherMediaShowFallbackWithTooltip() {
        val expected = ResourceBundle.getBundle("messages/bundle").getString("component.mediaPreview.unsupported")
        for (index in listOf(1, 2)) {
            fx { component.mediaProperty.set(media[index]) }
            assertEquals("media-unsupported", icon())
            assertEquals(expected, (component.center!!.properties[TOOLTIP_KEY] as Tooltip).text)
        }
    }

    private fun iconOf(vararg extensions: String): Any? {
        val model = project(medium(10, "Sample", *extensions)).mediaModels[0]
        fx { component.mediaProperty.set(model) }
        return icon()
    }

    /**
     * Use case: the extensions "png" and "jpg", and "PNG" in capitals, belong to the image provider; an unknown extension,
     * an empty extension and a medium without history belong to the fallback.
     */
    @Test
    fun extensionChoosesTheProvider() {
        assertEquals("media-image", iconOf("png"))
        assertEquals("media-image", iconOf("jpg"))
        assertEquals("media-image", iconOf("PNG"))
        assertEquals("media-unsupported", iconOf("mp4"))
        assertEquals("media-unsupported", iconOf(""))
        assertEquals("media-unsupported", iconOf())
    }

    /**
     * Use case: the last history entry is the current version and decides the provider.
     */
    @Test
    fun lastHistoryEntryDecides() {
        assertEquals("media-unsupported", iconOf("png", "mp4"))
        assertEquals("media-image", iconOf("mp4", "png"))
    }

    /**
     * Use case: a change of the history in the model changes the icon: adding, replacing and removing an entry, and
     * a write on the plain object followed by `refresh()`.
     */
    @Test
    fun historyChangeChangesIcon() {
        val model = media[0]
        fx { model.history = model.history + edit(900, "mp4") }
        assertEquals("media-unsupported", icon())
        fx { model.history = listOf(entry(901, "png")) }
        assertEquals("media-image", icon())
        fx { model.history = emptyList() }
        assertEquals("media-unsupported", icon())
        fx { model.history = listOf(entry(902, "png")) }
        fx {
            project.pojoOf(model)!!.history.last().extension = "mp4"
            model.refresh()
        }
        assertEquals("media-unsupported", icon())
    }

    /**
     * Use case: a change of the medium that keeps the provider and the current version, such as a rename, keeps the
     * very same node.
     */
    @Test
    fun sameProviderAndVersionKeepNode() {
        val node = component.center
        fx { media[0].nameProperty.set("Renamed") }
        assertSame(node, component.center)
    }

    /**
     * Use case: the medium is exchanged; the preview shows the new one and ignores the old one. Setting it to
     * `null` empties the preview, and a medium is shown again afterwards.
     */
    @Test
    fun exchangedAndClearedMedium() {
        fx { component.mediaProperty.set(media[1]) }
        assertEquals("media-unsupported", icon())
        fx { media[0].history = listOf(entry(900, "mp4")) }
        assertEquals("media-unsupported", icon())
        fx { media[1].history = listOf(entry(901, "png")) }
        assertEquals("media-image", icon())
        fx { component.mediaProperty.set(null) }
        assertNull(component.center)
        fx { component.mediaProperty.set(media[0]) }
        assertEquals("media-unsupported", icon())
    }

    /**
     * Use case: a further provider handed to the constructor, put before the standard ones, shows its own node
     * without any change of the component.
     */
    @Test
    fun furtherProviderShowsOwnNode() {
        val extended = MediaPreview(listOf(TextMediaPreviewProvider()) + MediaPreviewProvider.standard())
        val text = project(medium(4, "Notes", "txt")).mediaModels[0]
        fx { extended.mediaProperty.set(text) }
        assertEquals("Sample text", (extended.center as Label).text)
        fx { extended.mediaProperty.set(media[0]) }
        assertEquals("media-image", (extended.center as ImageView).userData)
        assertNotSame(component.center, extended.center)
    }

    private fun assertOffScreenIsIgnored(leave: () -> Unit, back: () -> Unit) {
        fx(leave)
        fx { media[0].history = listOf(entry(900, "mp4")) }
        assertEquals("media-image", icon())
        fx(back)
        assertEquals("media-unsupported", icon())
        fx { media[0].history = listOf(entry(901, "png")) }
        assertEquals("media-image", icon())
    }

    /**
     * Use case: the component is set invisible; changes are not processed, and showing it again restores the
     * registration.
     */
    @Test
    fun invisibleComponentIgnoresChanges() {
        assertOffScreenIsIgnored({ component.isVisible = false }, { component.isVisible = true })
    }

    /**
     * Use case: the component is removed from the scene; changes are not processed, and adding it again restores
     * the registration.
     */
    @Test
    fun removedComponentIgnoresChanges() {
        assertOffScreenIsIgnored({ holder.children.remove(component) }, { holder.children.add(component) })
    }

    /**
     * Use case: the window is hidden; changes are not processed, and showing it again restores the registration.
     */
    @Test
    fun hiddenWindowIgnoresChanges() {
        assertOffScreenIsIgnored({ stage.hide() }, { stage.show() })
    }
}
