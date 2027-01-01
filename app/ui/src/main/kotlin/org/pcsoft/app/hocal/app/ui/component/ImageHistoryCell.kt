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

import javafx.beans.value.ObservableValue
import javafx.scene.control.ListCell
import javafx.util.Duration
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel

/**
 * One row of the list of [ImageHistoryPanel]: an [ImageHistoryItem] that shows the version of the row.
 *
 * @param refreshInterval How often the item brings the age up to date.
 * @param videoPreviewMode When the preview of a video moves, the mouse over the row counting.
 */
internal class ImageHistoryCell(
    refreshInterval: ObservableValue<Duration>,
    videoPreviewMode: ObservableValue<VideoPreviewMode>,
) : ListCell<HistoryEntryModel>() {

    private val content = ImageHistoryItem().also {
        it.refreshIntervalProperty.bind(refreshInterval)
        it.videoPreviewModeProperty.bind(videoPreviewMode)
        it.hoveredProperty.bind(hoverProperty())
    }

    override fun updateItem(item: HistoryEntryModel?, empty: Boolean) {
        super.updateItem(item, empty)
        content.entry = item
        graphic = if (empty) null else content
    }
}
