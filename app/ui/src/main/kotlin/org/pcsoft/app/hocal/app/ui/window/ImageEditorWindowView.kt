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

package org.pcsoft.app.hocal.app.ui.window

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.beans.binding.Bindings
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.SplitPane
import javafx.scene.image.Image
import javafx.scene.layout.BorderPane
import javafx.util.Duration
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.data.ImageEditorWindowDividers
import org.pcsoft.app.hocal.app.data.ImageEditorWindowGroups
import org.pcsoft.app.hocal.app.data.ImageEditorWindowStatus
import org.pcsoft.app.hocal.app.data.ImageEditorWindowTabs
import org.pcsoft.app.hocal.app.data.WindowBounds
import org.pcsoft.app.hocal.app.ui.HocalDialog
import org.pcsoft.app.hocal.app.ui.component.ImageAiPanel
import org.pcsoft.app.hocal.app.ui.component.ImageEditEvent
import org.pcsoft.app.hocal.app.ui.component.ImageFilterPanel
import org.pcsoft.app.hocal.app.ui.component.ImageHistoryPanel
import org.pcsoft.app.hocal.app.ui.component.ImageInteraction
import org.pcsoft.app.hocal.app.ui.component.ImageToolPanel
import org.pcsoft.app.hocal.app.ui.component.SideTabBar
import org.pcsoft.app.hocal.app.ui.component.ZoomImageView
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageEdit
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageToolInteraction
import org.pcsoft.app.hocal.app.ui.util.window
import java.net.URL
import java.util.ResourceBundle

/**
 * View of [ImageEditorWindow]; its content lives in `ImageEditorWindowView.fxml`. It joins the components of the editor,
 * which know nothing of each other.
 */
class ImageEditorWindowView : FxmlView<ImageEditorWindowViewModel>, Initializable {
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

    @FXML
    private lateinit var pnlAi: ImageAiPanel

    @FXML
    private lateinit var pnlHistory: ImageHistoryPanel

    @InjectViewModel
    private lateinit var viewModel: ImageEditorWindowViewModel

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        // Only the upper bar on the right has more than one tab, so only there the content changes.
        val tab = barRightTop.selectedTabProperty
        pnlFilters.visibleProperty().bind(tab.map { it?.id == "filters" })
        pnlAi.visibleProperty().bind(tab.map { it?.id == "ai" })

        imgView.imageProperty.bind(viewModel.image)
        // Nothing can be computed from a picture that could not be read.
        pnlFilters.imageProperty.bind(viewModel.image.map { image -> image?.takeUnless(Image::isError) })
        pnlHistory.mediaProperty.bind(viewModel.media)
        pnlHistory.refreshIntervalProperty.bind(
            AppSettings.historyRefreshSecondsProperty.map { Duration.seconds(it.toDouble()) },
        )

        pnlTools.disableProperty().bind(viewModel.editingLocked)
        pnlFilters.disableProperty().bind(viewModel.editingLocked)
        imgView.interactionProperty.bind(
            Bindings.createObjectBinding<ImageInteraction?>(
                {
                    pnlTools.activeTool?.takeUnless { viewModel.editingLocked.get() }
                        ?.let { ImageToolInteraction(it, ::store) }
                },
                pnlTools.activeToolProperty,
                viewModel.editingLocked,
            ),
        )
    }

    /** Restores what can be set before the window is shown: the chosen tab, the zoom and the open groups. */
    fun restore(status: ImageEditorWindowStatus) {
        barRightTop.selectedTab = barRightTop.tabs.first { it.id == status.tabs.rightTop }
        imgView.zoom = status.zoom
        status.groups.tools?.let { pnlTools.expandedGroup = it }
        status.groups.filters?.let { pnlFilters.expandedGroup = it }
    }

    /** Sets the dividers; they keep their place only if the window already has its final size. */
    fun restoreDividers(dividers: ImageEditorWindowDividers) {
        pnlSplit.setDividerPositions(dividers.toolsImage, dividers.imagePanels)
        pnlRightSplit.setDividerPositions(dividers.filtersHistory)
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

    /** Called by the FXML loader when the user applies a filter. */
    @FXML
    private fun applyFilter(event: ImageEditEvent) = store(event.edit)

    private fun store(edit: ImageEdit) {
        viewModel.store(edit)?.let { HocalDialog.error(pnlRoot.window, it) }
    }
}
