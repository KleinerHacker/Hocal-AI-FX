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

import javafx.application.Platform
import javafx.scene.Node
import javafx.scene.control.Label
import org.pcsoft.app.hocal.app.ui.component.provider.preview.MediaPreviewProvider
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.project.history.HistoryEntryData
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData
import org.testfx.util.WaitForAsyncUtils
import java.time.Instant
import java.util.ListResourceBundle
import java.util.ResourceBundle
import java.util.UUID

/** Fixed test data and the helper to act on the FX thread, shared by the tests of the media preview. */
internal object MediaPreviewTestData {
    private val stamp: Instant = Instant.parse("2026-01-01T10:00:00Z")

    /** Key under which `Tooltip.install` keeps the tooltip in the properties of a node. */
    const val TOOLTIP_KEY = "javafx.scene.control.Tooltip"

    /** Text of the fallback tooltip in the bundle of the view model tests. */
    const val UNSUPPORTED_TEXT = "Sample unsupported text"

    /** Returns the fixed UUID with the number [n]. */
    fun id(n: Long): UUID = UUID(0L, n)

    /** Creates a history entry with fixed id and timestamp, the given [extension] and [data]. */
    fun entry(n: Long, extension: String, data: HistoryEntryData = OriginalEntryData): HistoryEntry =
        HistoryEntry(id(n), extension, stamp, data)

    /** Creates a later history entry, the result of a filter, with fixed values and the given [extension]. */
    fun edit(n: Long, extension: String): HistoryEntry = entry(n, extension, FilterEntryData("negative"))

    /**
     * Creates a medium named [name] whose history holds one entry per given extension, in this order: the first one is
     * the original, every further one the result of a filter.
     */
    fun medium(n: Long, name: String, vararg extensions: String): ProjectMedia =
        ProjectMedia(id(n), name, extensions.mapIndexed { i, e -> if (i == 0) entry(n * 100, e) else edit(n * 100 + i, e) }.toMutableList())

    /** Creates the model of a project holding the given media; its `mediaModels` hand out the models. */
    fun project(vararg media: ProjectMedia): ProjectProperty =
        ProjectProperty(Project(ProjectInfo(stamp, stamp), mutableListOf(), media.toMutableList()))

    /** A bundle with a fixed text for the fallback tooltip. */
    fun bundle(): ResourceBundle = object : ListResourceBundle() {
        override fun getContents(): Array<Array<Any>> =
            arrayOf(arrayOf("component.mediaPreview.unsupported", UNSUPPORTED_TEXT))
    }

    /** A further provider that handles "txt" and shows a label. */
    class TextMediaPreviewProvider : MediaPreviewProvider {
        override fun handles(extension: String): Boolean = extension == "txt"
        override fun createNode(resources: ResourceBundle): Node = Label("Sample text").apply { userData = "text" }
    }

    /** Runs [action] on the FX thread and waits until everything it triggered is processed. */
    fun fx(action: () -> Unit) {
        Platform.runLater(action)
        WaitForAsyncUtils.waitForFxEvents()
    }
}
