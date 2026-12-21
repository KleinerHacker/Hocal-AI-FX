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
import javafx.beans.binding.ObjectBinding
import javafx.beans.binding.StringBinding
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.Project
import java.util.ResourceBundle

/**
 * View model of the main window.
 *
 * Holds what the controls of the main window are bound to: the window title, the model of the project and the
 * selected container, and offers what the menu entries that work do. Menu and toolbar themselves, with their texts,
 * shortcuts and enabled states, are defined in `MainWindowView.fxml`.
 */
class MainWindowViewModel : ViewModel {
    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    /**
     * The model of the project that the tree, the gallery and the status bar show. It is created once and never
     * exchanged; only the project inside it is. It holds an empty project until the application has a project
     * manager that owns it.
     */
    val project = ProjectProperty(Project())

    /**
     * The model of the project as the components take it: the tree and the status bar bind their project property to
     * it. It never changes, it is the project model itself.
     */
    val projectModel: ObjectBinding<ProjectContainerModel?> = Bindings.createObjectBinding<ProjectContainerModel?>({ project })

    /**
     * The selected container, the project root or a folder; the tree writes it, the gallery and the status bar read
     * it. It starts at the project root, which is the selection whenever no folder is chosen.
     */
    val selectedFolder: ObjectProperty<ProjectContainerModel?> = SimpleObjectProperty(this, "selectedFolder", project)

    /**
     * What the window does when the user chooses "Exit"; set by the window, which owns the stage. It does nothing
     * until then.
     */
    var onExit: () -> Unit = {}

    /**
     * The localized window title (bundle key `window.main.title`); a binding on the message bundle. It is built on
     * first use, because the bundle is injected after the view model was created.
     */
    val title: StringBinding by lazy { Bindings.createStringBinding({ resources.getString("window.main.title") }) }

    /** Starts a new project: puts an empty project into the model; tree, gallery and counts follow. */
    fun newProject() {
        project.set(Project())
    }

    /** Closes the application without asking, through the handler the window registered. */
    fun exit() {
        onExit()
    }
}
