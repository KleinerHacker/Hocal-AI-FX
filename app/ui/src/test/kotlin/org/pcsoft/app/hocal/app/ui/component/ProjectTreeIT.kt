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

import javafx.scene.layout.HBox
import java.nio.file.Path
import java.nio.file.Files
import org.junit.jupiter.api.io.TempDir
import javafx.scene.control.Label
import org.pcsoft.app.hocal.app.ui.DragSupport
import javafx.collections.ListChangeListener
import javafx.event.Event
import javafx.event.EventHandler
import javafx.scene.control.ContextMenu
import javafx.scene.control.MenuItem
import javafx.scene.control.SelectionMode
import javafx.scene.input.ContextMenuEvent
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.stage.Window
import javafx.scene.control.TreeCell
import javafx.scene.control.TreeItem
import javafx.scene.control.TreeView
import javafx.scene.image.ImageView
import javafx.scene.layout.StackPane
import javafx.scene.Scene
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeTestData.folder
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeTestData.fx
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeTestData.id
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeTestData.info
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeTestData.standard
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.api.FxRobot
import java.util.ResourceBundle

/**
 * Integration test of the project tree: the component is shown in a real stage on the headless toolkit and the
 * checks are made on the real `TreeView`, its items and its cells.
 */
@ExtendWith(ApplicationExtension::class)
class ProjectTreeIT {

    private lateinit var stage: Stage
    private lateinit var holder: StackPane
    private lateinit var component: ProjectTree
    private lateinit var project: ProjectProperty
    private var dragStateCleared = false

    /**
     * Shows the component with the standard project bound to it.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        this.stage = stage
        project = standard()
        component = ProjectTree()
        component.projectProperty().set(project)
        component.projectNameProperty().set("Sample Project")
        holder = StackPane(component)
        stage.scene = Scene(holder, 400.0, 400.0)
        stage.show()
    }

    @Suppress("UNCHECKED_CAST")
    private fun tree(): TreeView<ProjectTreeNode> =
        component.lookup("#treProject") as TreeView<ProjectTreeNode>

    private fun find(model: ProjectContainerModel, from: TreeItem<ProjectTreeNode>? = tree().root): TreeItem<ProjectTreeNode>? {
        if (from == null) return null
        if (from.value.model === model) return from
        return from.children.firstNotNullOfOrNull { find(model, it) }
    }

    private fun cellOf(item: TreeItem<ProjectTreeNode>): TreeCell<*>? =
        tree().lookupAll(".tree-cell").filterIsInstance<TreeCell<*>>().firstOrNull { it.treeItem === item }

    private fun iconOf(item: TreeItem<ProjectTreeNode>): Any? =
        (cellOf(item)?.graphic as? ImageView)?.userData

    private fun addFolder(number: Long) {
        fx { project.folders = project.folders + folder(number, "Added $number") }
    }

    private fun rootChildren(): Int = tree().root.children.size

    /**
     * Use case: the tree shows the project as its root with the project name, and below it the two folders.
     */
    @Test
    fun rootShowsProjectNameAndFolders() {
        assertSame(project, tree().root.value.model)
        assertEquals("Sample Project", cellOf(tree().root)!!.text)
        assertEquals(listOf("Branch A", "Branch B"), tree().root.children.map { (it.value.model as ProjectFolderModel).name })
    }

    /**
     * Use case: the project is bound at the start; the tree is built and the project root is the selection, as row and as
     * selected folder.
     */
    @Test
    fun boundProjectBuildsTreeAndSelectsRoot() {
        assertSame(tree().root, tree().selectionModel.selectedItem)
        assertSame(project, component.selectedFolderProperty().get())
        assertEquals(2, rootChildren())
    }

