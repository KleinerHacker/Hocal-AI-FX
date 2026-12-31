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

package org.pcsoft.app.hocal.app.ui.window

import de.saxsys.mvvmfx.InjectResourceBundle
import de.saxsys.mvvmfx.ViewModel
import javafx.animation.Animation
import javafx.animation.KeyFrame
import javafx.animation.KeyValue
import javafx.animation.Timeline
import javafx.beans.binding.Bindings
import javafx.beans.binding.StringBinding
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ReadOnlyDoubleProperty
import javafx.beans.property.ReadOnlyDoubleWrapper
import javafx.beans.property.SimpleDoubleProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.util.Duration
import java.text.NumberFormat
import java.util.ResourceBundle

/** Holds the title and the status of the splash and the animation that shows that the application is alive. */
class SplashWindowViewModel : ViewModel {
    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    /** The title of the window, seen in the task bar. Built on first use, because the bundle is injected late. */
    val title: StringBinding by lazy {
        Bindings.createStringBinding({ resources.getString("window.main.title") })
    }

    /** What the start is doing at the moment, handed in from outside. */
    val message: StringProperty = SimpleStringProperty(this, "message", "")

    /** How far the running step is, from 0 to 1, handed in from outside; negative while it cannot be told. */
    val progress: DoubleProperty = SimpleDoubleProperty(this, "progress", INDETERMINATE)

    private val shown = ReadOnlyDoubleWrapper(this, "shownProgress", INDETERMINATE)

    /** What the bar shows: it glides to [progress]; negative makes it run without telling how far. */
    val shownProgress: ReadOnlyDoubleProperty get() = shown.readOnlyProperty

    /** [shownProgress] as a percentage in the format of the language, empty while there is none. */
    val percent: StringBinding = Bindings.createStringBinding(
        { if (shown.get() < 0) "" else NumberFormat.getPercentInstance().format(shown.get()) },
        shown,
    )

    private val glide = Timeline()

    private val phase = ReadOnlyDoubleWrapper(this, "ringPhase", 0.0)

    /** How far the dots of the ring are on their way to the place of the next dot, from 0 to 1, over and over. */
    val ringPhase: ReadOnlyDoubleProperty get() = phase.readOnlyProperty

    private val animation = Timeline(
        KeyFrame(Duration.ZERO, KeyValue(phase, 0.0)),
        KeyFrame(STEP_DURATION, KeyValue(phase, 1.0)),
    ).apply { cycleCount = Animation.INDEFINITE }

    init {
        progress.addListener { _, _, value -> show(value.toDouble()) }
    }

    /** Starts the animation; the splash is on screen. */
    fun onShow() {
        animation.play()
    }

    /** Stops the animation; the splash is off screen. */
    fun onHide() {
        animation.stop()
        glide.stop()
    }

    private fun show(target: Double) {
        glide.stop()
        if (target < 0) {
            shown.set(INDETERMINATE)
            return
        }
        // A bar that could not tell starts at the beginning, not at the marker for "cannot tell".
        if (shown.get() < 0) {
            shown.set(0.0)
        }
        glide.keyFrames.setAll(KeyFrame(GLIDE_DURATION, KeyValue(shown, target.coerceAtMost(1.0))))
        glide.playFromStart()
    }

    private companion object {
        // With 14 dots one turn takes about 2.5 seconds.
        private val STEP_DURATION = Duration.millis(180.0)

        private val GLIDE_DURATION = Duration.millis(250.0)

        private const val INDETERMINATE = -1.0
    }
}
