/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026-2027.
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
import javafx.scene.control.ContentDisplay
import javafx.scene.control.OverrunStyle
import javafx.geometry.Pos
import javafx.stage.Stage
import javafx.scene.effect.DropShadow
import javafx.scene.paint.Color
import javafx.scene.text.Text
import javafx.scene.layout.BackgroundFill
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.LONG_NAME
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.icon
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.nameLabel
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.thumbnail
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.project
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.medium
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.Shown
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.awaitThumbnails
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onFx
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onImported
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.picture
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.pictureBytes
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.shown
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.api.FxRobot
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.nio.file.Files
import java.util.concurrent.TimeUnit

/**
 * Integration test of the gallery item: shown in a real stage on the headless toolkit, checked on the real label
 * and the real thumbnail inside.
 */
@ExtendWith(ApplicationExtension::class)
class GalleryItemIT {

    private lateinit var item: GalleryItem
    private lateinit var project: ProjectProperty
    private lateinit var media: List<ProjectMediaModel>

    /**
     * Shows an item of the size of a tile, bound to the first of four media: an image, a video, a medium without
     * history and an image with a very long name.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        project = project(
            listOf(medium(1, "Picture", "png"), medium(2, "Video", "mp4"), medium(3, "Empty"), medium(4, LONG_NAME, "png")),
        )
        media = project.mediaModels
        item = GalleryItem()
        item.mediaProperty.set(media[0])
        // The size of a tile is set like the gallery does it. A group never resizes its child, so the item keeps it
        // even though the test framework reuses one stage whose size another test may have changed.
        item.setPrefSize(132.0, 142.0)
        item.setMinSize(132.0, 142.0)
        item.setMaxSize(132.0, 142.0)
        stage.scene = Scene(javafx.scene.Group(item), 132.0, 142.0)
        stage.show()
    }

    /**
     * Use case: the tile casts a black shadow of at most five pixels without an offset, which the gallery leaves
     * room for between the tiles.
     */
    @Test
    fun tileCastsABlackShadow() {
        val shadow = item.effect as DropShadow

        assertEquals(Color.BLACK, shadow.color)
        assertTrue(shadow.radius <= 5.0)
        assertEquals(0.0, shadow.offsetX)
        assertEquals(0.0, shadow.offsetY)
    }

    /**
     * Use case: the name lies over the picture, so its area is black at half opacity and its text is white, which
     * reads on every picture in the light and in the dark scheme.
     */
    @Test
    fun nameHasAHalfTransparentBlackBackgroundAndWhiteText() {
        fx { item.applyCss() }
        val label = nameLabel(item)

        assertEquals(Color.WHITE, label.textFill)
        val fill: BackgroundFill = label.background.fills.single()
        assertEquals(Color(0.0, 0.0, 0.0, 0.5), fill.fill)
    }

    /**
     * Use case: the mouse moves over the tile. It grows around its center to the hover factor and is drawn above its
     * neighbours without leaving its place; when the mouse leaves it shrinks back to its size and its place in the
     * drawing order.
     *
     * @param robot the robot that moves the mouse
     */
    @Test
    fun tileGrowsWhileTheMouseIsOverIt(robot: FxRobot) {
        robot.moveTo(item)
        WaitForAsyncUtils.sleep(500, TimeUnit.MILLISECONDS)
        WaitForAsyncUtils.waitForFxEvents()

        assertEquals(1.25, item.scaleX, 0.001)
        assertEquals(1.25, item.scaleY, 0.001)
        assertEquals(-1.0, item.viewOrder)
        assertEquals(132.0, item.width, 0.5)
        assertEquals(142.0, item.height, 0.5)

        robot.moveBy(300.0, 0.0)
        WaitForAsyncUtils.sleep(500, TimeUnit.MILLISECONDS)
        WaitForAsyncUtils.waitForFxEvents()

        assertEquals(1.0, item.scaleX, 0.001)
        assertEquals(1.0, item.scaleY, 0.001)
        assertEquals(0.0, item.viewOrder)
    }