    /**
     * Use case: the project is not bound when the component is built; there is no tree and no selection until the project
     * arrives, which builds the tree and selects the project root.
     */
    @Test
    fun treeIsBuiltWhenTheProjectArrives() {
        lateinit var other: ProjectTree
        fx { other = ProjectTree() }
        val otherTree = other.lookup("#treProject") as TreeView<*>
        assertEquals(null, otherTree.root)
        assertEquals(null, other.selectedFolderProperty().get())

        val model = standard()
        fx { other.projectProperty().set(model) }

        assertSame(model, otherTree.root.value.let { (it as ProjectTreeNode).model })
        assertSame(model, other.selectedFolderProperty().get())
    }

    /**
     * Use case: a node of a foreign project is written as selection from outside; the selection falls back to the project
     * root.
     */
    @Test
    fun foreignSelectionFallsBackToRoot() {
        val foreign = standard()
        fx { component.selectedFolderProperty().set(foreign.folderModels[0]) }
        assertSame(project, component.selectedFolderProperty().get())
        assertSame(tree().root, tree().selectionModel.selectedItem)
    }

    /**
     * Use case: a choice of the tree reported while the items are being updated is only an echo of that update; it is not
     * written to the selected folder, and the selection ends on the project root.
     */
    @Test
    fun choiceDuringUpdateIsIgnored() {
        fx { component.selectedFolderProperty().set(project.folderModels[0]) }
        val previous = component.selectedFolderProperty().get()
        var seen: ProjectContainerModel? = null
        tree().root.children.addListener(ListChangeListener {
            if (tree().root.children.isNotEmpty()) {
                tree().selectionModel.select(tree().root.children[0])
                seen = component.selectedFolderProperty().get()
            }
        })
        fx { project.set(Project(info(), mutableListOf(folder(7, "Only")))) }
        assertSame(previous, seen)
        assertSame(project, component.selectedFolderProperty().get())
    }

    /**
     * Use case: a folder is added; the items of the unchanged folders are the very same objects as before, so their
     * expanded state survives.
     */
    @Test
    fun unchangedFoldersKeepTheirItems() {
        val before = tree().root.children[1]
        val node = before.value
        addFolder(9)
        assertSame(before, tree().root.children[1])
        assertSame(node, tree().root.children[1].value)
    }

    /**
     * Use case: media files of the project are not shown; only folders are nodes of the tree.
     */
    @Test
    fun mediaAreNotShown() {
        fx {
            project.get()!!.media.add(ProjectMedia(id(50), "Picture"))
            project.refresh()
        }
        assertEquals(2, rootChildren())
        assertTrue(tree().root.children.all { it.children.size == 1 })
    }

    /**
     * Use case: the name of a folder is written through the model; the node shows the new name.
     */
    @Test
    fun renamedFolderShowsNewName() {
        fx { project.folderModels[0].name = "Renamed" }
        assertEquals("Renamed", cellOf(find(project.folderModels[0])!!)!!.text)
    }

    /**
     * Use case: the name of the project is written from outside, as the window does with the name of the project
     * file; the cell of the root shows the new name.
     */
    @Test
    fun renamedProjectShowsNewName() {
        fx { component.projectNameProperty().set("Edited Project") }
        assertEquals("Edited Project", cellOf(tree().root)!!.text)
    }

    /**
     * Use case: the project has unsaved changes, written from outside; the root shows an asterisk behind its text, with and
     * without a project name, and a folder never does.
     */
    @Test
    fun modifiedProjectShowsAnAsterisk() {
        fx { component.modifiedProperty().set(true) }
        assertEquals("Sample Project*", cellOf(tree().root)!!.text)
        assertEquals("Branch A", cellOf(find(project.folderModels[0])!!)!!.text)

        fx { component.projectNameProperty().set(null) }
        val defaultText = ResourceBundle.getBundle("messages/bundle").getString("component.projectTree.root")
        assertEquals("$defaultText*", cellOf(tree().root)!!.text)

        fx { component.modifiedProperty().set(false) }
        assertEquals(defaultText, cellOf(tree().root)!!.text)
    }

