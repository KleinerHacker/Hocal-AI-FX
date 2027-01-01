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

package org.pcsoft.app.hocal.app.ui.window

import javafx.stage.Stage
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.app.data.VideoEditorWindowStatus
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onFx
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * Tests of [VideoEditorWindowController]: the content of the versions and the state of the window, without the window.
 * The project is the file `fixtures/images.hai` of the test resources; the content of a version needs no video here.
 */
@ExtendWith(ApplicationExtension::class)
class VideoEditorWindowControllerTest {

    @TempDir
    private lateinit var directory: Path

    private val controller = VideoEditorWindowController()

    /**
     * Loads the project file of the test resources through the project manager.
     *
     * @param stage the stage the test framework provides; unused
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        ProjectManager.reset()
        val file = Files.createTempFile("hocal-video-editor", ".hai")
        VideoEditorWindowControllerTest::class.java.getResourceAsStream("/fixtures/images.hai")!!.use {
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

    /**
     * Use case: the window asks again for the same version, for instance after the medium was moved. It gets the same
     * content object, so the player is not restarted; another version gives another object.
     */
    @Test
    fun theSourceChangesWithTheVersionOnly() = onFx {
        val (first, second) = ProjectManager.projectProperty.mediaModels.map { it.historyModels.last() }

        val content = controller.source(first)

        assertSame(content, controller.source(first))
        val other = controller.source(second)
        assertNotSame(content, other)
        assertSame(other, controller.source(second))
    }

    /** Use case: the state of the window is written to the given file and read again. */
    @Test
    fun keepsTheStateInItsFile() {
        controller.useFiles(directory.resolve("status.yaml"))
        assertEquals(VideoEditorWindowStatus.DEFAULT, controller.loadStatus())

        controller.saveStatus(VideoEditorWindowStatus(volume = 0.5))

        assertEquals(0.5, controller.loadStatus().volume)
    }
}
