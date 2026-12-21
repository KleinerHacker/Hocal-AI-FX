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

package org.pcsoft.app.hocal.app.ui.window

import de.saxsys.mvvmfx.FluentViewLoader
import de.saxsys.mvvmfx.ViewTuple
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyCodeCombination
import javafx.scene.input.KeyCombination
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.folder
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.ProjectStatusBarTestData.media
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.ListResourceBundle
import java.util.Locale
import java.util.ResourceBundle

/**
 * Tests of [MainWindowViewModel], loaded through MVVM FX together with its view, because the bundle is injected
 * by the loader.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowViewModelTest {

    private lateinit var tuple: ViewTuple<MainWindowView, MainWindowViewModel>

    private val model: MainWindowViewModel
        get() = tuple.viewModel

    /**
     * Loads the view with a bundle of its own, so the test does not depend on the shipped texts.
     *
     * @param stage the stage the test framework provides; unused
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        val bundle = object : ListResourceBundle() {
            override fun getContents(): Array<Array<Any>> = arrayOf(
                arrayOf("window.main.title", "Sample Title"),
                arrayOf("window.main.menu.file", "Sample File"),
                arrayOf("window.main.menu.content", "Sample Content"),
                arrayOf("window.main.action.new", "Sample New"),
                arrayOf("window.main.action.open", "Sample Open"),
                arrayOf("window.main.action.save", "Sample Save"),
                arrayOf("window.main.action.saveAs", "Sample Save As"),
                arrayOf("window.main.action.exit", "Sample Exit"),
                arrayOf("window.main.action.export", "Sample Export"),
                arrayOf("window.main.action.import", "Sample Import"),
            )
        }
        tuple = FluentViewLoader.fxmlView(MainWindowView::class.java).resourceBundle(bundle).load()
    }

    private fun all(): List<MainWindowAction> =
        with(model) { listOf(newAction, openAction, saveAction, saveAsAction, exitAction, exportAction, importAction) }

    /**
     * Use case: the view model provides the window title from the bundle the view was loaded with, not a fixed text.
     */
    @Test
    fun titleComesFromTheLoadedBundle() {
        assertEquals("Sample Title", model.title.get())
    }

    /**
     * Use case: the shipped English bundle gives the title `Hocal AI`.
     */
    @Test
    fun shippedBundleGivesProductName() {
        val bundle = ResourceBundle.getBundle("messages/bundle", Locale.ROOT)
        assertEquals("Hocal AI", bundle.getString("window.main.title"))
    }

    /**
     * Use case: every action takes its text from the bundle the view was loaded with, and its icon is named after it.
     */
    @Test
    fun actionsCarryTextAndIcon() {
        assertEquals(
            listOf("Sample New", "Sample Open", "Sample Save", "Sample Save As", "Sample Exit", "Sample Export", "Sample Import"),
            all().map { it.text.get() },
        )
        assertEquals(listOf("new", "open", "save", "save-as", "exit", "export", "import"), all().map { it.icon })
    }

    /**
     * Use case: Open, Save, Save As, Export and Import have the shortcuts Ctrl+O, Ctrl+S, Ctrl+Shift+S, Ctrl+E and
     * Ctrl+I, Exit has Alt+F4 and New has none.
     */
    @Test
    fun actionsCarryTheirShortcuts() {
        assertNull(model.newAction.accelerator)
        assertEquals(KeyCodeCombination(KeyCode.O, KeyCombination.CONTROL_DOWN), model.openAction.accelerator)
        assertEquals(KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN), model.saveAction.accelerator)
        assertEquals(
            KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN, KeyCombination.SHIFT_DOWN),
            model.saveAsAction.accelerator,
        )
        assertEquals(KeyCodeCombination(KeyCode.F4, KeyCombination.ALT_DOWN), model.exitAction.accelerator)
        assertEquals(KeyCodeCombination(KeyCode.E, KeyCombination.CONTROL_DOWN), model.exportAction.accelerator)
        assertEquals(KeyCodeCombination(KeyCode.I, KeyCombination.CONTROL_DOWN), model.importAction.accelerator)
    }

    /**
     * Use case: only New and Exit can be used; the other actions are disabled and do nothing when they are run.
     */
    @Test
    fun onlyNewAndExitAreEnabled() {
        assertTrue(model.newAction.enabled.get())
        assertTrue(model.exitAction.enabled.get())
        assertFalse(model.newAction.disabled.get())
        listOf(model.openAction, model.saveAction, model.saveAsAction, model.exportAction, model.importAction).forEach {
            assertFalse(it.enabled.get())
            assertTrue(it.disabled.get())
            assertFalse(it.run())
        }
    }

    /**
     * Use case: the selection starts at the project root, which is the selection whenever no folder is chosen.
     */
    @Test
    fun selectionStartsAtTheProjectRoot() {
        assertSame(model.project, model.selectedFolder.get())
    }

    /**
     * Use case: "New" puts an empty project into the one existing model: the model object stays the same, and
     * folders and media are gone.
     */
    @Test
    fun newExchangesTheProjectInsideTheSameModel() {
        val project = model.project
        fx {
            project.folders = listOf(folder(1, "Folder", media(10, 2)))
            project.media = media(20, 3)
        }
        assertEquals(1, project.folderModels.size)
        assertEquals(3, project.mediaModels.size)

        var ran = false
        fx { ran = model.newAction.run() }

        assertTrue(ran)
        assertSame(project, model.project)
        assertTrue(project.folderModels.isEmpty())
        assertTrue(project.mediaModels.isEmpty())
    }

    /**
     * Use case: "Exit" hands over to what the window registered; before the window registered anything it is
     * harmless.
     */
    @Test
    fun exitCallsTheHandlerOfTheWindow() {
        assertTrue(model.exitAction.run())
        var calls = 0
        model.onExit = { calls++ }
        assertTrue(model.exitAction.run())
        assertEquals(1, calls)
    }
}
