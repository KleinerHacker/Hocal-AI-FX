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

package org.pcsoft.app.hocal.app.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.fx.model.ImportFailure
import org.pcsoft.app.hocal.fx.model.ImportFailureReason
import java.nio.file.Files
import java.nio.file.Path

/**
 * Tests of [ImageFiles].
 */
class ImageFilesTest {

    /**
     * Use case: image files are taken whatever the case of their extension; other files count as no image, directories
     * and missing files as unreadable.
     */
    @Test
    fun splitDividesByWhatCanBeImported(@TempDir directory: Path) {
        val lower = Files.createFile(directory.resolve("one.png"))
        val upper = Files.createFile(directory.resolve("two.JPG"))
        val text = Files.createFile(directory.resolve("notes.txt"))
        val folder = Files.createDirectory(directory.resolve("folder.png"))
        val missing = directory.resolve("gone.png")

        val (supported, failures) = ImageFiles.split(listOf(lower, text, folder, upper, missing))

        assertEquals(listOf(lower, upper), supported)
        assertEquals(
            listOf(
                ImportFailure(text, ImportFailureReason.NOT_AN_IMAGE),
                ImportFailure(folder, ImportFailureReason.UNREADABLE),
                ImportFailure(missing, ImportFailureReason.UNREADABLE),
            ),
            failures,
        )
    }
}
