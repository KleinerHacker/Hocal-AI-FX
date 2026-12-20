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

import de.saxsys.mvvmfx.FluentViewLoader
import de.saxsys.mvvmfx.ViewTuple
import javafx.scene.layout.BorderPane
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.folder
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.project
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.medium
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerProperty
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.ResourceBundle

/**
 * Tests of [GalleryViewModel], loaded through MVVM FX together with its view. The registration is driven by calling
 * `onShow` and `onHide` directly.
 */
@ExtendWith(ApplicationExtension::class)
class GalleryViewModelTest {

    private lateinit var tuple: ViewTuple<GalleryView, GalleryViewModel>

    private val viewModel: GalleryViewModel get() = tuple.viewModel

    /**
     * Loads the view with the real bundle.
     *
     * @param stage the stage the test framework provides; unused
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        tuple = FluentViewLoader.fxmlView(GalleryView::class.java)
            .resourceBundle(ResourceBundle.getBundle("messages/bundle"))
            .root(BorderPane())
            .load()
    }

    private fun assertTiles(container: ProjectContainerProperty) {
        assertEquals(container.mediaModels.size, viewModel.items.size)
        container.mediaModels.forEachIndexed { i, model -> assertSame(model, viewModel.items[i]) }
    }

    private val sample = project(
        listOf(medium(1, "Root One", "png"), medium(2, "Root Two", "mp4")),
        listOf(
            folder(10, "Folder A", listOf(medium(11, "A One", "png")), listOf(folder(12, "Nested", listOf(medium(13, "Deep", "png"))))),
            folder(20, "Folder B", listOf(medium(21, "B One", "png"), medium(22, "B Two", "png"))),
            folder(30, "Empty Folder"),
        ),
    )

    /**
     * Use case: without a container there are no tiles and the view model is empty.
     */
    @Test
    fun noContainerIsEmpty() {
        fx { viewModel.onShow() }
        assertTrue(viewModel.empty.get())
        assertTrue(viewModel.items.isEmpty())
    }

    /**
     * Use case: the project root and a folder are the same case: the tiles are the media directly in the container,
     * media of sub folders do not appear.
     */
    @Test
    fun rootAndFolderShowDirectMedia() {
        fx { viewModel.onShow(); viewModel.folder.set(sample) }
        assertTiles(sample)
        assertEquals(2, viewModel.items.size)
        assertFalse(viewModel.empty.get())
        fx { viewModel.folder.set(sample.folderModels[0]) }
        assertTiles(sample.folderModels[0])
        assertEquals(1, viewModel.items.size)
    }

    /**
     * Use case: a container without media is empty; media added afterwards make it non-empty, and `null` makes it
     * empty again.
     */
    @Test
    fun emptyContainerAndNull() {
        val empty = sample.folderModels[2]
        fx { viewModel.onShow(); viewModel.folder.set(empty) }
        assertTrue(viewModel.empty.get())
        fx { empty.media = listOf(medium(40, "New", "png")) }
        assertFalse(viewModel.empty.get())
        fx { viewModel.folder.set(null) }
        assertTrue(viewModel.empty.get())
        assertTrue(viewModel.items.isEmpty())
    }

    /**
     * Use case: adding, removing, replacing and reordering media through the property model is followed.
     */
    @Test
    fun modelChangesAreFollowed() {
        fx { viewModel.onShow(); viewModel.folder.set(sample) }
        fx { sample.media = sample.media + medium(3, "Added", "png") }
        assertTiles(sample)
        assertEquals(3, viewModel.items.size)
        fx { sample.media = sample.media.reversed() }
        assertTiles(sample)
        fx { sample.media = listOf(medium(9, "Replaced", "png")) + sample.media.drop(1) }
        assertTiles(sample)
        fx { sample.media = sample.media.dropLast(1) }
        assertTiles(sample)
        assertEquals(2, viewModel.items.size)
    }

    /**
     * Use case: a write on the plain object past the property model followed by `refresh()` is followed.
     */
    @Test
    fun writeBesideModelIsFollowed() {
        fx { viewModel.onShow(); viewModel.folder.set(sample) }
        fx {
            sample.get()!!.media.add(medium(3, "Past model", "png"))
            sample.refresh()
        }
        assertTiles(sample)
        assertEquals(3, viewModel.items.size)
    }

    /**
     * Use case: the container is exchanged while shown; the tiles of the new container appear and changes of the
     * old container are no longer followed.
     */
    @Test
    fun exchangeMovesRegistration() {
        val first = sample.folderModels[0]
        val second = sample.folderModels[1]
        fx { viewModel.onShow(); viewModel.folder.set(first); viewModel.folder.set(second) }
        assertTiles(second)
        fx { first.media = first.media + medium(50, "Old", "png") }
        assertTiles(second)
        fx { second.media = second.media + medium(51, "New", "png") }
        assertTiles(second)
        assertEquals(3, viewModel.items.size)
    }

    /**
     * Use case: after `onHide` a change is not followed; `onShow` takes over the current state and a further change
     * is followed again.
     */
    @Test
    fun hiddenViewModelIgnoresChanges() {
        fx { viewModel.onShow(); viewModel.folder.set(sample); viewModel.onHide() }
        fx { sample.media = sample.media + medium(3, "Added", "png") }
        assertEquals(2, viewModel.items.size)
        fx { viewModel.onShow() }
        assertTiles(sample)
        fx { sample.media = sample.media + medium(4, "Added again", "png") }
        assertEquals(4, viewModel.items.size)
    }

    /**
     * Use case: the container is exchanged while hidden; the new tiles are taken over, but only `onShow`
     * registers at the new container.
     */
    @Test
    fun exchangeWhileHidden() {
        val second = sample.folderModels[1]
        fx { viewModel.onShow(); viewModel.onHide(); viewModel.folder.set(second) }
        assertTiles(second)
        fx { second.media = second.media + medium(60, "Hidden add", "png") }
        assertEquals(2, viewModel.items.size)
        fx { viewModel.onShow() }
        assertEquals(3, viewModel.items.size)
    }
}
