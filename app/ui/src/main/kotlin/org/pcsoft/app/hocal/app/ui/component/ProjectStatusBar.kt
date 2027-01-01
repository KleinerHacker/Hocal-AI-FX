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

package org.pcsoft.app.hocal.app.ui.component

import de.saxsys.mvvmfx.FluentViewLoader
import de.saxsys.mvvmfx.ViewTuple
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.collections.ObservableList
import javafx.event.EventHandler
import org.controlsfx.control.StatusBar
import org.pcsoft.app.hocal.async.TaskInfo
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import java.util.ResourceBundle

/**
 * The status bar of the main window (Component, View, ViewModel), built on the ControlsFX `StatusBar`: the number
 * of all media of the project and, behind a separator, the number of media directly in the selected container in its
 * left items. A running save, import or export shows an endless progress indicator with a text in its right items; only
 * one of them runs at a time. At the very right the [TaskQueueButton] lists the background actions of [tasks]. Its own
 * text and progress stay unused. Without GPU acceleration a warning with an icon stands in the right items, see
 * [gpuAvailableProperty].
 *
 * The caller binds the model of the project to [projectProperty] and the selection to [selectedFolderProperty], for
 * instance the selection of the tree. The component owns no state of its own, calculates both numbers itself and
 * follows every change of the model while it is on screen. Its content lives in `ProjectStatusBarView.fxml`; the
 * integration happens via the component as a node.
 */
class ProjectStatusBar : StatusBar() {
    // Kept as a field for the life of the bar: the showing binding lives in the view and its observers hold it only
    // weakly, so a view nobody references would be collected and the registration at the project would be lost.
    private val tuple: ViewTuple<ProjectStatusBarView, ProjectStatusBarViewModel>
    private val viewModel: ProjectStatusBarViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        tuple = FluentViewLoader.fxmlView(ProjectStatusBarView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
        viewModel = tuple.viewModel
    }

    /**
     * The model of the project whose media are counted; written from outside, the caller binds it. It is never
     * copied.
     */
    val projectProperty: ObjectProperty<ProjectContainerModel?> get() = viewModel.projectModel

    /**
     * The selected container (project root or folder) whose own media are counted; written from outside, `null`
     * counts 0. The caller binds it to the owner of the selection.
     */
    val selectedFolderProperty: ObjectProperty<ProjectContainerModel?> get() = viewModel.selectedFolder

    /**
     * Whether a save runs; written from outside, the caller binds it. While it is `true` the bar shows an endless
     * progress indicator with the text "Saving".
     */
    val savingProperty: BooleanProperty get() = viewModel.saving

    /** Whether an import runs, shown like [savingProperty] with the text "Importing". */
    val importingProperty: BooleanProperty get() = viewModel.importing

    /**
     * Whether an export runs, shown like [savingProperty] with the text "Exporting".
     */
    val exportingProperty: BooleanProperty get() = viewModel.exporting

    /**
     * Whether an OpenCL device runs the image filters; written from outside, the caller binds it. While it is `false`
     * the bar shows the warning "No GPU acceleration". It is `true` until something else is bound.
     */
    val gpuAvailableProperty: BooleanProperty get() = viewModel.gpuAvailable

    /**
     * Whether the video functions can be used; written from outside, the caller binds it. While it is `false` the bar
     * shows the warning "No video support". It is `true` until something else is bound.
     */
    val videoAvailableProperty: BooleanProperty get() = viewModel.videoAvailable

    /** The unfinished tasks of which the background actions are listed; the caller binds the content. */
    val tasks: ObservableList<TaskInfo> get() = viewModel.tasks

    /** What happens when the user cancels a background action, in an FXML file written as `onCancelTask="#method"`. */
    val onCancelTaskProperty: ObjectProperty<EventHandler<TaskCancelEvent>?> get() = viewModel.onCancelTask

    /** Value of [onCancelTaskProperty]; the setter is the way an FXML file reaches the property. */
    var onCancelTask: EventHandler<TaskCancelEvent>?
        get() = onCancelTaskProperty.get()
        set(value) = onCancelTaskProperty.set(value)
}
