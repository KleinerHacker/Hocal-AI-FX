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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.folder
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.project
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.medium

/** Tests of the helpers for the models of a project. */
class ProjectModelsTest {

    /**
     * Use case: all media of a container are asked for. Its own media come first, then those of its folders, with every
     * folder below them.
     */
    @Test
    fun mediaBelowTakesTheOwnMediaAndThoseOfAllFolders() {
        val project = project(
            listOf(medium(1, "Own", "png")),
            listOf(
                folder(10, "Folder A", listOf(medium(11, "A One", "png")), listOf(folder(12, "Nested", listOf(medium(13, "Deep", "png"))))),
                folder(20, "Folder B", listOf(medium(21, "B One", "mp4"))),
            ),
        )

        assertEquals(listOf("Own", "A One", "Deep", "B One"), project.mediaBelow().map { it.name })
        assertEquals(listOf("A One", "Deep"), project.folderModels[0].mediaBelow().map { it.name })
    }

    /**
     * Use case: the kind of a medium is asked for. It follows the extension of the current version, whatever the
     * original was; a sound and a medium without a version are neither image nor video.
     */
    @Test
    fun theCurrentVersionDecidesTheKind() {
        val media = project(
            listOf(
                medium(1, "Image", "png"),
                medium(2, "Video", "MKV"),
                medium(3, "Changed", "mp4", "png"),
                medium(4, "Sound", "mp3"),
                medium(5, "Empty"),
            ),
            emptyList(),
        ).mediaModels

        assertEquals(listOf(true, false, true, false, false), media.map { it.isImage })
        assertEquals(listOf(false, true, false, false, false), media.map { it.isVideo })
    }

    /** Use case: a container without media and folders has no media below it. */
    @Test
    fun mediaBelowOfAnEmptyContainerIsEmpty() {
        assertEquals(emptyList<String>(), project(emptyList(), emptyList()).mediaBelow().map { it.name })
    }
}
