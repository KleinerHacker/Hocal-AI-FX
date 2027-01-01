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

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.application.Platform
import javafx.beans.binding.Bindings
import javafx.event.EventHandler
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.ProgressIndicator
import javafx.scene.control.SplitPane
import javafx.scene.image.Image
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyCodeCombination
import javafx.scene.input.KeyCombination
import javafx.scene.layout.BorderPane
import javafx.stage.Window
import javafx.util.Duration
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.data.ImageEditorWindowDividers
import org.pcsoft.app.hocal.app.data.ImageEditorWindowGroups
import org.pcsoft.app.hocal.app.data.ImageEditorWindowStatus
import org.pcsoft.app.hocal.app.data.ImageEditorWindowTabs
import org.pcsoft.app.hocal.app.data.WindowBounds
import org.pcsoft.app.hocal.app.ui.HocalDialog
import org.pcsoft.app.hocal.app.ui.component.ImageAiPanel
import org.pcsoft.app.hocal.app.ui.component.ImageFilterEvent
import org.pcsoft.app.hocal.app.ui.component.ImageFilterPanel
import org.pcsoft.app.hocal.app.ui.component.ImageHistoryPanel
import org.pcsoft.app.hocal.app.ui.component.ImageInteraction
import org.pcsoft.app.hocal.app.ui.component.ImageStatusBar
import org.pcsoft.app.hocal.app.ui.component.ImageToolPanel
import org.pcsoft.app.hocal.app.ui.component.SideTabBar
import org.pcsoft.app.hocal.app.ui.component.TaskCancelEvent
import org.pcsoft.app.hocal.app.ui.component.ZoomImageView
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageEditRequest
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageToolInteraction
import org.pcsoft.app.hocal.app.ui.util.window
import org.pcsoft.framework.panelium.menupane.FXMenuPane
import org.pcsoft.framework.panelium.menupane.FXMenuTab
import java.net.URL
import java.util.ResourceBundle
import kotlin.math.ceil

/**
 * View of [ImageEditorWindow]; its content lives in `ImageEditorWindowView.fxml`. It joins the components of the editor,
 * which know nothing of each other.
 *
 * The ribbon has the tab "View" with the group "Zoom" only and no "File" tab. Its buttons and their shortcuts, see
 * [registerShortcuts], zoom the picture by the same steps as the wheel; the step comes from [AppSettings].
 */
class ImageEditorWindowView : FxmlView<ImageEditorWindowViewModel>, Initializable {
    @FXML
    private lateinit var menuPane: FXMenuPane

    // The only tab of the ribbon.
    @FXML
    private lateinit var tabView: FXMenuTab

    @FXML
    private lateinit var btnZoomIn: Button

    @FXML
    private lateinit var btnZoomOut: Button

    @FXML
    private lateinit var btnZoomReset: Button

    @FXML
    private lateinit var pnlRoot: BorderPane

    @FXML
    private lateinit var barRightTop: SideTabBar

    @FXML
    private lateinit var pnlSplit: SplitPane

    @FXML
    private lateinit var pnlRightSplit: SplitPane

    @FXML
    private lateinit var pnlTools: ImageToolPanel

    @FXML
    private lateinit var imgView: ZoomImageView

    @FXML
    private lateinit var pnlFilters: ImageFilterPanel

    // Shows over the picture that an edit of it is open.
    @FXML
    private lateinit var prgEdit: ProgressIndicator

    @FXML
    private lateinit var pnlAi: ImageAiPanel

    @FXML
    private lateinit var pnlHistory: ImageHistoryPanel

    @FXML
    private lateinit var barStatus: ImageStatusBar

    @InjectViewModel
    private lateinit var viewModel: ImageEditorWindowViewModel

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        menuPane.activate(tabView)
        imgView.zoomStepProperty.bind(AppSettings.imageEditorZoomStepProperty)
        btnZoomIn.disableProperty().bind(imgView.zoomInDisabledProperty)
        btnZoomOut.disableProperty().bind(imgView.zoomOutDisabledProperty)
        btnZoomReset.disableProperty().bind(imgView.resetZoomDisabledProperty)

        // Only the upper bar on the right has more than one tab, so only there the content changes.
        val tab = barRightTop.selectedTabProperty
        pnlFilters.visibleProperty().bind(tab.map { it?.id == "filters" })
        pnlAi.visibleProperty().bind(tab.map { it?.id == "ai" })

        imgView.imageProperty.bind(viewModel.image)
        // Nothing can be computed from a picture that could not be read.
        pnlFilters.imageProperty.bind(viewModel.image.map { image -> image?.takeUnless(Image::isError) })
        pnlHistory.mediaProperty.bind(viewModel.media)
        pnlHistory.videoPreviewModeProperty.bind(AppSettings.historyVideoPreviewProperty)
        pnlHistory.refreshIntervalProperty.bind(
            AppSettings.historyRefreshSecondsProperty.map { Duration.seconds(it.toDouble()) },
        )

        barStatus.mediaProperty.bind(viewModel.media)
        barStatus.imageProperty.bind(viewModel.image)
        barStatus.zoomProperty.bind(imgView.zoomProperty)
        barStatus.gpuAvailableProperty.bind(viewModel.gpuAvailable)
        Bindings.bindContent(barStatus.tasks, viewModel.tasks)

