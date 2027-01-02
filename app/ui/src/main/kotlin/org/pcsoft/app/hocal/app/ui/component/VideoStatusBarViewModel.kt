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
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ObservableValue
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import javafx.collections.transformation.FilteredList
import javafx.event.EventHandler
import org.pcsoft.app.hocal.app.ui.util.ofMedium
import org.pcsoft.app.hocal.app.ui.util.versionSizes
import org.pcsoft.app.hocal.app.util.toFileSize
import org.pcsoft.app.hocal.app.util.toPlayingTime
import org.pcsoft.app.hocal.async.TaskInfo
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.video.VideoResolution
import java.text.MessageFormat
import java.time.Duration
import java.util.Locale
import java.util.ResourceBundle

/**
 * View model of [VideoStatusBar]: everything it shows is derived from what is written from outside. The numbers of the
 * versions follow the history of the medium.
 */
class VideoStatusBarViewModel : ViewModel {
    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    /** The medium, written from outside. */
    val media: ObjectProperty<ProjectMediaModel?> = SimpleObjectProperty(this, "media")

    /** The size of the video, written from outside. */
    val resolution: ObjectProperty<VideoResolution?> = SimpleObjectProperty(this, "resolution")

    /** The pictures per second of the video, written from outside. */
    val frameRate: ObjectProperty<Double?> = SimpleObjectProperty(this, "frameRate")

    /** The length of the video, written from outside. */
    val duration: ObjectProperty<Duration?> = SimpleObjectProperty(this, "duration")

    /** All unfinished tasks, written from outside. */
    val tasks: ObservableList<TaskInfo> = FXCollections.observableArrayList()

    /** The tasks that work on [media]: those tagged with its id. Without a medium there are none. */
    val ownTasks: FilteredList<TaskInfo> = tasks.ofMedium(media)

    /** What happens when the user cancels a background action. */
    val onCancelTask: ObjectProperty<EventHandler<TaskCancelEvent>?> = SimpleObjectProperty(this, "onCancelTask")

    /** The resolution of the video, "–" while it is not known. */
    val resolutionText: ObservableValue<String> =
        resolution.map { "${requireNotNull(it).width} × ${requireNotNull(it).height}" }.orElse("–")

    /** The pictures per second with at most two decimals, "–" while they are not known. */
    val frameRateText: ObservableValue<String> = frameRate.map { text("frameRate", requireNotNull(it)) }.orElse("–")

    /** The length of the video, "–" while it is not known. */
    val durationText: ObservableValue<String> = duration.map { requireNotNull(it).toPlayingTime() }.orElse("–")

    private val versionSizes: ObservableValue<List<Long>> = media.versionSizes()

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
        return MessageFormat(resources.getString("component.videoStatusBar.$key"), locale).format(arrayOf(argument))
    }
}
