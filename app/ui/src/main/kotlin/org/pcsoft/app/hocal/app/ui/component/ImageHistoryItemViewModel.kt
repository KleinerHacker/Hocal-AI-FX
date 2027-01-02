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
import javafx.animation.Animation
import javafx.animation.KeyFrame
import javafx.animation.Timeline
import javafx.beans.binding.Bindings
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ObservableValue
import javafx.util.Duration
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.pcsoft.app.hocal.app.util.ageBetween
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.project.history.CropEntryData
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.TrimEntryData
import org.pcsoft.app.hocal.resources.AppClock
import java.text.MessageFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import java.util.ResourceBundle

/**
 * View model of one version of a history.
 *
 * Holds the version written from outside and derives from it what the item shows. The age depends on the time as well,
 * so a timer asks for it anew between [onShow] and [onHide].
 */
class ImageHistoryItemViewModel : ViewModel {

    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    /** How often the age is brought up to date while shown; writable from outside. */
    val refreshInterval: ObjectProperty<Duration> =
        SimpleObjectProperty(this, "refreshInterval", Duration.seconds(30.0))

    /** The version shown; writable from outside, `null` for none. */
    val entry: ObjectProperty<HistoryEntryModel?> = SimpleObjectProperty(this, "entry")

    /** When the preview of a video moves; handed in from outside. */
    val videoPreviewMode: ObjectProperty<VideoPreviewMode> =
        SimpleObjectProperty(this, "videoPreviewMode", VideoPreviewMode.HOVER)

    /** Whether the mouse is over the row of the version; handed in from outside. */
    val hovered: BooleanProperty = SimpleBooleanProperty(this, "hovered")

    // Counted up whenever the age has to be read again.
    private val ticks = SimpleIntegerProperty()
    private var timer: Timeline? = null

    /** The stored name of the version, else the name of what produced it. */
    val name: ObservableValue<String?> = derived { model ->
        Bindings.createStringBinding({ nameOf(model) }, model.nameProperty, model.dataProperty)
    }

    /** How long ago the version was created. */
    val age: ObservableValue<String?> = derived { model ->
        Bindings.createStringBinding({ ageOf(createdOf(model)) }, model.createdProperty, ticks)
    }

    /** The exact time the version was created, in the time zone of the user. */
    val created: ObservableValue<String?> = derived { model ->
        Bindings.createStringBinding(
            {
                DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
                    .withLocale(Locale.getDefault())
                    .withZone(ZoneId.systemDefault())
                    .format(createdOf(model))
            },
            model.createdProperty,
        )
    }

    init {
        // A running timer takes over another interval at once; while off screen there is none.
        refreshInterval.addListener { _, _, _ -> if (timer != null) startTimer() }
    }

    /** The component came on screen: brings the age up to date and keeps doing so. */
    fun onShow() {
        refresh()
        startTimer()
    }

    /** The component left the screen: stops the timer. */
    fun onHide() {
        timer?.stop()
        timer = null
    }

    private fun startTimer() {
        timer?.stop()
        timer = Timeline(KeyFrame(refreshInterval.get(), { refresh() })).apply {
            cycleCount = Animation.INDEFINITE
            play()
        }
    }

    private fun refresh() = ticks.set(ticks.get() + 1)

    // Without a version the value is null; the mapping itself is never asked then.
    private fun derived(value: (HistoryEntryModel) -> ObservableValue<String>): ObservableValue<String?> =
        entry.flatMap { value(requireNotNull(it)) }

    private fun createdOf(model: HistoryEntryModel): Instant =
        requireNotNull(model.created) { "A version of a project has a time of creation" }

    private fun nameOf(model: HistoryEntryModel): String = model.name.orEmpty().ifEmpty {
        val kind = when (model.data) {
            is FilterEntryData -> "filter"
            is CropEntryData -> "crop"
            is TrimEntryData -> "trim"
            else -> "original"
        }
        resources.getString("component.imageHistoryItem.kind.$kind")
    }

    private fun ageOf(created: Instant): String {
        val age = ageBetween(created, AppClock.now())
        val pattern = resources.getString("component.imageHistoryItem.age.${age.unit.name.lowercase(Locale.ROOT)}")
        return MessageFormat(pattern, Locale.getDefault()).format(arrayOf<Any>(age.count))
    }
}