    /**
     * Use case: a folder is added to the project and a subfolder to a folder through the model; both
     * appear in the tree.
     */
    @Test
    fun addedFoldersAppear() {
        addFolder(10)
        val branchA = project.folderModels[0]
        fx { branchA.folders = branchA.folders + folder(11, "Child") }
        assertEquals(3, rootChildren())
        assertEquals(2, find(branchA)!!.children.size)
    }

    /**
     * Use case: a folder is removed through the model; its node disappears and the others stay.
     */
    @Test
    fun removedFolderDisappears() {
        val remaining = project.folderModels[1]
        fx { project.folders = project.folders.drop(1) }
        assertEquals(1, rootChildren())
        assertSame(remaining, tree().root.children[0].value.model)
    }

    /**
     * Use case: a folder is exchanged for another object; the node follows the new folder.
     */
    @Test
    fun exchangedFolderIsFollowed() {
        fx { project.folders = listOf(folder(20, "Replacement")) + project.folders.drop(1) }
        assertEquals(2, rootChildren())
        assertEquals("Replacement", cellOf(tree().root.children[0])!!.text)
        assertSame(project.folderModels[0], tree().root.children[0].value.model)
    }

    /**
     * Use case: a name is written on the plain object past the model and the model is refreshed; the
     * tree shows it.
     */
    @Test
    fun writeBeyondModelThenRefreshReachesTree() {
        fx {
            project.get()!!.folders[0].name = "Direct"
            project.get()!!.folders.add(folder(30, "Direct Added"))
            project.refresh()
        }
        assertEquals(3, rootChildren())
        assertEquals("Direct", cellOf(tree().root.children[0])!!.text)
    }

    /**
     * Use case: the user selects a folder; the selected folder property holds that very model.
     */
    @Test
    fun selectingFolderWritesSelection() {
        val branchB = project.folderModels[1]
        fx { tree().selectionModel.select(find(branchB)) }
        assertSame(branchB, component.selectedFolderProperty().get())
    }

    /**
     * Use case: the user selects the root; the selection is the project model, not a folder.
     */
    @Test
    fun selectingRootWritesProject() {
        fx { tree().selectionModel.select(find(project.folderModels[0])) }
        fx { tree().selectionModel.select(tree().root) }
        assertSame(project, component.selectedFolderProperty().get())
    }

    /**
     * Use case: the selection is written from outside; the tree selects that node, also the project root.
     */
    @Test
    fun outsideSelectionSelectsNode() {
        val branchB = project.folderModels[1]
        fx { component.selectedFolderProperty().set(branchB) }
        assertSame(branchB, tree().selectionModel.selectedItem.value.model)
        fx { component.selectedFolderProperty().set(project) }
        assertSame(project, tree().selectionModel.selectedItem.value.model)
    }

    /**
     * Use case: the selection is written from outside for a folder inside a collapsed branch; the selection of the
     * tree opens the branch on its own, so the selected node is on a visible row.
     */
    @Test
    fun outsideSelectionOpensCollapsedParents() {
        val branchB = project.folderModels[1]
        val sameB = branchB.folderModels[0]
        assertEquals(false, find(branchB)!!.isExpanded)

        fx { component.selectedFolderProperty().set(sameB) }

        assertTrue(find(branchB)!!.isExpanded)
        assertSame(sameB, tree().selectionModel.selectedItem.value.model)
        assertTrue(tree().getRow(find(sameB)) >= 0)
    }

    /**
     * Use case: two folders equal by value live in different branches; the selection and the expanded state stay
     * on the right one when folders are added and removed elsewhere.
     */
    @Test
    fun selectionAndExpandedStateSurviveOtherChangesByIdentity() {
        val branchA = project.folderModels[0]
        val branchB = project.folderModels[1]
        val sameB = branchB.folderModels[0]
        fx { find(branchB)!!.isExpanded = true }
        fx { component.selectedFolderProperty().set(sameB) }
        addFolder(40)
        fx { branchA.folders = emptyList() }
        assertSame(sameB, component.selectedFolderProperty().get())
        assertSame(sameB, tree().selectionModel.selectedItem.value.model)
        assertTrue(find(branchB)!!.isExpanded)
        assertEquals(false, find(branchA)!!.isExpanded)
    }

