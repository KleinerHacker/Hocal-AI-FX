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

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onFx
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onImported
import org.pcsoft.app.hocal.app.ui.component.VideoPreviewTestData.content
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.thumbnail.ImageThumbnailCreator
import org.testfx.framework.junit5.ApplicationExtension
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO

/**
 * The application reads WebP for the previews of videos only: the reader that is installed for them does not make a
 * WebP file a picture of a project.
 */
@ExtendWith(ApplicationExtension::class)
class WebpSupportTest {

    /** Starts on the empty project without FFmpeg. */
    @BeforeEach
    fun prepare() {
        onFx {
            ProjectManager.videoTools = null
            ProjectManager.reset()
        }
    }

    /** Leaves an empty project behind, because the manager is a singleton. */
    @AfterEach
    fun restore() {
        onFx { ProjectManager.reset() }
    }

    /** Use case: the reader is there, but neither the thumbnails of pictures nor the previews take WebP files. */
    @Test
    fun webpIsNoPictureFormat() {
        assertTrue(ImageIO.getImageReadersByFormatName("webp").hasNext())

        listOf("webp", "wbp").forEach {
            assertFalse(ImageThumbnailCreator().supports(it), it)
            assertFalse(ImageFiles.isImageExtension(it), it)
        }
    }

    /** Use case: the user imports a WebP file. It is refused, as it was without the reader. */
    @Test
    fun webpFileIsNotImported(@TempDir directory: Path) {
        val file = Files.write(directory.resolve("picture.webp"), content())
        var imported = -1

        onImported(file) { imported = ProjectManager.projectProperty.mediaModels.size }

        assertEquals(0, imported)
    }
}
