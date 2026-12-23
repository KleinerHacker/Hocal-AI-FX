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
import javafx.beans.property.SimpleStringProperty
import javafx.collections.ListChangeListener
import javafx.scene.layout.BorderPane
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeTestData.folder
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeTestData.fx
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeTestData.info
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeTestData.standard
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.*

/**
 * Tests of [ProjectTreeViewModel], loaded through MVVM FX together with its view, because the bundle is injected
 * by the loader. The registration is driven by calling `onShow` and `onHide` directly.
 */
@ExtendWith(ApplicationExtension::class)
class ProjectTreeViewModelTest {

    private lateinit var tuple: ViewTuple<ProjectTreeView, ProjectTreeViewModel>

    private val viewModel: ProjectTreeViewModel get() = tuple.viewModel

    /**
     * Loads the view with a bundle of its own, so the test does not depend on the shipped texts.
     *
     * @param stage the stage the test framework provides; unused
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        val bundle = object : ListResourceBundle() {
            override fun getContents(): Array<Array<Any>> =
                arrayOf(arrayOf("component.projectTree.root", "Sample Root"))
        }
        tuple = FluentViewLoader.fxmlView(ProjectTreeView::class.java)
            .resourceBundle(bundle)
            .root(BorderPane())
            .load()
    }

    /**
     * Use case: the label of the root is the project name handed to the node; a blank or missing project name falls
     * back to the text handed to the node; a folder shows its own name, whatever the project name is.
     */
    @Test
    fun labelIsProjectNameOrRootText() {
        val project = standard()
        assertEquals("Sample Project", ProjectTreeNode(project, SimpleStringProperty("Sample Project"), "Sample Root").label.get())
        assertEquals("Sample Root", ProjectTreeNode(project, SimpleStringProperty(" "), "Sample Root").label.get())
        assertEquals("Sample Root", ProjectTreeNode(project, SimpleStringProperty(null), "Sample Root").label.get())
        assertEquals("Branch A", ProjectTreeNode(project.folderModels[0], SimpleStringProperty("Sample Project"), "Sample Root").label.get())
    }

    /**
     * Use case: the label of a node follows renames at once, without the tree being updated: the name of a folder
     * and the name of the project, which is written from outside; without a name the root shows the default text.
     */
    @Test
    fun labelFollowsRenameWithoutSync() {
        val project = standard()
        fx { viewModel.projectModel.set(project) }
        val rootNode = viewModel.rootItem.get()!!.value
        val folderNode = viewModel.rootItem.get()!!.children[0].value
        fx { project.folderModels[0].name = "Renamed" }
        assertEquals("Renamed", folderNode.label.get())
        fx { viewModel.projectName.set("Edited") }
        assertEquals("Edited", rootNode.label.get())
        fx { viewModel.projectName.set(null) }
        assertEquals("Sample Root", rootNode.label.get())
    }

    /**
     * Use case: a project is bound; the tree is built and the project root is the selection, also as item.
     */
    @Test
    fun boundProjectBuildsTreeAndSelectsRoot() {
        val project = standard()
        fx { viewModel.projectModel.set(project) }
        assertSame(project, viewModel.rootItem.get()!!.value.model)
        assertSame(project, viewModel.selectedFolder.get())
        assertSame(viewModel.rootItem.get(), viewModel.selectedItem.get())
        assertEquals(2, viewModel.rootItem.get()!!.children.size)
    }

    /**
     * Use case: while the view model is not shown, changes of the model are not processed; showing it again
     * catches up with the model and a further change is noticed.
     */
    @Test
    fun hiddenViewModelDoesNotProcessChanges() {
        val project = standard()
        fx { viewModel.projectModel.set(project) }
        fx { viewModel.onShow() }
        fx { viewModel.onHide() }
        fx { project.folders = project.folders + folder(4, "Added") }
        assertEquals(2, viewModel.rootItem.get()!!.children.size)
        fx { viewModel.onShow() }
        assertEquals(3, viewModel.rootItem.get()!!.children.size)
        fx { project.folders = project.folders + folder(5, "Later") }
        assertEquals(4, viewModel.rootItem.get()!!.children.size)
    }

    /**
     * Use case: a node of a foreign project is written as selection from outside; the selection falls back to the
     * project root.
     */
    @Test
    fun foreignSelectionFallsBackToRoot() {
        val project = standard()
        val foreign = standard()
        fx { viewModel.projectModel.set(project) }
        fx { viewModel.selectedFolder.set(foreign.folderModels[0]) }
        assertSame(project, viewModel.selectedFolder.get())
        assertSame(viewModel.rootItem.get(), viewModel.selectedItem.get())
    }

