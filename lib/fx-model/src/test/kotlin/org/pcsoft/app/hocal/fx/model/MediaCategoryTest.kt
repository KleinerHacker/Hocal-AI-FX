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

package org.pcsoft.app.hocal.fx.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Tests of the categories of media files. */
class MediaCategoryTest {

    /**
     * Use case: the part of a MIME type before the slash decides; anything else, and no type at all, is "other".
     */
    @Test
    fun `category follows the MIME type`() {
        assertEquals(MediaCategory.IMAGE, MediaCategory.ofMimeType("image/png"))
        assertEquals(MediaCategory.VIDEO, MediaCategory.ofMimeType("video/mp4"))
        assertEquals(MediaCategory.AUDIO, MediaCategory.ofMimeType("Audio/mpeg"))
        assertEquals(MediaCategory.OTHER, MediaCategory.ofMimeType("application/pdf"))
        assertEquals(MediaCategory.OTHER, MediaCategory.ofMimeType(null))
    }

    /**
     * Use case: a project stores extensions; the known ones lead to their MIME type, capitals do not matter.
     */
    @Test
    fun `category follows the extension`() {
        listOf("png", "JPG", "jpeg", "tiff", "webp").forEach {
            assertEquals(MediaCategory.IMAGE, MediaCategory.ofExtension(it), it)
        }
        listOf("mp4", "mov", "mkv", "flv", "ts", "m2ts", "3gp", "OGV").forEach {
            assertEquals(MediaCategory.VIDEO, MediaCategory.ofExtension(it), it)
        }
        assertEquals(
            setOf("avi", "m4v", "mkv", "mov", "mp4", "mpeg", "mpg", "webm", "wmv", "flv", "ts", "m2ts", "3gp", "ogv"),
            MediaCategory.videoExtensions,
        )
        listOf("mp3", "wav", "flac").forEach { assertEquals(MediaCategory.AUDIO, MediaCategory.ofExtension(it), it) }
        listOf("pdf", "bin", "").forEach { assertEquals(MediaCategory.OTHER, MediaCategory.ofExtension(it), it) }
    }
}