    /**
     * Use case: the hover zoom is written from outside. The tile grows by that factor the next time the mouse is over
     * it and keeps its layout size.
     *
     * @param robot the robot that moves the mouse
     */
    @Test
    fun tileGrowsByTheGivenHoverZoom(robot: FxRobot) {
        fx { item.hoverZoomProperty.set(1.5) }

        robot.moveTo(item)
        WaitForAsyncUtils.sleep(500, TimeUnit.MILLISECONDS)
        WaitForAsyncUtils.waitForFxEvents()

        assertEquals(1.5, item.scaleX, 0.001)
        assertEquals(1.5, item.scaleY, 0.001)
        assertEquals(132.0, item.width, 0.5)

        robot.moveBy(300.0, 0.0)
        WaitForAsyncUtils.sleep(500, TimeUnit.MILLISECONDS)
        WaitForAsyncUtils.waitForFxEvents()
        assertEquals(1.0, item.scaleX, 0.001)
    }

    /**
     * Use case: a tile is not selected at first; written from outside, the selection shows a frame over the tile, and it
     * disappears when the selection is taken back.
     */
    @Test
    fun selectionShowsAFrame() {
        val frame = item.lookup("#rgnSelection")
        assertFalse(item.selectedProperty.get())
        assertFalse(frame.isVisible)

        fx { item.selectedProperty.set(true) }
        assertTrue(frame.isVisible)

        fx { item.selectedProperty.set(false) }
        assertFalse(frame.isVisible)
    }

    /**
     * Use case: a tile without a medium shows no name.
     */
    @Test
    fun noMediumHasNoName() {
        lateinit var empty: GalleryItem
        fx { empty = GalleryItem() }
        assertNull(nameLabel(empty).text)
    }

    /**
     * Use case: the item shows the name of the medium as stored, without any handling of an extension.
     */
    @Test
    fun nameIsShown() {
        assertEquals("Picture", nameLabel(item).text)
    }

    /**
     * Use case: a rename through the model and a rename on the plain object followed by `refresh()` reach
     * the label.
     */
    @Test
    fun renameFollowsModel() {
        fx { media[0].name = "Renamed" }
        assertEquals("Renamed", nameLabel(item).text)
        fx {
            project.pojoOf(media[0])!!.name = "Past model"
            media[0].refresh()
        }
        assertEquals("Past model", nameLabel(item).text)
    }

    /**
     * Use case: the item is rebound to another medium; label and thumbnail show the new one, and a rename of the old
     * one is ignored. `null` clears the name and hides the thumbnail.
     */
    @Test
    fun exchangeAndClear() {
        val thumbnailNode = thumbnail(item)
        fx { item.mediaProperty.set(media[1]) }
        assertEquals("Video", nameLabel(item).text)
        assertEquals("media-video", icon(item))
        assertSame(thumbnailNode, thumbnail(item))
        fx { media[0].name = "Ignored" }
        assertEquals("Video", nameLabel(item).text)
        fx { item.mediaProperty.set(null) }
        assertNull(nameLabel(item).text)
        assertFalse(thumbnail(item).isVisible)
    }

    /**
     * Use case: without a thumbnail the icon matches the type of the medium: an image shows the image icon, a video the
     * video icon and a medium without history the fallback icon.
     */
    @Test
    fun iconMatchesType() {
        assertEquals("media-image", icon(item))
        fx { item.mediaProperty.set(media[1]) }
        assertEquals("media-video", icon(item))
        fx { item.mediaProperty.set(media[2]) }
        assertEquals("media-unsupported", icon(item))
    }

    /**
     * Use case: the name label sits at the bottom of the item, is left aligned, spans the item width, does not wrap
     * and is truncated with an ellipsis; a very long name does not grow the item.
     */
    @Test
    fun nameIsBottomLeftAndTruncated() {
        fx { item.mediaProperty.set(media[3]) }
        fx { item.applyCss(); item.layout() }
        val label = nameLabel(item)
        assertEquals(Pos.CENTER_LEFT, label.alignment)
        assertEquals(OverrunStyle.ELLIPSIS, label.textOverrun)
        assertFalse(label.isWrapText)
        assertEquals(ContentDisplay.LEFT, label.contentDisplay)
        val bounds = label.localToScene(label.boundsInLocal)
        assertEquals(0.0, bounds.minX, 0.5)
        assertEquals(132.0, bounds.width, 0.5)
        assertEquals(142.0, bounds.maxY, 0.5)
        assertEquals(132.0, item.width, 0.5)
        assertEquals(142.0, item.height, 0.5)
    }

