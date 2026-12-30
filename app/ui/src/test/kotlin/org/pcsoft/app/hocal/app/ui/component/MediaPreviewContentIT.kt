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
import javafx.scene.control.Tooltip
import javafx.scene.image.ImageView
import javafx.scene.layout.StackPane
import javafx.stage.Stage
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.TOOLTIP_KEY
import org.pcsoft.app.hocal.app.ui.component.provider.preview.PreviewFit
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.entry
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.awaitThumbnails
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onFx
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.ResourceBundle

/**
 * Integration test of the real picture in the media preview and of its thumbnail in the gallery tile. The media come from a project
 * file of the test resources (`fixtures/images.hai`) that holds two media with the extension `png`: "Picture" with a
 * real image of 4 x 2 pixels - red, green, blue and white in the upper row - and "Broken" with bytes that are no
 * image. The file is loaded through the `ProjectManager`, so the content comes from its media store like in the
 * application.
 */
@ExtendWith(ApplicationExtension::class)
class MediaPreviewContentIT {

    private lateinit var component: MediaPreview
    private lateinit var tile: GalleryItem
    private lateinit var picture: ProjectMediaModel
    private lateinit var broken: ProjectMediaModel

    /**
     * Loads the project file of the test resources and shows a preview and a tile, both bound to the "Picture".
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        ProjectManager.reset()
        val file = Files.createTempFile("hocal-images", ".hai")
        MediaPreviewContentIT::class.java.getResourceAsStream("/fixtures/images.hai")!!.use {
            Files.copy(it, file, StandardCopyOption.REPLACE_EXISTING)
        }
        ProjectManagerSupport.load(file)
        Files.delete(file)
        picture = ProjectManager.projectProperty.mediaModels.first { it.nameProperty.get() == "Picture" }
        broken = ProjectManager.projectProperty.mediaModels.first { it.nameProperty.get() == "Broken" }
        component = MediaPreview()
        component.mediaProperty.set(picture)
        tile = GalleryItem()
        tile.mediaProperty.set(picture)
        stage.scene = Scene(StackPane(component, tile), 200.0, 200.0)
        stage.show()
    }

    /** Leaves an empty project behind and deletes the media store of the loaded one. */
    @AfterEach
    fun resetProject() {
        fx { ProjectManager.reset() }
    }

    private fun imageOf(node: javafx.scene.Node?): ImageView {
        assertTrue(node is StackPane, "No picture pane: $node")
        assertEquals("image-content", node!!.userData)
        return (node as StackPane).children[0] as ImageView
    }

    private fun argb(view: ImageView, x: Int, y: Int): Int = view.image.pixelReader.getArgb(x, y)

    // The thumbnail of the loaded version is created after loading, so the tile has its picture a moment later.
    private fun tilePicture(): ImageView {
        awaitThumbnails()
        return onFx { imageOf((tile.lookup("#pnlContent") as StackPane).children.single()) }
    }

    /**
     * Use case: a medium of a loaded project shows its real picture in the preview: the image of the stored bytes,
     * with the colours of its pixels, and not the image icon.
     */
    @Test
    fun loadedImageShowsTheRealPicture() {
        val view = imageOf(component.center)

        assertEquals(4.0, view.image.width)
        assertEquals(2.0, view.image.height)
        assertEquals(0xFFFF0000.toInt(), argb(view, 0, 0))
        assertEquals(0xFF00FF00.toInt(), argb(view, 1, 0))
        assertEquals(0xFF0000FF.toInt(), argb(view, 2, 0))
        assertEquals(0xFFFFFFFF.toInt(), argb(view, 3, 0))
        assertEquals(0xFF000000.toInt(), argb(view, 0, 1))
    }

    /**
     * Use case: the gallery tile shows the thumbnail of the same picture, which is created after loading; a picture
     * smaller than the box of the thumbnails keeps its size.
     */
    @Test
    fun tileShowsTheThumbnailOfThePicture() {
        val view = tilePicture()

        assertEquals(4.0, view.image.width)
        assertEquals(0xFFFF0000.toInt(), argb(view, 0, 0))
    }

    /**
     * Use case: the preview is limited to the given size, so its space is narrow and high, or wide and low, and the
     * picture has to be laid into it.
     */
    private fun limitSpace(width: Double, height: Double) = fx { component.setMaxSize(width, height) }

    /**
     * Use case: by default the picture fills the whole space. The space is narrow and high, so the picture of 4 x 2
     * pixels is cut at its sides: the part shown has the proportions of the space, lies in the middle and is as high
     * as the picture, and the picture is stretched over the pane without keeping the proportions of the whole.
     */
    @Test
    fun pictureFillsANarrowSpaceByDefault() {
        limitSpace(100.0, 200.0)
        val view = imageOf(component.center)
        val pane = component.center as StackPane

        assertEquals(PreviewFit.COVER, component.fitProperty.get())
        assertEquals(pane.width, view.fitWidth)
        assertEquals(pane.height, view.fitHeight)
        assertFalse(view.isPreserveRatio)
        val part = view.viewport
        assertNotNull(part)
        assertEquals(pane.width / pane.height, part.width / part.height, 0.001)
        assertEquals(2.0, part.height, 0.001)
        assertEquals(4.0 / 2, part.minX + part.width / 2, 0.001)
        assertEquals(0.0, part.minY, 0.001)
    }

