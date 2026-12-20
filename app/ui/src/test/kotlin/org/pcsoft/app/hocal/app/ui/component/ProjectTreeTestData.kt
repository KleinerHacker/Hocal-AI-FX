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
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.testfx.util.WaitForAsyncUtils
import java.time.Instant
import java.util.UUID

/** Fixed test data and the helper to act on the FX thread, shared by the tests of the project tree. */
internal object ProjectTreeTestData {
    private val stamp: Instant = Instant.parse("2026-01-01T10:00:00Z")

    /** Returns the fixed UUID with the number [n]. */
    fun id(n: Long): UUID = UUID(0L, n)

    /** Creates a project info named [name] with fixed timestamps. */
    fun info(name: String): ProjectInfo = ProjectInfo(name, stamp, stamp)

    /** Creates a folder with a fixed id, [name] and the given subfolders. */
    fun folder(n: Long, name: String, vararg children: ProjectFolder): ProjectFolder =
        ProjectFolder(id(n), name, children.toMutableList())

    /**
     * Creates the property model of a project named [name] with the given top level [folders]. Two folders named
     * "Same" with equal id live in different branches, so they are equal by value.
     */
    fun model(name: String, vararg folders: ProjectFolder): ProjectProperty =
        ProjectProperty(Project(info(name), folders.toMutableList()))

    /** The standard project: "Branch A" and "Branch B", each with a value-equal child "Same". */
    fun standard(): ProjectProperty = model(
        "Sample Project",
        folder(1, "Branch A", folder(3, "Same")),
        folder(2, "Branch B", folder(3, "Same")),
    )

    /** Runs [action] on the FX thread and waits until everything it triggered is processed. */
    fun fx(action: () -> Unit) {
        Platform.runLater(action)
        WaitForAsyncUtils.waitForFxEvents()
    }
}
