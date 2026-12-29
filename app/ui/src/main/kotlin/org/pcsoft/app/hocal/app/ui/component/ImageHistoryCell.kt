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

import javafx.scene.control.ListCell
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel

/**
 * One row of the list of [ImageHistoryPanel]: an [ImageHistoryItem] that shows the version of the row.
 */
internal class ImageHistoryCell : ListCell<HistoryEntryModel>() {
    private val content = ImageHistoryItem()

    override fun updateItem(item: HistoryEntryModel?, empty: Boolean) {
        super.updateItem(item, empty)
        content.entry = item
        graphic = if (empty) null else content
    }
}
