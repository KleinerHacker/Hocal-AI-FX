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

import javafx.event.EventHandler
import javafx.scene.Node
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.Slider
import javafx.scene.layout.VBox
import javafx.scene.shape.Rectangle
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.time.Duration
import kotlin.math.abs

/** Integration test of the video timeline, shown in a real stage and operated on its slider. */
@ExtendWith(ApplicationExtension::class)
class VideoTimelineIT {

    private lateinit var timeline: VideoTimeline
    private lateinit var other: Button
    private val asked = ArrayList<Duration>()

    /**
     * Shows the timeline above another control.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        timeline = VideoTimeline()
        other = Button("Other")
        stage.scene = Scene(VBox(timeline, other), 400.0, 100.0)
        stage.show()
    }

    /** A video of ten seconds. */
    @BeforeEach
    fun prepare() {
        fx {
            timeline.durationProperty.set(Duration.ofSeconds(10))
            timeline.onSeek = EventHandler { asked.add(it.position) }
        }
        layout()
    }

    private fun layout() = fx {
        timeline.scene.root.applyCss()
        timeline.scene.root.layout()
    }

    private fun node(id: String): Node = checkNotNull(timeline.lookup("#$id")) { "No node $id" }

    private fun slider(): Slider = node("sldPosition") as Slider

    private fun mark(id: String): Rectangle = node(id) as Rectangle

    // The centre of the thumb, in the coordinates of the slider.
    private fun thumbX(): Double {
        val thumb = slider().lookup(".thumb")
        val bounds = thumb.boundsInParent
        return (bounds.minX + bounds.maxX) / 2
    }

    // Brings the video to [second], as playing does, and marks where the thumb stands then.
    private fun markAt(second: Long) {
        fx { timeline.positionProperty.set(Duration.ofSeconds(second)) }
        layout()
        fx { TimelineSupport.mark(slider(), thumbX()) }
        layout()
    }

    private fun assertRange(start: Long, end: Long) {
        val range = checkNotNull(timeline.range) { "No range" }
        assertClose(Duration.ofSeconds(start), range.start)
        assertClose(Duration.ofSeconds(end), range.end)
    }

    private fun assertClose(expected: Duration, actual: Duration) =
        assertTrue(actual.minus(expected).abs() <= Duration.ofMillis(100)) { "$actual instead of $expected" }

    /** Use case: the slider follows the video; a value chosen on it is asked for, a drag once at its release. */
    @Test
    fun followsThePositionAndAsksForAnother() {
        fx { timeline.positionProperty.set(Duration.ofSeconds(4)) }
        assertEquals(10.0, slider().max)
        assertEquals(4.0, slider().value)
        assertTrue(asked.isEmpty())

        fx { slider().value = 7.0 }
        fx {
            slider().isValueChanging = true
            slider().value = 3.0
        }
        assertEquals(listOf(Duration.ofSeconds(7)), asked)

        fx { slider().isValueChanging = false }

        assertEquals(listOf(Duration.ofSeconds(7), Duration.ofSeconds(3)), asked)
    }

    /** Use case: two clicks with Ctrl mark start and end; the range between them is shown and nothing is sought. */
    @Test
    fun marksTheStartAndTheEnd() {
        markAt(2)
        assertTrue(mark("rctStart").isVisible)
        assertFalse(mark("rctEnd").isVisible)
        assertFalse(mark("rctRange").isVisible)
        assertNull(timeline.range)
        val startX = thumbX()

        markAt(6)

        assertRange(2, 6)
        assertTrue(mark("rctEnd").isVisible)
        assertTrue(mark("rctRange").isVisible)
        assertTrue(abs(mark("rctRange").width - (thumbX() - startX)) <= 1.5) { "Width ${mark("rctRange").width}" }
        assertEquals(6.0, slider().value)
        assertTrue(asked.isEmpty())
    }

    /** Use case: the end is marked before the start; the two change places. */
    @Test
    fun swapsMarksSetBackwards() {
        markAt(6)
        markAt(2)

        assertRange(2, 6)
    }

    /** Use case: a click with Ctrl beside a range removes it and marks a new start. */
    @Test
    fun aFurtherClickStartsAnew() {
        markAt(2)
        markAt(6)

        markAt(8)

        assertNull(timeline.range)
        assertTrue(mark("rctStart").isVisible)
        assertFalse(mark("rctEnd").isVisible)

        markAt(9)

        assertRange(8, 9)
    }

    /** Use case: the user moves the slider while only the start is marked; the mark is removed. A range stays. */
    @Test
    fun movingTheSliderRemovesASingleStart() {
        markAt(2)

        fx { slider().value = 5.0 }

        assertFalse(mark("rctStart").isVisible)
        markAt(6)
        assertNull(timeline.range)

        markAt(8)
        fx { slider().value = 1.0 }

        assertRange(6, 8)
    }

    /** Use case: the timeline loses the focus while only the start is marked; the mark is removed. A range stays. */
    @Test
    fun losingTheFocusRemovesASingleStart() {
        markAt(2)

        fx { other.requestFocus() }

        assertFalse(mark("rctStart").isVisible)
        markAt(2)
        markAt(6)
        fx { other.requestFocus() }
        assertRange(2, 6)
    }

    /** Use case: the same video is opened again and keeps its marks; another one removes them. */
    @Test
    fun anotherVideoRemovesTheMarks() {
        markAt(2)
        markAt(6)

        fx { timeline.durationProperty.set(Duration.ofSeconds(10)) }
        assertRange(2, 6)

        fx { timeline.durationProperty.set(Duration.ofSeconds(20)) }

        assertNull(timeline.range)
        assertFalse(mark("rctStart").isVisible)
        assertFalse(mark("rctRange").isVisible)
    }
}