    /**
     * Use case: a name that does not fit into the bar of the item is cut letter by letter and ends with three dots:
     * the shown text is the start of the name plus "...", it fits into the bar, and two more letters would not; white space
     * in front of the dots is dropped. The label keeps a few pixels in reserve, how many depends on the font of the machine,
     * so one more letter may still fit.
     */
    @Test
    fun longNameIsCutLetterExactWithThreeDots() {
        fx { item.mediaProperty.set(media[3]) }
        fx { item.applyCss(); item.layout() }
        val label = nameLabel(item)
        val shown = label.lookup(".text") as Text
        fun widthOf(text: String): Double = Text(text).also { it.font = shown.font }.layoutBounds.width

        val text = shown.text
        assertTrue(text.endsWith("..."), text)
        val start = text.removeSuffix("...")
        assertTrue(LONG_NAME.startsWith(start), text)
        val available = label.width - label.padding.left - label.padding.right
        assertTrue(widthOf(text) <= available + 0.5, "$text is wider than $available")
        // The label drops white space in front of the dots, so the letters are counted from the next one on. A cut between
        // words would leave room for far more than one of them.
        val skipped = LONG_NAME.substring(start.length).takeWhile { it == ' ' }.length
        val longer = LONG_NAME.substring(0, start.length + skipped + 2) + "..."
        assertTrue(widthOf(longer) > available, "Two more letters fit: $text, $longer is ${widthOf(longer)} of $available")
    }

    /**
     * Use case: the thumbnail fills the whole item, its icon lies within the item and is centered, and the name label
     * is laid over its lower part, drawn after the thumbnail.
     */
    @Test
    fun thumbnailFillsItemUnderName() {
        fx { item.applyCss(); item.layout() }
        val area = thumbnail(item).localToScene(thumbnail(item).boundsInLocal)
        assertEquals(0.0, area.minX, 0.5)
        assertEquals(0.0, area.minY, 0.5)
        assertEquals(132.0, area.width, 0.5)
        assertEquals(142.0, area.height, 0.5)
        val label = nameLabel(item).localToScene(nameLabel(item).boundsInLocal)
        assertTrue(label.minX >= area.minX - 0.5 && label.maxX <= area.maxX + 0.5)
        assertTrue(label.minY >= area.minY + area.height / 2 && label.maxY <= area.maxY + 0.5)
        val icon = item.lookup("#lblType")
        val iconBounds = icon.localToScene(icon.boundsInLocal)
        assertTrue(iconBounds.width > 0.0 && iconBounds.height > 0.0)
        assertTrue(iconBounds.minX >= -0.5 && iconBounds.maxX <= 132.5 && iconBounds.minY >= -0.5 && iconBounds.maxY <= 142.5)
        assertEquals(66.0, (iconBounds.minX + iconBounds.maxX) / 2, 1.5)
        assertEquals(71.0, (iconBounds.minY + iconBounds.maxY) / 2, 1.5)
        assertTrue(item.children.indexOf(nameLabel(item)) > item.children.indexOf(thumbnail(item)))
    }

    /** Leaves an empty project behind, because the manager is a singleton. */
    @AfterEach
    fun resetProject() {
        fx { ProjectManager.reset() }
    }

    /**
     * Use case: the tile shows the thumbnail of the current version of its medium. After an edit it follows to the new
     * version, with the indicator while the new thumbnail is being created.
     */
    @Test
    fun showsTheThumbnailOfTheCurrentVersion() {
        val directory = Files.createTempDirectory("hocal-gallery-item-it")
        try {
            val medium = onImported(picture(directory, "picture.png")) {
                ProjectManager.projectProperty.mediaModels.last().also { item.mediaProperty.set(it) }
            }
            awaitThumbnails()
            assertEquals(Shown(null, picture = true, indicator = false), onFx { shown(item) })

            val edited = onFx {
                ProjectManager.addHistoryEntry(medium, "", pictureBytes(), FilterEntryData(NegativeFilterSettings))
                shown(item)
            }
            awaitThumbnails()

            assertEquals(Shown("media-image", picture = false, indicator = true), edited)
            assertEquals(Shown(null, picture = true, indicator = false), onFx { shown(item) })
        } finally {
            directory.toFile().deleteRecursively()
        }
    }
}
