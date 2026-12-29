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

package org.pcsoft.app.hocal.app.ui.component

import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.scene.Group
import javafx.event.Event
import javafx.scene.Scene
import javafx.scene.control.Label
import javafx.scene.control.ProgressIndicator
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import javafx.scene.layout.HBox
import javafx.stage.Stage
import javafx.stage.Window
import org.controlsfx.control.PopOver
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.folder
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.project
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.ProjectStatusBarTestData.media
import org.pcsoft.app.hocal.app.ui.component.ProjectStatusBarTestData.sampleProject
import org.pcsoft.app.hocal.app.ui.HocalIcon
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.Locale

/**
 * Integration test of the project status bar: shown in a real stage on the headless toolkit, checked on the real
 * labels, in both directions between the model and the labels. The selection is a property owned by the test and
 * passed to the bar, as the caller does it.
 *
 * The component loads its bundle in the default language, so the default locale is fixed to English for the whole
 * class and restored afterwards; the result must not depend on the language of the machine.
 */
@ExtendWith(ApplicationExtension::class)
class ProjectStatusBarIT {

    companion object {
        private var previousLocale: Locale = Locale.getDefault()

        /** Fixes the default locale to English before the first stage is built. */
        @JvmStatic
        @BeforeAll
        fun useEnglish() {
            previousLocale = Locale.getDefault()
            Locale.setDefault(Locale.ENGLISH)
        }

        /** Restores the default locale of the machine. */
        @JvmStatic
        @AfterAll
        fun restoreLocale() {
            Locale.setDefault(previousLocale)
        }
    }

    private lateinit var bar: ProjectStatusBar
    private lateinit var group: Group
    private lateinit var stage: Stage
    private lateinit var sample: ProjectProperty
    private lateinit var selection: ObjectProperty<ProjectContainerModel?>

    /**
     * Shows a bar of a fixed width inside a group, so the reused stage cannot change its size, bound to a sample
     * project (2 media in the root, 3 in Alpha, 4 in its sub folder Beta, none in Gamma) and a selection that
     * starts at its root.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        this.stage = stage
        sample = sampleProject()
        selection = SimpleObjectProperty(sample)
        bar = ProjectStatusBar()
        bar.projectProperty.set(sample)
        bar.selectedFolderProperty.bind(selection)
        bar.setPrefSize(400.0, 30.0)
        bar.setMinSize(400.0, 30.0)
        bar.setMaxSize(400.0, 30.0)
        group = Group(bar)
        stage.scene = Scene(group, 800.0, 100.0)
        stage.show()
    }

    private fun label(id: String): Label = bar.lookup("#$id") as Label

    private fun total(): String = label("lblTotal").text

    private fun inFolder(): String = label("lblFolder").text

    private fun resize(width: Double) {
        fx {
            bar.setPrefSize(width, 30.0)
            bar.setMinSize(width, 30.0)
            bar.setMaxSize(width, 30.0)
            bar.applyCss()
            bar.layout()
        }
    }

    /**
     * Use case: the labels show all media of the project and the media lying directly in the project root.
     */
    @Test
    fun initialTexts() {
        assertEquals("All media: 9", total())
        assertEquals("In folder: 2", inFolder())
    }

    /**
     * Use case: adding and removing media in the root, in a folder and in a nested folder changes the labels at once.
     */
    @Test
    fun mediaAddedAndRemovedAtSeveralDepths() {
        val alpha = sample.folderModels[0]
        val beta = alpha.folderModels[0]
        fx { sample.media = sample.media + media(500, 1) }
        assertEquals("All media: 10", total())
        assertEquals("In folder: 3", inFolder())
        fx { beta.media = beta.media + media(510, 2) }
        assertEquals("All media: 12", total())
        assertEquals("In folder: 3", inFolder())
        fx { selection.set(alpha) }
        assertEquals("In folder: 3", inFolder())
        fx { alpha.media = alpha.media.drop(1) }
        assertEquals("All media: 11", total())
        assertEquals("In folder: 2", inFolder())
        fx { selection.set(beta) }
        assertEquals("In folder: 6", inFolder())
        fx { beta.media = emptyList() }
        assertEquals("All media: 5", total())
        assertEquals("In folder: 0", inFolder())
    }

