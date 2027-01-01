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

import javafx.scene.Node
import javafx.scene.Scene
import javafx.scene.control.Label
import javafx.scene.control.ProgressIndicator
import javafx.scene.layout.StackPane
import javafx.stage.Stage
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.medium
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.Shown
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.awaitThumbnails
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.lastImported
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onFx
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onImported
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.picture
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.shown
import org.pcsoft.app.hocal.app.ui.component.provider.thumbnail.ThumbnailRenderer
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.pcsoft.app.hocal.thumbnail.ThumbnailType
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.nio.file.Files
import java.nio.file.Path
import java.util.ResourceBundle
import java.util.concurrent.TimeUnit

/**
 * Integration test of the thumbnail of one version, shown in a real stage with the thumbnails the `ProjectManager`
 * creates for imported pictures.
 */
@ExtendWith(ApplicationExtension::class)
class EntryThumbnailIT {

    private lateinit var stage: Stage
    private lateinit var holder: StackPane
    private lateinit var thumbnail: EntryThumbnail
    private lateinit var directory: Path

    /**
     * Shows one thumbnail without a version on the empty project.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        this.stage = stage
        ProjectManager.reset()
        directory = Files.createTempDirectory("hocal-thumbnail-it")
        thumbnail = EntryThumbnail()
        holder = StackPane(thumbnail)
        stage.scene = Scene(holder, 132.0, 142.0)
        stage.show()
    }

    /** Leaves an empty project behind, because the manager is a singleton, and removes the pictures. */
    @AfterEach
    fun resetProject() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        fx { ProjectManager.reset() }
        directory.toFile().deleteRecursively()
    }

    // Imports a picture and shows its version in the step it arrives, so its thumbnail is still pending.
    private fun importAndShow(file: Path, component: EntryThumbnail = thumbnail): Shown = onImported(file) {
        component.entry = lastImported()
        shown(component)
    }

    private fun now(component: Node = thumbnail): Shown = onFx { shown(component) }

    private fun add(component: EntryThumbnail): EntryThumbnail = component.also { fx { holder.children.setAll(it) } }

    /**
     * Use case: the thumbnail of a picture is still being created. The icon of the type and the progress indicator are
     * shown; when the thumbnail arrives, it replaces both by itself.
     */
    @Test
    fun showsIconAndIndicatorUntilTheThumbnailArrives() {
        val pending = importAndShow(picture(directory, "picture.png"))
        awaitThumbnails()

        assertEquals(Shown("media-image", picture = false, indicator = true), pending)
        assertEquals(Shown(null, picture = true, indicator = false), now())
    }

    /**
     * Use case: a version that has its thumbnail already is shown with it at once, without the indicator.
     */
    @Test
    fun showsAStoredThumbnailAtOnce() {
        onImported(picture(directory, "picture.png")) {}
        awaitThumbnails()

        fx { thumbnail.entry = lastImported() }

        assertEquals(Shown(null, picture = true, indicator = false), now())
    }

    /**
     * Use case: the content of a picture cannot be decoded, so no thumbnail can be created. The indicator ends and the
     * icon of the type stays.
     */
    @Test
    fun failedCreationLeavesTheIcon() {
        val pending = importAndShow(picture(directory, "broken.png", broken = true))
        awaitThumbnails()

        assertEquals(Shown("media-image", picture = false, indicator = true), pending)
        assertEquals(Shown("media-image", picture = false, indicator = false), now())
    }

    /**
     * Use case: versions without a thumbnail show the icon of their type and never the indicator: here versions that are
     * none of the open project, a picture, a video, another file and no version at all. The icon of other types is chosen
     * from outside.
     */
    @Test
    fun versionWithoutThumbnailShowsTheIconOfItsType() {
        val project = MediaTestData.project(medium(1, "Picture", "png"), medium(2, "Video", "mp4"), medium(3, "Data", "bin"))
        val (image, video, data) = project.mediaModels.map { it.historyModels.single() }

        fx { thumbnail.entry = image }
        assertEquals(Shown("media-image", picture = false, indicator = false), now())

        fx { thumbnail.entry = video }
        assertEquals(Shown("media-video", picture = false, indicator = false), now())
        assertNull((thumbnail.lookup("#lblType") as Label).tooltip)

        fx { thumbnail.entry = data }
        assertEquals(Shown("media-unsupported", picture = false, indicator = false), now())
        val label = thumbnail.lookup("#lblType") as Label
        val expected = ResourceBundle.getBundle("messages/bundle").getString("component.mediaPreview.unsupported")
        assertEquals(expected, label.tooltip.text)

        fx { thumbnail.otherIcon = "media-other" }
        assertEquals(Shown("media-other", picture = false, indicator = false), now())
        assertNull(label.tooltip)

        fx { thumbnail.entry = null }
        assertEquals(Shown("media-other", picture = false, indicator = false), now())
    }

    /**
     * Use case: there is no renderer for the kind of a thumbnail. The icon of the type stays.
     */
    @Test
    fun kindWithoutRendererShowsTheIcon() {
        val component = onFx { EntryThumbnail(emptyList()) }
        add(component)

        importAndShow(picture(directory, "picture.png"), component)
        awaitThumbnails()

        assertEquals(Shown("media-image", picture = false, indicator = false), now(component))
    }

    /**
     * Use case: the renderer cannot show the content of a thumbnail. The icon of the type stays.
     */
    @Test
    fun contentThatCannotBeShownLeavesTheIcon() {
        val renderer = object : ThumbnailRenderer {
            override val type = ThumbnailType.IMAGE
            override fun createNode(thumbnail: Thumbnail): Node? = null
        }
        val component = onFx { EntryThumbnail(listOf(renderer)) }
        add(component)

        importAndShow(picture(directory, "picture.png"), component)
        awaitThumbnails()

        assertEquals(Shown("media-image", picture = false, indicator = false), now(component))
    }

    /**
     * Use case: the size of the indicator is chosen from outside, for a place smaller than a tile.
     */
    @Test
    fun indicatorHasTheGivenSize() {
        fx { thumbnail.indicatorSize = 24.0 }

        val indicator = thumbnail.lookup("#prgPending") as ProgressIndicator
        assertEquals(24.0, indicator.maxWidth)
        assertEquals(24.0, indicator.maxHeight)
    }

    /**
     * Use case: the thumbnail is set invisible. It releases its picture; visible again, it shows it and follows the
     * thumbnails again.
     */
    @Test
    fun releasesThePictureWhileInvisible() =
        assertReleasesOffScreen({ thumbnail.isVisible = false }, { thumbnail.isVisible = true })

    /**
     * Use case: the thumbnail is removed from the scene, as a tile or a row that is not shown any more. It releases its
     * picture; added again, it shows it and follows the thumbnails again.
     */
    @Test
    fun releasesThePictureWhileRemoved() =
        assertReleasesOffScreen({ holder.children.clear() }, { holder.children.add(thumbnail) })

    /**
     * Use case: the window is hidden. The thumbnail releases its picture; shown again, it shows it and follows the
     * thumbnails again.
     */
    @Test
    fun releasesThePictureWhileTheWindowIsHidden() = assertReleasesOffScreen({ stage.hide() }, { stage.show() })

    private fun assertReleasesOffScreen(leave: () -> Unit, comeBack: () -> Unit) {
        importAndShow(picture(directory, "first.png"))
        awaitThumbnails()

        fx { leave() }
        assertEquals(Shown("media-image", picture = false, indicator = false), now())

        fx { comeBack() }
        assertEquals(Shown(null, picture = true, indicator = false), now())

        val pending = importAndShow(picture(directory, "second.png"))
        awaitThumbnails()
        assertEquals(Shown("media-image", picture = false, indicator = true), pending)
        assertEquals(Shown(null, picture = true, indicator = false), now())
    }

    /**
     * Use case: a thumbnail that can move does so as the mode says: never, while the mouse is over what shows it (the
     * mode at first), or always.
     */
    @Test
    fun previewMovesAsTheModeSays() {
        val renderer = object : ThumbnailRenderer {
            override val type = ThumbnailType.IMAGE
            override fun createNode(thumbnail: Thumbnail): Node =
                VideoPreview().apply { picture = VideoPreviewTestData.pictures() }
        }
        val component = onFx { EntryThumbnail(listOf(renderer)) }
        add(component)
        importAndShow(picture(directory, "picture.png"), component)
        awaitThumbnails()
        fun animated(): Boolean =
            onFx { ((component.lookup("#pnlContent") as StackPane).children.single() as VideoPreview).animated }

        assertEquals(VideoPreviewMode.HOVER, component.videoPreviewMode)
        assertFalse(animated())

        fx { component.hovered = true }
        assertTrue(animated())

        fx { component.videoPreviewMode = VideoPreviewMode.NEVER }
        assertFalse(animated())

        fx { component.videoPreviewMode = VideoPreviewMode.ALWAYS }
        fx { component.hovered = false }
        assertTrue(animated())

        fx { component.videoPreviewMode = VideoPreviewMode.HOVER }
        assertFalse(animated())

        // A thumbnail built later follows as well.
        fx { component.videoPreviewMode = VideoPreviewMode.ALWAYS }
        val entry = component.entry
        fx { component.entry = null }
        fx { component.entry = entry }
        assertTrue(animated())
    }
}
