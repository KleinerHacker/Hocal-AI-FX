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
import javafx.beans.property.BooleanProperty
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ObjectProperty
import javafx.collections.ObservableList
import javafx.event.EventHandler
import javafx.scene.image.Image
import org.controlsfx.control.StatusBar
import org.pcsoft.app.hocal.async.TaskInfo
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.video.VideoResolution
import java.time.Duration
import java.util.ResourceBundle

/**
 * The status bar of the image editor and of the video window (Component, View, ViewModel), built on the ControlsFX
 * `StatusBar`. For a video ([video]) the left items name its resolution, its length and the size of the current version
 * instead. For an image Its left items
 * name the resolution of the shown picture, the size of the current version of the medium and the zoom in whole percent.
 * Its right items hold, from left to right, the warning "No GPU acceleration" (see [gpuAvailableProperty]), the number
 * of versions of the medium, the size of all of them and, at the very right, the [TaskQueueButton] with the background
 * actions of this medium. A separator stands between two items and leaves with the item it belongs to.
 *
 * The caller binds the medium to [mediaProperty], the shown picture to [imageProperty] and the zoom to [zoomProperty],
 * and hands all tasks to [tasks]; the bar lists those only whose tag is the id of its medium. Its content lives in
 * `ImageStatusBarView.fxml`.
 */
class ImageStatusBar : StatusBar() {
    private val viewModel: ImageStatusBarViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        viewModel = FluentViewLoader.fxmlView(ImageStatusBarView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
            .viewModel
    }

    /** Whether the bar describes a video; `false` at first. */
    var video: Boolean
        get() = viewModel.video.get()
        set(value) = viewModel.video.set(value)

    /** The size of the shown video, `null` while it is not known; read for a [video] only. */
    val videoResolutionProperty: ObjectProperty<VideoResolution?> get() = viewModel.videoResolution

    /** How long the video plays, `null` while it is not known; read for a [video] only. */
    val durationProperty: ObjectProperty<Duration?> get() = viewModel.duration

    /** The medium whose versions are counted and measured and whose actions are listed; written from outside. */
    val mediaProperty: ObjectProperty<ProjectMediaModel?> get() = viewModel.media

    /** The shown picture whose resolution is named; a picture in the state of an error has none. */
    val imageProperty: ObjectProperty<Image?> get() = viewModel.image

    /** The zoom factor, 1.0 for 100 %. */
    val zoomProperty: DoubleProperty get() = viewModel.zoom

    /**
     * Whether an OpenCL device runs the image filters. While it is `false` the bar shows the warning "No GPU
     * acceleration". It is `true` until something else is bound.
     */
    val gpuAvailableProperty: BooleanProperty get() = viewModel.gpuAvailable

    /** All unfinished tasks, of which those of the medium are listed; the caller binds the content. */
    val tasks: ObservableList<TaskInfo> get() = viewModel.tasks

    /** What happens when the user cancels a background action, in an FXML file written as `onCancelTask="#method"`. */
    val onCancelTaskProperty: ObjectProperty<EventHandler<TaskCancelEvent>?> get() = viewModel.onCancelTask

    /** Value of [onCancelTaskProperty]; the setter is the way an FXML file reaches the property. */
    var onCancelTask: EventHandler<TaskCancelEvent>?
        get() = onCancelTaskProperty.get()
        set(value) = onCancelTaskProperty.set(value)
}