    /**
     * Use case: the selected folder is removed from the model; the selection falls back to the project root.
     */
    @Test
    fun removingSelectedFolderSelectsRoot() {
        val branchB = project.folderModels[1]
        fx { component.selectedFolderProperty().set(branchB) }
        fx { project.folders = project.folders.take(1) }
        assertSame(project, component.selectedFolderProperty().get())
        assertSame(tree().root, tree().selectionModel.selectedItem)
    }

    /**
     * Use case: a project without a name shows the text of the message bundle as its root label.
     */
    @Test
    fun rootShowsBundleTextWithoutProjectName() {
        fx {
            component.projectNameProperty().set(" ")
        }
        val expected = ResourceBundle.getBundle("messages/bundle").getString("component.projectTree.root")
        assertEquals(expected, cellOf(tree().root)!!.text)
        fx { component.projectNameProperty().set(null) }
        assertEquals(expected, cellOf(tree().root)!!.text)
        assertEquals("Branch A", cellOf(find(project.folderModels[0])!!)!!.text)
    }

    /**
     * Use case: the project inside the model is exchanged (the case of a reset); the tree follows, the
     * root stays the very same item and a selected folder falls back to the project root.
     */
    @Test
    fun exchangedProjectContentIsFollowed() {
        val root = tree().root
        fx { component.selectedFolderProperty().set(project.folderModels[0]) }
        fx { project.set(Project(info(), mutableListOf(folder(60, "Only")))) }
        assertSame(root, tree().root)
        assertSame(project, tree().root.value.model)
        assertEquals("Sample Project", cellOf(tree().root)!!.text)
        assertEquals(1, rootChildren())
        assertSame(project.folderModels[0], tree().root.children[0].value.model)
        assertSame(project, component.selectedFolderProperty().get())
        assertSame(root, tree().selectionModel.selectedItem)
    }

    private fun assertOffScreenIsIgnored(leave: () -> Unit, back: () -> Unit) {
        fx(leave)
        addFolder(70)
        assertEquals(2, rootChildren())
        fx(back)
        assertEquals(3, rootChildren())
        addFolder(71)
        assertEquals(4, rootChildren())
    }

    /**
     * Use case: the component is set invisible; changes are not processed, and showing it again restores the
     * registration.
     */
    @Test
    fun invisibleComponentIgnoresChanges() {
        assertOffScreenIsIgnored({ component.isVisible = false }, { component.isVisible = true })
    }

    /**
     * Use case: the component is removed from the scene; changes are not processed, and adding it again restores
     * the registration.
     */
    @Test
    fun removedComponentIgnoresChanges() {
        assertOffScreenIsIgnored({ holder.children.remove(component) }, { holder.children.add(component) })
    }

    /**
     * Use case: the window is hidden; changes are not processed, and showing it again restores the registration.
     */
    @Test
    fun hiddenWindowIgnoresChanges() {
        assertOffScreenIsIgnored({ stage.hide() }, { stage.show() })
    }

    /**
     * Use case: the icon of a node follows its expanded state; the root is open at the start, a folder closed, and
     * both change when the user expands or collapses.
     */
    @Test
    fun iconFollowsExpandedState() {
        val root = tree().root
        val branchA = find(project.folderModels[0])!!
        assertEquals("folder-open", iconOf(root))
        assertEquals("folder", iconOf(branchA))
        fx { branchA.isExpanded = true }
        assertEquals("folder-open", iconOf(branchA))
        fx { branchA.isExpanded = false }
        assertEquals("folder", iconOf(branchA))
        fx { root.isExpanded = false }
        assertNotNull(cellOf(root))
        assertEquals("folder", iconOf(root))
    }