    /**
     * Use case: by default the picture fills the whole space, here a wide and low one: the picture is cut at its upper
     * and lower edge, the part shown is as wide as the picture and lies in the middle.
     */
    @Test
    fun pictureFillsAWideSpaceByDefault() {
        limitSpace(200.0, 50.0)
        val view = imageOf(component.center)
        val pane = component.center as StackPane

        val part = view.viewport
        assertNotNull(part)
        assertEquals(pane.width / pane.height, part.width / part.height, 0.001)
        assertEquals(4.0, part.width, 0.001)
        assertEquals(0.0, part.minX, 0.001)
        assertEquals(1.0, part.minY + part.height / 2, 0.001)
    }

    /**
     * Use case: the gallery tile fills its space by default as well, so every tile looks the same whatever the
     * proportions of the picture.
     */
    @Test
    fun tileFillsItsSpaceByDefault() {
        val view = tilePicture()

        assertFalse(view.isPreserveRatio)
        assertNotNull(view.viewport)
    }

    /**
     * Use case: the fit is changed to "contain" while the picture is shown: the whole picture is shown with its
     * proportions in the same node, without decoding it again; changing back cuts it again.
     */
    @Test
    fun containShowsTheWholePictureInTheSameNode() {
        limitSpace(100.0, 200.0)
        val node = component.center

        fx { component.fitProperty.set(PreviewFit.CONTAIN) }
        val view = imageOf(component.center)
        assertSame(node, component.center)
        assertNull(view.viewport)
        assertTrue(view.isPreserveRatio)
        assertEquals(view.boundsInLocal.width, view.boundsInLocal.height * 2, 0.5)

        fx { component.fitProperty.set(PreviewFit.COVER) }
        assertSame(node, component.center)
        assertNotNull(view.viewport)
        assertFalse(view.isPreserveRatio)
    }

    /**
     * Use case: with the fit "contain" the picture is fitted to the space of the preview and keeps its proportions:
     * it is as wide as the pane it lies in, and twice as wide as high.
     */
    @Test
    fun pictureFitsTheSpaceWithItsProportions() {
        fx { component.fitProperty.set(PreviewFit.CONTAIN) }
        val view = imageOf(component.center)
        val pane = component.center as StackPane

        assertTrue(pane.width > 0.0)
        assertEquals(pane.width, view.fitWidth)
        assertEquals(pane.height, view.fitHeight)
        assertTrue(view.isPreserveRatio)
        assertEquals(view.boundsInLocal.width, view.boundsInLocal.height * 2, 0.5)
    }

    /**
     * Use case: a medium whose bytes cannot be decoded as an image shows the fallback icon with the tooltip "content
     * cannot be displayed" instead of failing.
     */
    @Test
    fun undecodableContentShowsTheFallbackIcon() {
        fx { component.mediaProperty.set(broken) }

        val node = component.center as ImageView
        assertEquals("media-unsupported", node.userData)
        val expected = ResourceBundle.getBundle("messages/bundle").getString("component.mediaPreview.unsupported")
        assertEquals(expected, (node.properties[TOOLTIP_KEY] as Tooltip).text)
    }

    /**
     * Use case: a medium of another type keeps the icon of the fallback provider: its extension is no image, so the
     * stored picture is not even read.
     */
    @Test
    fun otherTypeKeepsTheFallbackIcon() {
        fx { picture.history = listOf(entry(900, "mp4")) }

        assertEquals("media-unsupported", (component.center as ImageView).userData)
    }

    /**
     * Use case: the current version of the medium changes. The preview shows the picture of the new version in a new
     * node: first the undecodable one as fallback icon, then the real picture again, never the old one.
     */
    @Test
    fun newCurrentVersionShowsItsOwnPicture() {
        val before = component.center
        // A copy: the getter hands out the list of the plain object itself, which the next assignment overwrites.
        val realHistory = picture.history.toList()

        fx { picture.history = broken.history }
        assertEquals("media-unsupported", (component.center as ImageView).userData)

        fx { picture.history = realHistory }
        val after = component.center
        assertEquals("image-content", after!!.userData)
        assertNotSame(before, after)
        assertEquals(0xFFFF0000.toInt(), argb(imageOf(after), 0, 0))
    }

    /**
     * Use case: a change that touches neither the provider nor the current version keeps the node, so the picture is
     * not decoded again.
     */
    @Test
    fun renameKeepsTheDecodedPicture() {
        val node = component.center

        fx { picture.nameProperty.set("Renamed") }

        assertSame(node, component.center)
    }

    /**
     * Use case: a version without stored content - the project holds none, as in a project built in memory - shows the
     * image icon as a placeholder and does not fail.
     */
    @Test
    fun versionWithoutContentShowsThePlaceholderIcon() {
        fx { picture.history = listOf(entry(901, "png")) }

        assertEquals("media-image", (component.center as ImageView).userData)
    }
}
