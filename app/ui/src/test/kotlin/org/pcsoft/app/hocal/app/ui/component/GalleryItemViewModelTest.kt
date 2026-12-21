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
import javafx.scene.layout.StackPane
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.medium
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.project
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start

/**
 * Tests of [GalleryItemViewModel], loaded through MVVM FX together with its view.
 */
@ExtendWith(ApplicationExtension::class)
class GalleryItemViewModelTest {

    private lateinit var tuple: ViewTuple<GalleryItemView, GalleryItemViewModel>

    private val viewModel: GalleryItemViewModel get() = tuple.viewModel

    /**
     * Loads the view with the real bundle.
     *
     * @param stage the stage the test framework provides; unused
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        tuple = FluentViewLoader.fxmlView(GalleryItemView::class.java)
            .resourceBundle(java.util.ResourceBundle.getBundle("messages/bundle"))
            .root(StackPane())
            .load()
    }

    /**
     * Use case: without a medium there is no name.
     */
    @Test
    fun noMediumHasNoName() {
        assertNull(viewModel.name.value)
    }

    /**
     * Use case: the name is the name of the medium as stored, and a rename in the model, through the model
     * and past it followed by `refresh()`, reaches it.
     */
    @Test
    fun nameFollowsMedium() {
        val project = project(listOf(medium(1, "Picture.png", "png")))
        val model = project.mediaModels[0]
        fx { viewModel.media.set(model) }
        assertEquals("Picture.png", viewModel.name.value)
        fx { model.name = "Renamed" }
        assertEquals("Renamed", viewModel.name.value)
        fx {
            project.pojoOf(model)!!.name = "Past model"
            model.refresh()
        }
        assertEquals("Past model", viewModel.name.value)
    }

    /**
     * Use case: the medium is exchanged; the name of the new medium is shown and a rename of the old one is
     * ignored. Setting `null` clears the name.
     */
    @Test
    fun exchangeReleasesOldMedium() {
        val models = project(listOf(medium(1, "First", "png"), medium(2, "Second", "png"))).mediaModels
        fx { viewModel.media.set(models[0]) }
        fx { viewModel.media.set(models[1]) }
        assertEquals("Second", viewModel.name.value)
        fx { models[0].name = "Changed first" }
        assertEquals("Second", viewModel.name.value)
        fx { viewModel.media.set(null) }
        assertNull(viewModel.name.value)
    }
}