    /**
     * Use case: several writes in one step end in the right label, no intermediate state stays.
     */
    @Test
    fun severalWritesInOneStep() {
        fx {
            sample.media = sample.media + media(500, 1)
            sample.media = sample.media + media(510, 1)
            sample.media = sample.media + media(520, 1)
        }
        assertEquals("All media: 12", total())
        assertEquals("In folder: 5", inFolder())
    }

    /**
     * Use case: adding and removing folders with media at several depths changes the total, not the count of the
     * container; a folder removed with its sub folders takes its media along.
     */
    @Test
    fun foldersAddedAndRemoved() {
        val alpha = sample.folderModels[0]
        fx { sample.folders = sample.folders + folder(300, "Delta", media(520, 5)) }
        assertEquals("All media: 14", total())
        assertEquals("In folder: 2", inFolder())
        fx { alpha.folderModels[0].let { it.folders = it.folders + folder(301, "Deep", media(530, 2)) } }
        assertEquals("All media: 16", total())
        fx { alpha.folders = emptyList() }
        assertEquals("All media: 10", total())
        fx { sample.folders = emptyList() }
        assertEquals("All media: 2", total())
    }

    /**
     * Use case: a medium replaced by another one keeps the count; a write on the plain object past the property
     * model followed by refresh() reaches the labels.
     */
    @Test
    fun replaceAndWritePastModel() {
        fx { sample.media = media(540, 2) }
        assertEquals("All media: 9", total())
        fx {
            sample.get()!!.media.addAll(media(550, 3))
            sample.refresh()
        }
        assertEquals("All media: 12", total())
        assertEquals("In folder: 5", inFolder())
    }

    /**
     * Use case: the Project inside the model is exchanged; the labels show the new one for the selected
     * project root, and a change of the new one is followed.
     */
    @Test
    fun innerProjectExchanged() {
        val other = project(media(560, 1), listOf(folder(310, "Other", media(570, 2))))
        fx { sample.set(other.get()) }
        assertEquals("All media: 3", total())
        assertEquals("In folder: 1", inFolder())
        fx { sample.media = sample.media + media(590, 1) }
        assertEquals("All media: 4", total())
        assertEquals("In folder: 2", inFolder())
    }

    /**
     * Use case: the selection is exchanged between the project root, a folder, a nested folder, an empty folder and
     * null; each shows its own direct media only.
     */
    @Test
    fun selectionExchanged() {
        val alpha = sample.folderModels[0]
        fx { selection.set(alpha) }
        assertEquals("In folder: 3", inFolder())
        fx { selection.set(alpha.folderModels[0]) }
        assertEquals("In folder: 4", inFolder())
        fx { selection.set(sample.folderModels[1]) }
        assertEquals("In folder: 0", inFolder())
        fx { selection.set(sample) }
        assertEquals("In folder: 2", inFolder())
        fx { selection.set(null) }
        assertEquals("In folder: 0", inFolder())
        assertEquals("All media: 9", total())
    }

    /**
     * Leaves the screen with [leave], changes the model, expects the label to keep its old text, comes back with
     * [back], expects the new text and notices a further change. The count is read while shown first, because a
     * binding that was never read calculates the new value on its first read anyway.
     */
    private fun assertReleasedAndRestored(leave: () -> Unit, back: () -> Unit) {
        assertEquals("All media: 9", total())
        fx { leave() }
        fx { sample.media = sample.media + media(600, 1) }
        assertEquals("All media: 9", total())
        fx { back() }
        assertEquals("All media: 10", total())
        fx { sample.media = sample.media + media(610, 1) }
        assertEquals("All media: 11", total())
    }

    /**
     * Use case: the component set invisible releases the model; a change meanwhile shows when it is visible again
     * and further changes are noticed.
     */
    @Test
    fun invisibleReleasesAndRestores() {
        assertReleasedAndRestored({ bar.isVisible = false }, { bar.isVisible = true })
    }

    /**
     * Use case: the component removed from the scene releases the model; a change meanwhile shows when it is back
     * and further changes are noticed.
     */
    @Test
    fun removedFromSceneReleasesAndRestores() {
        assertReleasedAndRestored({ group.children.remove(bar) }, { group.children.add(bar) })
    }

    /**
     * Use case: the window hidden releases the model; a change meanwhile shows when the window is shown again and
     * further changes are noticed.
     */
    @Test
    fun windowHiddenReleasesAndRestores() {
        assertReleasedAndRestored({ stage.hide() }, { stage.show() })
    }

