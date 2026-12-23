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

import javafx.geometry.Orientation
import javafx.scene.Scene
import javafx.scene.control.Label
import javafx.scene.control.ScrollBar
import javafx.scene.control.ScrollPane
import javafx.scene.layout.FlowPane
import javafx.scene.layout.StackPane
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.LONG_NAME
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.folder
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.icon
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.nameLabel
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.preview
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.project
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.medium
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.ResourceBundle

/**
 * Integration test of the gallery: shown in a real stage on the headless toolkit, checked on the real scroll pane,
 * its flow pane and the gallery items inside it.
 */
@ExtendWith(ApplicationExtension::class)
class GalleryIT {

    private lateinit var stage: Stage
    private lateinit var holder: StackPane
    private lateinit var component: Gallery
    private lateinit var sample: ProjectProperty

    /**
     * Shows the gallery bound to the project root with an image, a video, a medium without history and an image with
     * a very long name. Folder A holds one medium and a sub folder with one more, folder B two media, folder C none.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        this.stage = stage
        sample = project(
            listOf(medium(1, "Picture", "png"), medium(2, "Video", "mp4"), medium(3, "Empty"), medium(4, LONG_NAME, "png")),
            listOf(
                folder(10, "Folder A", listOf(medium(11, "A One", "png")), listOf(folder(12, "Nested", listOf(medium(13, "Deep", "png"))))),
                folder(20, "Folder B", listOf(medium(21, "B One", "png"), medium(22, "B Two", "mp4"))),
                folder(30, "Folder C"),
            ),
        )
        component = Gallery()
        component.folderProperty().set(sample)
        holder = StackPane(component)
        stage.scene = Scene(holder, 700.0, 450.0)
        stage.show()
    }

    private fun flow(): FlowPane = component.lookup("#flwMedia") as FlowPane

    private fun scroll(): ScrollPane = component.lookup("#scrMedia") as ScrollPane

    private fun hint(): Label = component.lookup("#lblEmpty") as Label

    private fun tiles(): List<GalleryItem> = flow().children.filterIsInstance<GalleryItem>()

    private fun tile(model: ProjectMediaModel): GalleryItem = tiles().first { it.mediaProperty().get() === model }

    private fun names(): List<String?> = tiles().map { nameLabel(it).text }

    private fun layoutPass() = fx {
        repeat(2) {
            component.applyCss()
            component.layout()
        }
    }

    private fun addMedia(count: Int) = fx {
        val start = sample.media.size
        sample.media = sample.media + (0 until count).map { medium(100L + start + it, "Added ${start + it}", "png") }
    }

    private fun bar(orientation: Orientation): ScrollBar =
        scroll().lookupAll(".scroll-bar").filterIsInstance<ScrollBar>().first { it.orientation == orientation }

    private fun assertTiles(container: ProjectContainerModel) {
        assertEquals(container.mediaModels.size, tiles().size)
        container.mediaModels.forEachIndexed { i, model -> assertSame(model, tiles()[i].mediaProperty().get()) }
        assertEquals(container.mediaModels.map { it.name }, names())
    }

    /**
     * Use case: the bound project root shows its media directly, one tile each in the order of the model; media of
     * folders do not appear and the hint is hidden.
     */
    @Test
    fun rootShowsDirectMediaOnly() {
        assertTiles(sample)
        assertEquals(4, tiles().size)
        assertFalse(hint().isVisible)
        assertTrue(scroll().isVisible)
    }

    /**
     * Use case: a folder shows only its own media, not those of its sub folder.
     */
    @Test
    fun folderShowsOwnMediaOnly() {
        fx { component.folderProperty().set(sample.folderModels[0]) }
        assertTiles(sample.folderModels[0])
        assertEquals(listOf("A One"), names())
    }

