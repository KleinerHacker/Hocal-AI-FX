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

import javafx.event.Event
import javafx.scene.control.ButtonType
import javafx.scene.control.Label
import javafx.scene.control.Tooltip
import javafx.scene.image.ImageView
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.layout.VBox
import javafx.stage.Stage
import javafx.stage.Window
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.data.GeneralSettings
import org.pcsoft.app.hocal.app.data.Settings
import org.pcsoft.app.hocal.app.data.SettingsStore
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.component.EntryButton
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.TOOLTIP_KEY
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Integration test of the "File" page of the main window: the templates of "New", the recent files of "Open", the
 * recent folders of "Save" and the actions at the bottom. The choosers of the system behind "Browse" and behind a recent
 * folder cannot be operated; where they start is covered by the test of the dialogs.
 *
 * The window loads its bundle in the default language, so the default locale is fixed to English for the whole class.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowFileMenuIT {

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
    private lateinit var directory: Path
    private lateinit var savedFolder: Path
    private lateinit var projectFile: Path
    private lateinit var missingFile: Path
    private lateinit var savedFile: Path
    private lateinit var settingsFile: Path

    /**
     * Shows the main window with settings that remember an existing project file and a missing one as opened, and as
     * saved a file of a sub folder and one of a folder that does not exist.
     *
     * @param stage the stage the test framework provides; unused, because the main window is a stage itself
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        ProjectManager.reset()
        directory = Files.createTempDirectory("hocal-window-file-it").toAbsolutePath().normalize()
        savedFolder = Files.createDirectory(directory.resolve("saved"))
        projectFile = directory.resolve("holiday.hai")
        missingFile = directory.resolve("gone.hai")
        savedFile = savedFolder.resolve("work.hai")
        ProjectManagerSupport.save(projectFile)
        ProjectManager.reset()
        settingsFile = directory.resolve("settings.yaml")
        SettingsStore(settingsFile).save(
            Settings(
                GeneralSettings(
                    openRecent = listOf(projectFile.toString(), missingFile.toString()),
                    recentlySaved = listOf(savedFile.toString(), directory.resolve("removed/old.hai").toString()),
                ),
            ),
        )
        window = MainWindow(directory.resolve("status.yaml"), settingsFile, directory.resolve("templates"))
        window.show()
    }

    /** Waits until no operation runs any more and leaves an empty project behind, because the manager is a singleton. */
    @AfterEach
    fun resetProject() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        fx { ProjectManager.reset() }
    }

    private fun button(id: String) = RibbonSupport.button(window.scene, id)

    private fun entries(box: String): List<EntryButton> =
        (RibbonSupport.node(window.scene, box) as VBox).children.map { it as EntryButton }

    private fun note(id: String): Label = RibbonSupport.node(window.scene, id) as Label

    private fun isFileTabActive(): Boolean = RibbonSupport.ribbon(window.scene).isFileTabActive

    /**
     * Use case: the user opens the page "Open" and finds the recent files, newest first, each with its name and its
     * full path; the note about an empty list is hidden.
     */
    @Test
    fun openListsTheRecentFiles() {
        val files = entries("boxRecentFiles")

        assertEquals(listOf("holiday.hai", "gone.hai"), files.map { it.title })
        assertEquals(listOf(projectFile.toString(), missingFile.toString()), files.map { it.description })
        assertFalse(note("lblNoRecentFiles").isVisible)
    }

    /**
     * Use case: the settings change while the window is shown: a file that was opened goes to the front, and clearing
     * the recent files empties both pages and shows their notes.
     */
    @Test
    fun listsFollowTheSettings() {
        val other = directory.resolve("other.hai")

        fx { AppSettings.recordOpened(other) }
        assertEquals(listOf("other.hai", "holiday.hai", "gone.hai"), entries("boxRecentFiles").map { it.title })

        fx { AppSettings.apply(clearRecent = true) }
        assertTrue(entries("boxRecentFiles").isEmpty())
        assertTrue(note("lblNoRecentFiles").isVisible)
        assertTrue(entries("boxRecentFolders").isEmpty())
        assertTrue(note("lblNoRecentFolders").isVisible)
    }

    /**
     * Use case: the page "Save" offers the folders of the saved files first, then those of the opened ones, each once
     * and only if it exists, with the name of the folder and its full path.
     */
    @Test
    fun saveListsTheExistingFoldersWithoutDuplicates() {
        val folders = entries("boxRecentFolders")

        assertEquals(listOf("saved", directory.fileName.toString()), folders.map { it.title })
        assertEquals(listOf(savedFolder.toString(), directory.toString()), folders.map { it.description })
    }

    /**
     * Use case: the user clicks a recent file. The backstage closes and the project of the file is loaded.
     */
    @Test
    fun recentFileIsOpened() {
        val entry = button("btnRecentFile0")

        fx { entry.fire() }

        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        WaitForAsyncUtils.waitForFxEvents()
        assertEquals(projectFile, ProjectManager.projectFile)
        assertFalse(isFileTabActive())
    }

    /**
     * Use case: the user clicks a recent file that does not exist any more. The error of "Open" is shown and the file
     * is taken out of the list and of the settings file.
     */
    @Test
    fun missingRecentFileIsReportedAndForgotten() {
        val entry = button("btnRecentFile1")

        AlertSupport.start { entry.fire() }
        val pane = AlertSupport.shown()
        assertTrue(pane.contentText.startsWith("The project file 'gone.hai' could not be opened."))
        AlertSupport.press(pane, ButtonType.OK)

        assertEquals(listOf("holiday.hai"), entries("boxRecentFiles").map { it.title })
        assertEquals(listOf(projectFile.toString()), SettingsStore(settingsFile).load().general.openRecent)
    }

    /**
     * Use case: the user chooses the template structured by media type. The new project holds the folders "Images" and
     * "Videos" and has no unsaved changes; the empty template starts without folders again. The backstage is closed.
     */
    @Test
    fun templatesStartTheirProjects() {
        val mediaTypes = button("btnTemplate1")
        fx { mediaTypes.fire() }

        assertEquals(listOf("Images", "Videos"), ProjectManager.projectProperty.folders.map { it.name })
        assertFalse(ProjectManager.hasUnsavedChanges)
        assertFalse(isFileTabActive())

        val empty = button("btnTemplate0")
        fx { empty.fire() }

        assertTrue(ProjectManager.projectProperty.folders.isEmpty())
    }

    /**
     * Use case: the entries of the templates have the size of the entries of the recent files, each with its icon; an
     * own template without a choice of its own shows the standard icon.
     */
    @Test
    fun templateEntriesHaveTheSizeOfRecentEntries() {
        Files.writeString(directory.resolve("templates").resolve("film.yaml"), "name: Short film\nfolders: []\n")

        val entries = (0..2).map { button("btnTemplate$it") as EntryButton }

        entries.forEach { entry ->
            assertEquals(48, entry.iconSize)
            assertEquals(64.0, entry.entryHeight)
            assertEquals(14.0, entry.titleSize)
            assertFalse(entry.wrapDescription)
            assertEquals(48.0, (entry.graphic.lookup("#icoIcon") as ImageView).image?.width)
        }
    }

    /**
     * Use case: every button and entry of the "File" page says in its tooltip what it does, the actions at the bottom
     * included; the tooltip of an entry also holds its whole description.
     */
    @Test
    fun everyEntryOfTheFilePageExplainsItself() {
        val template = button("btnTemplate0") as EntryButton
        assertEquals(
            "Starts a new project with the folders of this template.\n${template.description}",
            template.tooltip.text,
        )
        val recent = button("btnRecentFile0") as EntryButton
        assertEquals("Opens this project.\n${recent.description}", recent.tooltip.text)
        assertEquals("Choose a project file on your computer and open it.", button("btnFileOpen").tooltip.text)
        assertTrue(button("btnFileSave").tooltip.text.startsWith("Saves the changes"))
        assertTrue(button("btnFileSaveAs").tooltip.text.startsWith("Saves the project as a new file"))
        val folder = button("btnRecentFolder0") as EntryButton
        assertTrue(folder.tooltip.text.startsWith("Saves the project into this folder"))

        val quickActions = listOf("icnSettings", "icnExit").map {
            RibbonSupport.quickAction(window.scene, it)
            (window.scene.lookup("#$it").properties[TOOLTIP_KEY] as Tooltip).text
        }
        assertEquals(listOf("Opens the settings of the application.", "Closes the application."), quickActions)
    }

    /**
     * Use case: the user puts a template file into the templates folder while the application runs. The next opening of
     * the "File" page offers it behind the built-in templates, and choosing it starts a project with its nested folders.
     */
    @Test
    fun ownTemplateOfAFileIsOfferedAndCreatesItsFolders() {
        Files.writeString(
            directory.resolve("templates").resolve("film.yaml"),
            """
            name: Short film
            description: Folders for a film.
            folders:
              - name: Scenes
                folders:
                  - name: Drafts
              - name: Sound
            """.trimIndent(),
        )

        val own = button("btnTemplate2") as EntryButton

        assertEquals("Short film", own.title)
        assertEquals("Folders for a film.", own.description)
        fx { own.fire() }
        val folders = ProjectManager.projectProperty.folderModels
        assertEquals(listOf("Scenes", "Sound"), folders.map { it.name })
        assertEquals(listOf("Drafts"), folders[0].folderModels.map { it.name })
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: the user leaves the "File" page on "Open" and opens it again; "New" is selected again.
     */
    @Test
    fun newIsSelectedWheneverTheFilePageOpens() {
        button("btnFileOpen")
        fx { RibbonSupport.ribbon(window.scene).isFileTabActive = false }

        fx { RibbonSupport.ribbon(window.scene).isFileTabActive = true }

        assertEquals("New", RibbonSupport.backstage(window.scene).selectedItem?.text)
    }

    /**
     * Use case: the user chooses the action "Settings" at the bottom. The backstage closes and the settings window is
     * shown, owned by the main window.
     */
    @Test
    fun settingsActionOpensTheSettingsWindow() {
        val settings = RibbonSupport.quickAction(window.scene, "icnSettings")

        fx { settings.fire() }

        val shown = Window.getWindows().filterIsInstance<SettingsWindow>().single { it.owner === window }
        assertFalse(isFileTabActive())
        fx { shown.close() }
    }

    /**
     * Use case: the user presses Ctrl+Shift+S while a save runs. "Save As" is disabled then, so the shortcut does
     * nothing: no chooser and no question, and the running save ends as usual.
     */
    @Test
    fun shortcutOfDisabledSaveAsDoesNothing() {
        val target = directory.resolve("busy.hai")

        fx {
            ProjectManager.save(target)
            Event.fireEvent(
                window.scene.root,
                KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.S, true, true, false, false),
            )
        }

        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        WaitForAsyncUtils.waitForFxEvents()
        assertFalse(AlertSupport.isShown())
        assertEquals(target, ProjectManager.projectFile)
    }
}
