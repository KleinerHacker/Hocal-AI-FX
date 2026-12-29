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

import javafx.beans.binding.Bindings
import javafx.fxml.FXMLLoader
import javafx.scene.control.Label
import javafx.scene.control.ListCell
import javafx.scene.layout.HBox
import org.pcsoft.app.hocal.app.ui.HocalIcon
import org.pcsoft.app.hocal.app.util.ImageFiles
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.project.history.CropEntryData
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import java.util.ResourceBundle

/**
 * One version in the list of [ImageHistoryPanel]: the icon of its type and its name, laid out in
 * `ImageHistoryCell.fxml`. A version without a name is named after what produced it.
 *
 * Nothing of the content of the version is read.
 *
 * @param resources The message bundle the names of the kinds of versions come from.
 */
internal class ImageHistoryCell(private val resources: ResourceBundle) : ListCell<HistoryEntryModel>() {
    private val content: HBox
    private val icon: HocalIcon
    private val label: Label

    init {
        val loader = FXMLLoader(ImageHistoryCell::class.java.getResource("ImageHistoryCell.fxml"))
        content = loader.load()
        icon = loader.namespace["imgType"] as HocalIcon
        label = loader.namespace["lblName"] as Label
    }

    override fun updateItem(item: HistoryEntryModel?, empty: Boolean) {
        super.updateItem(item, empty)
        label.textProperty().unbind()
        if (empty || item == null) {
            graphic = null
            return
        }
        val type = if (ImageFiles.isImageExtension(item.extension.orEmpty())) "media-image" else "media-other"
        if (icon.name != type) icon.name = type
        label.textProperty().bind(Bindings.createStringBinding({ nameOf(item) }, item.nameProperty, item.dataProperty))
        graphic = content
    }

    private fun nameOf(entry: HistoryEntryModel): String = entry.name.orEmpty().ifEmpty {
        val kind = when (entry.data) {
            is FilterEntryData -> "filter"
            is CropEntryData -> "crop"
            else -> "original"
        }
        resources.getString("component.imageHistoryPanel.kind.$kind")
    }
}
