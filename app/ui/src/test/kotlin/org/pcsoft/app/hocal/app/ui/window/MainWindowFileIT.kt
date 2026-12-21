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

import javafx.stage.Stage
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.folder
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.dialog.PasswordChoice
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import java.util.ResourceBundle
import kotlin.io.path.exists

/**
 * Integration test of "Open", "Save" and "Save As" of the view of the [MainWindow]. The dialogs and file choosers are replaced by
 * handlers of the test, so the questions the user would be asked are recorded and answered by the test; everything
 * else is the real window, project manager and project file.
 *
 * The window loads its bundle in the default language, so the default locale is fixed to English for the whole class
 * and restored afterwards.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowFileIT {

    companion object {
        private var previousLocale: Locale = Locale.getDefault()

        /** Fixes the default locale to English before the first window is built. */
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

    private lateinit var window: MainWindow

    private val bundle: ResourceBundle = ResourceBundle.getBundle("messages/bundle", Locale.ROOT)

    /** Directory of the test, deleted afterwards; holds the project files. */
    @TempDir
    lateinit var directory: Path

    private val errors = mutableListOf<String>()

    private val passwordQuestions = mutableListOf<Path>()

    private var choiceQuestions = 0

    /**
     * Builds the main window the way the application does, with a status file of its own, and replaces its dialogs by
     * recording handlers that cancel.
     *
     * @param stage the stage the test framework provides; unused, because the main window is a stage itself
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        // The project manager is a singleton; every test starts on the empty project.
        ProjectManager.reset()
        window = MainWindow(Files.createTempDirectory("hocal-window-file-it").resolve("status.properties"))
        window.view.showError = { errors += it }
        window.view.askPassword = { file ->
            passwordQuestions.add(file)
            null
        }
        window.view.choosePassword = {
            choiceQuestions++
            PasswordChoice.Cancelled
        }
    }

    /** Leaves an empty project behind, because the project manager is a singleton. */
    @AfterEach
    fun resetProject() {
        fx { ProjectManager.reset() }
    }

    /** Writes a project file named [name] into the directory of the test and leaves the empty project behind. */
    private fun projectFile(name: String, password: String? = null, fileName: String = "$name.hai"): Path {
        val file = directory.resolve(fileName)
        fx {
            ProjectManager.projectProperty.info!!.name = name
            ProjectManager.save(file, password?.toCharArray())
            ProjectManager.reset()
        }
        return file
    }

    private fun projectName(): String = ProjectManager.projectProperty.info!!.name!!

    private fun setProjectName(name: String) = fx { ProjectManager.projectProperty.info!!.name = name }

    /** Tells whether the project file [file] is encrypted, asked on the FX thread like the application does. */
    private fun isEncrypted(file: Path): Boolean {
        var encrypted = false
        fx { encrypted = ProjectManager.requiresPassword(file) }
        return encrypted
    }

    /**
     * Use case: the user opens a plain project file. The file replaces the shown project, is held as its file, the
     * project root is selected and no password is asked for.
     */
    @Test
    fun openReplacesTheProjectWithAPlainFile() {
        val file = projectFile("Plain")
        setProjectName("Before")
        window.view.chooseOpenFile = { file }

        fx { window.view.open() }

        assertEquals("Plain", projectName())
        assertEquals(file, ProjectManager.projectFile)
        assertSame(ProjectManager.projectProperty, window.viewModel.selectedFolder.get())
        assertTrue(passwordQuestions.isEmpty())
        assertTrue(errors.isEmpty())
    }

    /**
     * Use case: the user opens a project file while a folder of the old project is selected. The folder is gone with
     * the old project, so the project root is selected.
     */
    @Test
    fun openSelectsTheProjectRoot() {
        val file = projectFile("Plain")
        fx { ProjectManager.projectProperty.folders = listOf(folder(1, "Folder")) }
        fx { window.viewModel.selectedFolder.set(ProjectManager.projectProperty.folderModels[0]) }
        window.view.chooseOpenFile = { file }

        fx { window.view.open() }

        assertSame(ProjectManager.projectProperty, window.viewModel.selectedFolder.get())
    }

    /**
     * Use case: the user opens an encrypted project file. The password is asked for with that file first, and the file
     * opens with the password the user gives.
     */
    @Test
    fun openOfAnEncryptedFileAsksForThePasswordFirst() {
        val file = projectFile("Secret", password = "secret")
        window.view.chooseOpenFile = { file }
        window.view.askPassword = { asked ->
            passwordQuestions.add(asked)
            "secret".toCharArray()
        }

        fx { window.view.open() }

        assertEquals(listOf(file), passwordQuestions)
        assertEquals("Secret", projectName())
        assertEquals(file, ProjectManager.projectFile)
        assertTrue(errors.isEmpty())
    }

    /**
     * Use case: the user cancels the question for the password. The shown project stays as it is and no error is
     * shown, because the user chose to stop.
     */
    @Test
    fun openCancelledAtThePasswordLeavesTheProject() {
        val file = projectFile("Secret", password = "secret")
        setProjectName("Before")
        window.view.chooseOpenFile = { file }

        fx { window.view.open() }

        assertEquals(listOf(file), passwordQuestions)
        assertEquals("Before", projectName())
        assertNull(ProjectManager.projectFile)
        assertTrue(errors.isEmpty())
    }

    /**
     * Use case: the user gives a wrong password. An error with the file name and the reason "password" is shown and
     * the shown project stays as it is.
     */
    @Test
    fun openWithAWrongPasswordShowsTheErrorAndLeavesTheProject() {
        val file = projectFile("Secret", password = "secret")
        setProjectName("Before")
        window.view.chooseOpenFile = { file }
        window.view.askPassword = { "wrong".toCharArray() }

        fx { window.view.open() }

        assertEquals(1, errors.size)
        assertTrue(errors[0].contains("Secret.hai"), errors[0])
        assertTrue(errors[0].contains(bundle.getString("window.main.error.reason.password")), errors[0])
        assertEquals("Before", projectName())
        assertNull(ProjectManager.projectFile)
    }

    /**
     * Use case: the user opens a file that is no project file. An error with the reason "invalid" is shown and the
     * shown project stays as it is.
     */
    @Test
    fun openOfAnInvalidFileShowsTheErrorAndLeavesTheProject() {
        val file = directory.resolve("broken.hai")
        Files.writeString(file, "this is not a project file")
        setProjectName("Before")
        window.view.chooseOpenFile = { file }

        fx { window.view.open() }

        assertEquals(1, errors.size)
        assertTrue(errors[0].contains("broken.hai"), errors[0])
        assertEquals("Before", projectName())
        assertNull(ProjectManager.projectFile)
    }

    /**
     * Use case: the user opens a file that does not exist any more. The error names the file system as the reason and
     * the shown project stays as it is.
     */
    @Test
    fun openOfAMissingFileShowsTheErrorAndLeavesTheProject() {
        setProjectName("Before")
        window.view.chooseOpenFile = { directory.resolve("missing.hai") }

        fx { window.view.open() }

        assertEquals(1, errors.size)
        assertTrue(errors[0].contains("missing.hai"), errors[0])
        assertTrue(errors[0].contains("The file system reports"), errors[0])
        assertEquals("Before", projectName())
    }

    /**
     * Use case: the user cancels the file chooser of "Open". Nothing is asked and nothing changes.
     */
    @Test
    fun openCancelledAtTheFileChooserDoesNothing() {
        setProjectName("Before")
        window.view.chooseOpenFile = { null }

        fx { window.view.open() }

        assertEquals("Before", projectName())
        assertTrue(passwordQuestions.isEmpty())
        assertTrue(errors.isEmpty())
    }

    /**
     * Use case: "Save" of a project without a file. It behaves like "Save As": the file chooser starts without a file,
     * the password is asked for, and the file is written and held.
     */
    @Test
    fun saveWithoutAFileBehavesLikeSaveAs() {
        val target = directory.resolve("new.hai")
        var current: Path? = directory
        window.view.chooseSaveFile = {
            current = it
            target
        }
        window.view.choosePassword = {
            choiceQuestions++
            PasswordChoice.Unprotected
        }

        fx { window.view.save() }

        assertNull(current)
        assertEquals(1, choiceQuestions)
        assertTrue(target.exists())
        assertEquals(target, ProjectManager.projectFile)
        assertTrue(errors.isEmpty())
    }

    /**
     * Use case: a new project has no name, but a project file needs one. The first save gives it the default name
     * `Untitled`; the name stands in the file as well.
     */
    @Test
    fun saveOfANewProjectGivesItTheDefaultName() {
        val target = directory.resolve("new.hai")
        window.view.chooseSaveFile = { target }
        window.view.choosePassword = { PasswordChoice.Unprotected }

        fx { window.view.saveAs() }

        assertEquals("Untitled", projectName())
        fx { ProjectManager.reset() }
        fx { ProjectManager.load(target) }
        assertEquals("Untitled", projectName())
    }

    /**
     * Use case: a project that has a name keeps it when it is saved as another file, the default name is only for
     * projects without one.
     */
    @Test
    fun saveAsKeepsTheNameOfTheProject() {
        setProjectName("Holiday")
        window.view.chooseSaveFile = { directory.resolve("other.hai") }
        window.view.choosePassword = { PasswordChoice.Unprotected }

        fx { window.view.saveAs() }

        assertEquals("Holiday", projectName())
    }

    /**
     * Use case: the user cancels "Save As" of a new project. The project keeps its empty name, nothing was written.
     */
    @Test
    fun cancelledSaveAsKeepsTheProjectUnnamed() {
        window.view.chooseSaveFile = { directory.resolve("cancelled.hai") }
        window.view.choosePassword = { PasswordChoice.Cancelled }

        fx { window.view.saveAs() }

        assertTrue(projectName().isEmpty())
    }

    /**
     * Use case: "Save" of a project that has a file writes the changes into it and asks nothing.
     */
    @Test
    fun saveWritesIntoTheHeldFileWithoutQuestions() {
        val file = projectFile("Plain")
        window.view.chooseOpenFile = { file }
        fx { window.view.open() }
        setProjectName("Renamed")
        window.view.chooseSaveFile = { error("The file chooser must not be shown") }

        fx { window.view.save() }

        assertEquals(0, choiceQuestions)
        fx { ProjectManager.reset() }
        fx { ProjectManager.load(file) }
        assertEquals("Renamed", projectName())
    }

    /**
     * Use case: "Save" of a project that was opened from an encrypted file writes it encrypted with the same password
     * again, without asking for it.
     */
    @Test
    fun saveKeepsAnEncryptedFileEncrypted() {
        val file = projectFile("Secret", password = "secret")
        window.view.chooseOpenFile = { file }
        window.view.askPassword = { "secret".toCharArray() }
        fx { window.view.open() }
        setProjectName("Renamed")

        fx { window.view.save() }

        assertEquals(0, choiceQuestions)
        assertTrue(isEncrypted(file))
        fx { ProjectManager.load(file, "secret".toCharArray()) }
        assertEquals("Renamed", projectName())
    }

    /**
     * Use case: "Save As" with a chosen password writes an encrypted file, which opens with that password; the file is
     * held from then on.
     */
    @Test
    fun saveAsWithAPasswordWritesAnEncryptedFile() {
        val target = directory.resolve("secret.hai")
        setProjectName("Protected")
        window.view.chooseSaveFile = { target }
        window.view.choosePassword = { PasswordChoice.Protected("secret".toCharArray()) }

        fx { window.view.saveAs() }

        assertTrue(isEncrypted(target))
        assertEquals(target, ProjectManager.projectFile)
        fx { ProjectManager.reset() }
        fx { ProjectManager.load(target, "secret".toCharArray()) }
        assertEquals("Protected", projectName())
        assertTrue(errors.isEmpty())
    }

    /**
     * Use case: "Save As" without a password writes a plain file.
     */
    @Test
    fun saveAsWithoutAPasswordWritesAPlainFile() {
        val target = directory.resolve("plain.hai")
        window.view.chooseSaveFile = { target }
        window.view.choosePassword = { PasswordChoice.Unprotected }

        fx { window.view.saveAs() }

        assertTrue(target.exists())
        assertFalse(isEncrypted(target))
    }

    /**
     * Use case: "Save As" of a project that has a file starts the file chooser with that file, so the user finds the
     * folder and name again.
     */
    @Test
    fun saveAsStartsWithTheHeldFile() {
        val file = projectFile("Plain")
        window.view.chooseOpenFile = { file }
        fx { window.view.open() }
        var current: Path? = null
        window.view.chooseSaveFile = {
            current = it
            null
        }

        fx { window.view.saveAs() }

        assertEquals(file, current)
    }

    /**
     * Use case: the user cancels the file chooser of "Save As". The password is not asked for and nothing is written.
     */
    @Test
    fun saveAsCancelledAtTheFileChooserWritesNothing() {
        window.view.chooseSaveFile = { null }

        fx { window.view.saveAs() }

        assertEquals(0, choiceQuestions)
        assertNull(ProjectManager.projectFile)
        assertTrue(errors.isEmpty())
    }

    /**
     * Use case: the user cancels the choice of the password. Saving is aborted: no file is written and none is held.
     */
    @Test
    fun saveAsCancelledAtThePasswordChoiceWritesNothing() {
        val target = directory.resolve("cancelled.hai")
        window.view.chooseSaveFile = { target }
        window.view.choosePassword = { PasswordChoice.Cancelled }

        fx { window.view.saveAs() }

        assertFalse(target.exists())
        assertNull(ProjectManager.projectFile)
        assertTrue(errors.isEmpty())
    }

    /**
     * Use case: the file system refuses the target of "Save As" (its folder does not exist). An error is shown and no
     * file is held.
     */
    @Test
    fun saveAsToAnUnwritableTargetShowsTheError() {
        val target = directory.resolve("missing").resolve("target.hai")
        window.view.chooseSaveFile = { target }
        window.view.choosePassword = { PasswordChoice.Unprotected }

        fx { window.view.saveAs() }

        assertEquals(1, errors.size)
        assertTrue(errors[0].contains("target.hai"), errors[0])
        assertNull(ProjectManager.projectFile)
    }

    /**
     * Use case: the file system refuses "Save" into the held file (its folder is gone). An error is shown and the file
     * stays the held one.
     */
    @Test
    fun saveToAnUnwritableHeldFileShowsTheError() {
        val folder = Files.createDirectory(directory.resolve("sub"))
        val file = projectFile("Plain", fileName = "sub/plain.hai")
        window.view.chooseOpenFile = { file }
        fx { window.view.open() }
        file.toFile().delete()
        folder.toFile().delete()

        fx { window.view.save() }

        assertEquals(1, errors.size)
        assertTrue(errors[0].contains("plain.hai"), errors[0])
        assertEquals(file, ProjectManager.projectFile)
    }
}