    /**
     * Use case: adding, removing, renaming, replacing and reordering media through the model; the remaining
     * tiles keep their very own gallery item.
     */
    @Test
    fun modelChangesReachTiles() {
        val untouched = sample.mediaModels[1]
        val untouchedTile = tile(untouched)
        fx { sample.media = sample.media + medium(5, "Added", "png") }
        assertTiles(sample)
        fx { sample.mediaModels[0].name = "Renamed" }
        assertEquals("Renamed", nameLabel(tile(sample.mediaModels[0])).text)
        fx { sample.media = sample.media.filterIndexed { i, _ -> i != 0 } }
        assertTiles(sample)
        fx { sample.media = sample.media.dropLast(1) + medium(6, "Replacement", "mp4") }
        assertTiles(sample)
        fx { sample.media = sample.media.reversed() }
        assertTiles(sample)
        assertSame(untouchedTile, tile(untouched))
        assertEquals("Video", nameLabel(untouchedTile).text)
        assertEquals("media-unsupported", icon(untouchedTile))
    }

    /**
     * Use case: a removed medium gives up its tile: the item is released and a medium added later gets another one.
     */
    @Test
    fun removedMediumReleasesItsTile() {
        val removed = sample.mediaModels[0]
        val removedTile = tile(removed)
        fx { sample.media = sample.media.drop(1) }
        assertTiles(sample)
        assertEquals(null, removedTile.mediaProperty().get())
        assertTrue(removedTile !in tiles())
    }

    /**
     * Use case: a write on the plain object past the model followed by `refresh()` adds a tile and renames
     * another.
     */
    @Test
    fun writeBesideModelReachesTiles() {
        fx {
            sample.get()!!.media.add(medium(5, "Past model", "png"))
            sample.get()!!.media[0].name = "Changed past model"
            sample.refresh()
        }
        assertTiles(sample)
        assertEquals("Changed past model", nameLabel(tile(sample.mediaModels[0])).text)
    }

    /**
     * Use case: the bound container is exchanged; the tiles of the new one are shown and changes of the old one are
     * not followed.
     */
    @Test
    fun exchangedContainerShowsNewMedia() {
        val folderB = sample.folderModels[1]
        fx { component.folderProperty().set(folderB) }
        assertTiles(folderB)
        fx { sample.media = sample.media + medium(5, "Added", "png") }
        assertTiles(folderB)
        fx { folderB.media = folderB.media + medium(23, "B Three", "png") }
        assertTiles(folderB)
        assertEquals(3, tiles().size)
    }

    /**
     * Use case: an empty container and no container show the hint text instead of the scroll pane; media coming
     * later show the tiles again.
     */
    @Test
    fun emptyAndNullShowHint() {
        val expected = ResourceBundle.getBundle("messages/bundle").getString("component.gallery.empty")
        val empty = sample.folderModels[2]
        fx { component.folderProperty().set(empty) }
        assertTrue(hint().isVisible)
        assertEquals(expected, hint().text)
        assertFalse(scroll().isVisible)
        assertFalse(scroll().isManaged)
        fx { empty.media = listOf(medium(31, "First", "png")) }
        assertFalse(hint().isVisible)
        assertTrue(scroll().isVisible)
        assertTiles(empty)
        fx { component.folderProperty().set(null) }
        assertTrue(hint().isVisible)
        assertEquals(expected, hint().text)
        assertTrue(tiles().isEmpty())
    }

    /**
     * Use case: a tile shows the preview matching the medium: png the image icon, other types and a medium without
     * history the fallback icon.
     */
    @Test
    fun tilesShowMatchingPreview() {
        val models = sample.mediaModels
        assertEquals("media-image", icon(tile(models[0])))
        assertEquals("media-unsupported", icon(tile(models[1])))
        assertEquals("media-unsupported", icon(tile(models[2])))
        assertEquals("media-image", icon(tile(models[3])))
    }

    /**
     * Use case: all tiles have exactly the same size for every medium (image, other type, no history, long name);
     * the long name is truncated, and the preview of each tile has a size greater than zero and lies within the
     * tile under the name label laid over its lower edge.
     */
    @Test
    fun allTilesHaveSameSizeAndVisiblePreview() {
        layoutPass()
        assertEquals(4, tiles().size)
        for (item in tiles()) {
            assertEquals(132.0, item.width, 0.5)
            assertEquals(142.0, item.height, 0.5)
            val area = item.sceneToLocal(preview(item).localToScene(preview(item).boundsInLocal))
            val name = item.sceneToLocal(nameLabel(item).localToScene(nameLabel(item).boundsInLocal))
            assertTrue(area.width > 0.0 && area.height > 0.0)
            assertEquals(132.0, area.width, 0.5)
            assertEquals(142.0, area.height, 0.5)
            assertTrue(name.minY >= area.minY + area.height / 2 && name.maxY <= area.maxY + 0.5)
            assertTrue(name.width <= 132.5)
        }
    }

