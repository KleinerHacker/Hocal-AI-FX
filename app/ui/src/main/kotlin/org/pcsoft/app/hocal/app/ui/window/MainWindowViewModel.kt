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
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ObservableBooleanValue
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyCodeCombination
import javafx.scene.input.KeyCombination
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.Project
import java.util.ResourceBundle

/**
 * View model of the main window.
 *
 * Holds what the controls of the main window are bound to: the window title, the actions of menu and toolbar,
 * the model of the project and the selected container. The texts are read from the message bundle the view was
 * loaded with.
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
    val title: StringBinding by lazy { text("window.main.title") }

    /** Starts a new project: puts an empty project into the model; tree, gallery and counts follow. Always enabled. */
    val newAction: MainWindowAction by lazy {
        MainWindowAction(text("window.main.action.new"), "new", null, ENABLED) { project.set(Project()) }
    }

    /** Opens a project file; disabled until the file operations exist. */
    val openAction: MainWindowAction by lazy { disabled("open", "window.main.action.open", KeyCodeCombination(KeyCode.O, KeyCombination.CONTROL_DOWN)) }

    /** Saves the project; disabled until the file operations exist. */
    val saveAction: MainWindowAction by lazy { disabled("save", "window.main.action.save", KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN)) }

    /** Saves the project under another name; disabled until the file operations exist. */
    val saveAsAction: MainWindowAction by lazy {
        disabled("save-as", "window.main.action.saveAs", KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN, KeyCombination.SHIFT_DOWN))
    }

    /** Closes the application without asking. Always enabled. */
    val exitAction: MainWindowAction by lazy {
        MainWindowAction(text("window.main.action.exit"), "exit", KeyCodeCombination(KeyCode.F4, KeyCombination.ALT_DOWN), ENABLED) { onExit() }
    }

    /** Exports media; disabled until the content operations exist. */
    val exportAction: MainWindowAction by lazy { disabled("export", "window.main.action.export", KeyCodeCombination(KeyCode.E, KeyCombination.CONTROL_DOWN)) }

    /** Imports media; disabled until the content operations exist. */
    val importAction: MainWindowAction by lazy { disabled("import", "window.main.action.import", KeyCodeCombination(KeyCode.I, KeyCombination.CONTROL_DOWN)) }

    private fun disabled(icon: String, key: String, accelerator: KeyCombination): MainWindowAction =
        MainWindowAction(text(key), icon, accelerator, DISABLED) {}

    private fun text(key: String): StringBinding = Bindings.createStringBinding({ resources.getString(key) })

    private companion object {
        val ENABLED: ObservableBooleanValue = SimpleBooleanProperty(true)
        val DISABLED: ObservableBooleanValue = SimpleBooleanProperty(false)
    }
}
