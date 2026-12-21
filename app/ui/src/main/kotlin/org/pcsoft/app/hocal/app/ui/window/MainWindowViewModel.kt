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

import de.saxsys.mvvmfx.InjectResourceBundle
import de.saxsys.mvvmfx.ViewModel
import javafx.beans.binding.Bindings
import javafx.beans.binding.StringBinding
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ObservableValue
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import java.nio.file.Path
import java.util.ResourceBundle

/**
 * View model of the main window.
 *
 * Holds what the controls of the main window are bound to: the window title and the selected container, and offers what the menu entries that work do. The project itself belongs to the
 * [ProjectManager]; this view model reaches it directly. Menu and toolbar themselves, with their texts, shortcuts and
 * enabled states, are defined in `MainWindowView.fxml`.
 *
 * "Open", "Save" and "Save As" are carried out by the view of the window, see [MainWindowView].
 */
class MainWindowViewModel : ViewModel {
    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    /**
     * The selected container, the project root or a folder; the tree writes it, the gallery and the status bar read
     * it. It is empty until the view sets the project root, which is the selection whenever no folder is chosen.
     */
    val selectedFolder: ObjectProperty<ProjectContainerModel?> = SimpleObjectProperty(this, "selectedFolder")

    /**
     * The file of the project; the view binds it to the file state of the [ProjectManager], the title follows it.
     * Tests unbind it to give the title a file before a feature exists that sets one.
     */
    val projectFile: ObjectProperty<Path?> = SimpleObjectProperty(this, "projectFile")

    private val projectName: ObservableValue<String> =
        ProjectManager.projectProperty.infoProperty.flatMap { it?.nameProperty }

    /**
     * What the window does when the user chooses "Exit"; set by the window, which owns the stage. It does nothing
     * until then.
     */
    var onExit: () -> Unit = {}

    /**
     * The localized window title; a binding on the message bundle (bundle key `window.main.title`) and on the project.
     * Without a file of the project it is the product name only; with a file it is the project name in front of it,
     * the name of the file where the project has no name. It is built on first use, because the bundle is injected
     * after the view model was created.
     */
    val title: StringBinding by lazy {
        Bindings.createStringBinding(
            {
                val product = resources.getString("window.main.title")
                val file = projectFile.get()
                if (file == null) {
                    product
                } else {
                    val name = projectName.value.orEmpty().ifBlank { file.fileName?.toString() ?: file.toString() }
                    "$name - $product"
                }
            },
            projectFile,
            projectName,
        )
    }

    /**
     * Starts a new project through the [ProjectManager]: tree, gallery and counts follow the empty project, and the
     * project root is selected.
     */
    fun newProject() {
        ProjectManager.reset()
        selectedFolder.set(ProjectManager.projectProperty)
    }

    /** Closes the application without asking, through the handler the window registered. */
    fun exit() {
        onExit()
    }
}