    /**
     * Use case: a bar that is built and then left alone while the garbage collector runs, before its window is
     * shown, still registers at the model when it comes on screen. The component must keep its view, because the
     * showing binding inside it is observed only weakly; without that the first changes are never counted.
     */
    @Test
    fun registrationSurvivesGarbageCollection() {
        val model = sampleProject()
        val selected: ObjectProperty<ProjectContainerModel?> = SimpleObjectProperty(model)
        lateinit var other: ProjectStatusBar
        lateinit var otherStage: Stage
        fx {
            other = ProjectStatusBar()
            other.projectProperty.set(model)
            other.selectedFolderProperty.bind(selected)
            otherStage = Stage()
            otherStage.scene = Scene(Group(other), 400.0, 60.0)
        }
        repeat(5) {
            System.gc()
            fx { }
            Thread.sleep(50)
        }
        fx { otherStage.show() }
        try {
            fx { model.media = model.media + media(800, 1) }
            assertEquals("All media: 10", (other.lookup("#lblTotal") as Label).text)
            assertEquals("In folder: 3", (other.lookup("#lblFolder") as Label).text)
            fx { model.folderModels[0].let { it.media = it.media + media(810, 1) } }
            assertEquals("All media: 11", (other.lookup("#lblTotal") as Label).text)
        } finally {
            fx { otherStage.hide() }
        }
    }

    // Computing bounds updates the caches of the scene graph, which a pulse does as well while the indicator of an
    // operation turns; so it runs on the FX thread, from the test thread the two collide.
    private fun bounds(node: javafx.scene.Node): javafx.geometry.Bounds {
        lateinit var result: javafx.geometry.Bounds
        fx { result = node.localToScene(node.boundsInLocal) }
        return result
    }

    /**
     * Use case: both counts stand on the left, the count of all media first, then a separator, then the count of the media
     * of the folder; they do not move when the bar becomes wider and narrower, and none of them touches the next.
     */
    @Test
    fun countsStandOnTheLeftSeparatedByALine() {
        resize(400.0)
        val separator = bar.lookup("#sepCounts") as javafx.scene.control.Separator
        val leftStart = bounds(label("lblTotal")).minX
        assertTrue(leftStart in 0.0..40.0, "count of all media near the left edge: $leftStart")
        assertEquals(javafx.geometry.Orientation.VERTICAL, separator.orientation)
        // How wide the counts are depends on the font of the machine, so they are compared with their first place.
        val folderStart = bounds(label("lblFolder")).minX
        for (width in listOf(600.0, 300.0, 500.0)) {
            resize(width)
            val total = bounds(label("lblTotal"))
            val line = bounds(separator)
            val folder = bounds(label("lblFolder"))
            assertEquals(leftStart, total.minX, 0.5)
            assertTrue(total.maxX <= line.minX, "separator after the count of all media at width $width")
            assertTrue(line.maxX <= folder.minX, "count of the folder after the separator at width $width")
            assertEquals(folderStart, folder.minX, 0.5, "both counts stay on the left at width $width")
        }
    }

    /**
     * Use case: the counts are never cut off. Each label has the width its whole text needs, also in a narrow bar and
     * with the operations on the right, and the layout reaches the label without a transform that moves it behind the
     * back of the layout.
     */
    @Test
    fun countsAreNotCutOff() {
        fx { bar.savingProperty.set(true); bar.importingProperty.set(true) }
        for (width in listOf(400.0, 260.0)) {
            resize(width)
            for (id in listOf("lblTotal", "lblFolder")) {
                val label = label(id)
                assertTrue(label.width >= label.prefWidth(-1.0) - 0.5, "$id has its full width at width $width: ${label.width} of ${label.prefWidth(-1.0)}")
                assertTrue(label.transforms.isEmpty(), "$id carries no transform")
                assertEquals(0.0, label.translateX)
                assertEquals(0.0, label.translateY)
            }
        }
        fx { bar.savingProperty.set(false); bar.importingProperty.set(false) }
    }

    /**
     * Use case: the running operations stand at the right edge of the bar, whatever its width, and the counts stay on the
     * left side of them.
     */
    @Test
    fun runningOperationsStandOnTheRight() {
        fx { bar.savingProperty.set(true) }
        resize(400.0)
        val gap = 400.0 - bounds(box("boxJobs")).maxX
        assertTrue(gap in 0.0..40.0, "operations near the right edge: $gap")
        for (width in listOf(600.0, 300.0, 500.0)) {
            resize(width)
            val jobs = bounds(box("boxJobs"))
            assertEquals(width - gap, jobs.maxX, 0.5)
            assertTrue(bounds(label("lblFolder")).maxX < jobs.minX, "counts stay left of the operations at width $width")
        }
        fx { bar.savingProperty.set(false) }
    }

