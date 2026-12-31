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

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.beans.InvalidationListener
import javafx.beans.binding.Bindings
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.Tooltip
import javafx.scene.layout.HBox
import org.pcsoft.app.hocal.app.ui.HocalIcon
import org.slf4j.LoggerFactory
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`).
 *
 * The content is as large as the button without its padding, so a long description is cut or wrapped at the edge of
 * the button. The button has a preferred width of its own, so the content never widens it.
 */
class EntryButtonView : FxmlView<EntryButtonViewModel>, Initializable {
    @FXML
    private lateinit var btnRoot: Button

    @FXML
    private lateinit var pnlContent: HBox

    @FXML
    private lateinit var icoIcon: HocalIcon

    @FXML
    private lateinit var lblTitle: Label

    @FXML
    private lateinit var lblDescription: Label

    @FXML
    private lateinit var tipDescription: Tooltip

    @InjectViewModel
    private lateinit var viewModel: EntryButtonViewModel

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        lblTitle.textProperty().bind(viewModel.title)
        lblTitle.styleProperty().bind(
            Bindings.createStringBinding(
                { "-fx-font-weight: bold; -fx-font-size: ${viewModel.titleSize.get()}px;" },
                viewModel.titleSize,
            ),
        )
        lblDescription.textProperty().bind(viewModel.description)
        lblDescription.wrapTextProperty().bind(viewModel.wrapDescription)

        // The hint says what the entry does; the description follows, unless it is shown completely anyway.
        val tooltipText = Bindings.createStringBinding(
            {
                listOfNotNull(viewModel.hint.get(), viewModel.description.get().takeUnless { viewModel.wrapDescription.get() })
                    .filter(String::isNotEmpty)
                    .joinToString("\n")
            },
            viewModel.hint,
            viewModel.description,
            viewModel.wrapDescription,
        )
        tipDescription.textProperty().bind(tooltipText)
        btnRoot.tooltipProperty().bind(
            Bindings.createObjectBinding({ tipDescription.takeIf { tooltipText.get().isNotEmpty() } }, tooltipText),
        )

        initializeSize()
        initializeIcon()
    }

    private fun initializeSize() {
        btnRoot.minHeightProperty().bind(viewModel.entryHeight)
        btnRoot.prefHeightProperty().bind(viewModel.entryHeight)
        btnRoot.maxHeightProperty().bind(viewModel.entryHeight)

        pnlContent.prefWidthProperty().bind(
            Bindings.createDoubleBinding(
                { maxOf(0.0, btnRoot.width - btnRoot.padding.left - btnRoot.padding.right) },
                btnRoot.widthProperty(),
                btnRoot.paddingProperty(),
            ),
        )
        pnlContent.prefHeightProperty().bind(
            Bindings.createDoubleBinding(
                { maxOf(0.0, btnRoot.height - btnRoot.padding.top - btnRoot.padding.bottom) },
                btnRoot.heightProperty(),
                btnRoot.paddingProperty(),
            ),
        )
    }

    private fun initializeIcon() {
        // HocalIcon has plain variables only, so its two values are written by a listener.
        val listener = InvalidationListener { showIcon() }
        viewModel.icon.addListener(listener)
        viewModel.iconSize.addListener(listener)
        showIcon()
    }

    private fun showIcon() {
        // Without a name first: the old name need not exist in the new size.
        icoIcon.name = null
        icoIcon.size = viewModel.iconSize.get()
        val name = viewModel.icon.get()
        try {
            icoIcon.name = name
        } catch (e: IllegalArgumentException) {
            // Name and size are written one after the other, for instance by an FXML file, so they may not match yet.
            icoIcon.name = null
            LOG.debug("No icon shown", e)
        }
    }

    private companion object {
        val LOG = LoggerFactory.getLogger(EntryButtonView::class.java)
    }
}
