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

package org.pcsoft.app.hocal.fx.model

import javafx.application.Platform
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.Project
import java.nio.file.Path

/**
 * The one place that owns the open project: the application holds exactly one project at a time, so the manager is a
 * singleton the view models use directly.
 *
 * The [projectProperty] is created once and never replaced; "New" and a later loading only set another [Project]
 * into it, so no component has to be bound again. Every operation belongs to the FX thread and is rejected on any
 * other.
 */
object ProjectManager {

    /**
     * Tells whether the calling thread may use the manager. It recognizes the FX thread; only the tests of this
     * library replace it, because they run without a toolkit.
     */
    internal var threadCheck: () -> Boolean = { Platform.isFxApplicationThread() }

    /**
     * The holder of the open project. It is the same object for the whole run; only the project inside it is
     * exchanged, which reports on it like any other change.
     */
    val projectProperty: ProjectProperty = ProjectProperty(Project())

    private val projectFileWrapper = ReadOnlyObjectWrapper<Path?>(this, "projectFile")

    /**
     * The file of the open project; `null` as long as the project was neither loaded from nor saved to a file, which
     * is the case until a later feature does one of both.
     */
    val projectFileProperty: ReadOnlyObjectProperty<Path?> = projectFileWrapper.readOnlyProperty

    /** Value of [projectFileProperty]. */
    val projectFile: Path?
        get() = projectFileProperty.get()

    /**
     * Discards the open project and starts a new, empty one: an empty name and the current time as creation and
     * modification time. The [projectProperty] stays the same object and reports the change.
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun reset() {
        checkThread()
        projectProperty.set(Project())
    }

    private fun checkThread() {
        check(threadCheck()) { "The project manager must be used on the FX thread" }
    }
}
