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

import javafx.fxml.FXMLLoader
import javafx.scene.Scene
import javafx.scene.control.Label
import javafx.scene.layout.StackPane
import javafx.stage.Stage
import javafx.util.Duration
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.HocalIcon
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.entry
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.id
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.project
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.CropEntryData
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData
import org.pcsoft.app.hocal.model.project.history.TrimEntryData
import org.pcsoft.app.hocal.resources.AppClock
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.text.MessageFormat
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import java.util.ResourceBundle
import java.util.concurrent.Callable
import java.util.concurrent.TimeUnit
import java.time.Duration as TimeSpan

/**
 * Integration test of one version of a history, shown in a real stage, with a fixed clock.
 */
@ExtendWith(ApplicationExtension::class)
class ImageHistoryItemIT {

    private val previousClock = AppClock.clock
    private val now = Instant.parse("2026-03-01T12:00:00Z")

    private lateinit var stage: Stage
    private lateinit var item: ImageHistoryItem
    private lateinit var project: ProjectProperty
    private lateinit var medium: ProjectMediaModel

    private val bundle = ResourceBundle.getBundle("messages/bundle")

    /**
     * Shows the item with the first of three versions: an original of three hours ago, a named filtered one of a day ago
     * and a cropped video of now.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        this.stage = stage
        setClock(now)
        project = project(
            ProjectMedia(
                id(1),
                "Picture",
                mutableListOf(
                    entry(10, "png", OriginalEntryData).copy(created = now.minus(TimeSpan.ofHours(3))),
                    entry(11, "png", FilterEntryData(NegativeFilterSettings))
                        .copy(name = "Sunset", created = now.minus(TimeSpan.ofDays(1))),
                    entry(12, "mp4", CropEntryData(0, 0, 4, 4)).copy(created = now),
                ),
            ),
        )
        medium = project.mediaModels[0]
        item = ImageHistoryItem()
        item.refreshInterval = Duration.millis(20.0)
        item.entry = medium.historyModels[0]
        stage.scene = Scene(StackPane(item), 260.0, 80.0)
        stage.show()
    }

    @AfterEach
    fun restoreClock() {
        AppClock.clock = previousClock
    }

    /** Use case: the item shows the icon of the type, the kind of a version without a name and its age. */
    @Test
    fun showsIconNameAndAge() {
        assertEquals("media-image", icon().name)
        assertEquals(text("kind.original"), name().text)
        assertEquals(age("hours", 3), shownText(age()))
    }

    /** Use case: the tooltip of the age names the exact time the version was created. */
    @Test
    fun namesTheExactTimeInATooltip() {
        assertEquals(exact(now.minus(TimeSpan.ofHours(3))), age().tooltip.text)
    }

    /** Use case: the age is told in the largest unit, one or several of it. */
    @Test
    fun tellsTheAgeInEveryUnit() {
        val cases = listOf(
            TimeSpan.ofSeconds(30) to age("now", 0),
            TimeSpan.ofMinutes(1) to age("minutes", 1),
            TimeSpan.ofMinutes(5) to age("minutes", 5),
            TimeSpan.ofHours(1) to age("hours", 1),
            TimeSpan.ofDays(2) to age("days", 2),
            TimeSpan.ofDays(14) to age("weeks", 2),
            TimeSpan.ofDays(60) to age("months", 2),
            TimeSpan.ofDays(730) to age("years", 2),
        )

        cases.forEach { (passed, expected) ->
            fx { medium.historyModels[0].created = now.minus(passed) }
            assertEquals(expected, shownText(age()))
        }
    }

    /** Use case: name, type and time written through the model, or past it followed by a refresh, are shown. */
    @Test
    fun followsAChangedVersion() {
        fx {
            val model = medium.historyModels[0]
            model.name = "Written through the model"
            model.extension = "mp4"
            model.created = now.minus(TimeSpan.ofDays(2))
        }
        assertEquals("Written through the model", name().text)
        assertEquals("media-video", icon().name)
        assertEquals(age("days", 2), shownText(age()))

        fx { medium.historyModels[0].extension = "bin" }
        assertEquals("media-other", icon().name)

        fx {
            val pojo = project.pojoOf(medium)!!.history[0]
            pojo.name = "Written past the model"
            pojo.created = now.minus(TimeSpan.ofMinutes(5))
            medium.refresh()
        }
        assertEquals("Written past the model", name().text)
        assertEquals(age("minutes", 5), shownText(age()))
        assertEquals(exact(now.minus(TimeSpan.ofMinutes(5))), age().tooltip.text)
    }

    /** Use case: the item gets another version, or none; the one left behind has no influence any more. */
    @Test
    fun showsAnotherVersion() {
        fx { item.entry = medium.historyModels[1] }
        assertEquals("Sunset", name().text)
        assertEquals(age("days", 1), shownText(age()))

        fx { medium.historyModels[0].name = "Left behind" }
        assertEquals("Sunset", name().text)

        fx { item.entry = medium.historyModels[2] }
        assertEquals(text("kind.crop"), name().text)
        assertEquals("media-video", icon().name)
        assertEquals(age("now", 0), shownText(age()))

        fx { item.entry = null }
        assertTrue(name().text.isNullOrEmpty())
        assertTrue(shownText(age()).isEmpty())
    }