    // Shows a second bar in a stage of its own; the test hides it again with the returned function.
    private fun showOther(model: ProjectProperty, selected: ObjectProperty<ProjectContainerModel?>): Pair<ProjectStatusBar, () -> Unit> {
        lateinit var other: ProjectStatusBar
        lateinit var otherStage: Stage
        fx {
            other = ProjectStatusBar()
            other.projectProperty.set(model)
            other.selectedFolderProperty.bind(selected)
            otherStage = Stage()
            otherStage.scene = Scene(Group(other), 400.0, 60.0)
            otherStage.show()
        }
        return other to { fx { otherStage.hide() } }
    }

    /**
     * Use case: an empty project and no selection count 0, and both labels show 0.
     */
    @Test
    fun nothingCountsZero() {
        val (other, hide) = showOther(project(emptyList()), SimpleObjectProperty(null))
        try {
            assertEquals("All media: 0", (other.lookup("#lblTotal") as Label).text)
            assertEquals("In folder: 0", (other.lookup("#lblFolder") as Label).text)
        } finally {
            hide()
        }
    }

    /**
     * Use case: a project that the caller gives after the first one, while the component is already shown, is counted
     * from then on.
     */
    @Test
    fun projectWrittenLaterIsCounted() {
        val first = project(emptyList())
        val (other, hide) = showOther(first, SimpleObjectProperty(first))
        try {
            assertEquals("All media: 0", (other.lookup("#lblTotal") as Label).text)
            val second = sampleProject()
            fx { other.projectProperty.set(second) }
            assertEquals("All media: 9", (other.lookup("#lblTotal") as Label).text)
        } finally {
            hide()
        }
    }

    /**
     * Use case: a large number is written with the grouping of the language of the default locale.
     */
    @Test
    fun largeNumbersAreGrouped() {
        val model = project(media(1, 1_234))
        val (other, hide) = showOther(model, SimpleObjectProperty(model))
        try {
            assertEquals("All media: 1,234", (other.lookup("#lblTotal") as Label).text)
        } finally {
            hide()
        }
    }

