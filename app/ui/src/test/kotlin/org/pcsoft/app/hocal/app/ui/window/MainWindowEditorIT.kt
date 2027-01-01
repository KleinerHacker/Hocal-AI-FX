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

package org.pcsoft.app.hocal.app.ui.window

import javafx.event.Event
import javafx.scene.control.ButtonType
import javafx.scene.input.Clipboard
import javafx.scene.control.ContextMenu
import javafx.scene.control.DialogPane
import javafx.scene.control.MenuItem
import javafx.scene.control.TreeCell
import javafx.scene.control.TreeItem
import javafx.scene.control.TreeView
import javafx.scene.input.ContextMenuEvent
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import javafx.scene.layout.FlowPane
import javafx.stage.Stage
import javafx.stage.Window
import javafx.stage.WindowEvent
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.VideoSupport
import org.pcsoft.app.hocal.app.ui.component.GalleryItem
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.medium
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeNode
import org.pcsoft.app.hocal.fx.model.FolderStructure
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.video.VideoTools
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import java.util.ResourceBundle
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

/**
 * Integration test of the editor windows opened from the main window: the double click on a tile, one window per medium,
 * what happens to a window when its medium moves or leaves the project, and the questions asked while windows are open.
 * The project holds the pictures "one" and "two" in its root and the empty folders "Images" and "Other".
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowEditorIT {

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

    private val bundle by lazy { ResourceBundle.getBundle("messages/bundle") }

    private lateinit var window: MainWindow
    private lateinit var directory: Path

    /**
     * Saves a project with two pictures and two folders and shows the main window with it, without unsaved changes.
     *
     * @param stage the stage the test framework provides; unused, because the main window is a stage itself
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        ProjectManager.reset(listOf(FolderStructure("Images"), FolderStructure("Other")))
        directory = Files.createTempDirectory("hocal-editor-opening-it")
        ProjectManagerSupport.import(ProjectManager.projectProperty, listOf(picture("one"), picture("two")))
        ProjectManagerSupport.save(directory.resolve("project.hai"))
        Clipboard.getSystemClipboard().clear()
        window = MainWindow(
            directory.resolve("status.yaml"),
            directory.resolve("settings.yaml"),
            directory.resolve("templates"),
            Files.createDirectory(directory.resolve("copies")),
        )
        window.show()
    }

    private var previousTools: VideoTools? = null

    /** Remembers the FFmpeg of the application. */
    @BeforeEach
    fun rememberTools() {
        fx { previousTools = ProjectManager.videoTools }
    }

    /** Closes every window and leaves an empty project behind, because the manager is a singleton. */
    @AfterEach
    fun resetProject() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        fx {
            editors().forEach { it.hide() }
            videoEditors().forEach { it.hide() }
            ProjectManager.videoTools = previousTools
            window.hide()
            ProjectManager.reset()
            Clipboard.getSystemClipboard().clear()
        }
    }

    private fun picture(name: String): Path {
        val file = Files.createTempDirectory(directory, "picture").resolve("$name.png")
        check(ImageIO.write(BufferedImage(20, 10, BufferedImage.TYPE_INT_RGB), "png", file.toFile()))
        return file
    }

    private fun editors(): List<ImageEditorWindow> =
        Window.getWindows().filterIsInstance<ImageEditorWindow>().filter { it.isShowing }

    private fun editor(name: String): ImageEditorWindow = editors().single { it.media?.name == name }

    private fun videoEditors(): List<VideoEditorWindow> =
        Window.getWindows().filterIsInstance<VideoEditorWindow>().filter { it.isShowing }

    // Lets FFmpeg be used and imports a video called "clip" into the saved project.
    private fun importVideo() {
        val programs = VideoSupport.programs()
        fx { ProjectManager.videoTools = VideoTools(programs) }
        val video = VideoSupport.video(programs, Files.createTempDirectory(directory, "video"), "clip.mp4")
        ProjectManagerSupport.import(ProjectManager.projectProperty, listOf(video))
        settle()
        ProjectManagerSupport.save(directory.resolve("project.hai"))
        settle()
    }

    private fun folder(name: String): ProjectFolderModel =
        ProjectManager.projectProperty.folderModels.first { it.name == name }

    private fun names(container: ProjectContainerModel = ProjectManager.projectProperty): List<String?> =
        container.mediaModels.map { it.name }

    private fun model(name: String, container: ProjectContainerModel = ProjectManager.projectProperty): ProjectMediaModel =
        container.mediaModels.first { it.name == name }

    @Suppress("UNCHECKED_CAST")
    private fun tree(): TreeView<ProjectTreeNode> = window.scene.lookup("#treProject") as TreeView<ProjectTreeNode>

    private fun item(name: String): TreeItem<ProjectTreeNode> = tree().root.children.first { it.value.label.get() == name }

    // Shows the folder in the gallery; `null` for the project root.
    private fun show(name: String?) {
        fx { tree().selectionModel.select(if (name == null) tree().root else item(name)) }
        WaitForAsyncUtils.waitForFxEvents()
    }

    private fun tile(name: String): GalleryItem = (window.scene.lookup("#flwMedia") as FlowPane).children
        .filterIsInstance<GalleryItem>().first { it.mediaProperty.get()?.name == name }

    // What a click on a tile sends: the press selects, the click reports how often it was.
    private fun click(name: String, count: Int = 1) {
        fx { sendClick(name, count) }
        WaitForAsyncUtils.waitForFxEvents()
    }

    // The same on the FX thread itself, for a click that opens a dialog.
    private fun sendClick(name: String, count: Int) {
        val tile = tile(name)
        listOf(MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_CLICKED).forEach { type ->
            Event.fireEvent(
                tile,
                MouseEvent(
                    type, 5.0, 5.0, 5.0, 5.0, MouseButton.PRIMARY, count, false, false, false, false,
                    type == MouseEvent.MOUSE_PRESSED, false, false, true, false, true, null,
                ),
            )
        }
    }

    private fun open(name: String) = click(name, 2)

    private fun settle() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        // The windows follow the project one step after it changed.
        WaitForAsyncUtils.waitForFxEvents()
        WaitForAsyncUtils.waitForFxEvents()
    }

    private fun dialog(title: String): DialogPane {
        fun find(): DialogPane? = Window.getWindows()
            .firstOrNull { it.isShowing && (it as? Stage)?.title == title }
            ?.scene?.root as? DialogPane
        WaitForAsyncUtils.waitFor(10, TimeUnit.SECONDS) { find() != null }
        return find()!!
    }

    private fun answer(pane: DialogPane, type: ButtonType) = AlertSupport.press(pane, type)

    private fun answer(pane: DialogPane, text: String) =
        AlertSupport.press(pane, pane.buttonTypes.first { it.text == text })

    private fun deleteKey() = AlertSupport.start {
        Event.fireEvent(window.scene.root, KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.DELETE, false, false, false, false))
    }

    private fun press(id: String) {
        val button = RibbonSupport.button(window.scene, id)
        AlertSupport.start { button.fire() }
        WaitForAsyncUtils.waitForFxEvents()
    }

    // Opens the context menu of a node of the tree, which selects it, and chooses the entry.
    private fun folderEntry(node: () -> TreeItem<ProjectTreeNode>, id: String) {
        fx {
            window.scene.root.applyCss()
            window.scene.root.layout()
            val target = node()
            val cell = tree().lookupAll(".tree-cell").filterIsInstance<TreeCell<*>>().first { it.treeItem === target }
            Event.fireEvent(
                cell,
                ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED, 5.0, 5.0, 100.0, 100.0, false, null),
            )
        }
        val menu = Window.getWindows().filterIsInstance<ContextMenu>().first { it.id == "mnuFolder" && it.isShowing }
        val entry: MenuItem = menu.items.first { it.id == id }
        AlertSupport.start {
            menu.hide()
            entry.fire()
        }
        WaitForAsyncUtils.waitForFxEvents()
    }

    /**
     * Use case: a double click on the tile of a picture opens its editor window, a window of its own without owner that
     * names the medium.
     */
    @Test
    fun doubleClickOnAPictureOpensItsEditor() {
        open("one")

        val editor = editors().single()
        assertEquals("one - Hocal AI", editor.title)
        assertSame(model("one"), editor.media)
        assertNull(editor.owner)
    }

    /**
     * Use case: a double click on the tile of a video opens the video window of it; a second one brings that window to
     * the front instead of opening another.
     */
    @Test
    fun doubleClickOnAVideoOpensItsWindowOnce() {
        importVideo()

        open("clip")
        val window = videoEditors().single()
        open("clip")

        assertEquals("clip - Hocal AI", window.title)
        assertSame(model("clip"), window.media)
        assertNull(window.owner)
        assertSame(window, videoEditors().single())
        assertTrue(editors().isEmpty())
    }

    /** Use case: a picture and a video are open at the same time, each in the window of its kind. */
    @Test
    fun anImageAndAVideoWindowAreOpenTogether() {
        importVideo()

        open("one")
        open("clip")

        assertEquals(listOf("one"), editors().map { it.media?.name })
        assertEquals(listOf("clip"), videoEditors().map { it.media?.name })
    }

    /** Use case: an open video is moved into a folder and deleted there. Its window follows it and then closes. */
    @Test
    fun aVideoWindowFollowsItsMediumAndCloses() {
        importVideo()
        open("clip")
        val window = videoEditors().single()

        fx { ProjectManager.moveMedia(listOf(model("clip")), folder("Images")) }
        settle()
        assertSame(window, videoEditors().single())
        assertSame(model("clip", folder("Images")), window.media)

        fx { ProjectManager.delete(listOf(model("clip", folder("Images")))) }
        settle()
        assertTrue(videoEditors().isEmpty())
    }

    /** Use case: "New" while a video window is open asks first; "Yes" closes it. */
    @Test
    fun newClosesAnOpenVideoWindow() {
        importVideo()
        open("clip")

        press("btnTemplate0")
        answer(dialog("Open editor windows"), ButtonType.YES)
        settle()

        assertTrue(videoEditors().isEmpty())
        assertTrue(names().isEmpty())
    }

    /** Use case: closing the application while a video window is open asks first; "Yes" closes both. */
    @Test
    fun quittingClosesAnOpenVideoWindow() {
        importVideo()
        open("clip")

        AlertSupport.start { window.fireEvent(WindowEvent(window, WindowEvent.WINDOW_CLOSE_REQUEST)) }
        answer(dialog("Open editor windows"), ButtonType.YES)
        settle()

        assertFalse(window.isShowing)
        assertTrue(videoEditors().isEmpty())
    }

    /** Use case: without FFmpeg a double click on a video says why no window opens. */
    @Test
    fun withoutFfmpegAVideoOpensNoWindow() {
        importVideo()
        fx { ProjectManager.videoTools = null }

        AlertSupport.start { sendClick("clip", 2) }
        val error = dialog("Error")

        assertEquals(bundle.getString("window.main.error.videoUnavailable"), error.contentText)
        answer(error, ButtonType.OK)
        assertTrue(videoEditors().isEmpty())
    }

    /** Use case: a single click selects the tile but opens nothing. */
    @Test
    fun singleClickOpensNothing() {
        click("one")

        assertTrue(editors().isEmpty())
    }

    /** Use case: a double click on a medium that is no picture opens nothing. */
    @Test
    fun doubleClickOnAnotherMediumOpensNothing() {
        fx { ProjectManager.projectProperty.media = ProjectManager.projectProperty.media + medium(1, "Notes", "txt") }

        open("Notes")

        assertTrue(editors().isEmpty())
    }

    /** Use case: two media get two editor windows. */
    @Test
    fun twoMediaOpenTwoWindows() {
        open("one")
        open("two")

        assertEquals(setOf("one - Hocal AI", "two - Hocal AI"), editors().map { it.title }.toSet())
    }

    /**
     * Use case: a double click on a medium that is open already opens no second window; the minimized window is restored,
     * comes to the front and gets the focus.
     */
    @Test
    fun anOpenMediumIsBroughtToTheFront() {
        open("one")
        val first = editor("one")
        open("two")
        fx { first.isIconified = true }

        open("one")

        assertEquals(2, editors().size)
        assertSame(first, editor("one"))
        assertFalse(first.isIconified)
        assertTrue(first.isFocused)
    }

    /** Use case: after its window was closed, a medium can be opened again, in a new window. */
    @Test
    fun aClosedMediumCanBeOpenedAgain() {
        open("one")
        val first = editor("one")
        fx { first.hide() }

        open("one")

        assertNotSame(first, editor("one"))
    }

    /**
     * Use case: an open medium is moved into a folder. Its window stays open, edits the medium at its new place and
     * follows a rename there.
     */
    @Test
    fun aMovedMediumKeepsItsWindow() {
        open("one")
        val editor = editor("one")

        fx { ProjectManager.moveMedia(listOf(model("one")), folder("Images")) }
        settle()

        assertSame(editor, editors().single())
        assertSame(model("one", folder("Images")), editor.media)
        fx { ProjectManager.renameMedia(model("one", folder("Images")), "Evening") }
        assertEquals("Evening - Hocal AI", editor.title)
    }

    /** Use case: a medium leaves the project. Its window closes at once, the others stay. */
    @Test
    fun aRemovedMediumClosesItsWindow() {
        open("one")
        open("two")

        fx { ProjectManager.delete(listOf(model("one"))) }
        settle()

        assertEquals(listOf("two"), editors().map { it.media?.name })
    }

    /**
     * Use case: the selected medium that is deleted is open. The question says so; Cancel keeps medium and window, Yes
     * deletes the medium and closes its window.
     */
    @Test
    fun deletingAnOpenMediumIsNotedAndClosesItsWindow() {
        open("one")

        deleteKey()
        val question = dialog("Delete media")
        assertTrue(question.contentText.endsWith(bundle.getString("dialog.openInEditor.one")))
        answer(question, ButtonType.CANCEL)
        assertEquals(1, editors().size)

        deleteKey()
        answer(dialog("Delete media"), ButtonType.YES)
        settle()

        assertTrue(editors().isEmpty())
        assertEquals(listOf("two"), names())
    }

    /** Use case: a medium that is not open is deleted while another one is. The question has no note. */
    @Test
    fun deletingAnotherMediumHasNoNote() {
        open("one")
        click("two")

        deleteKey()
        val question = dialog("Delete media")

        assertEquals(bundle.getString("dialog.deleteMedia.message.one"), question.contentText)
        answer(question, ButtonType.YES)
        settle()
        assertEquals(1, editors().size)
    }

    /** Use case: a folder with an open medium is deleted. The question says so and Yes closes the window. */
    @Test
    fun deletingAFolderWithAnOpenMediumIsNoted() {
        fx { ProjectManager.moveMedia(listOf(model("one")), folder("Images")) }
        settle()
        show("Images")
        open("one")

        folderEntry({ item("Images") }, "mniDelete")
        val question = dialog("Delete folder")
        assertTrue(question.contentText.endsWith(bundle.getString("dialog.openInEditor.folder")))
        answer(question, ButtonType.YES)
        settle()

        assertTrue(editors().isEmpty())
    }

    /**
     * Use case: a cut medium is pasted over an open one of the same name. The second question says that the replaced
     * medium is open; Yes closes its window.
     */
    @Test
    fun replacingAnOpenMediumIsNotedAndClosesItsWindow() {
        ProjectManagerSupport.import(folder("Other"), listOf(picture("one")))
        show("Other")
        open("one")
        show(null)
        click("one")
        press("btnCut")
        show("Other")

        press("btnPaste")
        answer(dialog("Duplicate media"), "Replace")
        val question = dialog("Replace media")
        assertTrue(question.contentText.endsWith(bundle.getString("dialog.openInEditor.one")))
        answer(question, ButtonType.YES)
        settle()

        assertEquals(listOf("one"), names(folder("Other")))
        assertTrue(editors().isEmpty())
    }

    /**
     * Use case: a cut folder replaces one of the same name that holds an open medium. The second question says so; Yes
     * closes the window.
     */
    @Test
    fun replacingAFolderWithAnOpenMediumIsNoted() {
        fx { ProjectManager.moveMedia(listOf(model("one")), folder("Images")) }
        settle()
        show("Images")
        open("one")
        fx { ProjectManager.cutFolder(ProjectManager.createFolder(folder("Other"), "Images")) }

        folderEntry({ tree().root }, "mniPaste")
        answer(dialog("Move folder"), "Replace")
        val question = dialog("Replace folder")
        assertTrue(question.contentText.endsWith(bundle.getString("dialog.openInEditor.folder")))
        answer(question, ButtonType.YES)
        settle()

        assertTrue(editors().isEmpty())
    }

    /** Use case: without an editor window "New" asks nothing about editors and starts the empty project. */
    @Test
    fun noQuestionWithoutEditorWindows() {
        press("btnTemplate0")

        assertFalse(AlertSupport.isShown())
        assertTrue(names().isEmpty())
    }

    /**
     * Use case: "New" and "Open" while an editor window is open ask first; "No" keeps the project and the window.
     */
    @Test
    fun newAndOpenAnsweredNoKeepEverything() {
        open("one")

        press("btnTemplate0")
        val forNew = dialog("Open editor windows")
        assertEquals(bundle.getString("dialog.closeEditors.message.replace"), forNew.contentText)
        answer(forNew, ButtonType.NO)

        press("btnOpen")
        answer(dialog("Open editor windows"), ButtonType.NO)

        assertEquals(listOf("one", "two"), names())
        assertEquals(1, editors().size)
    }

    /** Use case: "New" is confirmed. The empty project replaces the open one and every editor window closes. */
    @Test
    fun newAnsweredYesClosesAllEditorWindows() {
        open("one")
        open("two")

        press("btnTemplate0")
        answer(dialog("Open editor windows"), ButtonType.YES)
        settle()

        assertTrue(names().isEmpty())
        assertTrue(editors().isEmpty())
    }

    /**
     * Use case: after the question about the editor windows the question about unsaved changes follows; cancelling it
     * keeps the project and the windows.
     */
    @Test
    fun cancellingTheUnsavedChangesKeepsTheEditorWindows() {
        open("one")
        fx { ProjectManager.markModified() }

        press("btnTemplate0")
        answer(dialog("Open editor windows"), ButtonType.YES)
        answer(dialog("Unsaved changes"), ButtonType.CANCEL)
        settle()

        assertEquals(listOf("one", "two"), names())
        assertEquals(1, editors().size)
    }

    /** Use case: the file to open cannot be read. The project is not replaced, so the editor windows stay open. */
    @Test
    fun aFailedOpenKeepsTheEditorWindows() {
        val broken = Files.writeString(directory.resolve("broken.hai"), "no project file")
        open("one")
        fx { AppSettings.recordOpened(broken) }

        press("btnRecentFile0")
        answer(dialog("Open editor windows"), ButtonType.YES)
        val error = dialog("Error")
        answer(error, ButtonType.OK)
        settle()

        assertEquals(listOf("one", "two"), names())
        assertEquals(1, editors().size)
    }

    /**
     * Use case: the main window is closed while an editor window is open. The user is asked whether to exit; "No" keeps
     * both windows, "Yes" closes both.
     */
    @Test
    fun quittingAsksAndClosesTheEditorWindows() {
        open("one")

        AlertSupport.start { window.fireEvent(WindowEvent(window, WindowEvent.WINDOW_CLOSE_REQUEST)) }
        val question = dialog("Open editor windows")
        assertEquals(bundle.getString("dialog.closeEditors.message.quit"), question.contentText)
        answer(question, ButtonType.NO)
        assertTrue(window.isShowing)
        assertEquals(1, editors().size)

        AlertSupport.start { window.fireEvent(WindowEvent(window, WindowEvent.WINDOW_CLOSE_REQUEST)) }
        answer(dialog("Open editor windows"), ButtonType.YES)
        settle()

        assertFalse(window.isShowing)
        assertTrue(editors().isEmpty())
    }
}
