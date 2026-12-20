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
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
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

    /** Creates a history entry with fixed id and timestamp and the given [extension]. */
    fun entry(n: Long, extension: String): HistoryEntry = HistoryEntry(id(n), extension, stamp)

    /** Creates a medium named [name] whose history holds one entry per given extension, in this order. */
    fun medium(n: Long, name: String, vararg extensions: String): ProjectMedia =
        ProjectMedia(id(n), name, extensions.mapIndexed { i, e -> entry(n * 100 + i, e) }.toMutableList())

    /** Creates the property model of a project holding the given media; its `mediaModels` hand out the models. */
    fun project(vararg media: ProjectMedia): ProjectProperty =
        ProjectProperty(Project(ProjectInfo("Sample Project", stamp, stamp), mutableListOf(), media.toMutableList()))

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
