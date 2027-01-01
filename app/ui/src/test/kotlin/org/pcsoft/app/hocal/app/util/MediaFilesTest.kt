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

package org.pcsoft.app.hocal.app.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.fx.model.ImportFailure
import org.pcsoft.app.hocal.fx.model.ImportFailureReason
import java.nio.file.Files
import java.nio.file.Path

/**
 * Tests of [MediaFiles].
 */
class MediaFilesTest {

    /**
     * Use case: image and video files are taken whatever the case of their extension; other files count as not
     * supported, directories and missing files as unreadable.
     */
    @Test
    fun splitDividesByWhatCanBeImported(@TempDir directory: Path) {
        val image = Files.createFile(directory.resolve("one.png"))
        val upper = Files.createFile(directory.resolve("two.JPG"))
        val video = Files.createFile(directory.resolve("clip.MP4"))
        val text = Files.createFile(directory.resolve("notes.txt"))
        val folder = Files.createDirectory(directory.resolve("folder.png"))
        val missing = directory.resolve("gone.mp4")

        val (supported, failures) = MediaFiles.split(listOf(image, text, folder, upper, video, missing))

        assertEquals(listOf(image, upper, video), supported)
        assertEquals(
            listOf(
                ImportFailure(text, ImportFailureReason.NOT_SUPPORTED),
                ImportFailure(folder, ImportFailureReason.UNREADABLE),
                ImportFailure(missing, ImportFailureReason.UNREADABLE),
            ),
            failures,
        )
    }

    /** Use case: the file chooser offers every image format of the runtime and every video extension. */
    @Test
    fun extensionsHoldImagesAndVideos() {
        assertTrue(MediaFiles.extensions.containsAll(ImageFiles.extensions))
        assertTrue(MediaFiles.extensions.containsAll(listOf("mp4", "mkv", "webm", "flv", "ts", "m2ts", "3gp", "ogv")))
    }
}
