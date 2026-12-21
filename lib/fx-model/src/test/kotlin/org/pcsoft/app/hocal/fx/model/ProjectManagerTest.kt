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

import javafx.beans.binding.Bindings
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectInfo
import java.time.Instant

/**
 * Tests of [ProjectManager]. The manager is a singleton, so every test starts and ends on a fresh empty project and
 * with a thread check that accepts the test thread, which is no FX thread.
 */
class ProjectManagerTest {

    private val oldTime = Instant.parse("2020-01-01T10:00:00Z")

    private val originalCheck = ProjectManager.threadCheck

    /** Lets the test thread pass as FX thread and starts on an empty project. */
    @BeforeEach
    fun allowTestThread() {
        ProjectManager.threadCheck = { true }
        ProjectManager.reset()
    }

    /** Leaves an empty project behind and restores the original check of the FX thread. */
    @AfterEach
    fun restoreThreadCheck() {
        ProjectManager.threadCheck = { true }
        ProjectManager.reset()
        ProjectManager.threadCheck = originalCheck
    }

    private fun changedProject(): Project = Project(
        info = ProjectInfo("Old name", oldTime, oldTime),
        folders = mutableListOf(ProjectFolder(name = "Old folder")),
    )

    /**
     * Use case: a started application holds an empty project without a name and without a file.
     */
    @Test
    fun `manager starts with an empty project and no file`() {
        val project = ProjectManager.projectProperty.get()!!
        assertEquals("", project.info.name)
        assertTrue(project.folders.isEmpty())
        assertTrue(project.media.isEmpty())
        assertNull(ProjectManager.projectFile)
        assertNull(ProjectManager.projectFileProperty.get())
    }

    /**
     * Use case: "New" replaces the project but the property stays the very same object, so no component has to be
     * bound again.
     */
    @Test
    fun `reset keeps the identity of the project property`() {
        val property = ProjectManager.projectProperty
        ProjectManager.reset()
        assertSame(property, ProjectManager.projectProperty)
    }

    /**
     * Use case: "New" discards a changed project; a new empty project with new times takes its place.
     */
    @Test
    fun `reset replaces a changed project by an empty one with new times`() {
        ProjectManager.projectProperty.set(changedProject())
        assertEquals("Old name", ProjectManager.projectProperty.info!!.name)

        ProjectManager.reset()

        val project = ProjectManager.projectProperty.get()!!
        assertEquals("", project.info.name)
        assertTrue(project.folders.isEmpty())
        assertTrue(project.media.isEmpty())
        assertEquals("", ProjectManager.projectProperty.info!!.name)
        assertTrue(ProjectManager.projectProperty.folderModels.isEmpty())
        assertNotEquals(oldTime, project.info.created)
        assertNotEquals(oldTime, project.info.modified)
    }

    /**
     * Use case: "New" is reported to everything that watches the project: the property itself and a binding on the
     * project name, which stays valid after the exchange.
     */
    @Test
    fun `reset fires the root and keeps existing bindings`() {
        ProjectManager.projectProperty.set(changedProject())
        val name = Bindings.createStringBinding(
            { ProjectManager.projectProperty.info?.name ?: "none" },
            ProjectManager.projectProperty,
        )
        var rootChanges = 0
        ProjectManager.projectProperty.addListener { rootChanges++ }
        var nameChanges = 0
        name.addListener { _, _, _ -> nameChanges++ }
        assertEquals("Old name", name.get())

        ProjectManager.reset()

        assertEquals(1, rootChanges)
        assertEquals("", name.get())
        assertEquals(1, nameChanges)
    }

    /**
     * Use case: a call from a thread that is no FX thread is rejected and does not touch the project.
     */
    @Test
    fun `reset is rejected outside of the FX thread`() {
        ProjectManager.projectProperty.set(changedProject())
        ProjectManager.threadCheck = { false }

        assertThrows(IllegalStateException::class.java) { ProjectManager.reset() }

        assertEquals("Old name", ProjectManager.projectProperty.info!!.name)
    }
}