        // A tool works on a region of the shown picture, which an open edit is about to replace; filters queue up.
        val toolsLocked = viewModel.editingLocked.or(viewModel.editPending)
        pnlTools.disableProperty().bind(toolsLocked)
        prgEdit.visibleProperty().bind(viewModel.editPending)
        pnlFilters.disableProperty().bind(viewModel.editingLocked)
        imgView.interactionProperty.bind(
            Bindings.createObjectBinding<ImageInteraction?>(
                {
                    pnlTools.activeTool?.takeUnless { toolsLocked.get() }
                        ?.let { ImageToolInteraction(it, ::edit) }
                },
                pnlTools.activeToolProperty,
                toolsLocked,
            ),
        )
    }

    /**
     * Registers the shortcuts at the [scene] of the window, because the ribbon knows none: Ctrl with plus, minus and 0,
     * on the number pad as well. A shortcut presses the button of its action, so a disabled action stays inert.
     */
    internal fun registerShortcuts(scene: Scene) {
        fun register(button: Button, vararg codes: KeyCode) = codes.forEach { code ->
            // Shift does not count, because some keyboards need it for the plus.
            val combination = KeyCodeCombination(code, KeyCombination.CONTROL_DOWN, KeyCombination.SHIFT_ANY)
            scene.accelerators[combination] = Runnable { button.fire() }
        }
        // The plus shares its key with "=" on many keyboards, for instance the American one.
        register(btnZoomIn, KeyCode.PLUS, KeyCode.EQUALS, KeyCode.ADD)
        register(btnZoomOut, KeyCode.MINUS, KeyCode.SUBTRACT)
        register(btnZoomReset, KeyCode.DIGIT0, KeyCode.NUMPAD0)
    }

    /** Restores what can be set before the window is shown: the chosen tab, the zoom and the open groups. */
    fun restore(status: ImageEditorWindowStatus) {
        barRightTop.selectedTab = barRightTop.tabs.first { it.id == status.tabs.rightTop }
        imgView.zoom = status.zoom
        status.groups.tools?.let { pnlTools.expandedGroup = it }
        // The filters were in a group "General" once; a status of that time leaves their panel as it starts.
        status.groups.filters?.takeUnless { it == "general" }?.let { pnlFilters.expandedGroup = it }
    }

    /**
     * Sets the dividers; they keep their place only if the window already has its final size. Without a remembered
     * position of the right side, it gets the width of its filters.
     */
    fun restoreDividers(dividers: ImageEditorWindowDividers) {
        pnlSplit.setDividerPositions(dividers.toolsImage)
        val imagePanels = dividers.imagePanels
        if (imagePanels == null) fitPanelsToFilters() else pnlSplit.setDividerPosition(1, imagePanels)
        pnlRightSplit.setDividerPositions(dividers.filtersHistory)
    }

    /** Moves the right divider so that the panels are as wide as the filters prefer: two of them next to each other. */
    private fun fitPanelsToFilters() {
        pnlSplit.applyCss()
        pnlSplit.layout()
        val insets = pnlRightSplit.insets
        // Rounded up with a pixel to spare, because a pixel too little already wraps the second button.
        val width = ceil(pnlFilters.prefWidth(-1.0)) + insets.left + insets.right + 1.0
        val surplus = pnlRightSplit.width - width
        pnlSplit.setDividerPosition(1, pnlSplit.dividerPositions[1] + surplus / pnlSplit.width)
    }

    /** What is remembered of the window: its [bounds] and [maximized] state and what its content shows. */
    fun status(bounds: WindowBounds, maximized: Boolean) = ImageEditorWindowStatus(
        bounds = bounds,
        maximized = maximized,
        dividers = ImageEditorWindowDividers(
            toolsImage = pnlSplit.dividerPositions[0],
            imagePanels = pnlSplit.dividerPositions[1],
            filtersHistory = pnlRightSplit.dividerPositions[0],
        ),
        tabs = ImageEditorWindowTabs(checkNotNull(barRightTop.selectedTab).id),
        zoom = imgView.zoom,
        groups = ImageEditorWindowGroups(pnlTools.expandedGroup.orEmpty(), pnlFilters.expandedGroup.orEmpty()),
    )

    /** Called by the FXML loader for "Zoom In" of the ribbon. */
    @FXML
    private fun zoomIn() = imgView.zoomIn()

    /** Called by the FXML loader for "Zoom Out" of the ribbon. */
    @FXML
    private fun zoomOut() = imgView.zoomOut()

    /** Called by the FXML loader for "Reset" of the ribbon. */
    @FXML
    private fun resetZoom() = imgView.resetZoom()

    /** Called by the FXML loader when the user chooses a filter: opens its tool window over this one. */
    @FXML
    private fun openFilter(event: ImageFilterEvent) {
        val filterWindow = ImageFilterWindow()
        filterWindow.initOwner(pnlFilters.window)
        filterWindow.filter = event.filter
        // The preview follows the shown picture, also when an edit that was still open changes it.
        filterWindow.imageProperty.bind(viewModel.image.map { image -> image?.takeUnless(Image::isError) })
        filterWindow.editingLockedProperty.bind(viewModel.editingLocked)
        filterWindow.onApply = EventHandler { edit(it.request) }
        filterWindow.show()
    }

    /** Called by the FXML loader when the user cancels a background action of the status bar. */
    @FXML
    private fun cancelTask(event: TaskCancelEvent) = viewModel.cancelTask(event.taskId)

    private fun edit(request: ImageEditRequest) {
        val id = viewModel.media.get()?.id
        viewModel.edit(request) { message ->
            // The edit goes on without the window, so the error goes where the user is. Shown later, so that the dialog
            // does not hold up the queue of the tasks.
            Platform.runLater {
                val windows = Window.getWindows()
                val owner = windows.filterIsInstance<ImageEditorWindow>().firstOrNull { it.media?.id == id }
                    ?: windows.filterIsInstance<MainWindow>().firstOrNull()
                HocalDialog.error(owner, message)
            }
        }
    }
}
