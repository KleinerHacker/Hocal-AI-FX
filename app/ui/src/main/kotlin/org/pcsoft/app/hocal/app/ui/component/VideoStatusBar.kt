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
import javafx.beans.property.ObjectProperty
import javafx.collections.ObservableList
import javafx.event.EventHandler
import org.controlsfx.control.StatusBar
import org.pcsoft.app.hocal.async.TaskInfo
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.video.VideoResolution
import java.time.Duration
import java.util.ResourceBundle

/**
 * The status bar of the video window (Component, View, ViewModel), built on the ControlsFX `StatusBar`. Its left items
 * name resolution, frame rate and length of the video and the size of the current version of the medium; a value that
 * is not known is shown as "–". Its right items hold, from left to right, the number of versions of the medium, the
 * size of all of them and, at the very right, the [TaskQueueButton] with the background actions of this medium.
 *
 * The caller binds the medium to [mediaProperty], the values of the video to [resolutionProperty], [frameRateProperty]
 * and [durationProperty], and hands all tasks to [tasks]; the bar lists those only whose tag is the id of its medium.
 * Its content lives in `VideoStatusBarView.fxml`.
 */
class VideoStatusBar : StatusBar() {
    private val viewModel: VideoStatusBarViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        viewModel = FluentViewLoader.fxmlView(VideoStatusBarView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
            .viewModel
    }

    /** The medium whose versions are counted and measured and whose actions are listed; written from outside. */
    val mediaProperty: ObjectProperty<ProjectMediaModel?> get() = viewModel.media

    /** The size of the shown video, `null` while it is not known. */
    val resolutionProperty: ObjectProperty<VideoResolution?> get() = viewModel.resolution

    /** The pictures per second of the video, `null` while they are not known. */
    val frameRateProperty: ObjectProperty<Double?> get() = viewModel.frameRate

    /** How long the video plays, `null` while it is not known. */
    val durationProperty: ObjectProperty<Duration?> get() = viewModel.duration

    /** All unfinished tasks, of which those of the medium are listed; the caller binds the content. */
    val tasks: ObservableList<TaskInfo> get() = viewModel.tasks

    /** What happens when the user cancels a background action, in an FXML file written as `onCancelTask="#method"`. */
    val onCancelTaskProperty: ObjectProperty<EventHandler<TaskCancelEvent>?> get() = viewModel.onCancelTask

    /** Value of [onCancelTaskProperty]; the setter is the way an FXML file reaches the property. */
    var onCancelTask: EventHandler<TaskCancelEvent>?
        get() = onCancelTaskProperty.get()
        set(value) = onCancelTaskProperty.set(value)
}
