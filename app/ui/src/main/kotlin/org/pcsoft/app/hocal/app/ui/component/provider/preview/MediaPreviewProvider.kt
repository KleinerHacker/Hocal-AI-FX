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

package org.pcsoft.app.hocal.app.ui.component.provider.preview

import javafx.beans.value.ObservableValue
import javafx.scene.Node
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import java.util.ResourceBundle

/**
 * Builds the preview of one kind of media file, chosen by the extension of the current version.
 *
 * The providers of a [org.pcsoft.app.hocal.app.ui.component.MediaPreview] are asked in order and the first one that [handles] the extension wins; the
 * last one has to answer for everything. A provider that shows the content of a media file reads it through
 * the `ProjectManager` only, see [createNode] with the version.
 */
interface MediaPreviewProvider {

    /**
     * Tells whether this provider shows media files with the given extension.
     *
     * @param extension the extension of the current version, without the leading dot; empty if there is none
     * @return `true` if this provider builds the preview of such a file
     */
    fun handles(extension: String): Boolean

    /**
     * Builds the node that is the preview.
     *
     * @param resources the texts of the application
     * @return a new node
     */
    fun createNode(resources: ResourceBundle): Node

    /**
     * Builds the node that is the preview of the version [entry], the current version of the medium. A provider that
     * shows the content reads it itself and lays it into the space as [fit] says, following its changes; every other
     * provider ignores version and fit, which is what this default does. It runs on the FX thread.
     *
     * @param resources the texts of the application
     * @param entry the current version of the medium, `null` if the medium has none
     * @param fit how a picture is laid into the space; the node follows it for its whole life
     * @return a new node
     */
    fun createNode(resources: ResourceBundle, entry: HistoryEntryModel?, fit: ObservableValue<PreviewFit>): Node =
        createNode(resources)

    companion object {
        /**
         * The providers of the application in the order they are asked: images first, the fallback for
         * everything else last.
         *
         * @return a new list
         */
        fun standard(): List<MediaPreviewProvider> =
            listOf(ImageMediaPreviewProvider(), UnsupportedMediaPreviewProvider())
    }
}