    /**
     * Use case: the tiles wrap line by line: in a narrow stage with several media they lie in several rows with
     * rising x positions inside a row; widening the stage puts more tiles into one row.
     */
    @Test
    fun tilesFlowIntoRows() {
        addMedia(3)
        fx { stage.width = 330.0 }
        layoutPass()
        val narrow = tiles().groupBy { it.layoutY }
        assertTrue(narrow.size > 1)
        for (row in narrow.values) {
            assertEquals(row.map { it.layoutX }.sorted(), row.map { it.layoutX })
        }
        fx { stage.width = 1000.0 }
        layoutPass()
        val wide = tiles().groupBy { it.layoutY }
        assertTrue(wide.size < narrow.size)
    }

    /**
     * Use case: the tiles do not touch: a tile and its shadow of five pixels have five pixels of air to the next
     * tile, so the gap is ten pixels in both directions, and the padding leaves room for the shadow and for the
     * tile growing under the mouse at the edge of the gallery.
     */
    @Test
    fun tilesKeepTheirDistanceForTheShadow() {
        addMedia(3)
        // Wide enough for two tiles, the gap, the padding of both sides and a vertical scroll bar.
        fx { stage.width = 500.0 }
        layoutPass()
        val row = tiles().groupBy { it.layoutY }.values.first { it.size > 1 }

        assertEquals(10.0, flow().hgap)
        assertEquals(10.0, flow().vgap)
        assertEquals(javafx.geometry.Insets(23.0), flow().padding)
        assertEquals(132.0 + 10.0, row[1].layoutX - row[0].layoutX, 0.5)
    }

    /**
     * Use case: the scroll pane never shows a horizontal bar and the content never gets wider than the viewport; the
     * vertical bar shows only when the content is taller than the viewport.
     */
    @Test
    fun scrollsOnlyVertically() {
        layoutPass()
        assertEquals(ScrollPane.ScrollBarPolicy.NEVER, scroll().hbarPolicy)
        assertFalse(bar(Orientation.VERTICAL).isVisible)
        assertFalse(bar(Orientation.HORIZONTAL).isVisible)
        fx { stage.height = 300.0 }
        addMedia(30)
        layoutPass()
        assertTrue(bar(Orientation.VERTICAL).isVisible)
        assertFalse(bar(Orientation.HORIZONTAL).isVisible)
        assertTrue(flow().width <= scroll().viewportBounds.width + 0.5)
    }

    private fun assertOffScreenIsIgnored(leave: () -> Unit, back: () -> Unit) {
        fx(leave)
        fx { sample.media = sample.media + medium(5, "Off screen", "png") }
        assertEquals(4, tiles().size)
        fx(back)
        assertEquals(5, tiles().size)
        fx { sample.media = sample.media + medium(6, "On screen", "png") }
        assertEquals(6, tiles().size)
        assertTiles(sample)
    }

    /**
     * Use case: the gallery is set invisible; changes are not followed, and showing it again re-syncs and restores
     * the registration.
     */
    @Test
    fun invisibleGalleryIgnoresChanges() {
        assertOffScreenIsIgnored({ component.isVisible = false }, { component.isVisible = true })
    }

    /**
     * Use case: the gallery is removed from the scene; changes are not followed, and adding it again re-syncs and
     * restores the registration.
     */
    @Test
    fun removedGalleryIgnoresChanges() {
        assertOffScreenIsIgnored({ holder.children.remove(component) }, { holder.children.add(component) })
    }

    /**
     * Use case: the window is hidden; changes are not followed, and showing it again re-syncs and restores the
     * registration.
     */
    @Test
    fun hiddenWindowIgnoresChanges() {
        assertOffScreenIsIgnored({ stage.hide() }, { stage.show() })
    }
}
