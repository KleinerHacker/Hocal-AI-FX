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
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.folder
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.ProjectStatusBarTestData.media
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.nio.file.Path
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

    /** Gives the project a file, as a later feature will: the binding to the project manager is released first. */
    private fun giveFile(file: Path?) {
        model.projectFile.unbind()
        model.projectFile.set(file)
    }

    /**
     * Loads the view with a bundle of its own, so the test does not depend on the shipped texts; the FXML needs
     * every key of its menu and toolbar.
     *
     * @param stage the stage the test framework provides; unused
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        // The project manager is a singleton; every test starts on the empty project.
        ProjectManager.reset()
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
     * Use case: the selection starts at the project root, which is the selection whenever no folder is chosen.
     */
    @Test
    fun selectionStartsAtTheProjectRoot() {
        assertSame(ProjectManager.projectProperty, model.selectedFolder.get())
    }

    /**
     * Use case: "New" puts an empty project into the one existing model: the model object stays the same, and
     * folders and media are gone.
     */
    @Test
    fun newExchangesTheProjectInsideTheSameModel() {
        val project = ProjectManager.projectProperty
        fx {
            project.folders = listOf(folder(1, "Folder", media(10, 2)))
            project.media = media(20, 3)
        }
        assertEquals(1, project.folderModels.size)
        assertEquals(3, project.mediaModels.size)

        fx { tuple.codeBehind.newProject() }

        assertSame(project, ProjectManager.projectProperty)
        assertTrue(project.folderModels.isEmpty())
        assertTrue(project.mediaModels.isEmpty())
    }

    /**
     * Use case: "New" while a folder is selected selects the project root again, because the folder is gone.
     */
    @Test
    fun newSelectsTheProjectRoot() {
        val project = ProjectManager.projectProperty
        fx { project.folders = listOf(folder(1, "Folder")) }
        fx { model.selectedFolder.set(project.folderModels[0]) }

        fx { tuple.codeBehind.newProject() }

        assertSame(project, model.selectedFolder.get())
    }

    /**
     * Use case: the project has no file; the title is the product name only, also when the project has a name.
     */
    @Test
    fun titleWithoutFileIsTheProductName() {
        fx { ProjectManager.projectProperty.info!!.name = "Sample Project" }
        assertEquals("Sample Title", model.title.get())
    }

    /**
     * Use case: the project has a file; the title shows the project name in front of the product name and follows
     * a rename of the project.
     */
    @Test
    fun titleWithFileStartsWithTheProjectName() {
        fx {
            ProjectManager.projectProperty.info!!.name = "Sample Project"
            giveFile(Path.of("sample.hai"))
        }
        assertEquals("Sample Project - Sample Title", model.title.get())

        fx { ProjectManager.projectProperty.info!!.name = "Renamed Project" }
        assertEquals("Renamed Project - Sample Title", model.title.get())
    }

    /**
     * Use case: the project has a file but no name; the title shows the name of the file instead.
     */
    @Test
    fun titleWithFileAndWithoutNameShowsTheFileName() {
        fx { giveFile(Path.of("sample.hai")) }
        assertEquals("sample.hai - Sample Title", model.title.get())
    }

    /**
     * Use case: the file of the project is set and removed again; the title follows both steps.
     */
    @Test
    fun titleFollowsTheFileOfTheProject() {
        fx { giveFile(null) }
        assertEquals("Sample Title", model.title.get())

        fx { giveFile(Path.of("sample.hai")) }
        assertEquals("sample.hai - Sample Title", model.title.get())

        fx { giveFile(null) }
        assertEquals("Sample Title", model.title.get())
    }

    /**
     * Use case: "Exit" hands over to what the window registered; before the window registered anything it is
     * harmless.
     */
    @Test
    fun exitCallsTheHandlerOfTheWindow() {
        model.exit()
        var calls = 0
        model.onExit = { calls++ }
        model.exit()
        assertEquals(1, calls)
    }
}
