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

import javafx.scene.layout.HBox
import java.nio.file.Path
import java.nio.file.Files
import org.junit.jupiter.api.io.TempDir
import javafx.event.EventHandler
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.pcsoft.app.hocal.app.ui.DragSupport
import javafx.event.Event
import javafx.geometry.Orientation
import javafx.scene.Node
import javafx.scene.Scene
import javafx.scene.control.Label
import javafx.scene.control.ScrollBar
import javafx.scene.control.ScrollPane
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import javafx.scene.layout.FlowPane
import javafx.scene.layout.Region
import javafx.scene.layout.StackPane
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.HocalIcon
import org.pcsoft.app.hocal.app.ui.VideoSupport
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.LONG_NAME
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.folder
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.icon
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.nameLabel
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.thumbnail
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.project
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.medium
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.awaitThumbnails
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onFx
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onImported
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.video.VideoTools
import org.testfx.api.FxRobot
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.util.concurrent.TimeUnit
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
        component.folderProperty.set(sample)
        holder = StackPane(component)
        stage.scene = Scene(holder, 700.0, 450.0)
        stage.show()
    }

    private fun flow(): FlowPane = component.lookup("#flwMedia") as FlowPane

    private fun scroll(): ScrollPane = component.lookup("#scrMedia") as ScrollPane

    private fun hint(): Label = component.lookup("#lblEmpty") as Label

    private fun tiles(): List<GalleryItem> = flow().children.filterIsInstance<GalleryItem>()

    private fun tile(model: ProjectMediaModel): GalleryItem = tiles().first { it.mediaProperty.get() === model }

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

    // The key that selects several tiles is Ctrl, and the command key on a Mac.
    private val mac = System.getProperty("os.name").startsWith("Mac")

    private fun press(node: Node, ctrl: Boolean = false, shift: Boolean = false) = fx {
        Event.fireEvent(
            node,
            MouseEvent(
                MouseEvent.MOUSE_PRESSED, 5.0, 5.0, 5.0, 5.0, MouseButton.PRIMARY, 1, shift, ctrl && !mac, false, ctrl && mac,
                true, false, false, true, false, true, null,
            ),
        )
    }

    private fun frame(item: GalleryItem): Region = item.lookup("#rgnSelection") as Region

    private fun selected(): List<ProjectMediaModel> = component.selectedMediaProperty.toList()

    private fun framed(): List<ProjectMediaModel?> = tiles().filter { frame(it).isVisible }.map { it.mediaProperty.get() }

    private fun assertTiles(container: ProjectContainerModel) {
        assertEquals(container.mediaModels.size, tiles().size)
        container.mediaModels.forEachIndexed { i, model -> assertSame(model, tiles()[i].mediaProperty.get()) }
        assertEquals(container.mediaModels.map { it.name }, names())
    }

    private fun assertTileSizes(width: Double, height: Double) {
        layoutPass()
        tiles().forEach {
            // The layout snaps a size to whole pixels.
            assertEquals(width, it.width, 1.0)
            assertEquals(height, it.height, 1.0)
        }
    }

    /** Use case: without a scale from outside every tile has the size 132 x 142. */
    @Test
    fun tilesHaveTheirBaseSizeAtFirst() {
        assertTileSizes(132.0, 142.0)
    }

    /**
     * Use case: the tile scale is written from outside while the gallery is shown. The tiles that are on screen and the
     * ones added later get the base size times the scale.
     */
    @Test
    fun tileScaleChangesTheSizeOfShownAndNewTiles() {
        fx { component.tileScaleProperty.set(0.75) }
        assertTileSizes(99.0, 106.5)

        addMedia(1)
        assertTileSizes(99.0, 106.5)

        fx { component.tileScaleProperty.set(1.25) }
        assertTileSizes(165.0, 177.5)
    }

    /**
     * Use case: tile scale and hover zoom are given. The tile under the mouse is zoomed by the hover zoom alone on top
     * of its scaled layout size, at the smallest and at the largest scale; the zoom reaches tiles that are shown already.
     *
     * @param robot the robot that moves the mouse
     */
    @Test
    fun hoverZoomIsRelativeToTheScaledTile(robot: FxRobot) {
        listOf(0.75, 1.25).forEach { scale ->
            fx {
                component.tileScaleProperty.set(scale)
                component.hoverZoomProperty.set(1.5)
            }
            layoutPass()
            val tile = tiles()[0]

            robot.moveTo(tile)
            WaitForAsyncUtils.sleep(500, TimeUnit.MILLISECONDS)
            WaitForAsyncUtils.waitForFxEvents()

            assertEquals(1.5, tile.scaleX, 0.001)
            assertEquals(132.0 * scale, tile.width, 1.0)

            robot.moveBy(0.0, 400.0)
            WaitForAsyncUtils.sleep(500, TimeUnit.MILLISECONDS)
            WaitForAsyncUtils.waitForFxEvents()
            assertEquals(1.0, tile.scaleX, 0.001)
        }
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
        fx { component.folderProperty.set(sample.folderModels[0]) }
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
        assertEquals("media-video", icon(untouchedTile))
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
        assertEquals(null, removedTile.mediaProperty.get())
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
        fx { component.folderProperty.set(folderB) }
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
        fx { component.folderProperty.set(empty) }
        assertTrue(hint().isVisible)
        assertEquals(expected, hint().text)
        assertFalse(scroll().isVisible)
        assertFalse(scroll().isManaged)
        fx { empty.media = listOf(medium(31, "First", "png")) }
        assertFalse(hint().isVisible)
        assertTrue(scroll().isVisible)
        assertTiles(empty)
        fx { component.folderProperty.set(null) }
        assertTrue(hint().isVisible)
        assertEquals(expected, hint().text)
        assertTrue(tiles().isEmpty())
    }

    /**
     * Use case: a tile shows the preview matching the medium: png the image icon, mp4 the video icon and a medium
     * without history the fallback icon.
     */
    @Test
    fun tilesShowMatchingPreview() {
        val models = sample.mediaModels
        assertEquals("media-image", icon(tile(models[0])))
        assertEquals("media-video", icon(tile(models[1])))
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
            val area = item.sceneToLocal(thumbnail(item).localToScene(thumbnail(item).boundsInLocal))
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
     * Use case: nothing is selected at first and no tile shows a frame; a click on a tile selects it, shows its frame
     * and moves both when another tile is clicked.
     */
    @Test
    fun clickSelectsTheTileAndShowsItsFrame() {
        val models = sample.mediaModels
        assertTrue(selected().isEmpty())
        assertTrue(framed().isEmpty())

        press(tile(models[1]))
        assertEquals(listOf(models[1]), selected())
        assertEquals(listOf<ProjectMediaModel?>(models[1]), framed())
        press(tile(models[2]))
        assertEquals(listOf(models[2]), selected())
        assertEquals(listOf<ProjectMediaModel?>(models[2]), framed())
    }

    /**
     * Use case: the frame never takes the mouse, so the tile stays the target of its click, and it is drawn above the
     * preview and the name.
     */
    @Test
    fun frameLiesOverTheTileAndIgnoresTheMouse() {
        val item = tiles()[0]
        assertTrue(frame(item).isMouseTransparent)
        assertEquals(item.children.size - 1, item.children.indexOf(frame(item)))
    }

    /**
     * Use case: Ctrl+click adds a tile to the selection and takes it out again; Shift+click selects the range from the
     * tile chosen last without Shift.
     */
    @Test
    fun modifiersSelectSeveralTiles() {
        val models = sample.mediaModels
        press(tile(models[0]))
        press(tile(models[2]), ctrl = true)
        assertEquals(setOf(models[0], models[2]), selected().toSet())
        assertEquals(setOf<ProjectMediaModel?>(models[0], models[2]), framed().toSet())
        press(tile(models[0]), ctrl = true)
        assertEquals(listOf(models[2]), selected())

        press(tile(models[1]))
        press(tile(models[3]), shift = true)
        assertEquals(setOf(models[1], models[2], models[3]), selected().toSet())
        assertEquals(setOf<ProjectMediaModel?>(models[1], models[2], models[3]), framed().toSet())
    }

    /**
     * Use case: a plain click on the only selected tile keeps it selected; a Shift click selects every tile between the
     * one chosen last without Shift and the clicked one in both directions, and a further Shift click moves the end of the
     * range while the start stays.
     */
    @Test
    fun rangeClickSelectsTheTilesBetween() {
        val models = sample.mediaModels
        press(tile(models[1]))
        press(tile(models[1]))
        assertEquals(listOf(models[1]), selected())

        press(tile(models[3]), shift = true)
        assertEquals(listOf(models[1], models[2], models[3]), selected())
        press(tile(models[0]), shift = true)
        assertEquals(listOf(models[0], models[1]), selected())
    }

    /**
     * Use case: a Ctrl+Shift click adds the range to the selection instead of replacing it; a Shift click without an
     * earlier choice, and one after a click on empty space, selects only the clicked tile, which starts the next range.
     */
    @Test
    fun rangeClickAddsAndStartsAnew() {
        val models = sample.mediaModels
        press(tile(models[0]))
        press(tile(models[2]), ctrl = true)
        press(tile(models[3]), ctrl = true, shift = true)
        assertEquals(listOf(models[0], models[2], models[3]), selected())

        press(flow())
        press(tile(models[3]), shift = true)
        assertEquals(listOf(models[3]), selected())
    }

    /**
     * Use case: a click on empty space in the gallery clears the selection; a click on a scroll bar does not.
     */
    @Test
    fun clickOnEmptySpaceClearsTheSelection() {
        val models = sample.mediaModels
        press(tile(models[0]))
        press(tile(models[1]), ctrl = true)
        assertEquals(2, selected().size)

        press(bar(Orientation.VERTICAL))
        assertEquals(2, selected().size)
        press(flow())
        assertTrue(selected().isEmpty())
        assertTrue(framed().isEmpty())
    }

    /**
     * Use case: the caller writes the selection; the tiles of the written media show their frame, and a click goes on
     * from that selection.
     */
    @Test
    fun selectionWrittenFromOutsideShowsTheFrames() {
        val models = sample.mediaModels
        fx { component.selectedMediaProperty.setAll(models[1], models[3]) }
        assertEquals(setOf<ProjectMediaModel?>(models[1], models[3]), framed().toSet())
        fx { component.selectedMediaProperty.clear() }
        assertTrue(framed().isEmpty())

        fx { component.selectedMediaProperty.setAll(models[0]) }
        press(tile(models[2]), ctrl = true)
        assertEquals(setOf(models[0], models[2]), selected().toSet())
    }

    /**
     * Use case: a bound list of the caller follows the selection of the user and the other way round, so the
     * window keeps its own list in step with the gallery.
     */
    @Test
    fun boundListFollowsInBothDirections() {
        val models = sample.mediaModels
        val mirror = javafx.collections.FXCollections.observableArrayList<ProjectMediaModel>()
        fx { component.selectedMediaProperty.bindContentBidirectional(mirror) }

        press(tile(models[1]))
        assertEquals(listOf(models[1]), mirror.toList())
        fx { mirror.setAll(models[0], models[2]) }
        assertEquals(setOf(models[0], models[2]), selected().toSet())
        assertEquals(setOf<ProjectMediaModel?>(models[0], models[2]), framed().toSet())
        fx { component.selectedMediaProperty.unbindContentBidirectional(mirror) }
    }

    /**
     * Use case: a medium leaves the container and drops out of the selection and its frame; the tile of another medium
     * keeps both.
     */
    @Test
    fun removedMediumLeavesTheSelectionAndLosesItsFrame() {
        val models = sample.mediaModels.toList()
        press(tile(models[0]))
        press(tile(models[1]), ctrl = true)
        val removedTile = tile(models[0])

        fx { sample.media = sample.media.drop(1) }
        assertEquals(listOf(models[1]), selected())
        assertEquals(listOf<ProjectMediaModel?>(models[1]), framed())
        assertFalse(frame(removedTile).isVisible)
    }

    /**
     * Use case: the shown container is exchanged; the selection is gone and no tile of the new container is framed.
     */
    @Test
    fun exchangedContainerClearsTheSelection() {
        press(tile(sample.mediaModels[0]))
        fx { component.folderProperty.set(sample.folderModels[1]) }
        assertTrue(selected().isEmpty())
        assertTrue(framed().isEmpty())
    }

    // The context menu is a window of its own while it shows; TestFX reaches it by the id of the FXML.
    /**
     * Use case: pressing a tile of a multiple selection keeps the selection, so all of it can be dragged; a click
     * without a drag makes the tile the only selected one.
     */
    @Test
    fun aSelectionSurvivesThePressThatStartsADrag() {
        val (first, second) = sample.mediaModels
        fx { component.selectedMediaProperty.setAll(first, second) }

        press(tile(first))
        assertEquals(listOf(first, second), selected())

        FxRobot().clickOn(tile(first))
        WaitForAsyncUtils.waitForFxEvents()
        assertEquals(listOf(first), selected())
    }

    /**
     * Use case: dragging a tile outside of the selection selects it alone; dragging a selected one keeps the selection.
     */
    @Test
    fun draggingATileSelectsWhatIsDragged() {
        val (first, second, third) = sample.mediaModels
        fx { component.selectedMediaProperty.setAll(first, second) }

        FxRobot().drag(tile(second)).dropBy(20.0, 60.0)
        WaitForAsyncUtils.waitForFxEvents()
        assertEquals(listOf(first, second), selected())

        FxRobot().drag(tile(third)).dropBy(20.0, 60.0)
        WaitForAsyncUtils.waitForFxEvents()
        assertEquals(listOf(third), selected())
    }

    private fun dropSource(): Label {
        val source = DragSupport.fileSource()
        fx {
            component.top = source
            component.applyCss()
            component.layout()
        }
        return source
    }

    private fun recordDrops(): List<FilesDropEvent> {
        val drops = mutableListOf<FilesDropEvent>()
        fx { component.onDropFiles = EventHandler { drops.add(it) } }
        return drops
    }

    /**
     * Use case: files from outside are dropped onto the gallery; the caller gets all of them with the shown container,
     * because at least one is an image.
     */
    @Test
    fun droppedFilesAreHandedOver(@TempDir directory: Path) {
        val files = listOf(Files.createFile(directory.resolve("one.PNG")), Files.createFile(directory.resolve("notes.txt")))
        val source = dropSource()
        val drops = recordDrops()

        DragSupport.dropFiles(source, files, component)

        assertEquals(listOf(files), drops.map { it.files })
        assertSame(sample, drops.single().target)
    }

    /**
     * Use case: files without an image among them cannot be dropped, and none can while the import is locked or while no
     * container is shown.
     */
    @Test
    fun unsupportedLockedAndHomelessDropsAreRefused(@TempDir directory: Path) {
        val image = Files.createFile(directory.resolve("one.png"))
        val text = Files.createFile(directory.resolve("notes.txt"))
        val source = dropSource()
        val drops = recordDrops()

        DragSupport.dropFiles(source, listOf(text, directory), component)
        fx { component.importDisabledProperty.set(true) }
        DragSupport.dropFiles(source, listOf(image), component)
        fx {
            component.importDisabledProperty.set(false)
            component.folderProperty.set(null)
        }
        DragSupport.dropFiles(source, listOf(image), component)

        assertEquals(emptyList<FilesDropEvent>(), drops)
    }

    /**
     * Use case: dragged tiles ask the caller for their files and can be dropped outside of the application with them,
     * also while moving is forbidden; the gallery itself never imports them.
     */
    @Test
    fun draggedTilesGoOutAsFiles(@TempDir directory: Path) {
        val files = listOf(Files.createFile(directory.resolve("Picture.png")))
        val source = DragSupport.fileSource()
        val target = DragSupport.fileTarget()
        val asked = mutableListOf<List<ProjectMediaModel>>()
        val drops = recordDrops()
        fx {
            component.onDragOut = EventHandler {
                asked.add(it.media)
                it.files = files
            }
            component.top = HBox(source, target)
            component.applyCss()
            component.layout()
        }
        val first = sample.mediaModels[0]
        DragSupport.clear(source)

        DragSupport.drag(tile(first), target)

        assertEquals(files, DragSupport.taken(target))
        assertEquals(listOf(listOf(first)), asked)
        fx {
            target.userData = null
            component.moveDisabledProperty.set(true)
        }
        DragSupport.drag(tile(first), target)
        assertEquals(files, DragSupport.taken(target))
        DragSupport.drag(tile(first), component)
        assertEquals(emptyList<FilesDropEvent>(), drops)
    }

    private fun tileMenu(): javafx.scene.control.ContextMenu =
        javafx.stage.Window.getWindows().filterIsInstance<javafx.scene.control.ContextMenu>().first { it.id == "mnuTile" }

    private fun contextEvent(node: Node) = fx {
        Event.fireEvent(
            node,
            javafx.scene.input.ContextMenuEvent(javafx.scene.input.ContextMenuEvent.CONTEXT_MENU_REQUESTED, 5.0, 5.0, 100.0, 100.0, false, null),
        )
    }

    /**
     * Use case: the context menu of the tiles, defined in the FXML of the gallery, lists Edit, Rename, Export, Cut, Copy,
     * Paste and Delete, each with its icon; Edit has no function yet and is disabled, and Delete shows the key Delete.
     */
    @Test
    fun contextMenuListsItsEntries() {
        contextEvent(tiles()[0])
        val items = tileMenu().items
        val bundle = ResourceBundle.getBundle("messages/bundle")

        val keys = listOf("edit", "rename", "export", "-", "cut", "copy", "paste", "-", "delete")
        assertEquals(keys.map { if (it == "-") it else "component.gallery.menu.$it" }.map { if (it == "-") it else bundle.getString(it) }, items.map { if (it is javafx.scene.control.SeparatorMenuItem) "-" else it.text })
        assertEquals(keys.map { it.takeUnless { key -> key == "-" } }, items.map { (it.graphic as? HocalIcon)?.name })
        assertTrue(items[0].isDisable)
        listOf(1, 2, 4, 5, 6, 8).forEach { assertFalse(items[it].isDisable, keys[it]) }
        assertEquals(javafx.scene.input.KeyCodeCombination(javafx.scene.input.KeyCode.F2), items[1].accelerator)
        assertEquals(javafx.scene.input.KeyCodeCombination(javafx.scene.input.KeyCode.DELETE), items[8].accelerator)
        fx { tileMenu().hide() }
    }

    /**
     * Use case: the user chooses "Export" and "Delete" in the menu: the handlers the caller wrote are called, and without a
     * handler nothing happens.
     */
    @Test
    fun menuEntriesCallTheHandlersOfTheCaller() {
        contextEvent(tiles()[0])
        val items = tileMenu().items
        fx { items[2].fire(); items[8].fire() }

        var exports = 0
        var deletes = 0
        fx { component.onExport = javafx.event.EventHandler { exports++ } }
        fx { component.onDelete = javafx.event.EventHandler { deletes++ } }
        fx { items[2].fire() }
        assertEquals(1, exports)
        assertEquals(0, deletes)
        fx { items[8].fire(); items[8].fire() }
        assertEquals(2, deletes)

        val calls = mutableListOf<String>()
        fx {
            component.onRename = javafx.event.EventHandler { calls.add("rename") }
            component.onCut = javafx.event.EventHandler { calls.add("cut") }
            component.onCopy = javafx.event.EventHandler { calls.add("copy") }
            component.onPaste = javafx.event.EventHandler { calls.add("paste") }
            listOf(1, 4, 5, 6).forEach { items[it].fire() }
        }
        assertEquals(listOf("rename", "cut", "copy", "paste"), calls)

        fx { component.onExport = null }
        fx { items[2].fire() }
        assertEquals(1, exports)
        assertSame(null, component.onExportProperty.get())
        fx { tileMenu().hide() }
    }

    /**
     * Use case: "Cut" and "Copy" need a selection; "Paste" follows what the caller says.
     */
    @Test
    fun clipboardEntriesFollowSelectionAndCaller() {
        contextEvent(tiles()[0])
        val items = tileMenu().items

        fx { component.pasteDisabledProperty.set(true) }
        assertEquals(listOf(false, false, true), listOf(4, 5, 6).map { items[it].isDisable })

        fx {
            component.pasteDisabledProperty.set(false)
            component.selectedMediaProperty.clear()
        }
        assertEquals(listOf(true, true, false), listOf(4, 5, 6).map { items[it].isDisable })
        fx { tileMenu().hide() }
    }

    /**
     * Use case: "Rename" needs exactly one selected medium and follows what the caller says.
     */
    @Test
    fun renameNeedsOneSelectedMedium() {
        contextEvent(tiles()[0])
        val rename = tileMenu().items[1]
        assertFalse(rename.isDisable)

        fx { component.renameDisabledProperty.set(true) }
        assertTrue(rename.isDisable)

        fx {
            component.renameDisabledProperty.set(false)
            component.selectedMediaProperty.setAll(sample.mediaModels[0], sample.mediaModels[1])
        }
        assertTrue(rename.isDisable)
        fx { tileMenu().hide() }
    }

    /**
     * Use case: a right click on a tile outside the selection makes it the only selected tile and opens the menu there; a
     * right click on a selected tile keeps the selection of several tiles; the menu is shown once.
     */
    @Test
    fun rightClickOpensTheMenuForTheSelection() {
        val models = sample.mediaModels
        contextEvent(tile(models[2]))
        val menu = tileMenu()
        assertTrue(menu.isShowing)
        assertEquals(listOf(models[2]), selected())

        fx { component.selectedMediaProperty.setAll(models[0], models[1]) }
        contextEvent(tile(models[1]))
        assertTrue(menu.isShowing)
        assertEquals(setOf(models[0], models[1]), selected().toSet())

        contextEvent(tile(models[3]))
        assertEquals(listOf(models[3]), selected())
        fx { menu.hide() }
        assertFalse(menu.isShowing)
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

    private fun click(node: Node, count: Int, ctrl: Boolean = false) = fx {
        Event.fireEvent(
            node,
            MouseEvent(
                MouseEvent.MOUSE_CLICKED, 5.0, 5.0, 5.0, 5.0, MouseButton.PRIMARY, count, false, ctrl && !mac, false,
                ctrl && mac, false, false, false, true, false, true, null,
            ),
        )
    }

    private fun recordActivations(): List<ProjectMediaModel> {
        val activated = mutableListOf<ProjectMediaModel>()
        fx { component.onActivate = EventHandler { activated.add(it.medium) } }
        return activated
    }

    /** Use case: a double click on the tile of an image reports the medium to the caller, once. */
    @Test
    fun doubleClickOnAnImageReportsIt() {
        val activated = recordActivations()
        val picture = sample.mediaModels[0]

        click(tile(picture), 1)
        click(tile(picture), 2)
        click(tile(picture), 3)

        assertEquals(listOf(picture), activated)
    }

    /** Use case: a double click on the tile of a video reports the medium to the caller. */
    @Test
    fun doubleClickOnAVideoReportsIt() {
        val activated = recordActivations()
        val video = sample.mediaModels[1]

        click(tile(video), 2)

        assertEquals(listOf(video), activated)
    }

    /**
     * Use case: a single click, a double click with Ctrl and a double click on a sound or a medium without a version
     * report nothing.
     */
    @Test
    fun otherClicksAndOtherMediaReportNothing() {
        fx { sample.media = sample.media + medium(5, "Sound", "mp3") }
        val activated = recordActivations()

        click(tile(sample.mediaModels[0]), 1)
        click(tile(sample.mediaModels[0]), 2, ctrl = true)
        click(tile(sample.mediaModels[2]), 2)
        click(tile(sample.mediaModels.last()), 2)

        assertTrue(activated.isEmpty())
    }

    /**
     * Use case: the tile of a video shows its preview, which moves as the mode of the gallery says: while the mouse is
     * over the tile at first, never, or always.
     *
     * @param robot the robot that moves the mouse
     * @param directory where the video is made
     */
    @Test
    fun videoTileMovesAsTheModeSays(robot: FxRobot, @TempDir directory: Path) {
        val programs = VideoSupport.programs()
        val file = VideoSupport.video(programs, directory, "clip.mp4")
        fx {
            ProjectManager.reset()
            ProjectManager.videoTools = VideoTools(programs)
        }
        try {
            onImported(file) {}
            awaitThumbnails()
            fx { component.folderProperty.set(ProjectManager.projectProperty) }
            layoutPass()
            val tile = tiles().single()
            fun animated(): Boolean =
                onFx { ((tile.lookup("#pnlContent") as StackPane).children.single() as VideoPreview).animated }
            robot.moveTo(stage.x + 600.0, stage.y + 400.0)
            WaitForAsyncUtils.waitForFxEvents()
            assertFalse(animated())

            robot.moveTo(tile)
            WaitForAsyncUtils.waitForFxEvents()
            assertTrue(animated())

            fx { component.videoPreviewModeProperty.set(VideoPreviewMode.NEVER) }
            assertFalse(animated())

            fx { component.videoPreviewModeProperty.set(VideoPreviewMode.ALWAYS) }
            robot.moveTo(stage.x + 600.0, stage.y + 400.0)
            WaitForAsyncUtils.waitForFxEvents()
            assertTrue(animated())
        } finally {
            fx {
                component.folderProperty.set(sample)
                ProjectManager.videoTools = null
                ProjectManager.reset()
            }
        }
    }
}
