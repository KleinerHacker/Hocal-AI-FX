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

package org.pcsoft.app.hocal.app.ui.util

import javafx.beans.property.SimpleObjectProperty
import javafx.collections.FXCollections
import javafx.stage.Stage
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onFx
import org.pcsoft.app.hocal.async.TaskInfo
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.async.TaskState
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Tests of what is known about the medium of a window. The project is the file `fixtures/images.hai` of the test
 * resources.
 */
@ExtendWith(ApplicationExtension::class)
class MediaFactsTest {

    /**
     * Loads the project file of the test resources through the project manager.
     *
     * @param stage the stage the test framework provides; unused
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        ProjectManager.reset()
        val file = Files.createTempFile("hocal-media-facts", ".hai")
        MediaFactsTest::class.java.getResourceAsStream("/fixtures/images.hai")!!.use {
            Files.copy(it, file, StandardCopyOption.REPLACE_EXISTING)
        }
        ProjectManagerSupport.load(file)
        Files.delete(file)
    }

    /** Leaves an empty project behind. */
    @AfterEach
    fun cleanUp() {
        onFx { ProjectManager.reset() }
    }

    /** Use case: the sizes of the versions follow the medium; without a medium there are none. */
    @Test
    fun versionSizesFollowTheMedium() = onFx {
        val media = SimpleObjectProperty<ProjectMediaModel?>()
        val sizes = media.versionSizes()
        assertNull(sizes.value)

        val medium = ProjectManager.projectProperty.mediaModels[0]
        media.set(medium)

        assertEquals(medium.historyModels.map(ProjectManager::contentSize), sizes.value)
    }

    /** Use case: only the tasks tagged with the id of the medium are listed, and none without a medium. */
    @Test
    fun onlyTheTasksOfTheMediumAreListed() = onFx {
        val (first, second) = ProjectManager.projectProperty.mediaModels
        val tasks = FXCollections.observableArrayList(task(1, first.id), task(2, second.id), task(3, null))
        val media = SimpleObjectProperty<ProjectMediaModel?>()
        val own = tasks.ofMedium(media)
        assertEquals(emptyList<Long>(), own.map { it.id })

        media.set(first)
        assertEquals(listOf(1L), own.map { it.id })

        media.set(second)
        assertEquals(listOf(2L), own.map { it.id })
    }

    private fun task(id: Long, tag: Any?) =
        TaskInfo(id, "filter", TaskPriority.MEDIUM, "Sunset", "Negative", false, tag, TaskState.WAITING, true, true)
}