    /**
     * Use case: a folder is selected from outside; the derived selected item is the item of exactly that folder.
     */
    @Test
    fun selectedItemFollowsSelectedFolder() {
        val project = standard()
        fx { viewModel.projectModel.set(project) }
        val branchB = project.folderModels[1]
        fx { viewModel.selectedFolder.set(branchB) }
        assertSame(branchB, viewModel.selectedItem.get()!!.value.model)
        assertSame(viewModel.rootItem.get()!!.children[1], viewModel.selectedItem.get())
    }

    /**
     * Use case: the user chooses an item in the tree; the view model writes that node into the selected folder,
     * the project root for the root item.
     */
    @Test
    fun userSelectionIsWrittenToSelectedFolder() {
        val project = standard()
        fx { viewModel.projectModel.set(project) }
        val item = viewModel.rootItem.get()!!.children[0]
        fx { viewModel.userSelected(item) }
        assertSame(project.folderModels[0], viewModel.selectedFolder.get())
        fx { viewModel.userSelected(viewModel.rootItem.get()) }
        assertSame(project, viewModel.selectedFolder.get())
    }

    /**
     * Use case: a choice reported while the items are being updated is only an echo of that update; it is not
     * written to the selected folder, and the selection ends on the project root.
     */
    @Test
    fun userSelectionDuringSyncIsIgnored() {
        val project = standard()
        fx { viewModel.projectModel.set(project) }
        fx { viewModel.onShow() }
        fx { viewModel.selectedFolder.set(project.folderModels[0]) }
        val previous = viewModel.selectedFolder.get()
        var seen: ProjectContainerModel? = null
        viewModel.rootItem.get()!!.children.addListener(ListChangeListener {
            if (viewModel.rootItem.get()!!.children.isNotEmpty()) {
                viewModel.userSelected(viewModel.rootItem.get()!!.children[0])
                seen = viewModel.selectedFolder.get()
            }
        })
        fx { project.set(Project(info(), mutableListOf(folder(7, "Only")))) }
        assertSame(previous, seen)
        assertSame(project, viewModel.selectedFolder.get())
    }

    /**
     * Use case: the project inside the model is exchanged; the root item stays the same, the children
     * follow, and a selected folder falls back to the project root.
     */
    @Test
    fun exchangedProjectKeepsRootItem() {
        val project = standard()
        fx { viewModel.projectModel.set(project) }
        fx { viewModel.onShow() }
        val root = viewModel.rootItem.get()
        fx { viewModel.selectedFolder.set(project.folderModels[1]) }
        fx { project.set(Project(info(), mutableListOf(folder(7, "Only")))) }
        assertSame(root, viewModel.rootItem.get())
        assertEquals(1, root!!.children.size)
        assertSame(project, viewModel.selectedFolder.get())
        assertSame(root, viewModel.selectedItem.get())
    }

    /**
     * Use case: before the caller has bound a project there is no tree and no selection; writing the model builds the
     * tree and selects the project root.
     */
    @Test
    fun treeIsBuiltWhenTheProjectArrives() {
        assertEquals(null, viewModel.rootItem.get())
        assertEquals(null, viewModel.selectedFolder.get())
        val model = standard()
        fx { viewModel.projectModel.set(model) }
        assertSame(model, viewModel.rootItem.get()!!.value.model)
        assertSame(model, viewModel.selectedFolder.get())
    }

    /**
     * Use case: the view model offers no state or lookup helpers to the view; the view only reads its properties.
     */
    @Test
    fun noPublicHelpersForTheView() {
        val names = ProjectTreeViewModel::class.java.methods.map { it.name }
        assertTrue(names.none { it == "isSyncing" || it == "getSyncing" || it == "itemFor" || it == "labelOf" })
    }

    /**
     * Use case: a folder is added; the items of the unchanged folders are the very same objects as before, so
     * their expanded state survives.
     */
    @Test
    fun unchangedFoldersKeepTheirItems() {
        val project = standard()
        fx { viewModel.projectModel.set(project) }
        fx { viewModel.onShow() }
        val before = viewModel.rootItem.get()!!.children[1]
        val node = before.value
        fx { project.folders = project.folders + ProjectFolder(ProjectTreeTestData.id(9), "Added") }
        assertSame(before, viewModel.rootItem.get()!!.children[1])
        assertSame(node, viewModel.rootItem.get()!!.children[1].value)
    }
}