    /** Use case: a trimmed video without a name is named by its kind. */
    @Test
    fun namesATrimmedVersion() {
        fx {
            val clip = project(ProjectMedia(id(2), "Clip", mutableListOf(entry(20, "mp4", TrimEntryData(0, 100)))))
            item.entry = clip.mediaModels[0].historyModels[0]
        }

        assertEquals(text("kind.trim"), name().text)
    }

    /** Use case: while the item is on screen, the age moves on with the time. */
    @Test
    fun movesTheAgeOnWhileShown() {
        setClock(now.plus(TimeSpan.ofHours(2)))

        awaitAge(age("hours", 5))
    }

    /** Use case: another interval is taken over by an item that is already shown. */
    @Test
    fun takesOverAnotherIntervalWhileShown() {
        fx { item.refreshInterval = Duration.hours(1.0) }
        setClock(now.plus(TimeSpan.ofHours(2)))
        WaitForAsyncUtils.sleep(200, TimeUnit.MILLISECONDS)
        WaitForAsyncUtils.waitForFxEvents()
        assertEquals(age("hours", 3), shownText(age()))

        fx { item.refreshInterval = Duration.millis(20.0) }

        awaitAge(age("hours", 5))
    }

    /** Use case: an invisible item stops bringing the age up to date and does so again when shown. */
    @Test
    fun standsStillWhileInvisible() {
        assertStandsStillOffScreen({ item.isVisible = false }, { item.isVisible = true })
    }

    /** Use case: an item taken out of the scene stops bringing the age up to date. */
    @Test
    fun standsStillWhileOutOfTheScene() {
        val root = stage.scene.root as StackPane
        assertStandsStillOffScreen({ root.children.remove(item) }, { root.children.add(item) })
    }

    /** Use case: an item of a hidden window stops bringing the age up to date. */
    @Test
    fun standsStillWhileTheWindowIsHidden() {
        assertStandsStillOffScreen({ stage.hide() }, { stage.show() })
    }

    /** Use case: an FXML file of a caller declares the item without arguments; its fx:id becomes the id. */
    @Test
    fun canBeDeclaredInFxml() {
        val fxml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <?import org.pcsoft.app.hocal.app.ui.component.ImageHistoryItem?>
            <ImageHistoryItem xmlns:fx="http://javafx.com/fxml" fx:id="pnlEntry"/>
        """.trimIndent()
        lateinit var loaded: ImageHistoryItem
        fx { loaded = FXMLLoader().load(fxml.byteInputStream()) }

        assertEquals("pnlEntry", loaded.id)
        assertNull(loaded.entry)
        assertEquals(Duration.seconds(30.0), loaded.refreshInterval)
    }

    private fun assertStandsStillOffScreen(leave: () -> Unit, comeBack: () -> Unit) {
        val label = age()
        fx { leave() }
        setClock(now.plus(TimeSpan.ofHours(2)))
        WaitForAsyncUtils.sleep(200, TimeUnit.MILLISECONDS)
        WaitForAsyncUtils.waitForFxEvents()
        assertEquals(age("hours", 3), shownText(label))

        fx { comeBack() }
        assertEquals(age("hours", 5), shownText(label))

        // The timer is running again: the time passing further is noticed.
        setClock(now.plus(TimeSpan.ofHours(4)))
        awaitAge(age("hours", 7))
    }

    private fun awaitAge(expected: String) {
        val label = age()
        WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS) { shownText(label) == expected }
    }

    // A bound text is computed by whoever reads it. The age is computed again with every tick of the running timer, so it
    // is read on the FX thread: read beside the timer, the listeners of its binding break and every later test fails.
    private fun shownText(label: Label): String =
        WaitForAsyncUtils.asyncFx(Callable { label.text.orEmpty() }).get(5, TimeUnit.SECONDS)

    private fun setClock(instant: Instant) {
        AppClock.clock = Clock.fixed(instant, ZoneOffset.UTC)
    }

    private fun icon(): HocalIcon = (item.lookup("#lblType") as Label).graphic as HocalIcon

    private fun name(): Label = item.lookup("#lblName") as Label

    private fun age(): Label = item.lookup("#lblAge") as Label

    private fun text(key: String): String = bundle.getString("component.imageHistoryItem.$key")

    private fun age(unit: String, count: Long): String =
        MessageFormat(text("age.$unit"), Locale.getDefault()).format(arrayOf<Any>(count))

    private fun exact(instant: Instant): String = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
        .withLocale(Locale.getDefault())
        .withZone(ZoneId.systemDefault())
        .format(instant)
}
