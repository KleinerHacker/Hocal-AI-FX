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

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.scene.control.Accordion
import org.pcsoft.app.hocal.app.ui.component.provider.videoeditor.VideoFilter
import java.util.ResourceBundle

/**
 * The panel of the video filters (Component, View, ViewModel): one [VideoOperationGroupPane] per group, one
 * [VideoFilterButton] per filter. At most one group is open, the first one at first. The filters do nothing yet.
 *
 * Its content lives in `VideoFilterPanelView.fxml`.
 *
 * @param filters The filters in the order they are shown; only tests pass it.
 */
class VideoFilterPanel(filters: List<VideoFilter> = VideoFilter.standard()) : Accordion() {
    init {
        // fx:root: this instance is both the node and the root of its own FXML file.
        val tuple = FluentViewLoader.fxmlView(VideoFilterPanelView::class.java)
            .resourceBundle(ResourceBundle.getBundle("messages/bundle"))
            .root(this)
            .load()
        tuple.codeBehind.showFilters(filters)
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /**
     * The id of the open group, `null` while all groups are closed. Writing the id of a group opens it, any other value
     * closes all.
     */
    var expandedGroup: String?
        get() = panes.firstOrNull { it.isExpanded }?.let { (it as VideoOperationGroupPane).group?.id }
        set(value) {
            val pane = panes.firstOrNull { (it as VideoOperationGroupPane).group?.id == value }
            panes.forEach { it.isExpanded = it === pane }
            expandedPane = pane
        }
}
