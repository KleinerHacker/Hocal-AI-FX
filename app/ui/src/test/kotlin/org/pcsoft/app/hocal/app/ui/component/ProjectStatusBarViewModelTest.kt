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
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.stage.Stage
import org.controlsfx.control.StatusBar
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.project
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.ProjectStatusBarTestData.media
import org.pcsoft.app.hocal.app.ui.component.ProjectStatusBarTestData.sampleProject
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.*

/**
 * Tests of [ProjectStatusBarViewModel], loaded through MVVM FX together with its view. The selection is a property
 * owned by the test and handed over to the view model, as the caller does it. The model is observed after
 * [ProjectStatusBarViewModel.onShow], the way the view does it when the component comes on screen.
 *
 * Numbers are formatted in the default locale, so it is fixed to English for the whole class and restored afterwards.
 */
@ExtendWith(ApplicationExtension::class)
class ProjectStatusBarViewModelTest {

    companion object {
        private var previousLocale: Locale = Locale.getDefault()

        /** Fixes the default locale to English before the first view is loaded. */
        @JvmStatic
        @BeforeAll
        fun useEnglish() {
            previousLocale = Locale.getDefault()
            Locale.setDefault(Locale.ENGLISH)
        }

        /** Restores the default locale of the machine. */
        @JvmStatic
        @AfterAll
        fun restoreLocale() {
            Locale.setDefault(previousLocale)
        }
    }

    private val selection: ObjectProperty<ProjectContainerModel?> = SimpleObjectProperty()

    /**
     * Prepares the toolkit; the view models are loaded by the tests, each bound to its own project.
     *
     * @param stage the stage the test framework provides; unused
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        // Nothing to show: the view model is tested on its own.
    }

    private fun load(model: ProjectProperty, locale: Locale = Locale.ROOT): ProjectStatusBarViewModel {
        var result: ProjectStatusBarViewModel? = null
        fx {
            val tuple = FluentViewLoader.fxmlView(ProjectStatusBarView::class.java)
                .resourceBundle(ResourceBundle.getBundle("messages/bundle", locale))
                .root(StatusBar())
                .load()
            tuple.viewModel.projectModel.set(model)
            tuple.viewModel.selectedFolder.bind(selection)
            result = tuple.viewModel
        }
        return result!!
    }

    /**
     * Use case: an empty project and no selection count 0 and both texts show 0.
     */
    @Test
    fun nothingCountsZero() {
        val viewModel = load(project(emptyList()))
        assertEquals(0, viewModel.totalCount.get())
        assertEquals(0, viewModel.folderCount.get())
        assertEquals("All media: 0", viewModel.totalText.value)
        assertEquals("In folder: 0", viewModel.folderText.value)
    }

    /**
     * Use case: the total counts the media of the root and of every folder at any depth.
     */
    @Test
    fun totalCountsAllDepths() {
        val viewModel = load(sampleProject())
        assertEquals(9, viewModel.totalCount.get())
        assertEquals("All media: 9", viewModel.totalText.value)
    }

    /**
     * Use case: a project that the caller gives after the first one, while the component is already bound, is
     * counted from then on.
     */
    @Test
    fun projectWrittenLaterIsCounted() {
        val viewModel = load(project(emptyList()))
        assertEquals(0, viewModel.totalCount.get())
        fx { viewModel.projectModel.set(sampleProject()) }
        assertEquals(9, viewModel.totalCount.get())
        assertEquals("All media: 9", viewModel.totalText.value)
    }

    /**
     * Use case: the folder count holds only the media lying directly in the selected container; the root does not
     * count the media of its folders, a folder not those of its sub folders; a container without media and no
     * selection count 0.
     */
    @Test
    fun folderCountIsDirectOnly() {
        val sample = sampleProject()
        val viewModel = load(sample)
        fx { selection.set(sample) }
        assertEquals(2, viewModel.folderCount.get())
        fx { selection.set(sample.folderModels[0]) }
        assertEquals(3, viewModel.folderCount.get())
        assertEquals("In folder: 3", viewModel.folderText.value)
        fx { selection.set(sample.folderModels[0].folderModels[0]) }
        assertEquals(4, viewModel.folderCount.get())
        fx { selection.set(sample.folderModels[1]) }
        assertEquals(0, viewModel.folderCount.get())
        fx { selection.set(null) }
        assertEquals(0, viewModel.folderCount.get())
    }

    /**
     * Use case: while shown, a change anywhere in the tree changes the counts, also a write past the property
     * model followed by a refresh; several writes in a row end in the right count.
     */
    @Test
    fun countsFollowModelWhileShown() {
        val sample = sampleProject()
        val viewModel = load(sample)
        fx { selection.set(sample.folderModels[0]) }
        fx { viewModel.onShow() }
        assertEquals(9, viewModel.totalCount.get())
        fx { sample.folderModels[0].folderModels[0].let { it.media = it.media + media(500, 2) } }
        assertEquals(11, viewModel.totalCount.get())
        assertEquals(3, viewModel.folderCount.get())
        fx {
            sample.pojoOf(sample.folderModels[0])!!.media.addAll(media(600, 1))
            sample.refresh()
        }
        assertEquals(12, viewModel.totalCount.get())
        assertEquals(4, viewModel.folderCount.get())
        fx {
            sample.media = sample.media + media(610, 1)
            sample.media = sample.media + media(620, 1)
            sample.media = sample.media + media(630, 1)
        }
        assertEquals(15, viewModel.totalCount.get())
    }

    /**
     * Use case: the Project inside the model is exchanged; the counts follow, with the project root as
     * selection.
     */
    @Test
    fun innerProjectExchangedFollows() {
        val sample = sampleProject()
        val viewModel = load(sample)
        fx { selection.set(sample) }
        fx { viewModel.onShow() }
        assertEquals(9, viewModel.totalCount.get())
        fx { sample.set(project(media(700, 1)).get()) }
        assertEquals(1, viewModel.totalCount.get())
        assertEquals(1, viewModel.folderCount.get())
        fx { sample.media = sample.media + media(710, 1) }
        assertEquals(2, viewModel.totalCount.get())
    }

    /**
     * Use case: after the component left the screen a change is not reported; the count read before still stands,
     * and coming back calculates the counts afresh.
     */
    @Test
    fun hiddenModelIsReleasedAndRecalculatedOnShow() {
        val sample = sampleProject()
        val viewModel = load(sample)
        fx { viewModel.onShow() }
        assertEquals(9, viewModel.totalCount.get())
        fx { viewModel.onHide() }
        fx { sample.media = sample.media + media(500, 1) }
        assertEquals(9, viewModel.totalCount.get())
        fx { viewModel.onShow() }
        assertEquals(10, viewModel.totalCount.get())
    }

    /**
     * Use case: a large number is written with the grouping of the language of the default locale.
     */
    @Test
    fun largeNumbersAreGrouped() {
        val viewModel = load(project(media(1, 1_234)))
        assertEquals("All media: 1,234", viewModel.totalText.value)
    }

    /**
     * Use case: with the German bundle and the German default locale the German text is shown and the number is
     * grouped the German way; the default locale is restored afterwards.
     */
    @Test
    fun germanBundleGivesGermanText() {
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMAN)
            val model = project(media(1, 1_234))
            val german = load(model, Locale.GERMAN)
            fx { selection.set(model) }
            assertTrue(german.totalText.value.contains("1.234"))
            assertTrue(german.folderText.value.contains("1.234"))
            assertFalse(german.totalText.value.contains("All media"))
            assertFalse(german.folderText.value.contains("In folder"))
        } finally {
            Locale.setDefault(before)
        }
    }
}