    private fun rightClick(cell: TreeCell<*>) = fx {
        Event.fireEvent(
            cell,
            ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED, 5.0, 5.0, 100.0, 100.0, false, null),
        )
    }

    // The context menu is a window of its own while it shows; TestFX reaches it by the id of the FXML.
    private fun menu(): ContextMenu? =
        Window.getWindows().filterIsInstance<ContextMenu>().firstOrNull { it.id == "mnuFolder" && it.isShowing }

    private fun entry(id: String): MenuItem = menu()!!.items.first { it.id == id }

    private fun disabledEntries(): Set<String> = menu()!!.items.filter { it.isDisable }.mapNotNull { it.id }.toSet()

    private fun openMenuOn(model: ProjectContainerModel) = rightClick(cellOf(find(model)!!)!!)

    /**
     * Use case: a right click on a folder selects it and opens the menu with its entries in their order; every entry of
     * a folder is enabled.
     */
    @Test
    fun rightClickSelectsAndOpensTheMenu() {
        val branchB = project.folderModels[1]

        openMenuOn(branchB)

        assertSame(branchB, component.selectedFolderProperty().get())
        assertEquals(
            listOf("mniNew", "mniRename", null, "mniCut", "mniCopy", "mniPaste", null, "mniDelete", null, "mniProperties"),
            menu()!!.items.map { it.id },
        )
        assertEquals(emptySet<String>(), disabledEntries())
        fx { menu()!!.hide() }
    }

    /**
     * Use case: the project root can neither be renamed, cut, copied nor deleted.
     */
    @Test
    fun projectRootDisablesItsEntries() {
        openMenuOn(project)

        assertEquals(setOf("mniRename", "mniCut", "mniCopy", "mniDelete"), disabledEntries())
        fx { menu()!!.hide() }
    }

    /**
     * Use case: the caller disables changing, pasting and deleting; the entries follow.
     */
    @Test
    fun entriesFollowTheDisabledProperties() {
        openMenuOn(project.folderModels[0])

        fx { component.changeDisabledProperty().set(true) }
        assertEquals(setOf("mniNew", "mniRename"), disabledEntries())

        fx {
            component.changeDisabledProperty().set(false)
            component.pasteDisabledProperty().set(true)
            component.deleteDisabledProperty().set(true)
        }
        assertEquals(setOf("mniPaste", "mniDelete"), disabledEntries())
        fx { menu()!!.hide() }
    }

    /**
     * Use case: every entry hands over to the handler the caller wrote for it.
     */
    @Test
    fun entriesCallTheirHandlers() {
        val calls = mutableListOf<String>()
        fx {
            component.onNewFolder = EventHandler { calls.add("new") }
            component.onRenameFolder = EventHandler { calls.add("rename") }
            component.onCutFolder = EventHandler { calls.add("cut") }
            component.onCopyFolder = EventHandler { calls.add("copy") }
            component.onPaste = EventHandler { calls.add("paste") }
            component.onDeleteFolder = EventHandler { calls.add("delete") }
            component.onShowProperties = EventHandler { calls.add("properties") }
        }
        openMenuOn(project.folderModels[0])

        val ids = listOf("mniNew", "mniRename", "mniCut", "mniCopy", "mniPaste", "mniDelete", "mniProperties")
        fx { ids.map(::entry).forEach { it.fire() } }

        assertEquals(listOf("new", "rename", "cut", "copy", "paste", "delete", "properties"), calls)
    }

    private fun pressKey(code: KeyCode, ctrl: Boolean = false) = fx {
        Event.fireEvent(tree(), KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, ctrl, false, false))
    }

    private fun recordKeys(): List<String> {
        val calls = mutableListOf<String>()
        fx {
            component.onRenameFolder = EventHandler { calls.add("rename") }
            component.onCutFolder = EventHandler { calls.add("cut") }
            component.onCopyFolder = EventHandler { calls.add("copy") }
            component.onPaste = EventHandler { calls.add("paste") }
            component.onDeleteFolder = EventHandler { calls.add("delete") }
        }
        return calls
    }

    private fun pressAllShortcuts() {
        pressKey(KeyCode.F2)
        pressKey(KeyCode.X, ctrl = true)
        pressKey(KeyCode.C, ctrl = true)
        pressKey(KeyCode.V, ctrl = true)
        pressKey(KeyCode.DELETE)
    }

    /**
     * Use case: F2, Ctrl+X, Ctrl+C, Ctrl+V and Delete on the tree do what the entries of the menu do for the folder.
     */
    @Test
    fun shortcutsActOnTheSelectedFolder() {
        val calls = recordKeys()
        fx { component.selectedFolderProperty().set(project.folderModels[0]) }

        pressAllShortcuts()

        assertEquals(listOf("rename", "cut", "copy", "paste", "delete"), calls)
    }

    /**
     * Use case: a shortcut whose entry is disabled does nothing: on the project root only "Paste" works, and it follows
     * what the caller says.
     */
    @Test
    fun disabledShortcutsDoNothing() {
        val calls = recordKeys()

        pressAllShortcuts()
        assertEquals(listOf("paste"), calls)

        fx { component.pasteDisabledProperty().set(true) }
        pressAllShortcuts()
        assertEquals(listOf("paste"), calls)
    }

    /**
     * Use case: a right click beside the nodes opens no menu and keeps the selection.
     */
    @Test
    fun emptySpaceOpensNoMenu() {
        val empty = tree().lookupAll(".tree-cell").filterIsInstance<TreeCell<*>>().first { it.isEmpty }

        rightClick(empty)

        assertNull(menu())
        assertSame(project, component.selectedFolderProperty().get())
    }

    /**
     * Use case: only one node of the tree can be selected at a time.
     */
    @Test
    fun onlyOneNodeCanBeSelected() {
        assertEquals(SelectionMode.SINGLE, tree().selectionModel.selectionMode)
        fx {
            tree().selectionModel.select(1)
            tree().selectionModel.select(2)
        }
        assertEquals(1, tree().selectionModel.selectedItems.size)
    }

    // Records what the tree asks to move, as "name>target".
    private fun recordMoves(): List<String> {
        val moves = mutableListOf<String>()
        fun name(model: ProjectContainerModel) = (model as? ProjectFolderModel)?.name ?: "root"
        fx {
            component.onMoveFolder = EventHandler { moves.add("${it.folder.name}>${name(it.target)}") }
            component.onMoveMedia = EventHandler { moves.add("media>${name(it.target)}") }
        }
        return moves
    }

    private fun drag(source: ProjectContainerModel, target: ProjectContainerModel) {
        fx {
            tree().root.children.forEach { it.isExpanded = true }
            tree().scene.root.applyCss()
            tree().scene.root.layout()
        }
        // A menu another test left open would lie over the tree.
        fx { Window.getWindows().filterIsInstance<ContextMenu>().forEach { it.hide() } }
        clearDragState()
        val robot = FxRobot()
        // The headless toolkit has to see the pointer in this window once, and the drag has to start with a small step
        // inside of the source. The click lands on the empty part of the tree, below its nodes.
        robot.clickOn(tree())
        val from = cellOf(find(source)!!)!!
        val to = cellOf(find(target)!!)!!
        DragSupport.drag(from, to)
    }

    // Once per test, before the first folder is dragged; see DragSupport.clear.
    private fun clearDragState() {
        if (dragStateCleared) return
        dragStateCleared = true
        DragSupport.clear(cellOf(find(project.folderModels[0])!!)!!)
    }

    private fun dropSource(): Label {
        val source = DragSupport.fileSource()
        fx {
            component.top = source
            component.applyCss()
            component.layout()
        }
        return source
    }

    private fun recordDrops(): List<FilesDropEvent> {
        val drops = mutableListOf<FilesDropEvent>()
        fx { component.onDropFiles = EventHandler { drops.add(it) } }
        return drops
    }

    /**
     * Use case: files from outside are dropped onto a folder; the caller gets all of them with that folder, because at
     * least one is an image.
     */
    @Test
    fun filesDroppedOntoAFolderAreHandedOver(@TempDir directory: Path) {
        val files = listOf(Files.createFile(directory.resolve("one.png")), Files.createFile(directory.resolve("notes.txt")))
        val source = dropSource()
        val drops = recordDrops()

        DragSupport.dropFiles(source, files, cellOf(find(project.folderModels[0])!!)!!)

        assertEquals(listOf(files), drops.map { it.files })
        assertSame(project.folderModels[0], drops.single().target)
    }

    /**
     * Use case: a dragged folder asks the caller for its files and can be dropped outside of the application with them,
     * also while moving is forbidden; another node then neither takes it as a folder nor as files from outside.
     */
    @Test
    fun aDraggedFolderGoesOutAsFiles(@TempDir directory: Path) {
        val files = listOf(Files.createDirectory(directory.resolve("Branch A")))
        val source = DragSupport.fileSource()
        val target = DragSupport.fileTarget()
        val asked = mutableListOf<ProjectFolderModel?>()
        val drops = recordDrops()
        fx {
            component.onDragOut = EventHandler {
                asked.add(it.folder)
                it.files = files
            }
            component.moveDisabledProperty().set(true)
            component.top = HBox(source, target)
            component.applyCss()
            component.layout()
        }
        val folder = project.folderModels[0]
        DragSupport.clear(source)

        DragSupport.drag(cellOf(find(folder)!!)!!, target)

        assertEquals(files, DragSupport.taken(target))
        assertEquals(listOf(folder), asked)
        DragSupport.drag(cellOf(find(folder)!!)!!, cellOf(find(project.folderModels[1])!!)!!)
        assertEquals(emptyList<FilesDropEvent>(), drops)
    }

    /**
     * Use case: files without an image among them cannot be dropped, and none can while the import is locked.
     */
    @Test
    fun unsupportedAndLockedDropsAreRefused(@TempDir directory: Path) {
        val image = Files.createFile(directory.resolve("one.png"))
        val text = Files.createFile(directory.resolve("notes.txt"))
        val source = dropSource()
        val drops = recordDrops()
        val cell = cellOf(find(project.folderModels[0])!!)!!

        DragSupport.dropFiles(source, listOf(text, directory), cell)
        fx { component.importDisabledProperty().set(true) }
        DragSupport.dropFiles(source, listOf(image), cell)

        assertEquals(emptyList<FilesDropEvent>(), drops)
    }

    /**
     * Use case: a folder dragged onto another folder or the project root asks the caller to move it there.
     */
    @Test
    fun draggingAFolderAsksToMoveIt() {
        val moves = recordMoves()
        val (a, b) = project.folderModels
        val same = a.folderModels.single()

        drag(a, b)
        drag(same, project)

        assertEquals(listOf("Branch A>Branch B", "Same>root"), moves)
    }

    /**
     * Use case: a folder cannot be dropped onto itself, below itself or where it lies, and the root cannot be dragged.
     */
    @Test
    fun impossibleDropsAskNothing() {
        val moves = recordMoves()
        val a = project.folderModels[0]

        drag(a, a)
        drag(a, a.folderModels.single())
        drag(a, project)
        drag(project, a)

        assertEquals(emptyList<String>(), moves)
    }

    /**
     * Use case: while moving is disabled, nothing can be dragged.
     */
    @Test
    fun disabledMovingAsksNothing() {
        val moves = recordMoves()
        fx { component.moveDisabledProperty().set(true) }

        drag(project.folderModels[0], project.folderModels[1])

        assertEquals(emptyList<String>(), moves)
    }

    /**
     * Use case: a folder selected from outside below a closed node is made visible.
     */
    @Test
    fun selectingFromOutsideOpensTheParents() {
        val a = project.folderModels[0]
        fx { find(a)!!.isExpanded = false }

        fx { component.selectedFolderProperty().set(a.folderModels.single()) }

        assertTrue(find(a)!!.isExpanded)
    }
}
