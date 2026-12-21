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
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.TextMediaPreviewProvider
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.bundle
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.entry
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.medium
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.project
import org.pcsoft.app.hocal.app.ui.component.provider.preview.ImageMediaPreviewProvider
import org.pcsoft.app.hocal.app.ui.component.provider.preview.MediaPreviewProvider
import org.pcsoft.app.hocal.app.ui.component.provider.preview.UnsupportedMediaPreviewProvider
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start

/**
 * Tests of [MediaPreviewViewModel], loaded through MVVM FX together with its view. The registration is driven by
 * calling `onShow` and `onHide` directly.
 */
@ExtendWith(ApplicationExtension::class)
class MediaPreviewViewModelTest {

    private lateinit var tuple: ViewTuple<MediaPreviewView, MediaPreviewViewModel>

    private val viewModel: MediaPreviewViewModel get() = tuple.viewModel

    /**
     * Loads the view with a bundle of its own and the standard providers.
     *
     * @param stage the stage the test framework provides; unused
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        tuple = FluentViewLoader.fxmlView(MediaPreviewView::class.java)
            .resourceBundle(bundle())
            .root(BorderPane())
            .load()
        viewModel.bindMediaPreviewProviders(MediaPreviewProvider.standard())
    }

    private fun choose(vararg extensions: String): MediaPreviewProvider? {
        val model = project(medium(1, "Sample", *extensions)).mediaModels[0]
        fx { viewModel.media.set(model) }
        return viewModel.provider.get()
    }

    /**
     * Use case: the extensions "png" and "jpg", and "PNG" in capitals, belong to the image provider.
     */
    @Test
    fun imageExtensionsChooseImageProvider() {
        assertInstanceOf(ImageMediaPreviewProvider::class.java, choose("png"))
        assertInstanceOf(ImageMediaPreviewProvider::class.java, choose("jpg"))
        assertInstanceOf(ImageMediaPreviewProvider::class.java, choose("PNG"))
    }

    /**
     * Use case: an unknown extension, an empty extension and a medium without history belong to the fallback.
     */
    @Test
    fun otherExtensionsChooseFallback() {
        assertInstanceOf(UnsupportedMediaPreviewProvider::class.java, choose("mp4"))
        assertInstanceOf(UnsupportedMediaPreviewProvider::class.java, choose(""))
        assertInstanceOf(UnsupportedMediaPreviewProvider::class.java, choose())
    }

    /**
     * Use case: the last history entry is the current version and decides the provider.
     */
    @Test
    fun lastHistoryEntryDecides() {
        assertInstanceOf(UnsupportedMediaPreviewProvider::class.java, choose("png", "mp4"))
        assertInstanceOf(ImageMediaPreviewProvider::class.java, choose("mp4", "png"))
    }

    /**
     * Use case: without a medium there is no provider; clearing the medium removes the provider again.
     */
    @Test
    fun noMediumHasNoProvider() {
        assertNull(viewModel.provider.get())
        choose("png")
        fx { viewModel.media.set(null) }
        assertNull(viewModel.provider.get())
    }

    /**
     * Use case: a further provider put before the standard ones is chosen for its extension, the others stay
     * with their providers; the component itself does not change.
     */
    @Test
    fun furtherProviderIsChosenFirst() {
        val custom = TextMediaPreviewProvider()
        viewModel.bindMediaPreviewProviders(listOf(custom) + MediaPreviewProvider.standard())
        assertSame(custom, choose("txt"))
        assertInstanceOf(ImageMediaPreviewProvider::class.java, choose("png"))
        assertInstanceOf(UnsupportedMediaPreviewProvider::class.java, choose("mp4"))
    }

    /**
     * Use case: while on screen, adding, replacing and removing history entries and a write on the plain object
     * followed by `refresh()` change the provider; a change that keeps the provider keeps the same object.
     */
    @Test
    fun shownViewModelFollowsHistory() {
        val project = project(medium(1, "Sample", "png"))
        val model = project.mediaModels[0]
        fx {
            viewModel.media.set(model)
            viewModel.onShow()
        }
        val image = viewModel.provider.get()
        fx { model.history = model.history + entry(900, "jpg") }
        assertSame(image, viewModel.provider.get())
        fx { model.history = model.history + entry(901, "mp4") }
        assertInstanceOf(UnsupportedMediaPreviewProvider::class.java, viewModel.provider.get())
        fx { model.history = listOf(entry(902, "png")) }
        assertInstanceOf(ImageMediaPreviewProvider::class.java, viewModel.provider.get())
        fx { model.history = emptyList() }
        assertInstanceOf(UnsupportedMediaPreviewProvider::class.java, viewModel.provider.get())
        fx { model.history = listOf(entry(903, "png")) }
        fx {
            project.pojoOf(model)!!.history.last().extension = "mp4"
            model.refresh()
        }
        assertInstanceOf(UnsupportedMediaPreviewProvider::class.java, viewModel.provider.get())
    }

    /**
     * Use case: after `onHide` a change of the medium is not noticed; `onShow` chooses again from the current
     * state and a further change is noticed.
     */
    @Test
    fun hiddenViewModelIgnoresChanges() {
        val model = project(medium(1, "Sample", "png")).mediaModels[0]
        fx {
            viewModel.media.set(model)
            viewModel.onShow()
            viewModel.onHide()
        }
        fx { model.history = listOf(entry(900, "mp4")) }
        assertInstanceOf(ImageMediaPreviewProvider::class.java, viewModel.provider.get())
        fx { viewModel.onShow() }
        assertInstanceOf(UnsupportedMediaPreviewProvider::class.java, viewModel.provider.get())
        fx { model.history = listOf(entry(901, "png")) }
        assertInstanceOf(ImageMediaPreviewProvider::class.java, viewModel.provider.get())
    }

    /**
     * Use case: while shown, the medium is exchanged; the old medium is no longer listened to, the new one is.
     * Exchanged while hidden, the new medium is registered on the next `onShow` only.
     */
    @Test
    fun exchangedMediumMovesRegistration() {
        val models = project(medium(1, "First", "png"), medium(2, "Second", "png"), medium(3, "Third", "png")).mediaModels
        fx {
            viewModel.media.set(models[0])
            viewModel.onShow()
            viewModel.media.set(models[1])
        }
        fx { models[0].history = listOf(entry(900, "mp4")) }
        assertInstanceOf(ImageMediaPreviewProvider::class.java, viewModel.provider.get())
        fx { models[1].history = listOf(entry(901, "mp4")) }
        assertInstanceOf(UnsupportedMediaPreviewProvider::class.java, viewModel.provider.get())
        fx {
            viewModel.onHide()
            viewModel.media.set(models[2])
        }
        fx { models[2].history = listOf(entry(902, "mp4")) }
        assertInstanceOf(ImageMediaPreviewProvider::class.java, viewModel.provider.get())
        fx { viewModel.onShow() }
        assertInstanceOf(UnsupportedMediaPreviewProvider::class.java, viewModel.provider.get())
        fx { models[2].history = listOf(entry(903, "png")) }
        assertInstanceOf(ImageMediaPreviewProvider::class.java, viewModel.provider.get())
    }

    /**
     * Use case: `onShow` without a medium registers nothing and chooses no provider.
     */
    @Test
    fun showWithoutMediumRegistersNothing() {
        fx { viewModel.onShow() }
        assertNull(viewModel.provider.get())
    }
}
