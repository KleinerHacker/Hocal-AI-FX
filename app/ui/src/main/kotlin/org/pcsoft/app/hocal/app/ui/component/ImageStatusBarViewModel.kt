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

import de.saxsys.mvvmfx.InjectResourceBundle
import de.saxsys.mvvmfx.ViewModel
import javafx.beans.binding.Bindings
import javafx.beans.binding.StringBinding
import javafx.beans.property.BooleanProperty
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleDoubleProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ObservableValue
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import javafx.collections.transformation.FilteredList
import javafx.event.EventHandler
import javafx.scene.image.Image
import org.pcsoft.app.hocal.app.util.toFileSize
import org.pcsoft.app.hocal.app.util.toPlayingTime
import org.pcsoft.app.hocal.async.TaskInfo
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.video.VideoResolution
import java.text.MessageFormat
import java.time.Duration
import java.util.Locale
import java.util.ResourceBundle
import java.util.function.Predicate
import kotlin.math.roundToInt

/**
 * View model of [ImageStatusBar]: everything it shows is derived from what is written from outside. The numbers of the
 * versions follow the history of the medium.
 */
class ImageStatusBarViewModel : ViewModel {
    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    /** The medium, written from outside. */
    val media: ObjectProperty<ProjectMediaModel?> = SimpleObjectProperty(this, "media")

    /** The shown picture, written from outside. */
    val image: ObjectProperty<Image?> = SimpleObjectProperty(this, "image")

    /** Whether a video is described instead of an image, written from outside. */
    val video: BooleanProperty = SimpleBooleanProperty(this, "video")

    /** The size of the video, written from outside. */
    val videoResolution: ObjectProperty<VideoResolution?> = SimpleObjectProperty(this, "videoResolution")

    /** The length of the video, written from outside. */
    val duration: ObjectProperty<Duration?> = SimpleObjectProperty(this, "duration")

    /** The length of the video as shown, "–" while it is not known. */
    val durationText: ObservableValue<String> = duration.map { requireNotNull(it).toPlayingTime() }.orElse("–")

    /** The zoom factor, written from outside. */
    val zoom: DoubleProperty = SimpleDoubleProperty(this, "zoom", 1.0)

    /** `false` without GPU acceleration, which shows the warning; written from outside. */
    val gpuAvailable: BooleanProperty = SimpleBooleanProperty(this, "gpuAvailable", true)

    /** All unfinished tasks, written from outside. */
    val tasks: ObservableList<TaskInfo> = FXCollections.observableArrayList()

    /** The tasks that work on [media]: those tagged with its id. Without a medium there are none. */
    val ownTasks: FilteredList<TaskInfo> = FilteredList(tasks).also { own ->
        own.predicateProperty().bind(
            media.map { medium ->
                val id = requireNotNull(medium).id
                Predicate<TaskInfo> { it.tag == id }
            }.orElse(Predicate { false }),
        )
    }

    /** What happens when the user cancels a background action. */
    val onCancelTask: ObjectProperty<EventHandler<TaskCancelEvent>?> = SimpleObjectProperty(this, "onCancelTask")

    private val imageResolutionText: ObservableValue<String> = image.map {
        val picture = requireNotNull(it)
        if (picture.isError) "–" else "${picture.width.toInt()} × ${picture.height.toInt()}"
    }

    private val videoResolutionText: ObservableValue<String> =
        videoResolution.map { "${requireNotNull(it).width} × ${requireNotNull(it).height}" }.orElse("–")

    /** The resolution of the shown picture or video. */
    val resolutionText: ObservableValue<String> =
        video.flatMap { if (it) videoResolutionText else imageResolutionText }

    /** The zoom in whole percent. */
    val zoomText: StringBinding by lazy {
        Bindings.createStringBinding({ text("zoom", (zoom.get() * 100).roundToInt()) }, zoom)
    }

    // The sizes of all versions in bytes, the oldest first.
    private val versionSizes: ObservableValue<List<Long>> = media.flatMap { medium ->
        val history = requireNotNull(medium).historyModels
        Bindings.createObjectBinding({ history.map(ProjectManager::contentSize) }, history)
    }

    /** The size of the current version. */
    val sizeText: ObservableValue<String> = versionSizes.map { requireNotNull(it).last().toFileSize() }

    /** The number of versions. */
    val historyText: ObservableValue<String> = versionSizes.map { text("history", requireNotNull(it).size) }

    /** The size of all versions together. */
    val totalSizeText: ObservableValue<String> =
        versionSizes.map { text("totalSize", requireNotNull(it).sum().toFileSize()) }

    private fun text(key: String, argument: Any): String {
        // The bundle injected by the view loader may report no locale at all; the default one is used then.
        val locale: Locale = resources.locale ?: Locale.getDefault()
        return MessageFormat(resources.getString("component.imageStatusBar.$key"), locale).format(arrayOf(argument))
    }
}
