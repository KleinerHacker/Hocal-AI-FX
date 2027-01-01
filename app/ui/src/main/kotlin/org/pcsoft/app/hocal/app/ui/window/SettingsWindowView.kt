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
import javafx.fxml.FXML
import javafx.beans.property.ObjectProperty
import javafx.fxml.Initializable
import javafx.scene.Node
import javafx.scene.control.Button
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import javafx.scene.control.ListView
import javafx.scene.control.Slider
import javafx.scene.control.TextField
import javafx.scene.control.TextFormatter
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.layout.Pane
import javafx.util.StringConverter
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.pcsoft.app.hocal.app.ui.util.window
import java.net.URL
import java.util.ResourceBundle

/**
 * View of the window of the settings; binds the controls to the view model. The entries of the category list and the
 * content panes belong together by their order, so a further category is declared in the FXML only.
 */
class SettingsWindowView : FxmlView<SettingsWindowViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: Pane

    @FXML
    private lateinit var lstCategory: ListView<Node>

    @FXML
    private lateinit var pnlContent: Pane

    @FXML
    private lateinit var txtMaxOpenRecent: TextField

    @FXML
    private lateinit var btnClearRecent: Button

    @FXML
    private lateinit var lblClearRecentHint: Label

    @FXML
    private lateinit var sldTileScale: Slider

    @FXML
    private lateinit var lblTileScale: Label

    @FXML
    private lateinit var sldHoverZoom: Slider

    @FXML
    private lateinit var sldHistoryRefresh: Slider

    @FXML
    private lateinit var lblHoverZoom: Label

    @FXML
    private lateinit var lblHistoryRefresh: Label

    @FXML
    private lateinit var cmbGalleryVideo: ComboBox<VideoPreviewMode>

    @FXML
    private lateinit var cmbHistoryVideo: ComboBox<VideoPreviewMode>

    @FXML
    private lateinit var sldZoomStep: Slider

    @FXML
    private lateinit var lblZoomStep: Label

    @FXML
    private lateinit var btnOk: Button

    @FXML
    private lateinit var btnCancel: Button

    @InjectViewModel
    private lateinit var viewModel: SettingsWindowViewModel

    /** Called by the FXML loader; wires the controls to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        lstCategory.selectionModel.selectedIndexProperty().addListener { _, _, selected ->
            // Ctrl+click deselects the only selected entry; the content shown last stays then.
            if (selected.toInt() >= 0) {
                pnlContent.children.forEachIndexed { index, content -> content.isVisible = index == selected.toInt() }
            }
        }
        lstCategory.selectionModel.select(0)

        txtMaxOpenRecent.textFormatter = TextFormatter<String> { change ->
            change.takeIf { it.controlNewText.all { char -> char in '0'..'9' } }
        }
        txtMaxOpenRecent.textProperty().bindBidirectional(viewModel.maxOpenRecent)
        btnClearRecent.disableProperty().bind(viewModel.clearRecentDisabled)
        lblClearRecentHint.visibleProperty().bind(viewModel.clearRecent)

        sldTileScale.valueProperty().bindBidirectional(viewModel.tileScalePercent)
        sldHoverZoom.valueProperty().bindBidirectional(viewModel.hoverZoomPercent)
        sldHistoryRefresh.valueProperty().bindBidirectional(viewModel.historyRefreshSeconds)
        sldZoomStep.valueProperty().bindBidirectional(viewModel.zoomStepPercent)
        lblTileScale.textProperty().bind(viewModel.tileScaleText)
        lblHoverZoom.textProperty().bind(viewModel.hoverZoomText)
        lblHistoryRefresh.textProperty().bind(viewModel.historyRefreshText)
        lblZoomStep.textProperty().bind(viewModel.zoomStepText)

        bindVideoPreview(cmbGalleryVideo, viewModel.galleryVideoPreview)
        bindVideoPreview(cmbHistoryVideo, viewModel.historyVideoPreview)

        btnOk.disableProperty().bind(viewModel.okDisabled)

        // The list consumes Escape and Enter itself, so they never reach the cancel and the default button.
        pnlRoot.addEventFilter(KeyEvent.KEY_PRESSED) { event ->
            if (event.code == KeyCode.ESCAPE) {
                event.consume()
                btnCancel.fire()
            }
        }
        lstCategory.addEventFilter(KeyEvent.KEY_PRESSED) { event ->
            if (event.code == KeyCode.ENTER) {
                event.consume()
                btnOk.fire()
            }
        }
    }

    // The entries are the values themselves, shown by their localized names.
    private fun bindVideoPreview(list: ComboBox<VideoPreviewMode>, mode: ObjectProperty<VideoPreviewMode>) {
        list.converter = object : StringConverter<VideoPreviewMode>() {
            override fun toString(value: VideoPreviewMode?): String = value?.let(viewModel::videoPreviewText).orEmpty()

            override fun fromString(text: String?): VideoPreviewMode? =
                list.items.firstOrNull { viewModel.videoPreviewText(it) == text }
        }
        list.items.setAll(VideoPreviewMode.entries)
        list.valueProperty().bindBidirectional(mode)
    }

    @FXML
    private fun onClearRecent() {
        viewModel.requestClearRecent()
    }

    @FXML
    private fun onOk() {
        viewModel.apply()
        close()
    }

    @FXML
    private fun onCancel() {
        close()
    }

    private fun close() {
        pnlRoot.window?.hide()
    }
}