    /**
     * Use case: with the German default locale the German text is shown and the number is grouped the German way; the
     * default locale is restored afterwards.
     */
    @Test
    fun germanBundleGivesGermanText() {
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMAN)
            val model = project(media(1, 1_234))
            val (other, hide) = showOther(model, SimpleObjectProperty(model))
            try {
                val total = (other.lookup("#lblTotal") as Label).text
                val inFolder = (other.lookup("#lblFolder") as Label).text
                assertTrue(total.contains("1.234"))
                assertTrue(inFolder.contains("1.234"))
                assertFalse(total.contains("All media"))
                assertFalse(inFolder.contains("In folder"))
            } finally {
                hide()
            }
        } finally {
            Locale.setDefault(before)
        }
    }

    private fun box(id: String): HBox = bar.lookup("#$id") as HBox

    private fun shown(node: javafx.scene.Node): Boolean = node.isVisible && node.isManaged

    private fun current(): String = label("lblCurrent").text

    private fun more(): Label = label("lblMore")

    // The popup is a window of its own while it shows; TestFX reaches it by the id of the FXML.
    private fun popup(): PopOver = Window.getWindows().filterIsInstance<PopOver>().first { it.id == "popJobs" && it.isShowing }

    private fun popupRow(id: String): HBox = (Window.getWindows().filterIsInstance<PopOver>().first { it.id == "popJobs" }.contentNode.lookup("#$id") as HBox)

    private fun clickJobs() = fx {
        Event.fireEvent(
            box("boxJobs"),
            MouseEvent(
                MouseEvent.MOUSE_CLICKED, 5.0, 5.0, 5.0, 5.0, MouseButton.PRIMARY, 1, false, false, false, false,
                true, false, false, true, false, true, null,
            ),
        )
    }

    /**
     * Use case: while no operation runs the bar shows no indicator and takes no room for one; a running operation shows
     * its endless indicator and its text, set from outside as the main window does it, and no count of others.
     */
    @Test
    fun oneRunningOperationShowsIndicatorAndText() {
        assertFalse(shown(box("boxJobs")))

        fx { bar.savingProperty.set(true) }
        assertTrue(shown(box("boxJobs")))
        assertEquals("Saving", current())
        assertFalse(shown(more()))
        assertTrue((box("boxJobs").children[0] as ProgressIndicator).isIndeterminate)

        fx { bar.savingProperty.set(false) }
        fx { bar.importingProperty.set(true) }
        assertEquals("Importing", current())

        fx { bar.importingProperty.set(false) }
        fx { bar.exportingProperty.set(true) }
        assertEquals("Exporting", current())

        fx { bar.exportingProperty.set(false) }
        assertFalse(shown(box("boxJobs")))
    }

    /**
     * Use case: several operations run at the same time. The bar names the first of them in the order saving, importing,
     * exporting and counts the others like IntelliJ does (`+1`, `+2`); the count of all media stays in front of them.
     */
    @Test
    fun severalRunningOperationsAreCounted() {
        fx { bar.exportingProperty.set(true) }
        assertEquals("Exporting", current())
        assertFalse(shown(more()))

        fx { bar.importingProperty.set(true) }
        assertEquals("Importing", current())
        assertTrue(shown(more()))
        assertEquals("+1", more().text)

        fx { bar.savingProperty.set(true) }
        assertEquals("Saving", current())
        assertEquals("+2", more().text)
        assertEquals("All media: 9", total())

        fx { bar.savingProperty.set(false) }
        assertEquals("Importing", current())
        assertEquals("+1", more().text)
        fx {
            bar.importingProperty.set(false)
            bar.exportingProperty.set(false)
        }
        assertFalse(shown(box("boxJobs")))
    }

    /**
     * Use case: a click on the running operation opens a popup with the list of ALL running operations, one row with an
     * endless indicator and its text each, and no row for an operation that does not run; a second click closes it.
     */
    @Test
    fun clickOpensThePopupWithAllRunningOperations() {
        fx {
            bar.savingProperty.set(true)
            bar.exportingProperty.set(true)
        }

        clickJobs()
        val popup = popup()

        assertTrue(popup.isShowing)
        assertTrue(shown(popupRow("rowSaving")))
        assertFalse(shown(popupRow("rowImporting")))
        assertTrue(shown(popupRow("rowExporting")))
        assertEquals("Saving", (popupRow("rowSaving").children[1] as Label).text)
        assertEquals("Exporting", (popupRow("rowExporting").children[1] as Label).text)
        assertTrue((popupRow("rowSaving").children[0] as ProgressIndicator).isIndeterminate)

        fx { bar.importingProperty.set(true) }
        assertTrue(shown(popupRow("rowImporting")))

        clickJobs()
        assertFalse(popup.isShowing)
        fx {
            bar.savingProperty.set(false)
            bar.importingProperty.set(false)
            bar.exportingProperty.set(false)
        }
    }

    /**
     * Use case: the popup closes by itself when the last running operation ends, because it would be empty.
     */
    @Test
    fun popupClosesWhenNoOperationRunsAnyMore() {
        fx { bar.savingProperty.set(true) }
        clickJobs()
        val popup = popup()

        fx { bar.savingProperty.set(false) }

        assertFalse(popup.isShowing)
    }

    /**
     * Use case: the property of an operation follows a property the caller binds it to, in the direction caller to bar.
     */
    @Test
    fun operationPropertiesFollowTheBoundProperty() {
        val running = SimpleBooleanProperty(false)
        fx { bar.savingProperty.bind(running) }

        fx { running.set(true) }
        assertEquals("Saving", current())

        fx { running.set(false) }
        assertFalse(shown(box("boxJobs")))
        fx { bar.savingProperty.unbind() }
    }

    /**
     * Use case: the warning of the missing GPU acceleration is hidden while there is a device, and shows its icon, text
     * and tooltip without one.
     */
    @Test
    fun warningShowsOnlyWithoutGpuAcceleration() {
        assertFalse(shown(label("lblGpuWarning")))

        fx { bar.gpuAvailableProperty.set(false) }
        val warning = label("lblGpuWarning")
        assertTrue(shown(warning))
        assertEquals("No GPU acceleration", warning.text)
        assertTrue(warning.tooltip.text.contains("OpenCL"))
        assertTrue(warning.graphic is HocalIcon)

        fx { bar.gpuAvailableProperty.set(true) }
        assertFalse(shown(label("lblGpuWarning")))
    }
}

